package cl.duoc.cmqdocs.backend.controlador;

import cl.duoc.cmqdocs.backend.dto.LoginRequest;
import cl.duoc.cmqdocs.backend.dto.LoginResponse;
import cl.duoc.cmqdocs.backend.dto.UsuarioDto;
import cl.duoc.cmqdocs.backend.modelo.Usuario;
import cl.duoc.cmqdocs.backend.seguridad.AutenticacionInterceptor;
import cl.duoc.cmqdocs.backend.servicio.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Mismas rutas que ApiService.kt: POST auth/login y POST auth/logout. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** 200 con {token, usuario}; 401 credenciales incorrectas; 423 cuenta bloqueada. */
    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest solicitud, HttpServletRequest request) {
        return authService.login(solicitud, request.getRemoteAddr());
    }

    /**
     * 204 sin cuerpo. [motivo] opcional queda en la auditoría, por ejemplo
     * POST /api/auth/logout?motivo=Cierre automático por inactividad (5 min)
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestAttribute(AutenticacionInterceptor.USUARIO) Usuario usuario,
                                       @RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion,
                                       @RequestParam(name = "motivo", required = false) String motivo) {
        authService.logout(usuario, autorizacion, motivo);
        return ResponseEntity.noContent().build();
    }

    /** Usuario dueño del token (útil para probar el token en Postman o en el navegador). */
    @GetMapping("/yo")
    public UsuarioDto yo(@RequestAttribute(AutenticacionInterceptor.USUARIO) Usuario usuario) {
        return UsuarioDto.desde(usuario);
    }
}
