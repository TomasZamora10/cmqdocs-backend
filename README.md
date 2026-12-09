# CMQ Docs — Backend (Java + Spring Boot)

Backend REST para la app Android **CMQ Docs** (gestión documental de funcionarios, Corporación Municipal de
Quilpué, Área Salud). **Todos los datos son ficticios.**

Reemplaza al `FakeApiService` de la app con **las mismas rutas, el mismo JSON y las mismas reglas de permisos**,
y además lleva al servidor lo que hoy vive solo en el teléfono: documentos con archivo adjunto, validación
(aprobar / rechazar), auditoría, avisos, feriados y cálculo de plazos.

| | |
|---|---|
| Lenguaje | Java 17 (funciona con 17, 21 o superior) |
| Framework | Spring Boot 3.5.16 (Web MVC, Data JPA) |
| Base de datos | H2 en archivo (sin instalar nada). Opcional: MySQL |
| Seguridad | Token Bearer, contraseñas BCrypt, bloqueo tras 5 intentos, auditoría |
| Pruebas | JUnit 5, Mockito, MockMvc |

---

## 1. Abrir y ejecutar en IntelliJ IDEA

1. **File → Open…** y elige la carpeta `cmqdocs-backend` (la que contiene `pom.xml`). Si pregunta, **Trust Project**.
2. Espera a que Maven descargue las dependencias (barra inferior). La primera vez tarda unos minutos.
3. Si IntelliJ pide un JDK: **File → Project Structure → SDK** y elige 17 o 21 (o **Download JDK**).
4. Arriba a la derecha selecciona la configuración **CmqDocsBackend** y presiona ▶
   (o abre `CmqDocsBackendApplication.java` y presiona el triángulo verde junto a `main`).
5. En la consola debe aparecer `Tomcat started on port 8080` y `Datos de demostración cargados`.

Comprueba que funciona en el navegador: <http://localhost:8080/api/salud> → `{"estado":"OK", ...}`

### Probar la API
- **`api.http`** (raíz del proyecto): ábrelo en IntelliJ y ejecuta cada solicitud con el triángulo verde.
  Primero el *Login*: el token queda guardado automáticamente.
- También sirve Postman o curl, enviando el header `Authorization: Bearer <token>`.

### Ver la base de datos
- Consola H2: <http://localhost:8080/h2-console> — JDBC URL `jdbc:h2:file:./data/cmqdocs`, usuario `sa`, sin clave.
- Para volver a los datos iniciales: detén el servidor y borra la carpeta `data/`.

### Cuentas de prueba (clave `Demo1234`)
| Correo | Perfil | Puede |
|---|---|---|
| funcionario@demo.test | Funcionario | Ver y cargar en su propio expediente |
| administrativo@demo.test | Personal administrativo | Ver todos los expedientes y cargar en ellos |
| jefatura@demo.test | Jefatura (CESFAM Norte) | Ver su centro y aprobar/rechazar sus pendientes |
| rrhh@demo.test | Recursos Humanos | Ver, cargar, aprobar y rechazar en todos |
| ti@demo.test | TI y Ciberseguridad | Solo la auditoría |

---

## 2. Endpoints

Todas las rutas empiezan con `/api` y, salvo las marcadas como públicas, exigen `Authorization: Bearer <token>`.

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/salud` | Estado del servicio (pública) |
| POST | `/api/auth/login` | `{"correo","clave"}` → `{"token","usuario"}` (pública). 401 credenciales, 423 cuenta bloqueada |
| POST | `/api/auth/logout?motivo=` | Cierra la sesión del token (204). `motivo` opcional queda en la auditoría |
| GET | `/api/auth/yo` | Usuario dueño del token |
| GET | `/api/funcionarios?q=` | Funcionarios visibles para el perfil (filtro por nombre, cargo o RUT) |
| GET | `/api/funcionarios/{id}` | Un funcionario |
| GET | `/api/funcionarios/{id}/documentos` | Expediente: documentos del funcionario |
| POST | `/api/funcionarios/{id}/documentos` | Carga **multipart**: `titulo`, `tipo`, `fechaVencimiento` (yyyy-MM-dd), `archivo` (PDF/JPG/PNG, máx. 10 MB) |
| GET | `/api/documentos/pendientes` | Pendientes de validación (jefatura: solo su centro) |
| GET | `/api/documentos/{id}` | Detalle de un documento |
| PUT | `/api/documentos/{id}` | Edita `titulo`, `tipo`, `fechaVencimiento` (JSON). Vuelve a pendiente |
| POST | `/api/documentos/{id}/archivo` | Reemplaza el archivo (multipart, campo `archivo`) |
| GET | `/api/documentos/{id}/archivo` | Descarga/abre el archivo |
| POST | `/api/documentos/{id}/aprobar` | Aprueba (jefatura o RRHH) |
| POST | `/api/documentos/{id}/rechazar` | `{"motivo"}` con al menos 10 caracteres |
| DELETE | `/api/documentos/{id}` | Elimina (no se puede si está aprobado) |
| GET | `/api/avisos` | Rechazados, vencidos, por vencer (30 días) y pendientes |
| GET | `/api/feriados/{anio}` | Feriados nacionales de Chile (API pública date.nager.at, con caché de 24 h) |
| GET | `/api/plazos?desde=&dias=` | Vencimiento en días hábiles (1 a 60), sin fines de semana ni feriados |
| GET | `/api/auditoria?accion=&pagina=&tamano=` | Registro de accesos (solo TI) |

Tipos de documento: `CONTRATO`, `ANEXO`, `DECRETO`, `PERMISO`*, `CERTIFICADO`*, `CAPACITACION`, `OTRO`
(*requieren fecha de vencimiento). Estados: `PENDIENTE`, `APROBADO`, `RECHAZADO`.

**Errores:** siempre el mismo JSON, con el código HTTP correspondiente (400, 401, 403, 404, 409, 413, 423, 503):
```json
{ "codigo": 400, "mensaje": "Revisa los datos ingresados",
  "errores": { "titulo": "Usa al menos 3 caracteres", "fechaVencimiento": "Este tipo de documento requiere fecha de vencimiento" },
  "fechaHora": "2026-12-09 13:45:10" }
```

### Reglas de negocio (iguales a las de la app)
- Permisos por perfil con mínimo privilegio; cada acceso denegado queda en la auditoría.
- No se repite tipo + título en un mismo expediente (salvo rechazados) → 409.
- Un documento **aprobado** no se edita ni se elimina. Al corregir uno rechazado vuelve a **pendiente**.
- No se aceptan documentos ya vencidos. Se revisa el contenido real del archivo: un `.exe` renombrado a `.pdf` se rechaza.
- Bloqueo de la cuenta por 15 minutos tras 5 intentos fallidos. El mensaje no revela si el correo existe.
- El token expira tras 30 minutos sin uso u 8 horas desde el login. En la base solo se guarda su hash SHA-256.

---

## 3. Conectar la app Android

En el proyecto de la app (`GestionDocumentalCMQ`):

1. `app/build.gradle.kts`:
   ```kotlin
   // 10.0.2.2 es el "localhost" del PC visto desde el emulador.
   // En un teléfono físico usa la IP del PC en la misma red Wi-Fi, por ejemplo http://192.168.1.20:8080/api/
   buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:8080/api/\"")
   buildConfigField("boolean", "USE_FAKE_API", "false")
   ```
2. Android bloquea HTTP sin cifrar. Para desarrollo, crea `app/src/main/res/xml/network_security_config.xml`:
   ```xml
   <?xml version="1.0" encoding="utf-8"?>
   <network-security-config>
       <domain-config cleartextTrafficPermitted="true">
           <domain includeSubdomains="false">10.0.2.2</domain>
       </domain-config>
   </network-security-config>
   ```
   y en `AndroidManifest.xml`, dentro de `<application ...>`: `android:networkSecurityConfig="@xml/network_security_config"`.
   (En producción el backend debe ir con HTTPS y esto no es necesario.)
3. Opcional: en `LlamadaApi.kt`, agrega `423 -> "Cuenta bloqueada temporalmente por intentos fallidos. Contacta a TI."`
   a `mensajePorCodigo`, porque el backend responde 423 al bloquear una cuenta.

Con eso el login y los funcionarios ya salen del backend. Los documentos de la app siguen en Room; para
sincronizarlos se pueden agregar a `ApiService` los endpoints `/documentos` de la tabla anterior.

---

## 4. Usar MySQL en vez de H2 (opcional)

1. Inicia MySQL (por ejemplo, con XAMPP). La base `cmqdocs` se crea sola.
2. Revisa usuario y clave en `src/main/resources/application-mysql.properties`.
3. En IntelliJ: **Run → Edit Configurations → CmqDocsBackend → Modify options → Add VM options**:
   `-Dspring.profiles.active=mysql`.

---

## 5. Pruebas

En IntelliJ: clic derecho sobre `src/test/java` → **Run 'All Tests'**. Por consola: `mvn test`.

| Clase | Qué prueba |
|---|---|
| `PlazosTest` | Días hábiles, fines de semana, Fiestas Patrias, 8 de diciembre y plazo 0 |
| `ValidacionesTest` | Título, formato y tamaño del archivo (borde exacto de 10 MB), vencimiento, motivo, días |
| `AvisosTest` | Rechazados, vencidos, por vencer (bordes de 0 y 30 días), orden por urgencia, pendientes |
| `PermisosTest` | Qué puede hacer cada perfil y bloqueo tras 5 intentos |
| `ApiIntegracionTest` | La API completa con MockMvc y H2 en memoria: login, bloqueo (423), permisos, carga, duplicado (409), rechazo, corrección, aprobación, auditoría, avisos y feriados con **Mockito** (sin Internet) |

---

## 6. Estructura

```
cl.duoc.cmqdocs.backend
├── CmqDocsBackendApplication.java   punto de entrada
├── config/        Clock, BCrypt, interceptor y CORS
├── controlador/   endpoints REST
├── datos/         datos ficticios iniciales
├── dto/           JSON de entrada y salida (mismos nombres que las data class de la app)
├── excepcion/     ApiException y manejador global de errores
├── modelo/        entidades JPA y enums (Rol con sus permisos)
├── reglas/        reglas puras: Validaciones, Plazos, Avisos
├── repositorio/   Spring Data JPA
├── seguridad/     interceptor del token Bearer
└── servicio/      lógica de negocio, archivos, auditoría y cliente de feriados
```

Configuración en `src/main/resources/application.properties` (puerto, base de datos, carpeta de archivos,
tiempos de sesión y bloqueo, CORS).

> Spring Boot 3.5.16 es la última versión libre de la rama 3.5. El proyecto se puede migrar a Spring Boot 4
> cuando el curso lo requiera.
