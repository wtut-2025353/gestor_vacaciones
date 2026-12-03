# Gestor de Vacaciones

Sistema web interno para Recursos Humanos orientado al control de vacaciones por aniversario laboral, descuento de días bajo regla FIFO y emisión de constancias.

## Funcionalidades principales

- **Panel general (`/dashboard`):** Resumen de plantilla activa, colaboradores de vacaciones en el día, próximos regresos, saldos negativos y movimientos recientes.
- **Directorio de colaboradores (`/empleados`):** Listado paginado con filtros por estado, empresa, departamento y saldo. Incluye buscador instantáneo con tolerancia fonética y tipográfica.
- **Directorio de colaboradores (`/empleados`):** Listado paginado con filtros por estado, empresa, departamento y saldo, buscador con tolerancia fonética/tipográfica y exportación general de saldos a Excel (`/empleados/exportar`).
- **Ficha individual (`/empleados/{id}`):**
  - Cálculo automático de periodos acreditados por aniversario de ingreso (364 días / 365 en bisiesto) y regla individual configurable (`base`, `incremento`, `tope` y aniversario de inicio).
  - Registro de vacaciones con distribución FIFO sobre el periodo más antiguo pendiente, alerta de coincidencia departamental y soporte para saldo negativo.
  - Anulación de registros con restitución automática de días al periodo de origen.
  - Gestión de bajas (con cálculo proporcional) y reactivación.
  - Exportación limpia de ficha e historial acumulado a PDF, Word y Excel.
- **Comprobantes (`/comprobantes`):** Consulta, filtrado, reimpresión y descarga de constancias de goce, anulación e historial.
- **Importación masiva (`/importacion`):** Carga de historial laboral y vacaciones desde archivos Excel.
  - Exportación de ficha e historial acumulado a PDF, Word y Excel con formato.
- **Comprobantes (`/comprobantes`):** Consulta, filtrado con búsqueda fonética, reimpresión y descarga de constancias de goce, anulación e historial.
- **Importación masiva (`/importacion`):** Carga de historial laboral y vacaciones desde Excel, con soporte para crear colaboradores o actualizar datos de colaboradores existentes.
- **Reportes (`/reportes`):** Generación de reportes filtrables por empresa, fechas y estado.
- **Administración y cuenta (`/usuarios`, `/cuenta`):** Gestión de usuarios de RRHH con roles `ADMIN` y `RRHH`, activación/desactivación, restablecimiento de contraseñas, catálogo de empresas y cambio de contraseña propia desde el perfil.

## Stack tecnológico

- **Backend:** Java 21, Spring Boot 4.1.2 (Web MVC, Spring Security, Spring Data JPA, Validation, Cache)
- **Motor de plantillas:** Thymeleaf + HTML/CSS/JavaScript
- **Base de datos:** MySQL 8
- **Documentos y hojas de cálculo:** Apache POI 5.4.1, SheetJS
- **Contenedores:** Docker (multi-stage build con Eclipse Temurin 21)

## Estructura del proyecto

```text
src/main/
├── java/com/GHCorp/gestor_vacaciones/
│   ├── config/        # Seguridad, inicialización y configuración general
│   ├── dto/           # Objetos de transferencia para vistas y API
│   ├── entity/        # Entidades JPA (Empleado, PeriodoAcreditado, VacacionRegistro, etc.)
│   ├── repository/    # Repositorios Spring Data JPA
│   ├── service/       # Lógica de negocio, cálculo FIFO, reportes e importación
│   ├── util/          # Utilidades compartidas (normalización y búsqueda fonética)
│   └── web/           # Controladores MVC, endpoints REST (/api/v1) y manejo de errores
└── resources/
    ├── static/        # CSS, JavaScript e imágenes
    ├── templates/     # Vistas Thymeleaf
    ├── application.properties
    ├── application-dev.properties
    └── application-prod.properties
```

## Ejecución en local

### Requisitos
- JDK 21
- MySQL 8 (local o remoto)

### Pasos
1. Clona el repositorio:
   ```bash
   git clone <url-del-repositorio>
   cd gestor_vacaciones
   ```

2. Configura la conexión a MySQL en `src/main/resources/application-dev.properties`:
   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/gestor_vacaciones
   spring.datasource.username=tu_usuario
   spring.datasource.password=tu_contraseña
   ```

3. Arranca la aplicación con el wrapper de Maven:
   - **Windows:**
     ```powershell
     .\mvnw.cmd spring-boot:run
     ```
   - **Linux / macOS:**
     ```bash
     ./mvnw spring-boot:run
     ```

4. Abre `http://localhost:8080` en el navegador.

## Despliegue con Docker (producción)

El proyecto incluye un `Dockerfile` multi-etapa que compila el `.jar` y levanta la aplicación con el perfil `prod` activo.

```bash
docker build -t gestor-vacaciones .
docker run -p 8080:8080 \
  -e DB_URL="jdbc:mysql://host:puerto/base_datos?sslMode=REQUIRED" \
  -e DB_USER="usuario" \
  -e DB_PASSWORD="password" \
  gestor-vacaciones
```

### Variables de entorno en producción (`application-prod.properties`)

| Variable | Descripción |
| :--- | :--- |
| `DB_URL` | Cadena de conexión JDBC hacia MySQL |
| `DB_USER` | Usuario de la base de datos |
| `DB_PASSWORD` | Contraseña de la base de datos |
| `PORT` | Puerto HTTP asignado por el proveedor (por defecto `8080`) |

## Pruebas unitarias

Las pruebas cubren cálculo FIFO y estados de periodo (`VacationCalculatorServiceTest`), búsqueda fonética/tipográfica (`TextoUtilsTest`) y gestión de usuarios y empresas (`UsuarioServiceTest`):

```powershell
.\mvnw.cmd test "-Dtest=TextoUtilsTest,VacationCalculatorServiceTest,UsuarioServiceTest"
```
