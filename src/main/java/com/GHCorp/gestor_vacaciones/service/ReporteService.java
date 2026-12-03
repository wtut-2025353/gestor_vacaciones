package com.GHCorp.gestor_vacaciones.service;

import com.GHCorp.gestor_vacaciones.util.TextoUtils;
import com.GHCorp.gestor_vacaciones.dto.ReporteVacaciones;
import com.GHCorp.gestor_vacaciones.entity.Empleado;
import com.GHCorp.gestor_vacaciones.entity.EstadoVacacion;
import com.GHCorp.gestor_vacaciones.entity.VacacionRegistro;
import com.GHCorp.gestor_vacaciones.repository.VacacionRegistroRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Agregación de días efectivamente gozados para la pantalla de reportes. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReporteService {

    private static final Locale ES = Locale.of("es", "GT");

    private final VacacionRegistroRepository registroRepository;

    public ReporteVacaciones generarReporte(String tipo, String periodo, String persona,
                                             String empresa, int anio, Month mes) {
        String tipoNormalizado = normalizarTipo(tipo);
        String periodoNormalizado = "ANIO".equalsIgnoreCase(periodo == null ? "" : periodo.trim())
                ? "ANIO"
                : "MES";

        LocalDate desde;
        LocalDate hasta;
        String periodoTexto;
        if ("ANIO".equals(periodoNormalizado)) {
            desde = LocalDate.of(anio, 1, 1);
            hasta = LocalDate.of(anio, 12, 31);
            periodoTexto = "Año " + anio;
        } else {
            YearMonth yearMonth = YearMonth.of(anio, Math.max(1, Math.min(12, mes.getValue())));
            desde = yearMonth.atDay(1);
            hasta = yearMonth.atEndOfMonth();
            periodoTexto = capitalizar(mes.getDisplayName(TextStyle.FULL, ES)) + " " + anio;
        }

        LocalDate corte = hasta.isAfter(VacationCalculatorService.HOY)
                ? VacationCalculatorService.HOY
                : hasta;
        boolean periodoIniciado = !corte.isBefore(desde);

        String consulta = TextoUtils.normalizar(persona);
        String[] tokens = consulta.isBlank() ? new String[0] : consulta.split("\\s+");
        String empresaFiltro = empresa == null ? "" : empresa.trim();
        boolean filtrarEmpresa = "EMPRESA".equals(tipoNormalizado)
                && !empresaFiltro.isBlank()
                && !"TODAS".equalsIgnoreCase(empresaFiltro);

        List<VacacionRegistro> registros = periodoIniciado
                ? registroRepository
                        .findByEstadoNotAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqualOrderByFechaInicioDesc(
                                EstadoVacacion.ANULADA, corte, desde)
                : List.of();

        List<ReporteVacaciones.FilaReporte> filas = new ArrayList<>();
        double total = 0;

        for (VacacionRegistro registro : registros) {
            // El repositorio ya excluye las anuladas; se conserva la guarda por seguridad.
            if (registro.getEstado() == EstadoVacacion.ANULADA
                    || registro.getFechaInicio() == null
                    || registro.getFechaFin() == null) {
                continue;
            }

            Empleado empleado = registro.getEmpleado();
            if (empleado == null) {
                continue;
            }

            if ("PERSONA".equals(tipoNormalizado) && tokens.length > 0) {
                String texto = TextoUtils.normalizar(empleado.getNombreCompleto());
                if (!contieneTodos(texto, tokens)) {
                    continue;
                }
            }

            String empresaNombre = empleado.getEmpresa() == null ? "" : empleado.getEmpresa().getNombre();
            if (filtrarEmpresa && !empresaFiltro.equalsIgnoreCase(empresaNombre)) {
                continue;
            }

            LocalDate inicio = registro.getFechaInicio().isAfter(desde)
                    ? registro.getFechaInicio() : desde;
            LocalDate fin = registro.getFechaFin().isBefore(corte)
                    ? registro.getFechaFin() : corte;
            if (fin.isBefore(inicio)) {
                continue;
            }

            double dias = diasEnRango(registro, inicio, fin);
            if (dias <= 0) {
                continue;
            }

            total += dias;
            String departamento = empleado.getDepartamento() == null
                    ? "" : empleado.getDepartamento().getNombre();
            filas.add(new ReporteVacaciones.FilaReporte(
                    empleado.getNombreCompleto(),
                    "",
                    empresaNombre,
                    departamento,
                    formato(registro.getFechaInicio()) + " - " + formato(registro.getFechaFin()),
                    estadoReporte(registro),
                    dias));
        }

        filas.sort(Comparator.comparingDouble(ReporteVacaciones.FilaReporte::dias).reversed()
                .thenComparing(ReporteVacaciones.FilaReporte::nombre, String.CASE_INSENSITIVE_ORDER));

        // El gráfico muestra personas cuando el alcance es PERSONA y empresas en los demás casos.
        Map<String, Double> agrupado = new LinkedHashMap<>();
        for (ReporteVacaciones.FilaReporte fila : filas) {
            String clave = "PERSONA".equals(tipoNormalizado) ? fila.nombre() : fila.empresa();
            if (clave == null || clave.isBlank()) {
                clave = "Sin nombre";
            }
            agrupado.merge(clave, fila.dias(), Double::sum);
        }
        List<ReporteVacaciones.FilaReporte> porGrupo = agrupado.entrySet().stream()
                .map(entry -> new ReporteVacaciones.FilaReporte(
                        entry.getKey(),
                        "",
                        "PERSONA".equals(tipoNormalizado) ? "" : entry.getKey(),
                        "",
                        "",
                        "",
                        redondear(entry.getValue())))
                .sorted(Comparator.comparingDouble(ReporteVacaciones.FilaReporte::dias).reversed()
                        .thenComparing(ReporteVacaciones.FilaReporte::nombre, String.CASE_INSENSITIVE_ORDER))
                .toList();

        Set<String> empresasDistintas = new LinkedHashSet<>();
        for (ReporteVacaciones.FilaReporte fila : filas) {
            if (fila.empresa() != null && !fila.empresa().isBlank()) {
                empresasDistintas.add(fila.empresa());
            }
        }

        int personas = (int) filas.stream()
                .map(ReporteVacaciones.FilaReporte::nombre)
                .distinct()
                .count();
        int registrosCount = filas.size();

        String alcance = switch (tipoNormalizado) {
            case "PERSONA" -> "Por persona — "
                    + (persona == null || persona.isBlank() ? "todas las personas" : persona.trim());
            case "EMPRESA" -> "Por empresa — "
                    + (empresaFiltro.isBlank() || "TODAS".equalsIgnoreCase(empresaFiltro)
                            ? "todas las empresas"
                            : empresaFiltro);
            default -> "General — todas las personas y empresas";
        };

        String notaPersonas = registrosCount == 0
                ? "Sin registros en el periodo"
                : personas + (personas == 1 ? " persona" : " personas")
                        + " · " + registrosCount + (registrosCount == 1 ? " registro" : " registros");
        String notaEmpresas = empresasDistintas.isEmpty()
                ? "Sin empresas con goce"
                : resumenNombres(empresasDistintas);

        return new ReporteVacaciones(
                alcance,
                periodoTexto,
                redondear(total),
                personas,
                empresasDistintas.size(),
                notaCorte(desde, corte),
                notaPersonas,
                notaEmpresas,
                porGrupo,
                filas);
    }

    /**
     * Calcula los días que corresponden al rango consultado. Si el registro está
     * completo dentro del rango se usa {@code diasDescontados} (días efectivos
     * capturados); si cruza el mes/año se aplica un traslape proporcional por
     * días calendario.
     */
    private static double diasEnRango(VacacionRegistro registro, LocalDate inicio, LocalDate fin) {
        long diasRegistroCalendario = ChronoUnit.DAYS.between(registro.getFechaInicio(), registro.getFechaFin()) + 1;
        if (diasRegistroCalendario <= 0) {
            return 0;
        }
        long diasRangoCalendario = ChronoUnit.DAYS.between(inicio, fin) + 1;
        BigDecimal diasDescontados = registro.getDiasDescontados();
        double diasRegistro = diasDescontados != null && diasDescontados.signum() > 0
                ? diasDescontados.doubleValue()
                : diasRegistroCalendario;
        if (diasRangoCalendario >= diasRegistroCalendario) {
            return redondear(diasRegistro);
        }
        return redondear(diasRegistro * (double) diasRangoCalendario / diasRegistroCalendario);
    }

    private static boolean contieneTodos(String texto, String[] tokens) {
        for (String token : tokens) {
            if (!texto.contains(token)) {
                return false;
            }
        }
        return true;
    }

    private static String estadoReporte(VacacionRegistro registro) {
        if (registro.getFechaFin().isBefore(VacationCalculatorService.HOY)) {
            return "Finalizada";
        }
        if (registro.getFechaFin().isEqual(VacationCalculatorService.HOY)) {
            return "Último día";
        }
        return "En curso";
    }

    private static String normalizarTipo(String tipo) {
        String valor = tipo == null ? "" : tipo.trim();
        if ("PERSONA".equalsIgnoreCase(valor)) {
            return "PERSONA";
        }
        if ("EMPRESA".equalsIgnoreCase(valor)) {
            return "EMPRESA";
        }
        return "GENERAL";
    }

    private static String resumenNombres(Set<String> nombres) {
        List<String> lista = new ArrayList<>(nombres);
        if (lista.size() <= 3) {
            return String.join(" · ", lista);
        }
        return String.join(" · ", lista.subList(0, 3)) + " y " + (lista.size() - 3) + " más";
    }

    private static String notaCorte(LocalDate desde, LocalDate corte) {
        if (corte.isBefore(desde)) {
            return "Periodo aún no iniciado · corte al " + formato(corte);
        }
        if (desde.getYear() == corte.getYear() && desde.getMonth() == corte.getMonth()) {
            return "Del " + desde.getDayOfMonth() + " al " + corte.getDayOfMonth() + " de "
                    + corte.getMonth().getDisplayName(TextStyle.FULL, ES)
                    + " de " + corte.getYear();
        }
        return "Del " + formato(desde) + " al " + formato(corte) + " · días gozados";
    }

    private static double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }

    private static String capitalizar(String texto) {
        if (texto == null || texto.isEmpty()) {
            return texto;
        }
        return texto.substring(0, 1).toUpperCase(ES) + texto.substring(1);
    }

    private static String formato(LocalDate fecha) {
        return fecha == null ? "—" : String.format("%02d/%02d/%04d",
                fecha.getDayOfMonth(), fecha.getMonthValue(), fecha.getYear());
    }

    public byte[] exportarExcel(ReporteVacaciones reporte) {
        try (XSSFWorkbook wb = new XSSFWorkbook();
             java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream()) {
            XSSFSheet sheet = wb.createSheet("Estadísticas");
            sheet.setDisplayGridlines(false);

            XSSFColor vino = new XSSFColor(new byte[]{(byte) 126, (byte) 3, (byte) 5}, null);
            XSSFColor vinoSuave = new XSSFColor(new byte[]{(byte) 249, (byte) 236, (byte) 236}, null);
            XSSFColor grisHeader = new XSSFColor(new byte[]{(byte) 238, (byte) 242, (byte) 246}, null);
            XSSFColor zebra = new XSSFColor(new byte[]{(byte) 250, (byte) 251, (byte) 253}, null);
            XSSFColor borde = new XSSFColor(new byte[]{(byte) 203, (byte) 213, (byte) 225}, null);

            XSSFFont fTitulo = wb.createFont();
            fTitulo.setBold(true);
            fTitulo.setFontHeightInPoints((short) 13);
            fTitulo.setColor(IndexedColors.WHITE.getIndex());

            XSSFFont fSeccion = wb.createFont();
            fSeccion.setBold(true);
            fSeccion.setFontHeightInPoints((short) 11);
            fSeccion.setColor(IndexedColors.WHITE.getIndex());

            XSSFFont fBold = wb.createFont();
            fBold.setBold(true);

            XSSFCellStyle stTitulo = wb.createCellStyle();
            stTitulo.setFont(fTitulo);
            stTitulo.setFillForegroundColor(vino);
            stTitulo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            stTitulo.setVerticalAlignment(VerticalAlignment.CENTER);

            XSSFCellStyle stSeccion = wb.createCellStyle();
            stSeccion.setFont(fSeccion);
            stSeccion.setFillForegroundColor(vino);
            stSeccion.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            XSSFCellStyle stLabel = wb.createCellStyle();
            stLabel.setFont(fBold);
            stLabel.setFillForegroundColor(vinoSuave);
            stLabel.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            aplicarBordes(stLabel, borde);

            XSSFCellStyle stTh = wb.createCellStyle();
            stTh.setFont(fBold);
            stTh.setFillForegroundColor(grisHeader);
            stTh.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            aplicarBordes(stTh, borde);

            XSSFCellStyle stCell = wb.createCellStyle();
            aplicarBordes(stCell, borde);

            XSSFCellStyle stAlt = wb.createCellStyle();
            stAlt.setFillForegroundColor(zebra);
            stAlt.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            aplicarBordes(stAlt, borde);

            XSSFCellStyle stTotal = wb.createCellStyle();
            stTotal.setFont(fBold);
            stTotal.setFillForegroundColor(grisHeader);
            stTotal.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            aplicarBordes(stTotal, borde);

            int r = 0;
            Row rTit = sheet.createRow(r++);
            rTit.setHeightInPoints(26);
            for (int c = 0; c < 6; c++) {
                Cell cell = rTit.createCell(c);
                cell.setCellStyle(stTitulo);
                if (c == 0) cell.setCellValue("REPORTE ESTADÍSTICO DE VACACIONES");
            }
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 5));

            r++;
            Row info1 = sheet.createRow(r++);
            celda(info1, 0, "Periodo", stLabel);
            celda(info1, 1, reporte.periodoTexto(), stCell);
            celda(info1, 2, "Alcance", stLabel);
            celda(info1, 3, reporte.alcance(), stCell);
            celda(info1, 4, "Generado", stLabel);
            celda(info1, 5, formato(LocalDate.now()), stCell);

            Row info2 = sheet.createRow(r++);
            celda(info2, 0, "Total días gozados", stLabel);
            celdaNum(info2, 1, reporte.totalGozado(), stCell);
            celda(info2, 2, "Colaboradores", stLabel);
            celdaNum(info2, 3, reporte.personas(), stCell);
            celda(info2, 4, "Empresas", stLabel);
            celdaNum(info2, 5, reporte.empresas(), stCell);

            if (!reporte.porEmpresa().isEmpty()) {
                r++;
                int sec1 = r;
                Row rSec1 = sheet.createRow(r++);
                for (int c = 0; c < 6; c++) {
                    Cell cell = rSec1.createCell(c);
                    cell.setCellStyle(stSeccion);
                    if (c == 0) cell.setCellValue("DESGLOSE POR EMPRESA");
                }
                sheet.addMergedRegion(new CellRangeAddress(sec1, sec1, 0, 5));

                Row th1 = sheet.createRow(r++);
                celda(th1, 0, "Empresa", stTh);
                celda(th1, 1, "Días gozados", stTh);
                int idxE = 0;
                for (ReporteVacaciones.FilaReporte f : reporte.porEmpresa()) {
                    XSSFCellStyle st = (idxE++ % 2 == 1) ? stAlt : stCell;
                    Row rowE = sheet.createRow(r++);
                    celda(rowE, 0, f.empresa(), st);
                    celdaNum(rowE, 1, f.dias(), st);
                }
            }

            r++;
            int sec2 = r;
            Row rSec2 = sheet.createRow(r++);
            for (int c = 0; c < 6; c++) {
                Cell cell = rSec2.createCell(c);
                cell.setCellStyle(stSeccion);
                if (c == 0) cell.setCellValue("DETALLE DE VACACIONES");
            }
            sheet.addMergedRegion(new CellRangeAddress(sec2, sec2, 0, 5));

            Row th2 = sheet.createRow(r++);
            String[] cols = {"Colaborador", "Empresa", "Departamento", "Fechas", "Estado", "Días"};
            for (int c = 0; c < cols.length; c++) {
                celda(th2, c, cols[c], stTh);
            }

            if (reporte.detalle().isEmpty()) {
                Row rowVacio = sheet.createRow(r++);
                for (int c = 0; c < 6; c++) {
                    celda(rowVacio, c, c == 0 ? "Sin registros de vacaciones en el periodo seleccionado." : "", stCell);
                }
                sheet.addMergedRegion(new CellRangeAddress(r - 1, r - 1, 0, 5));
            } else {
                int idxD = 0;
                for (ReporteVacaciones.FilaReporte f : reporte.detalle()) {
                    XSSFCellStyle st = (idxD++ % 2 == 1) ? stAlt : stCell;
                    Row rowD = sheet.createRow(r++);
                    celda(rowD, 0, f.nombre(), st);
                    celda(rowD, 1, f.empresa(), st);
                    celda(rowD, 2, f.departamento(), st);
                    celda(rowD, 3, f.fechas(), st);
                    celda(rowD, 4, f.estado(), st);
                    celdaNum(rowD, 5, f.dias(), st);
                }
            }

            Row rowTot = sheet.createRow(r);
            celda(rowTot, 0, "Total de días gozados", stTotal);
            for (int c = 1; c < 5; c++) {
                celda(rowTot, c, "", stTotal);
            }
            celdaNum(rowTot, 5, reporte.totalGozado(), stTotal);

            int[] anchos = {7800, 4800, 5800, 6200, 4000, 3400};
            for (int c = 0; c < anchos.length; c++) {
                sheet.setColumnWidth(c, anchos[c]);
            }

            wb.write(out);
            return out.toByteArray();
        } catch (java.io.IOException e) {
            throw new IllegalStateException("No se pudo generar el Excel de estadísticas.", e);
        }
    }

    private static void aplicarBordes(XSSFCellStyle style, XSSFColor color) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setTopBorderColor(color);
        style.setBottomBorderColor(color);
        style.setLeftBorderColor(color);
        style.setRightBorderColor(color);
    }

    private static void celda(Row row, int col, String val, CellStyle style) {
        Cell c = row.createCell(col);
        c.setCellValue(val != null ? val : "");
        c.setCellStyle(style);
    }

    private static void celdaNum(Row row, int col, double val, CellStyle style) {
        Cell c = row.createCell(col);
        c.setCellValue(val);
        c.setCellStyle(style);
    }
}
