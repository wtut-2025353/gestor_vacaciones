# TRASPASO — Frontend Gestor de Vacaciones (RRHH)

Documento de continuidad. Si retomas este proyecto con otro agente/modelo, pégale el bloque
"PROMPT PARA CONTINUAR" y dile que lea este archivo completo.

---

## PROMPT PARA CONTINUAR

```
Continúa el proyecto Spring Boot en C:\Users\Wilsoon\Desktop\Pre-practicas\gestor_vacaciones.
Lee primero C:\Users\Wilsoon\Desktop\Pre-practicas\gestor_vacaciones\TRASPASO.md (sección
"Estado actual" y "Trabajo pendiente") y continúa exactamente desde ahí.

Contexto mínimo:
- Es el frontend de un gestor de vacaciones (RRHH) que replica 20 pantallas de Figma.
- Stack obligatorio: Java 21 + Spring Boot + Maven + Thymeleaf + HTML5 + CSS3 + JS vanilla +
  Spring MVC. PROHIBIDO React/Angular/Vue/TypeScript/Node/npm/Vite o frameworks extra.
- NO crear entidades JPA nuevas, NO crear tablas MySQL, NO conectar a una BD real. Todos los
  datos son demo en memoria en demo/DemoDataService.java (fechas fijas en 2026-10-27).
- La capa Java compila (.\mvnw.cmd -o -q -DskipTests compile => EXIT 0). Faltan 5 plantillas,
  2 JS y la verificación en navegador.
- Credenciales demo: lucia.mendoza@dhic.com / dhic2026
- Verifica al final: compilar, arrancar, entrar con login, recorrer TODAS las rutas, revisar
  consola JS y errores Thymeleaf/SpEL, y que el responsive no desborde.
- Entrega final: lista de pantallas implementadas, archivos creados/modificados, funciones que
  ya operan, funciones que dependen del backup MySQL real y pasos exactos para ejecutar/probar.
```

---

## 1. Objetivo

Construir el frontend completo del sistema de gestión de vacaciones de DHI dentro del proyecto
Spring Boot existente, replicando fielmente las 20 pantallas de referencia de Figma y con
interacciones reales (navegación, validaciones, búsqueda, filtros, orden de tablas, modales,
dropdowns, paginación, notificaciones, cálculos automáticos y actualizaciones dinámicas), usando
datos demo en memoria. Nada de botones decorativos muertos.

### Restricciones duras

- Solo Java 21, Spring Boot, Maven, Thymeleaf, HTML5, CSS3, JavaScript vanilla y Spring MVC.
- Sin React/Angular/Vue/TypeScript/Node/Vite/npm ni dependencias frontend extra.
- Respetar la estructura y configuración existentes del proyecto; no reemplazarlo.
- Sin entidades JPA nuevas, sin esquema inventado, sin tablas MySQL, sin conectar a una BD
  inexistente. Los datos falsos son demo claramente etiquetados y no se persisten.
- Navegación principal por rutas Spring MVC + Thymeleaf.
- Reutilizar fragmentos para sidebar/header/componentes compartidos.
- Responsive real: escritorio, laptop, tablet y teléfono, sin overflow ni solapamientos.
- No romper la funcionalidad existente.

---

## 2. Entorno y comandos

| Elemento | Valor |
|---|---|
| Proyecto | `C:\Users\Wilsoon\Desktop\Pre-practicas\gestor_vacaciones` |
| Stack real | Spring Boot 4.1.2, Spring Framework 7, Spring Security 7, Thymeleaf 3.1.5, Java 21 |
| Wrapper | `.\mvnw.cmd` (Windows PowerShell). `npm` está bloqueado por ExecutionPolicy, no se usa. |
| Compilar | `.\mvnw.cmd -o -q -DskipTests compile` |
| Empaquetar | `.\mvnw.cmd -o -DskipTests package` |
| Arrancar | `.\mvnw.cmd spring-boot:run` |
| Puerto | `http://localhost:8080` |
| Login demo | `lucia.mendoza@dhic.com` / `dhic2026` |
| Logout | `POST /logout` (formulario con CSRF de Thymeleaf) |
| BD | MySQL `jdbc:mysql://localhost:3306/gestion_vacaciones` (root/wilson789tut), servicio MySQL80 activo, base vacía |
| Nota | `thymeleaf-extras-java8time` NO está; no usar `#temporals`. Para fechas se usa el bean `${fmt}`. |

Modo offline: `-o` funciona ahora que las dependencias están en caché. Si falla, compilar online.

---

## 3. Sistema de diseño (extraído de los PDF de Figma)

Tokens en `static/css/app.css`:

```
--ink:#131c23      --muted:#647077    --line:#dfe4e4    --canvas:#f9fbfb
--soft:#f2f6f6     --wine:#7e0305     --wine-dark:#820303  --wine-soft:#f8efef
--green:#356753
aviso:  fondo #fff6e6 / texto #6e4913
error:  fondo #fceeee / texto #931818
```

- Tipografías: **Inter** para UI y **Libre Baskerville** para títulos.
  Descargadas localmente en `static/fonts/inter.woff2` y `static/fonts/libre-baskerville.woff2`
  (sin CDN).
- Layout: sidebar fija de **232 px**, topbar de **76 px**, padding de página **32 px / 40 px**.
- Logos en `static/images/`: `logo-sidebar.png`, `logo.png`, `emblem.png`, `favicon.png`
  (copiados desde `C:\Users\Wilsoon\Desktop\Pre-practicas\logos, logotipos de la empresa`).
- Clases utilitarias/componentes principales: `.app`, `.page`, `.page-head`, `.card`, `.filters`,
  `.table`, `.btn`, `.btn-primary`, `.btn-ghost`, `.badge`, `.status-*`, `.field`, `.input`,
  `.select`, `.modal`, `.toast`, `.stat-card`, `.letter`.

---

## 4. Estado actual

### 4.1 Java (compila sin errores — verificado)

```
src/main/java/com/DHI/gestor_vacaciones/
  GestorVacacionesApplication.java          (sin cambios)
  config/SecurityConfig.java                login/logout demo, in-memory user
  demo/DemoDataService.java                 ÚNICA fuente de datos demo (128 empleados)
  demo/VacationCalculator.java              cálculo de días / FIFO
  demo/Pagina.java                          paginación genérica
  demo/Dashboard.java                       dataset del dashboard
  demo/ReporteVacaciones.java               dataset del módulo de reportes
  demo/FilaDirectorio.java                  fila del buscador
  demo/model/EstadoEmpleado.java             ACTIVO, BAJA
  demo/model/EstadoRegistro.java             PROXIMO, EN_CURSO, FINALIZADO, ANULADO
  demo/model/Empresa.java
  demo/model/Empleado.java                   record
  demo/model/Periodo.java                    record
  demo/model/RegistroVacacion.java           record
  demo/model/Comprobante.java                record (id Long)
  demo/model/CambioRegla.java
  demo/model/Saldo.java
  web/Formato.java                          bean ${fmt}: fecha, iso, dias, hora, mes
  web/GlobalModelAdvice.java                fechaHoy, usuario, usuarioIniciales
  web/PageController.java                   TODAS las rutas MVC
```

Reglas: los controladores solo llaman métodos públicos de `DemoDataService`. Al llegar la BD real
solo se sustituye ese servicio por repositorios; las plantillas no cambian.

### 4.2 Plantillas existentes

```
templates/fragments/layout.html      head, sprite SVG, sidebar, topbar, pie, toasts
templates/fragments/modales.html     anular, eliminar paso 1/2, registrar saldo
templates/login.html
templates/dashboard.html
templates/empleados/lista.html
templates/empleados/ficha.html       pantalla más compleja (FIFO en JS)
templates/empleados/acumulado.html
templates/empleados/saldo-negativo.html
templates/modales/anular.html                 ruta suelta 620 px
templates/modales/eliminar-paso1.html
templates/modales/eliminar-paso2.html
templates/modales/registrar-saldo.html
templates/comprobantes/lista.html
```

### 4.3 Estáticos existentes

```
static/css/app.css        tokens, shell, componentes, responsive
static/css/pages.css      estilos por pantalla + importador + cartas + print
static/js/app.js          window.Vac: toasts, overlays, tablas ordenables, export, validación
static/js/dashboard.js
static/js/ficha.js        cálculo de días y FIFO
static/js/acumulado.js
static/js/saldo-negativo.js
static/fonts/*.woff2
static/images/{logo-sidebar,logo,emblem,favicon}.png
```

### 4.4 Datos demo relevantes

- Fecha "hoy" fija: `DemoDataService.HOY = 2026-10-27`.
- 128 empleados activos, 8 empresas; los 12 primeros son explícitos para igualar los diseños.
- Ana Sofía Ramírez = id **1**: saldo especial (disponible 2, acumulado 17, periodo 2024–2025
  abierto). Periodos: 2024–2025 (15/13/2), 2025–2026 (15/0/15), 2026–2027 futuro.
- Estela Choc = id **9** (aviso de 3+ años acumulados).
- Comprobantes: 25 documentos (ids 1..25) del 01/10/2026 al 27/10/2026. El id **7** está ANULADO.
- Reporte octubre 2026: total 32 días; Empresa Central 22 / Empresa Costa 10.
- Diego Herrera se asignó a "Empresa Costa" para cuadrar los totales del reporte de Figma.

### 4.5 Rutas por pantalla (20 diseños + importador)

| # | Pantalla Figma | Ruta |
|---|---|---|
| 1 | Acceso privado | `/login` |
| 2 | Dashboard | `/dashboard` |
| 3 | Buscador de empleados | `/empleados` |
| 4 | Buscador con saldo negativo | `/empleados?ejemplo=negativo` |
| 5 | Ficha FIFO | `/empleados/1` |
| 6 | Ficha de empleado dado de baja | `/empleados/1/baja` |
| 7 | Ficha con saldo negativo | `/empleados/1/saldo-negativo` |
| 8 | Ficha aviso 3+ años (Estela) | `/empleados/9` |
| 9 | Acumulado histórico | `/empleados/1/acumulado` |
| 10 | Historial de comprobantes | `/comprobantes` |
| 11 | Reportes | `/reportes` **PENDIENTE** |
| 12 | Anular — confirmar | `/empleados/1/anular` |
| 13 | Anular — motivo obligatorio (error) | `/empleados/1/anular?motivo=` |
| 14 | Eliminar — paso 1 | `/empleados/11/eliminar` |
| 15 | Eliminar — paso 2 vacío | `/empleados/11/eliminar/confirmar` |
| 16 | Eliminar — paso 2 nombre correcto | `/empleados/11/eliminar/confirmar?nombre=Marta Solís` |
| 17 | Registrar saldo negativo | `/empleados/1/registrar` |
| 18 | Constancia de goce | `/comprobantes/1` **PENDIENTE** |
| 19 | Constancia histórica | `/comprobantes/1/historica` **PENDIENTE** |
| 20 | Constancia anulada | `/comprobantes/7/anulada` **PENDIENTE** |
| + | Importación (6 pasos) | `/importacion` **PENDIENTE** |

Filtros ya soportados por `PageController`: `/empleados` (`q`, `empresa`, `estado`, `pagina`,
`ejemplo`), `/comprobantes` (`q`, `empresa`, `desde`, `hasta`, `pagina`).

---

## 5. Trabajo pendiente (en este orden)

### 5.1 `templates/comprobantes/constancia-goce.html`

Modelo disponible: `c` (Comprobante), `periodos`, `registros`, `saldo`, `copiar`.
Formato carta/A4 (`.letter`, ancho 816 px, print CSS ya existe en `pages.css`).

Contenido: encabezado con logo + datos de la empresa; título "Constancia de goce de vacaciones";
folio, fecha de emisión; datos del colaborador (nombre, código, empresa, departamento, puesto,
fecha de ingreso); banda destacada con días de goce y rango de fechas; tabla de periodos
(periodo, días asignados, tomados, pendientes); notas; firmas (colaborador / RRHH); pie con QR
simulado y leyenda. Botones externos (no imprimen): Imprimir, Descargar PDF (usa `Vac.export`/
`window.print()`), Volver.

### 5.2 `templates/comprobantes/constancia-historica.html`

Versión compacta: todos los periodos del colaborador, registros tomados y anulados, saldo;
misma estética y reglas de impresión.

### 5.3 `templates/comprobantes/constancia-anulada.html`

Sello diagonal "ANULADA" (solo CSS), motivo, quién anuló, fecha y días restituidos; importe
tachado en la tabla de goce. Sin botón de descarga activo (o descarga marcada como copia).

### 5.4 `templates/reportes.html`

- Filtros: tipo de reporte (radio/segmentado), persona, empresa, periodo; botón Consultar (GET).
- Cabecera de resultados con rango y fecha de generación.
- 3 tarjetas de estadística (total de días, colaboradores, promedio).
- Gráfico de barras por empresa 100 % CSS (`.bar-chart`), sin librerías.
- Tabla de detalle con fila de totales y ordenación (`data-sortable` de `app.js`).
- Botones Exportar CSV / Imprimir (`app.js` + `@media print`).
- Modelo ya preparado en `PageController`/`ReporteVacaciones` (revisar nombres exactos antes de
  escribir; usar `.nombre` para la etiqueta de empresa).

### 5.5 `templates/importacion.html` + `static/js/importacion.js`

Flujo de 6 pasos (stepper horizontal, estado activo/completado):

1. **Selección de archivo**: dropzone + input file + validación de extensión `.xlsx`/`.xls`,
   arrastrar y soltar, nombre/tamaño, botón "Analizar".
2. **Exploración del Excel**: grilla tipo hoja de cálculo (encabezados + filas demo), selección
   de hoja, resumen de filas/columnas detectadas.
3. **Configuración de empleados**: mapeo de columnas (código, nombre, empresa, departamento,
   puesto, ingreso), reglas por empleado, avisos de columnas faltantes.
4. **Periodos y registros de vacaciones**: múltiples periodos por empleado y múltiples registros
   por periodo; días decimales (0.5, 1.5); asignados/tomados/pendientes diferenciados; cálculo
   automático pero corregible a mano; aviso si se exceden días.
5. **Previsualización**: tarjetas por empleado con periodos, registros, saldos y advertencias por
   regla; aviso antes de cerrar un periodo con diferencias.
6. **Confirmación**: resumen de importación, check final, toast de éxito y vuelta a empleados.

Requisitos JS: estado en memoria del wizard, validaciones por paso (no avanzar con errores),
recálculo de pendientes al editar días, evaluación de reglas por empleado, advertencia al cerrar
periodo con diferencias, sin errores de consola. Datos simulados: no leer archivos reales.

### 5.6 `static/js/reportes.js`

Activar/desactivar selects según el tipo de reporte, validación del formulario, exportación y
recálculo visual de barras si aplica.

### 5.7 Verificación final

1. `.\mvnw.cmd -o -q -DskipTests compile` → EXIT 0.
2. `.\mvnw.cmd spring-boot:run` y probar las 20 rutas + `/importacion` con sesión iniciada.
3. Revisar en consola del navegador: 0 errores JS; en logs: 0 excepciones Thymeleaf/SpEL.
4. Probar interacciones: login/logout, búsqueda, filtros, orden, paginación, modales, validaciones,
   FIFO, cálculo de días, toasts, exportaciones e importación completa.
5. Probar responsive a 1440, 1280, 1024, 768 y 390 px sin overflow.

---

## 6. Trampas conocidas (importante)

- **Thymeleaf**: no anidar `${...}` dentro de una expresión. Correcto:
  `th:classappend="${c.estado.name() == 'ANULADO' ? 'status-error' : (c.estado.name() == 'EN_CURSO' ? 'status-warn' : 'status-green')}"`.
  Incorrecto: `"... ? 'a' : (${...} ? ...)"`. Revisar `comprobantes/lista.html` (ya corregido o
  pendiente de revisar).
- **Fechas**: no existe `#temporals`; usar `${fmt.fecha(x)}`, `${fmt.iso(x)}`, `${fmt.dias(x)}`.
- **Records**: la acceso a propiedades en Thymeleaf funciona (`emp.nombre`); los `Long` deben
  recibir literales `1L`, no `1`.
- **CSRF**: los formularios POST con `th:action` reciben el campo oculto automáticamente; el
  logout es POST.
- **`Map.of`**: máximo 10 pares.
- **MySQL**: la app necesita MySQL80 activo y la base `gestion_vacaciones` (vacía) para arrancar
  por JPA. Si no está disponible, excluir temporalmente `DataSourceAutoConfiguration` o usar un
  perfil demo; documentarlo.
- **Impresión**: las constancias usan `.letter` y reglas `@media print` ya definidas; los botones
  deben llevar `.no-print`.
- **Figma**: los PDF de referencia están en `diseño/` (1440 px y cartas). Renders reducidos en
  `C:\Users\Wilsoon\AppData\Local\Temp\opencode\design_small\` y texto extraído en
  `...\design_text.txt`. El prototipo del importador está en
  `C:\Users\Wilsoon\Desktop\Pre-practicas\diseño de importacion de informacion\`.

---

## 7. Entrega final esperada

1. Lista de las 20 pantallas implementadas y su ruta.
2. Archivos creados y modificados.
3. Funciones que ya operan de verdad (navegación, filtros, cálculos, modales, importación, etc.).
4. Funciones que dependen del backup MySQL real (persistencia, altas/bajas definitivas,
   comprobantes reales, reportes históricos, autenticación real).
5. Instrucciones exactas para ejecutar y probar, con credenciales demo.
