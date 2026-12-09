package cl.duoc.cmqdocs.backend.config;

import cl.duoc.cmqdocs.backend.seguridad.AutenticacionInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AutenticacionInterceptor autenticacionInterceptor;
    private final String[] origenesPermitidos;

    public WebConfig(AutenticacionInterceptor autenticacionInterceptor,
                     @Value("${cmq.cors.origenes:*}") String[] origenesPermitidos) {
        this.autenticacionInterceptor = autenticacionInterceptor;
        this.origenesPermitidos = origenesPermitidos;
    }

    /** Todas las rutas /api/** exigen "Authorization: Bearer <token>", salvo el login y el estado del servicio. */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(autenticacionInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/login", "/api/salud");
    }

    /** Permite llamar a la API desde un frontend web (por ejemplo, un panel en React o Angular). */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns(origenesPermitidos)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("Content-Disposition");
    }
}
