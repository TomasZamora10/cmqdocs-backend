package cl.duoc.cmqdocs.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Backend REST de CMQ Docs (Corporación Municipal de Quilpué, Área Salud).
 * TODOS LOS DATOS SON FICTICIOS.
 *
 * Reemplaza al FakeApiService de la app Android: mismas rutas, mismo JSON y mismas reglas de permisos,
 * y agrega la gestión de documentos, auditoría, avisos, feriados y plazos en el servidor.
 */
@SpringBootApplication
@EnableScheduling
public class CmqDocsBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(CmqDocsBackendApplication.class, args);
    }
}
