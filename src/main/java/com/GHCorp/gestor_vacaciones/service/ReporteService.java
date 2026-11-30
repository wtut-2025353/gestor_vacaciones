package com.GHCorp.gestor_vacaciones.service;

import com.GHCorp.gestor_vacaciones.util.TextoUtils;
import com.GHCorp.gestor_vacaciones.dto.ReporteVacaciones;
import com.GHCorp.gestor_vacaciones.entity.Empleado;
import com.GHCorp.gestor_vacaciones.entity.EstadoVacacion;
import com.GHCorp.gestor_vacaciones.entity.VacacionRegistro;
import com.GHCorp.gestor_vacaciones.repository.VacacionRegistroRepository;
import lombok.RequiredArgsConstructor;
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
}
