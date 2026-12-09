package cl.duoc.cmqdocs.backend.servicio;

import cl.duoc.cmqdocs.backend.dto.LoginRequest;
import cl.duoc.cmqdocs.backend.dto.LoginResponse;
import cl.duoc.cmqdocs.backend.dto.UsuarioDto;
import cl.duoc.cmqdocs.backend.excepcion.ApiException;
import cl.duoc.cmqdocs.backend.modelo.AccionAuditoria;
import cl.duoc.cmqdocs.backend.modelo.Sesion;
import cl.duoc.cmqdocs.backend.modelo.Usuario;
import cl.duoc.cmqdocs.backend.repositorio.SesionRepository;
import cl.duoc.cmqdocs.backend.repositorio.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Autenticación con token opaco "Bearer" (como el FakeApiService de la app, pero persistente y seguro):
 * contraseñas con BCrypt, bloqueo tras intentos fallidos, sesiones que expiran y auditoría.
 *
 * Los métodos de login NO son @Transactional a propósito: si lo fueran, al lanzar el 401 se revertiría
 * también el contador de intentos fallidos y el bloqueo nunca ocurriría.
 */
@Service
public class AuthService {

    private static final String CREDENCIALES_INCORRECTAS = "Correo o contraseña incorrectos";
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final UsuarioRepository usuarioRepository;
    private final SesionRepository sesionRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaService auditoria;
    private final Clock reloj;
    private final int maxIntentos;
    private final int minutosBloqueo;
    private final int minutosInactividad;
    private final int horasMaximas;

    /** Hash de relleno: evita que el tiempo de respuesta revele si un correo existe. */
    private final String hashFicticio;

    public AuthService(UsuarioRepository usuarioRepository,
                       SesionRepository sesionRepository,
                       PasswordEncoder passwordEncoder,
                       AuditoriaService auditoria,
                       Clock reloj,
                       @Value("${cmq.login.max-intentos:5}") int maxIntentos,
                       @Value("${cmq.login.minutos-bloqueo:15}") int minutosBloqueo,
                       @Value("${cmq.sesion.minutos-inactividad:30}") int minutosInactividad,
                       @Value("${cmq.sesion.horas-maximas:8}") int horasMaximas) {
        this.usuarioRepository = usuarioRepository;
        this.sesionRepository = sesionRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditoria = auditoria;
        this.reloj = reloj;
        this.maxIntentos = maxIntentos;
        this.minutosBloqueo = minutosBloqueo;
        this.minutosInactividad = minutosInactividad;
        this.horasMaximas = horasMaximas;
        this.hashFicticio = passwordEncoder.encode("clave-de-relleno");
    }

    public LoginResponse login(LoginRequest solicitud, String ip) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (solicitud == null || solicitud.correo() == null || solicitud.correo().isBlank()) {
            errores.put("correo", "El correo es obligatorio");
        }
        if (solicitud == null || solicitud.clave() == null || solicitud.clave().isEmpty()) {
            errores.put("clave", "La contraseña es obligatoria");
        }
        if (!errores.isEmpty()) {
            throw ApiException.validacion(errores);
        }

        String correo = solicitud.correo().trim().toLowerCase(Locale.ROOT);
        LocalDateTime ahora = LocalDateTime.now(reloj);
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo).orElse(null);

        if (usuario == null) {
            passwordEncoder.matches(solicitud.clave(), hashFicticio);
            auditoria.registrar(correo, AccionAuditoria.INTENTO_FALLIDO, CREDENCIALES_INCORRECTAS + " (IP " + ip + ")");
            // Mensaje genérico: no revela si el correo existe.
            throw ApiException.noAutenticado(CREDENCIALES_INCORRECTAS);
        }

        if (usuario.estaBloqueado(ahora)) {
            auditoria.registrar(correo, AccionAuditoria.INTENTO_FALLIDO, "Cuenta bloqueada (IP " + ip + ")");
            throw ApiException.bloqueado("Cuenta bloqueada temporalmente por intentos fallidos. Contacta a TI.");
        }

        if (!passwordEncoder.matches(solicitud.clave(), usuario.getClaveHash())) {
            usuario.registrarIntentoFallido(maxIntentos, ahora.plusMinutes(minutosBloqueo));
            usuarioRepository.save(usuario);
            auditoria.registrar(correo, AccionAuditoria.INTENTO_FALLIDO, CREDENCIALES_INCORRECTAS + " (IP " + ip + ")");
            throw ApiException.noAutenticado(CREDENCIALES_INCORRECTAS);
        }

        usuario.reiniciarIntentos();
        usuarioRepository.save(usuario);

        String token = generarToken();
        sesionRepository.save(new Sesion(hash(token), usuario.getId(), ahora));
        auditoria.registrar(usuario.getNombre(), AccionAuditoria.INICIO_SESION, "Ingreso a la app móvil (IP " + ip + ")");
        return new LoginResponse(token, UsuarioDto.desde(usuario));
    }

    /**
     * Cierra la sesión del token recibido. La app borra su sesión aunque el servidor no responda.
     * [motivo] opcional, por ejemplo "Cierre automático por inactividad (5 min)".
     */
    public void logout(Usuario usuario, String encabezado, String motivo) {
        String token = extraerToken(encabezado);
        sesionRepository.findByTokenHash(hash(token)).ifPresent(sesionRepository::delete);
        String detalle = (motivo == null || motivo.isBlank()) ? "Cierre de sesión" : motivo.trim();
        auditoria.registrar(usuario.getNombre(), AccionAuditoria.CIERRE_SESION, detalle);
    }

    /** Valida el token y devuelve su usuario. Cada uso renueva el plazo de inactividad. */
    public Usuario autenticar(String encabezado) {
        String token = extraerToken(encabezado);
        Sesion sesion = sesionRepository.findByTokenHash(hash(token))
                .orElseThrow(() -> ApiException.noAutenticado(ApiException.MENSAJE_SESION_EXPIRADA));

        LocalDateTime ahora = LocalDateTime.now(reloj);
        boolean inactiva = sesion.getUltimaActividad().plusMinutes(minutosInactividad).isBefore(ahora);
        boolean muyAntigua = sesion.getCreada().plusHours(horasMaximas).isBefore(ahora);
        if (inactiva || muyAntigua) {
            sesionRepository.delete(sesion);
            throw ApiException.noAutenticado(ApiException.MENSAJE_SESION_EXPIRADA);
        }

        Usuario usuario = usuarioRepository.findById(sesion.getUsuarioId())
                .orElseThrow(() -> ApiException.noAutenticado(ApiException.MENSAJE_SESION_EXPIRADA));
        sesion.registrarActividad(ahora);
        sesionRepository.save(sesion);
        return usuario;
    }

    /** Limpieza periódica de sesiones vencidas (cada 30 minutos). */
    @Scheduled(fixedDelay = 30, timeUnit = TimeUnit.MINUTES)
    public void eliminarSesionesExpiradas() {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        sesionRepository.eliminarExpiradas(ahora.minusMinutes(minutosInactividad), ahora.minusHours(horasMaximas));
    }

    // ---------- Utilidades ----------

    private static String extraerToken(String encabezado) {
        if (encabezado == null || !encabezado.regionMatches(true, 0, "Bearer ", 0, 7)) {
            throw ApiException.noAutenticado("Falta el token de acceso (header Authorization: Bearer <token>).");
        }
        String token = encabezado.substring(7).trim();
        if (token.isEmpty()) {
            throw ApiException.noAutenticado("Falta el token de acceso (header Authorization: Bearer <token>).");
        }
        return token;
    }

    /** 32 bytes aleatorios en Base64 URL: imposible de adivinar. */
    private static String generarToken() {
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** En la base solo se guarda el SHA-256 del token. */
    static String hash(String token) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(sha.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
