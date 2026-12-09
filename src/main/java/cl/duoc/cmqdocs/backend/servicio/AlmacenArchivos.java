package cl.duoc.cmqdocs.backend.servicio;

import cl.duoc.cmqdocs.backend.excepcion.ApiException;
import cl.duoc.cmqdocs.backend.reglas.Validaciones;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Guarda los archivos adjuntos en una carpeta privada del servidor.
 * - Cada archivo se guarda con un nombre interno aleatorio (UUID): el nombre que envía el usuario
 *   nunca se usa como ruta, así no se puede escribir fuera de la carpeta.
 * - Se revisan los primeros bytes: un .exe renombrado a .pdf se rechaza.
 */
@Service
public class AlmacenArchivos {

    private static final Logger log = LoggerFactory.getLogger(AlmacenArchivos.class);

    private final Path directorio;

    public AlmacenArchivos(@Value("${cmq.archivos.directorio:./data/archivos}") String directorio) throws IOException {
        this.directorio = Paths.get(directorio).toAbsolutePath().normalize();
        Files.createDirectories(this.directorio);
    }

    /** Datos del archivo ya guardado. */
    public record ArchivoGuardado(String nombreOriginal, String nombreInterno, String tipoMime, long tamanoBytes) {
    }

    /** Valida y guarda el archivo. Lanza 400 con el error del campo "archivo" si no es aceptable. */
    public ArchivoGuardado guardar(MultipartFile archivo) {
        String original = limpiarNombre(archivo.getOriginalFilename());
        String error = Validaciones.nombreArchivo(original);
        if (error == null) {
            error = Validaciones.tamano(archivo.getSize());
        }
        if (error != null) {
            throw ApiException.validacion(Map.of("archivo", error));
        }

        String extension = Validaciones.extension(original);
        if (!contenidoCoincide(archivo, extension)) {
            throw ApiException.validacion(Map.of("archivo",
                    "El contenido del archivo no corresponde a un " + extension.toUpperCase(Locale.ROOT)));
        }

        String interno = UUID.randomUUID() + "." + extension;
        try (InputStream entrada = archivo.getInputStream()) {
            Files.copy(entrada, resolver(interno), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar el archivo", e);
        }
        return new ArchivoGuardado(original, interno, Validaciones.mimeDe(original), archivo.getSize());
    }

    public Resource cargar(String nombreInterno) {
        Path ruta = resolver(nombreInterno);
        if (!Files.isRegularFile(ruta)) {
            throw ApiException.noEncontrado("El archivo no está disponible en el servidor");
        }
        return new FileSystemResource(ruta);
    }

    public void eliminar(String nombreInterno) {
        if (nombreInterno == null) return;
        try {
            Files.deleteIfExists(resolver(nombreInterno));
        } catch (IOException e) {
            log.warn("No se pudo eliminar el archivo {}", nombreInterno, e);
        }
    }

    // ---------- Utilidades ----------

    private Path resolver(String nombreInterno) {
        Path ruta = directorio.resolve(nombreInterno).normalize();
        if (!ruta.startsWith(directorio)) {
            throw new IllegalArgumentException("Ruta de archivo no válida");
        }
        return ruta;
    }

    /** Quita carpetas y caracteres de control del nombre que envía el cliente. */
    static String limpiarNombre(String nombre) {
        if (nombre == null) return "";
        String limpio = nombre.replace('\\', '/');
        limpio = limpio.substring(limpio.lastIndexOf('/') + 1);
        limpio = limpio.replaceAll("\\p{Cntrl}", "").trim();
        if (limpio.length() > 255) {
            String extension = Validaciones.extension(limpio);
            limpio = extension.length() <= 10
                    ? limpio.substring(0, 250 - extension.length()) + "." + extension
                    : limpio.substring(0, 255);
        }
        return limpio;
    }

    /** Firma ("magic bytes") de cada formato permitido. */
    private static boolean contenidoCoincide(MultipartFile archivo, String extension) {
        byte[] cabecera;
        try (InputStream entrada = archivo.getInputStream()) {
            cabecera = entrada.readNBytes(8);
        } catch (IOException e) {
            return false;
        }
        return switch (extension) {
            case "pdf" -> empiezaCon(cabecera, 0x25, 0x50, 0x44, 0x46);              // %PDF
            case "png" -> empiezaCon(cabecera, 0x89, 0x50, 0x4E, 0x47);              // .PNG
            case "jpg", "jpeg" -> empiezaCon(cabecera, 0xFF, 0xD8, 0xFF);            // JPEG/JFIF
            default -> false;
        };
    }

    private static boolean empiezaCon(byte[] datos, int... firma) {
        if (datos.length < firma.length) return false;
        for (int i = 0; i < firma.length; i++) {
            if ((datos[i] & 0xFF) != firma[i]) return false;
        }
        return true;
    }
}
