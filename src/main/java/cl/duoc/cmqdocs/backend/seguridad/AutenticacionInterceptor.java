package cl.duoc.cmqdocs.backend.seguridad;

import cl.duoc.cmqdocs.backend.modelo.Usuario;
import cl.duoc.cmqdocs.backend.servicio.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Revisa el header "Authorization: Bearer <token>" antes de cada ruta protegida.
 * Si el token es válido deja el usuario en la solicitud; los controladores lo reciben con
 * {@code @RequestAttribute(AutenticacionInterceptor.USUARIO) Usuario usuario}.
 * Si no, AuthService lanza un 401 que el ManejadorErrores convierte en JSON.
 */
@Component
public class AutenticacionInterceptor implements HandlerInterceptor {

    public static final String USUARIO = "usuarioActual";

    private final AuthService authService;

    public AutenticacionInterceptor(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // Las consultas previas de CORS (OPTIONS) no llevan token.
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        Usuario usuario = authService.autenticar(request.getHeader(HttpHeaders.AUTHORIZATION));
        request.setAttribute(USUARIO, usuario);
        return true;
    }
}
