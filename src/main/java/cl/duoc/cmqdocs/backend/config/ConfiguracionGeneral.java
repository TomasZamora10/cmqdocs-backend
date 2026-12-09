package cl.duoc.cmqdocs.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class ConfiguracionGeneral {

    /** BCrypt: hash lento y con sal, adecuado para contraseñas. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Reloj con la zona horaria de Chile. Todas las fechas de negocio (carga, vencimientos, auditoría)
     * se calculan con él, y las pruebas pueden reemplazarlo por un reloj fijo.
     */
    @Bean
    public Clock reloj(@Value("${cmq.zona-horaria:America/Santiago}") String zona) {
        return Clock.system(ZoneId.of(zona));
    }
}
