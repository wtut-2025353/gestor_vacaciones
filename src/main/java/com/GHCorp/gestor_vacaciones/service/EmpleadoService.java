package com.GHCorp.gestor_vacaciones.service;

import com.GHCorp.gestor_vacaciones.dto.Pagina;
import com.GHCorp.gestor_vacaciones.dto.CambioRegla;
import com.GHCorp.gestor_vacaciones.dto.CoincidenciaDepartamental;
import com.GHCorp.gestor_vacaciones.dto.Empleado;
import com.GHCorp.gestor_vacaciones.dto.Empresa;
import com.GHCorp.gestor_vacaciones.dto.EstadoEmpleado;
import com.GHCorp.gestor_vacaciones.dto.EstadoRegistro;
import com.GHCorp.gestor_vacaciones.dto.Periodo;
import com.GHCorp.gestor_vacaciones.dto.RegistroVacacion;
import com.GHCorp.gestor_vacaciones.dto.Saldo;
import com.GHCorp.gestor_vacaciones.entity.Anulacion;
import com.GHCorp.gestor_vacaciones.entity.ComprobanteDoc;
import com.GHCorp.gestor_vacaciones.entity.DistribucionFifo;
import com.GHCorp.gestor_vacaciones.entity.EstadoVacacion;
import com.GHCorp.gestor_vacaciones.entity.PeriodoAcreditado;
import com.GHCorp.gestor_vacaciones.entity.ReglaIndividual;
import com.GHCorp.gestor_vacaciones.entity.VacacionRegistro;
import com.GHCorp.gestor_vacaciones.repository.AnulacionRepository;
import com.GHCorp.gestor_vacaciones.repository.ComprobanteRepository;
import com.GHCorp.gestor_vacaciones.repository.DepartamentoRepository;
import com.GHCorp.gestor_vacaciones.repository.DistribucionFifoRepository;
import com.GHCorp.gestor_vacaciones.repository.EmpleadoRepository;
import com.GHCorp.gestor_vacaciones.repository.EmpresaRepository;
import com.GHCorp.gestor_vacaciones.repository.PeriodoAcreditadoRepository;
import com.GHCorp.gestor_vacaciones.repository.ReglaIndividualRepository;
import com.GHCorp.gestor_vacaciones.repository.VacacionRegistroRepository;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class EmpleadoService {

    private final EmpleadoRepository empleadoRepository;
    private final ReglaIndividualRepository reglaRepository;
    private final EmpresaRepository empresaRepository;
    private final DepartamentoRepository departamentoRepository;
    private final VacacionRegistroRepository registroRepository;
    private final AnulacionRepository anulacionRepository;
    private final ComprobanteRepository comprobanteRepository;
    private final DistribucionFifoRepository distribucionRepository;
    private final PeriodoAcreditadoRepository periodoRepository;
    private final VacationCalculatorService calculator;


    public Pagina<Empleado> buscarEmpleados(String texto, String estado, String empresa,
                                             String departamento, String saldoFiltro,
                                             int page, int size) {
        int tamano = Math.max(1, size);
        String filtroSaldo = saldoFiltro == null || saldoFiltro.isBlank()
                ? "TODOS" : saldoFiltro.toUpperCase(Locale.ROOT);
        boolean tieneTexto = texto != null && !texto.isBlank();

        if (!"TODOS".equals(filtroSaldo) || tieneTexto) {
            Specification<com.GHCorp.gestor_vacaciones.entity.Empleado> filtroBase =
                    construirFiltro(estado, empresa, departamento, null);
            List<com.GHCorp.gestor_vacaciones.entity.Empleado> filtrados = new ArrayList<>(
                    empleadoRepository.findAll(filtroBase,
                            Sort.by(Sort.Order.asc("nombreCompleto"), Sort.Order.asc("id"))));

            if (tieneTexto) {
                filtrados.removeIf(e -> !com.GHCorp.gestor_vacaciones.util.TextoUtils.coincideBusqueda(
                        e.getNombreCompleto() + " " + (e.getPuesto() != null ? e.getPuesto() : "") + " "
                                + e.getDepartamento().getNombre() + " " + e.getEmpresa().getNombre(),
                        texto));
            }

            if (!"TODOS".equals(filtroSaldo)) {
                List<Long> idsFiltrados = filtrados.stream()
                        .map(com.GHCorp.gestor_vacaciones.entity.Empleado::getId)
                        .toList();
                Map<Long, VacationCalculatorService.Resultado> resultados =
                        calculator.calcularResultadosPorIds(idsFiltrados);
                filtrados.removeIf(empleado -> !cumpleFiltroSaldo(empleado, resultados, filtroSaldo));
            }

            int total = filtrados.size();
            int totalPages = Math.max(1, (int) Math.ceil(total / (double) tamano));
            int pagina = Math.min(Math.max(0, page), totalPages - 1);
            int desde = Math.min(pagina * tamano, total);
            int hasta = Math.min((pagina + 1) * tamano, total);
            List<com.GHCorp.gestor_vacaciones.entity.Empleado> paginaItems =
                    filtrados.subList(desde, hasta);

            Map<Long, ReglaIndividual> reglas = reglasPorEmpleado(
                    paginaItems.stream().map(com.GHCorp.gestor_vacaciones.entity.Empleado::getId).toList());
            List<Empleado> items = paginaItems.stream()
                    .map(empleado -> mapear(empleado, reglas.get(empleado.getId())))
                    .toList();
            return new Pagina<>(items, pagina, tamano, total, totalPages);
        }

        Specification<com.GHCorp.gestor_vacaciones.entity.Empleado> filtro =
                construirFiltro(estado, empresa, departamento, texto);

        Page<com.GHCorp.gestor_vacaciones.entity.Empleado> resultado = empleadoRepository.findAll(
                filtro, PageRequest.of(Math.max(0, page), tamano,
                        Sort.by(Sort.Order.asc("nombreCompleto"), Sort.Order.asc("id"))));

        int totalPages = Math.max(1, resultado.getTotalPages());
        int pagina = Math.min(Math.max(0, page), totalPages - 1);
        if (resultado.getTotalPages() > 0 && pagina != resultado.getNumber()) {
            resultado = empleadoRepository.findAll(filtro,
                    PageRequest.of(pagina, tamano,
                            Sort.by(Sort.Order.asc("nombreCompleto"), Sort.Order.asc("id"))));
        }

        List<com.GHCorp.gestor_vacaciones.entity.Empleado> paginaItems = resultado.getContent();
        Map<Long, ReglaIndividual> reglas = reglasPorEmpleado(
                paginaItems.stream().map(com.GHCorp.gestor_vacaciones.entity.Empleado::getId).toList());
        List<Empleado> items = paginaItems.stream()
                .map(empleado -> mapear(empleado, reglas.get(empleado.getId())))
                .toList();
        return new Pagina<>(items, pagina, tamano, (int) resultado.getTotalElements(), totalPages);
    }

    private static Specification<com.GHCorp.gestor_vacaciones.entity.Empleado> construirFiltro(
            String estado, String empresa, String departamento, String texto) {
        return (root, query, cb) -> {
            List<Predicate> predicados = new ArrayList<>();
            var empresaJoin = root.join("empresa", JoinType.LEFT);
            var departamentoJoin = root.join("departamento", JoinType.LEFT);

            if (estado != null && !estado.isBlank() && !"TODOS".equalsIgnoreCase(estado)) {
                switch (estado.toUpperCase(Locale.ROOT)) {
                    case "ACTIVO" -> predicados.add(cb.equal(root.get("estado"),
                            com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado.ACTIVO));
                    case "BAJA", "DADO_DE_BAJA" -> predicados.add(cb.equal(root.get("estado"),
                            com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado.DADO_DE_BAJA));
                    case "INACTIVO" -> predicados.add(cb.equal(root.get("estado"),
                            com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado.INACTIVO));
                    default -> {
                        // Estado desconocido: se ignora para no romper el listado.
                    }
                }
            }
            if (empresa != null && !empresa.isBlank() && !"TODAS".equalsIgnoreCase(empresa)) {
                predicados.add(cb.equal(cb.lower(empresaJoin.get("nombre")),
                        empresa.trim().toLowerCase(Locale.ROOT)));
            }
            if (departamento != null && !departamento.isBlank()
                    && !"TODOS".equalsIgnoreCase(departamento)) {
                predicados.add(cb.equal(cb.lower(departamentoJoin.get("nombre")),
                        departamento.trim().toLowerCase(Locale.ROOT)));
            }
            if (texto != null && !texto.isBlank()) {
                String[] tokens = texto.trim().toLowerCase(Locale.ROOT).split("\\s+");
                for (String token : tokens) {
                    String patron = patronLike(token);
                    predicados.add(cb.or(
                            cb.like(cb.lower(root.get("nombreCompleto")), patron, '\\'),
                            cb.like(cb.lower(root.get("puesto")), patron, '\\'),
                            cb.like(cb.lower(departamentoJoin.get("nombre")), patron, '\\'),
                            cb.like(cb.lower(empresaJoin.get("nombre")), patron, '\\')));
                }
            }
            return predicados.isEmpty() ? cb.conjunction()
                    : cb.and(predicados.toArray(Predicate[]::new));
        };
    }

    private static String patronLike(String valor) {
        String escapado = valor.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escapado + "%";
    }

    private static boolean cumpleFiltroSaldo(com.GHCorp.gestor_vacaciones.entity.Empleado empleado,
                                              Map<Long, VacationCalculatorService.Resultado> resultados,
                                              String filtroSaldo) {
        VacationCalculatorService.Resultado res = resultados.get(empleado.getId());
        Saldo saldo = res != null ? res.saldo() : new Saldo(0, 0, 0, 0, 0, "—");
        return switch (filtroSaldo) {
            case "NEGATIVO" -> saldo.acumuladoTotal() < 0;
            case "ANTIGUO" -> res != null && tieneTresAniosAcumulados(res.periodos());
            default -> saldo.acumuladoTotal() >= 0;
        };
    }

    public Empleado obtenerPorId(Long id) {
        return mapear(obtenerEntidad(id), reglaRepository.findByEmpleadoId(id).orElse(null));
    }

    public com.GHCorp.gestor_vacaciones.entity.Empleado obtenerEntidad(Long id) {
        return empleadoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe el colaborador con id " + id));
    }

    public CoincidenciaDepartamental obtenerCoincidenciaDepartamental(Long empleadoId, LocalDate inicio,
                                                                       LocalDate fin, int umbral) {
        if (inicio == null || fin == null || fin.isBefore(inicio)) {
            throw new IllegalArgumentException("El rango de fechas para la coincidencia no es válido.");
        }
        com.GHCorp.gestor_vacaciones.entity.Empleado empleado = obtenerEntidad(empleadoId);
        Long departamentoId = empleado.getDepartamento().getId();
        long activos = empleadoRepository.countByDepartamentoIdAndEstado(
                departamentoId, com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado.ACTIVO);
        long coinciden = registroRepository.contarCoincidenciasDepartamento(
                departamentoId, empleadoId, inicio, fin,
                com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado.ACTIVO, EstadoVacacion.ANULADA);
        int porcentaje = activos == 0 ? 0 : (int) Math.round(coinciden * 100.0 / activos);
        return new CoincidenciaDepartamental((int) activos, (int) coinciden, porcentaje,
                umbral, porcentaje > umbral);
    }

    @Cacheable("colaboradores")
    public List<Empleado> listarColaboradores() {
        List<com.GHCorp.gestor_vacaciones.entity.Empleado> empleados =
                empleadoRepository.findAllByOrderByNombreCompletoAsc();
        Map<Long, ReglaIndividual> reglas = reglasPorEmpleado(
                empleados.stream().map(com.GHCorp.gestor_vacaciones.entity.Empleado::getId).toList());
        return empleados.stream()
                .map(empleado -> mapear(empleado, reglas.get(empleado.getId())))
                .toList();
    }

    public Map<Long, Saldo> obtenerSaldos(java.util.Collection<Empleado> empleados) {
        if (empleados == null || empleados.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = empleados.stream().map(Empleado::id).filter(java.util.Objects::nonNull).toList();
        return calculator.calcularSaldosPorIds(ids);
    }

    public byte[] exportarSaldosExcel(String texto, String estado, String empresa,
                                      String departamento, String saldoFiltro) {
        Pagina<Empleado> pagina = buscarEmpleados(texto, estado, empresa, departamento, saldoFiltro, 0, 10000);
        List<Empleado> empleados = pagina.items();
        Map<Long, Saldo> saldos = obtenerSaldos(empleados);
        java.time.format.DateTimeFormatter fmtFecha = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");

        try (XSSFWorkbook wb = new XSSFWorkbook();
             java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Saldos de Vacaciones");

            Font headerFont = wb.createFont();
            headerFont.setBold(true);
            CellStyle headerStyle = wb.createCellStyle();
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderBottom(BorderStyle.THIN);

            String[] columnas = {
                "Colaborador", "Empresa", "Departamento", "Puesto",
                "Fecha de ingreso", "Estado", "Periodo no cerrado",
                "Disponibles periodo no cerrado", "Días otorgados",
                "Días utilizados", "Acumulado total"
            };
            Row headerRow = sheet.createRow(0);
            for (int c = 0; c < columnas.length; c++) {
                Cell cell = headerRow.createCell(c);
                cell.setCellValue(columnas[c]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (Empleado emp : empleados) {
                Saldo s = saldos.getOrDefault(emp.id(), new Saldo(0, 0, 0, 0, 0, "—"));
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(emp.nombre() != null ? emp.nombre() : "");
                row.createCell(1).setCellValue(emp.empresa() != null ? emp.empresa() : "");
                row.createCell(2).setCellValue(emp.departamento() != null ? emp.departamento() : "");
                row.createCell(3).setCellValue(emp.puesto() != null ? emp.puesto() : "");
                row.createCell(4).setCellValue(emp.ingreso() != null ? emp.ingreso().format(fmtFecha) : "—");
                row.createCell(5).setCellValue(emp.estado() != null ? emp.estado().getEtiqueta() : "");
                row.createCell(6).setCellValue(s.periodoNoCerrado() != null ? s.periodoNoCerrado() : "—");
                row.createCell(7).setCellValue(s.disponiblePeriodoNoCerrado());
                row.createCell(8).setCellValue(s.otorgados());
                row.createCell(9).setCellValue(s.utilizados());
                row.createCell(10).setCellValue(s.acumuladoTotal());
            }

            for (int c = 0; c < columnas.length; c++) {
                sheet.autoSizeColumn(c);
            }

            wb.write(out);
            return out.toByteArray();
        } catch (java.io.IOException e) {
            throw new IllegalStateException("No se pudo generar el archivo Excel de saldos.", e);
        }
    }

    public byte[] exportarAcumuladoExcel(long empleadoId, String desdeEtiqueta, String hastaEtiqueta) {
        Empleado emp = obtenerPorId(empleadoId);
        List<Periodo> todosPeriodos = obtenerPeriodos(empleadoId);
        List<Periodo> acreditados = todosPeriodos.stream().filter(p -> !p.futuro()).toList();
        List<RegistroVacacion> registros = obtenerRegistros(empleadoId);
        Map<String, List<RegistroVacacion>> porPeriodo =
                obtenerRegistrosPorPeriodo(empleadoId, todosPeriodos, registros);

        // Filtrar por rango de etiquetas si se especificó
        boolean filtrar = desdeEtiqueta != null && !desdeEtiqueta.isBlank()
                && hastaEtiqueta != null && !hastaEtiqueta.isBlank();
        List<Periodo> filtrados = new ArrayList<>();
        if (filtrar) {
            boolean enRango = false;
            for (Periodo p : acreditados) {
                if (p.etiqueta().equals(desdeEtiqueta)) enRango = true;
                if (enRango) filtrados.add(p);
                if (p.etiqueta().equals(hastaEtiqueta)) break;
            }
            if (filtrados.isEmpty()) filtrados.addAll(acreditados);
        } else {
            filtrados.addAll(acreditados);
        }

        java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
        try (XSSFWorkbook wb = new XSSFWorkbook();
             java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream()) {
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = wb.createSheet("Acumulado Histórico");
            sheet.setDisplayGridlines(false);

            org.apache.poi.xssf.usermodel.XSSFColor colorVino = new org.apache.poi.xssf.usermodel.XSSFColor(
                    new byte[]{(byte) 126, (byte) 3, (byte) 5}, null);
            org.apache.poi.xssf.usermodel.XSSFColor colorVinoSuave = new org.apache.poi.xssf.usermodel.XSSFColor(
                    new byte[]{(byte) 249, (byte) 236, (byte) 236}, null);
            org.apache.poi.xssf.usermodel.XSSFColor colorGrisHeader = new org.apache.poi.xssf.usermodel.XSSFColor(
                    new byte[]{(byte) 238, (byte) 242, (byte) 246}, null);
            org.apache.poi.xssf.usermodel.XSSFColor colorZebra = new org.apache.poi.xssf.usermodel.XSSFColor(
                    new byte[]{(byte) 250, (byte) 251, (byte) 253}, null);
            org.apache.poi.xssf.usermodel.XSSFColor colorBorde = new org.apache.poi.xssf.usermodel.XSSFColor(
                    new byte[]{(byte) 203, (byte) 213, (byte) 225}, null);

            org.apache.poi.xssf.usermodel.XSSFFont fTitulo = wb.createFont();
            fTitulo.setBold(true);
            fTitulo.setFontHeightInPoints((short) 13);
            fTitulo.setColor(IndexedColors.WHITE.getIndex());

            org.apache.poi.xssf.usermodel.XSSFFont fSeccion = wb.createFont();
            fSeccion.setBold(true);
            fSeccion.setFontHeightInPoints((short) 11);
            fSeccion.setColor(IndexedColors.WHITE.getIndex());

            org.apache.poi.xssf.usermodel.XSSFFont fSubVino = wb.createFont();
            fSubVino.setBold(true);
            fSubVino.setColor(colorVino);

            org.apache.poi.xssf.usermodel.XSSFFont fBold = wb.createFont();
            fBold.setBold(true);

            org.apache.poi.xssf.usermodel.XSSFCellStyle stTitulo = wb.createCellStyle();
            stTitulo.setFont(fTitulo);
            stTitulo.setFillForegroundColor(colorVino);
            stTitulo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            stTitulo.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.LEFT);
            stTitulo.setVerticalAlignment(org.apache.poi.ss.usermodel.VerticalAlignment.CENTER);

            org.apache.poi.xssf.usermodel.XSSFCellStyle stSeccion = wb.createCellStyle();
            stSeccion.setFont(fSeccion);
            stSeccion.setFillForegroundColor(colorVino);
            stSeccion.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            org.apache.poi.xssf.usermodel.XSSFCellStyle stPeriodoBan = wb.createCellStyle();
            stPeriodoBan.setFont(fSubVino);
            stPeriodoBan.setFillForegroundColor(colorVinoSuave);
            stPeriodoBan.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            aplicarBordes(stPeriodoBan, colorBorde);

            org.apache.poi.xssf.usermodel.XSSFCellStyle stTh = wb.createCellStyle();
            stTh.setFont(fBold);
            stTh.setFillForegroundColor(colorGrisHeader);
            stTh.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            aplicarBordes(stTh, colorBorde);

            org.apache.poi.xssf.usermodel.XSSFCellStyle stThCenter = wb.createCellStyle();
            stThCenter.cloneStyleFrom(stTh);
            stThCenter.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.CENTER);

            org.apache.poi.xssf.usermodel.XSSFCellStyle stLabel = wb.createCellStyle();
            stLabel.setFont(fBold);
            stLabel.setFillForegroundColor(colorVinoSuave);
            stLabel.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            aplicarBordes(stLabel, colorBorde);

            org.apache.poi.xssf.usermodel.XSSFCellStyle stCell = wb.createCellStyle();
            aplicarBordes(stCell, colorBorde);

            org.apache.poi.xssf.usermodel.XSSFCellStyle stCellAlt = wb.createCellStyle();
            stCellAlt.setFillForegroundColor(colorZebra);
            stCellAlt.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            aplicarBordes(stCellAlt, colorBorde);

            org.apache.poi.xssf.usermodel.XSSFCellStyle stTotal = wb.createCellStyle();
            stTotal.setFont(fBold);
            stTotal.setFillForegroundColor(colorGrisHeader);
            stTotal.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            aplicarBordes(stTotal, colorBorde);

            int r = 0;
            Row rowTit = sheet.createRow(r++);
            rowTit.setHeightInPoints(26);
            for (int c = 0; c < 6; c++) {
                Cell cell = rowTit.createCell(c);
                cell.setCellStyle(stTitulo);
                if (c == 0) cell.setCellValue("ACUMULADO HISTÓRICO DE VACACIONES");
            }
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 5));

            r++;
            Row info1 = sheet.createRow(r++);
            crearCelda(info1, 0, "Colaborador", stLabel);
            crearCelda(info1, 1, emp.nombre() != null ? emp.nombre() : "—", stCell);
            crearCelda(info1, 2, "Empresa", stLabel);
            crearCelda(info1, 3, emp.empresa() != null ? emp.empresa() : "—", stCell);
            crearCelda(info1, 4, "Ingreso", stLabel);
            crearCelda(info1, 5, emp.ingreso() != null ? emp.ingreso().format(fmt) : "—", stCell);

            Row info2 = sheet.createRow(r++);
            crearCelda(info2, 0, "Departamento", stLabel);
            crearCelda(info2, 1, emp.departamento() != null ? emp.departamento() : "—", stCell);
            crearCelda(info2, 2, "Puesto", stLabel);
            crearCelda(info2, 3, emp.puesto() != null ? emp.puesto() : "—", stCell);
            crearCelda(info2, 4, "Generado", stLabel);
            crearCelda(info2, 5, LocalDate.now().format(fmt), stCell);

            r++;
            int sec1Row = r;
            Row rSec1 = sheet.createRow(r++);
            for (int c = 0; c < 6; c++) {
                Cell cell = rSec1.createCell(c);
                cell.setCellStyle(stSeccion);
                if (c == 0) cell.setCellValue("RESUMEN DE PERIODOS LABORALES");
            }
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(sec1Row, sec1Row, 0, 5));

            Row rTh1 = sheet.createRow(r++);
            String[] h1 = {"Periodo laboral", "Acreditación", "Otorgados", "Utilizados", "Pendientes", "Condición"};
            for (int c = 0; c < h1.length; c++) {
                crearCelda(rTh1, c, h1[c], stTh);
            }

            int idxP = 0;
            for (Periodo p : filtrados) {
                org.apache.poi.xssf.usermodel.XSSFCellStyle st = (idxP++ % 2 == 1) ? stCellAlt : stCell;
                Row rowP = sheet.createRow(r++);
                crearCelda(rowP, 0, p.etiqueta(), st);
                crearCelda(rowP, 1, p.acreditacion() != null ? p.acreditacion().format(fmt) : "—", st);
                crearCeldaNum(rowP, 2, p.otorgados(), st);
                crearCeldaNum(rowP, 3, p.utilizados(), st);
                crearCeldaNum(rowP, 4, p.pendientes(), st);
                crearCelda(rowP, 5, p.condicion(), st);
            }

            r += 2;
            int sec2Row = r;
            Row rSec2 = sheet.createRow(r++);
            for (int c = 0; c < 6; c++) {
                Cell cell = rSec2.createCell(c);
                cell.setCellStyle(stSeccion);
                if (c == 0) cell.setCellValue("DETALLE DE DÍAS TOMADOS Y CORRESPONDIENTES AL PERIODO");
            }
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(sec2Row, sec2Row, 0, 5));

            for (Periodo p : filtrados) {
                List<RegistroVacacion> regsPeriodo = porPeriodo.getOrDefault(p.etiqueta(), List.of());
                if (regsPeriodo.isEmpty()) continue;

                r++;
                int banRow = r;
                Row rBan = sheet.createRow(r++);
                for (int c = 0; c < 6; c++) {
                    Cell cell = rBan.createCell(c);
                    cell.setCellStyle(stPeriodoBan);
                    if (c == 0) cell.setCellValue("PERIODO: " + p.etiqueta());
                }
                sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(banRow, banRow, 0, 5));

                int grpRow = r;
                Row rGrp = sheet.createRow(r++);
                for (int c = 0; c < 6; c++) {
                    Cell cell = rGrp.createCell(c);
                    cell.setCellStyle(stThCenter);
                    if (c == 0) cell.setCellValue("Detalle de días tomados");
                    if (c == 3) cell.setCellValue("Correspondientes al periodo");
                }
                sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(grpRow, grpRow, 0, 2));
                sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(grpRow, grpRow, 3, 5));

                Row rSubH = sheet.createRow(r++);
                String[] h2 = {"Del", "Al", "Total días", "Del", "Al", "Notas"};
                for (int c = 0; c < h2.length; c++) {
                    crearCelda(rSubH, c, h2[c], stTh);
                }

                double suma = 0;
                int idxR = 0;
                String pIniStr = p.inicio() != null ? p.inicio().format(fmt) : "—";
                String pFinStr = p.fin() != null ? p.fin().format(fmt) : "—";
                for (RegistroVacacion reg : regsPeriodo) {
                    org.apache.poi.xssf.usermodel.XSSFCellStyle st = (idxR++ % 2 == 1) ? stCellAlt : stCell;
                    Row rowR = sheet.createRow(r++);
                    crearCelda(rowR, 0, reg.inicio() != null ? reg.inicio().format(fmt) : "—", st);
                    crearCelda(rowR, 1, reg.fin() != null ? reg.fin().format(fmt) : "—", st);
                    crearCeldaNum(rowR, 2, reg.dias(), st);
                    crearCelda(rowR, 3, pIniStr, st);
                    crearCelda(rowR, 4, pFinStr, st);
                    crearCelda(rowR, 5, reg.nota() != null ? reg.nota() : "", st);
                    suma += reg.dias();
                }

                Row rTot = sheet.createRow(r++);
                crearCelda(rTot, 0, "Total por período", stTotal);
                crearCelda(rTot, 1, "", stTotal);
                crearCeldaNum(rTot, 2, Math.round(suma * 100.0) / 100.0, stTotal);
                crearCelda(rTot, 3, pIniStr, stTotal);
                crearCelda(rTot, 4, pFinStr, stTotal);
                crearCelda(rTot, 5, "", stTotal);
            }

            int[] anchos = {5600, 4800, 4000, 4400, 4400, 7200};
            for (int c = 0; c < anchos.length; c++) {
                sheet.setColumnWidth(c, anchos[c]);
            }

            wb.write(out);
            return out.toByteArray();
        } catch (java.io.IOException e) {
            throw new IllegalStateException("No se pudo generar el Excel de acumulado histórico.", e);
        }
    }

    private static void aplicarBordes(org.apache.poi.xssf.usermodel.XSSFCellStyle style,
                                      org.apache.poi.xssf.usermodel.XSSFColor color) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setTopBorderColor(color);
        style.setBottomBorderColor(color);
        style.setLeftBorderColor(color);
        style.setRightBorderColor(color);
    }

    private static void crearCelda(Row row, int col, String val, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(val != null ? val : "");
        cell.setCellStyle(style);
    }

    private static void crearCeldaNum(Row row, int col, double val, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(val);
        cell.setCellStyle(style);
    }

    @Cacheable("empresas")
    public List<Empresa> listarEmpresas() {
        return empresaRepository.findByActivaTrueOrderByNombreAsc().stream()
                .map(empresa -> new Empresa(empresa.getId(), empresa.getNombre()))
                .toList();
    }

    @Cacheable("departamentos")
    public List<String> listarDepartamentos() {
        return departamentoRepository.findNombresDistintos();
    }

    @Cacheable("totalActivos")
    public long totalActivos() {
        return empleadoRepository.countByEstado(
                com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado.ACTIVO);
    }

    @Transactional
    public void sincronizarPeriodosActivo(Long empleadoId) {
        if (empleadoId == null) return;
        com.GHCorp.gestor_vacaciones.entity.Empleado empleado = empleadoRepository.findById(empleadoId).orElse(null);
        if (empleado == null || empleado.getEstado() != com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado.ACTIVO
                || empleado.getFechaIngreso() == null) {
            return;
        }

        List<PeriodoAcreditado> existentes = periodoRepository
                .findByEmpleadoIdOrderByNumeroAniversarioAsc(empleadoId);

        ReglaIndividual regla = reglaRepository.findByEmpleadoId(empleadoId).orElse(null);
        BigDecimal diasBase = regla == null || regla.getDiasBase() == null
                ? new BigDecimal("15.00") : regla.getDiasBase();
        BigDecimal incAnual = regla == null || regla.getIncrementoAnual() == null
                ? BigDecimal.ZERO : regla.getIncrementoAnual();
        BigDecimal tope = regla == null || regla.getTopeMaximo() == null
                ? BigDecimal.ZERO : regla.getTopeMaximo();
        int desdeAniv = regla == null ? 0 : regla.getAniversarioInicioIncremento();

        LocalDate cursorInicio;
        int nextAniv;
        if (existentes.isEmpty()) {
            cursorInicio = empleado.getFechaIngreso();
            nextAniv = 1;
        } else {
            PeriodoAcreditado ultimo = existentes.get(existentes.size() - 1);
            cursorInicio = ultimo.getFechaFin().plusDays(1);
            nextAniv = ultimo.getNumeroAniversario() + 1;
        }

        LocalDate hoy = LocalDate.now();
        boolean nuevos = false;
        while (cursorInicio.isBefore(hoy) || cursorInicio.isEqual(hoy)) {
            LocalDate cursorFin = cursorInicio.plusYears(1).minusDays(1);
            LocalDate cursorAcred = cursorFin.plusDays(1);

            BigDecimal dias = diasBase;
            if (desdeAniv > 0 && nextAniv >= desdeAniv && incAnual.compareTo(BigDecimal.ZERO) > 0) {
                int aniosIncremento = nextAniv - desdeAniv + 1;
                dias = dias.add(incAnual.multiply(BigDecimal.valueOf(aniosIncremento)));
            }
            if (tope.compareTo(BigDecimal.ZERO) > 0 && dias.compareTo(tope) > 0) {
                dias = tope;
            }

            boolean yaAcreditado = !cursorAcred.isAfter(hoy);

            periodoRepository.save(PeriodoAcreditado.builder()
                    .empleado(empleado)
                    .numeroAniversario(nextAniv)
                    .fechaInicio(cursorInicio)
                    .fechaFin(cursorFin)
                    .fechaAcreditacion(cursorAcred)
                    .diasOtorgados(dias)
                    .pendientesDias(yaAcreditado ? dias : BigDecimal.ZERO)
                    .diasProporcionales(false)
                    .abiertoAnticipado(!yaAcreditado)
                    .build());

            nuevos = true;
            nextAniv++;
            cursorInicio = cursorFin.plusDays(1);
        }

        if (nuevos) {
            periodoRepository.flush();
        }
    }

    @Transactional
    public List<Periodo> obtenerPeriodos(Long empleadoId) {
        sincronizarPeriodosActivo(empleadoId);
        return calculator.calcularPeriodos(empleadoId);
    }

    /** Lee los periodos existentes sin crear ni sincronizar nuevos periodos automáticamente. */
    @Transactional(readOnly = true)
    public List<Periodo> obtenerPeriodosSoloLectura(Long empleadoId) {
        return calculator.calcularPeriodos(empleadoId);
    }

    public List<RegistroVacacion> obtenerRegistros(Long empleadoId) {
        List<VacacionRegistro> registros = registroRepository
                .findByEmpleadoIdOrderByFechaInicioDesc(empleadoId);
        if (registros.isEmpty()) {
            return List.of();
        }

        Map<Long, Anulacion> anulaciones = new HashMap<>();
        for (Anulacion anulacion : anulacionRepository
                .findByVacacionRegistroEmpleadoIdOrderByFechaAnulacionDesc(empleadoId)) {
            anulaciones.put(anulacion.getVacacionRegistro().getId(), anulacion);
        }

        Map<Long, String> periodosComprobante = new HashMap<>();
        for (ComprobanteDoc comprobante
                : comprobanteRepository.findByEmpleadoIdOrderByFechaEmisionDesc(empleadoId)) {
            VacacionRegistro registroComprobante = comprobante.getVacacionRegistro();
            String periodo = comprobante.getPeriodoOrigen();
            if (registroComprobante != null && registroComprobante.getId() != null
                    && periodo != null && !periodo.isBlank() && !"—".equals(periodo)) {
                periodosComprobante.putIfAbsent(registroComprobante.getId(), periodo);
            }
        }

        VacationCalculatorService.Resultado resultado = calculator.calcularResultado(empleadoId);

        return registros.stream()
                .map(registro -> {
                    Anulacion anulacion = anulaciones.get(registro.getId());
                    String periodoOrigen = resultado.periodoPorRegistro().get(registro.getId());
                    if (registro.getEstado() == EstadoVacacion.ANULADA) {
                        // El cálculo FIFO omite los registros anulados; el comprobante
                        // conserva el periodo real al que se devolvieron los días.
                        String periodoComprobante = periodosComprobante.get(registro.getId());
                        periodoOrigen = periodoComprobante != null
                                ? periodoComprobante
                                : periodoDesdeDistribucion(registro.getId());
                    }
                    if (periodoOrigen == null || periodoOrigen.isBlank() || "—".equals(periodoOrigen)) {
                        periodoOrigen = periodoPorFecha(resultado, registro);
                    }
                    return new RegistroVacacion(
                            registro.getId(),
                            empleadoId,
                            registro.getFechaInicio(),
                            registro.getFechaFin(),
                            numero(registro.getDiasDescontados()),
                            periodoOrigen,
                            mapearEstado(registro.getEstado()),
                            registro.getNotas(),
                            anulacion == null ? null : anulacion.getMotivo(),
                            anulacion == null ? null : anulacion.getUsuarioAnulo().getNombreCompleto(),
                            anulacion == null ? null : anulacion.getFechaAnulacion().toLocalDate(),
                            registro.getEstado() == com.GHCorp.gestor_vacaciones.entity.EstadoVacacion.ANULADA);
                })
                .toList();
    }

    /**
     * Agrupa los registros activos de vacaciones según el FIFO real calculado al día de hoy,
     * evitando que registros anulados abran periodos o que una anulación previa deje
     * distribuciones desactualizadas.
     */
    public Map<String, List<RegistroVacacion>> obtenerRegistrosPorPeriodo(
            Long empleadoId, List<Periodo> periodos, List<RegistroVacacion> registros) {
        Map<String, List<RegistroVacacion>> porPeriodo = new LinkedHashMap<>();
        for (Periodo p : periodos) {
            porPeriodo.put(p.etiqueta(), new ArrayList<>());
        }
        if (registros == null || registros.isEmpty()) {
            return porPeriodo;
        }

        VacationCalculatorService.Resultado res = calculator.calcularResultado(empleadoId);
        for (RegistroVacacion r : registros) {
            if (r.isAnulado()) {
                continue;
            }
            List<VacationCalculatorService.Aplicacion> apps = r.id() != null
                    ? res.distribucionPorRegistro().get(r.id())
                    : null;
            if (apps != null && !apps.isEmpty()) {
                for (VacationCalculatorService.Aplicacion app : apps) {
                    if (porPeriodo.containsKey(app.etiqueta())) {
                        porPeriodo.get(app.etiqueta()).add(new RegistroVacacion(
                                r.id(), r.empleadoId(), r.inicio(), r.fin(),
                                app.dias(), app.etiqueta(), r.estado(), r.nota(),
                                r.motivoAnulacion(), r.anuladoPor(), r.fechaAnulacion(), r.devuelveDias()));
                    }
                }
            } else if (r.periodoOrigen() != null && porPeriodo.containsKey(r.periodoOrigen())) {
                porPeriodo.get(r.periodoOrigen()).add(r);
            }
        }
        return porPeriodo;
    }

    public List<CambioRegla> obtenerCambiosRegla(Long empleadoId) {
        // La tabla de auditoría de reglas no forma parte del esquema actual.
        return List.of();
    }

    @Transactional
    public Saldo obtenerSaldo(Empleado empleado) {
        if (empleado != null && empleado.id() != null) {
            sincronizarPeriodosActivo(empleado.id());
            return calculator.calcularSaldo(empleado.id());
        }
        return new Saldo(0, 0, 0, 0, 0, "—");
    }

    @Transactional
    public Saldo obtenerSaldo(Long empleadoId) {
        sincronizarPeriodosActivo(empleadoId);
        return calculator.calcularSaldo(empleadoId);
    }

    public boolean tieneAvisoTresAnios(Long empleadoId) {
        return tieneTresAniosAcumulados(calculator.calcularPeriodos(empleadoId));
    }

    /** Indica si existen >= 3 periodos acreditados con saldo o algún periodo pendiente de hace >= 3 años. */
    public static boolean tieneTresAniosAcumulados(List<Periodo> periodos) {
        if (periodos == null || periodos.isEmpty()) return false;
        LocalDate limite = VacationCalculatorService.HOY.minusYears(3);
        long periodosConSaldo = periodos.stream()
                .filter(periodo -> !periodo.futuro() && periodo.pendientes() > 0)
                .count();
        boolean tienePeriodoAntiguo = periodos.stream()
                .filter(periodo -> !periodo.futuro() && periodo.pendientes() > 0)
                .anyMatch(periodo -> periodo.fin() != null && periodo.fin().isBefore(limite));
        return periodosConSaldo >= 3 || tienePeriodoAntiguo;
    }


    @Transactional
    @CacheEvict(value = {"colaboradores", "totalActivos"}, allEntries = true)
    public void darDeBaja(Long empleadoId, String motivo, LocalDate fecha, String notas) {
        com.GHCorp.gestor_vacaciones.entity.Empleado empleado = obtenerEntidad(empleadoId);
        if (fecha != null && (fecha.getYear() > 2099 || fecha.getYear() < 1970)) {
            throw new IllegalArgumentException("El año de la fecha de baja debe ser entre 1970 y 2099.");
        }
        if (fecha != null && empleado.getFechaIngreso() != null && fecha.isBefore(empleado.getFechaIngreso())) {
            throw new IllegalArgumentException("La fecha de baja no puede ser anterior a la fecha de ingreso (" + empleado.getFechaIngreso() + ").");
        }
        empleado.setEstado(com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado.DADO_DE_BAJA);
        empleado.setMotivoBaja(motivo == null || motivo.isBlank() ? "Renuncia voluntaria" : motivo.trim());
        empleado.setFechaBaja(fecha == null ? VacationCalculatorService.HOY : fecha);
        empleado.setNotasBaja(notas);
        empleadoRepository.save(empleado);
        log.info("Colaborador dado de baja: id={} motivo={}", empleadoId, empleado.getMotivoBaja());
    }

    @Transactional
    @CacheEvict(value = {"colaboradores", "totalActivos", "empresas", "departamentos"}, allEntries = true)
    public void eliminar(Long empleadoId) {
        obtenerEntidad(empleadoId);

        // El orden respeta las claves foráneas del esquema.
        anulacionRepository.deleteByEmpleadoId(empleadoId);
        distribucionRepository.deleteByEmpleadoId(empleadoId);
        comprobanteRepository.deleteByEmpleadoId(empleadoId);
        registroRepository.deleteByEmpleadoId(empleadoId);
        periodoRepository.deleteByEmpleadoId(empleadoId);
        reglaRepository.deleteByEmpleadoId(empleadoId);
        empleadoRepository.deleteById(empleadoId);
        log.info("Colaborador eliminado permanentemente: id={}", empleadoId);
    }

    @Transactional
    @CacheEvict(value = {"colaboradores", "totalActivos"}, allEntries = true)
    public void reactivar(Long empleadoId, LocalDate nuevoIngreso) {
        com.GHCorp.gestor_vacaciones.entity.Empleado empleado = obtenerEntidad(empleadoId);
        if (nuevoIngreso != null && (nuevoIngreso.getYear() > 2099 || nuevoIngreso.getYear() < 1970)) {
            throw new IllegalArgumentException("El año de la nueva fecha de ingreso debe ser entre 1970 y 2099.");
        }
        LocalDate fechaIngresoFinal = nuevoIngreso == null ? VacationCalculatorService.HOY : nuevoIngreso;
        if (empleado.getFechaBaja() != null && fechaIngresoFinal.isBefore(empleado.getFechaBaja())) {
            throw new IllegalArgumentException("La nueva fecha de ingreso no puede ser anterior a la fecha de baja (" + empleado.getFechaBaja() + ").");
        }
        empleado.setEstado(com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado.ACTIVO);
        empleado.setFechaIngreso(fechaIngresoFinal);
        empleado.setMotivoBaja(null);
        empleado.setFechaBaja(null);
        empleado.setNotasBaja(null);
        empleadoRepository.save(empleado);
        sincronizarPeriodosActivo(empleadoId);
        log.info("Colaborador reactivado: id={} nuevoIngreso={}", empleadoId, empleado.getFechaIngreso());
    }

    @Transactional
    @CacheEvict(value = "colaboradores", allEntries = true)
    public void actualizarRegla(Long empleadoId, BigDecimal diasBase, BigDecimal incremento,
                                BigDecimal tope, Integer desdeAniversario) {
        com.GHCorp.gestor_vacaciones.entity.Empleado empleado = obtenerEntidad(empleadoId);
        ReglaIndividual regla = reglaRepository.findByEmpleadoId(empleadoId)
                .orElseGet(() -> ReglaIndividual.builder().empleado(empleado).build());
        if (diasBase != null) {
            regla.setDiasBase(diasBase);
        }
        if (incremento != null) {
            regla.setIncrementoAnual(incremento);
        }
        if (tope != null) {
            regla.setTopeMaximo(tope);
        }
        if (desdeAniversario != null) {
            regla.setAniversarioInicioIncremento(desdeAniversario);
        }
        reglaRepository.save(regla);
        log.info("Regla individual actualizada: empleadoId={}", empleadoId);
    }


    private Map<Long, ReglaIndividual> reglasPorEmpleado(Collection<Long> empleadoIds) {
        if (empleadoIds == null || empleadoIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, ReglaIndividual> reglas = new HashMap<>();
        for (ReglaIndividual regla : reglaRepository.findByEmpleadoIdIn(empleadoIds)) {
            reglas.put(regla.getEmpleado().getId(), regla);
        }
        return reglas;
    }

    private Empleado mapear(com.GHCorp.gestor_vacaciones.entity.Empleado empleado, ReglaIndividual regla) {
        return new Empleado(
                empleado.getId(),
                "",
                empleado.getNombreCompleto(),
                empleado.getEmpresa().getNombre(),
                empleado.getDepartamento().getNombre(),
                empleado.getPuesto(),
                empleado.getFechaIngreso(),
                mapearEstado(empleado.getEstado()),
                empleado.getCorreo(),
                empleado.getTelefono(),
                regla == null ? 15 : entero(regla.getDiasBase()),
                regla == null ? 0 : entero(regla.getIncrementoAnual()),
                regla == null ? 0 : entero(regla.getTopeMaximo()),
                regla == null ? 0 : regla.getAniversarioInicioIncremento(),
                empleado.getMotivoBaja(),
                empleado.getFechaBaja());
    }

    private String periodoDesdeDistribucion(Long registroId) {
        List<DistribucionFifo> distribuciones = distribucionRepository.findByVacacionRegistroId(registroId);
        return distribuciones.stream()
                .min(Comparator.comparingInt(d -> d.getPeriodoAcreditado().getNumeroAniversario()))
                .map(d -> VacationCalculatorService.etiquetaPeriodo(d.getPeriodoAcreditado()))
                .orElse(null);
    }

    private static String periodoPorFecha(VacationCalculatorService.Resultado resultado,
                                          VacacionRegistro registro) {
        if (resultado == null || resultado.periodos().isEmpty()) {
            return "—";
        }        return resultado.periodos().stream()
                .filter(periodo -> !periodo.futuro())
                .filter(periodo -> !registro.getFechaInicio().isBefore(periodo.inicio())
                        && !registro.getFechaInicio().isAfter(periodo.fin()))
                .map(Periodo::etiqueta)
                .findFirst()
                .orElseGet(() -> resultado.periodos().stream()
                        .filter(periodo -> !periodo.futuro())
                        .map(Periodo::etiqueta)
                        .findFirst()
                        .orElse("—"));
    }

    private static EstadoEmpleado mapearEstado(
            com.GHCorp.gestor_vacaciones.entity.EstadoEmpleado estado) {
        if (estado == null) {
            return EstadoEmpleado.ACTIVO;
        }
        return switch (estado) {
            case ACTIVO -> EstadoEmpleado.ACTIVO;
            case DADO_DE_BAJA -> EstadoEmpleado.BAJA;
            case INACTIVO -> EstadoEmpleado.INACTIVO;
        };
    }

    private static EstadoRegistro mapearEstado(
            com.GHCorp.gestor_vacaciones.entity.EstadoVacacion estado) {
        if (estado == null) {
            return EstadoRegistro.FINALIZADO;
        }
        return switch (estado) {
            case REGISTRADA -> EstadoRegistro.PROXIMO;
            case EN_CURSO -> EstadoRegistro.EN_CURSO;
            case FINALIZADA -> EstadoRegistro.FINALIZADO;
            case ANULADA -> EstadoRegistro.ANULADO;
        };
    }

    private static int entero(BigDecimal valor) {
        return valor == null ? 0 : valor.intValue();
    }

    private static double numero(BigDecimal valor) {
        return valor == null ? 0 : valor.doubleValue();
    }
}