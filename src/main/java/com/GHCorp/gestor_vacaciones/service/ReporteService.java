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

import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Agregación de días efectivamente gozados para la pantalla de reportes. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReporteService {

    private static final Locale ES = new Locale("es", "GT");

    private final VacacionRegistroRepository registroRepository;

    public ReporteVacaciones generarReporte(String tipo, String periodo, String persona,
                                             String empresa, int anio, Month mes) {
        LocalDate desde;
        LocalDate hasta;
        String periodoTexto;
        if ("ANIO".equalsIgnoreCase(periodo)) {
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

        String consulta = TextoUtils.normalizar(persona);
        String[] tokens = consulta.isBlank() ? new String[0] : consulta.split("\\s+");

        List<VacacionRegistro> registros = registroRepository
                .findByEstadoNotAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqualOrderByFechaInicioDesc(
                        EstadoVacacion.ANULADA, corte, desde);

        List<ReporteVacaciones.FilaReporte> filas = new ArrayList<>();
        double total = 0;

        for (VacacionRegistro registro : registros) {
            if (registro.getEstado() == EstadoVacacion.REGISTRADA) {
                continue;
            }
            Empleado empleado = registro.getEmpleado();
            if ("PERSONA".equalsIgnoreCase(tipo) && tokens.length > 0) {
                String texto = TextoUtils.normalizar(empleado.getNombreCompleto());
                if (!contieneTodos(texto, tokens)) {
                    continue;
                }
            }
            if ("EMPRESA".equalsIgnoreCase(tipo)
                    && empresa != null && !empresa.isBlank()
                    && !"TODAS".equalsIgnoreCase(empresa)
                    && !empresa.equals(empleado.getEmpresa().getNombre())) {
                continue;
            }

            LocalDate inicio = registro.getFechaInicio().isAfter(desde)
                    ? registro.getFechaInicio() : desde;
            LocalDate fin = registro.getFechaFin().isBefore(corte)
                    ? registro.getFechaFin() : corte;
            if (fin.isBefore(inicio)) {
                continue;
            }
            double dias = ChronoUnit.DAYS.between(inicio, fin) + 1;
            total += dias;
            filas.add(new ReporteVacaciones.FilaReporte(
                    empleado.getNombreCompleto(),
                    "",
                    empleado.getEmpresa().getNombre(),
                    empleado.getDepartamento().getNombre(),
                    formato(registro.getFechaInicio()) + " - " + formato(registro.getFechaFin()),
                    estadoReporte(registro),
                    dias));
        }

        filas.sort(Comparator.comparing(ReporteVacaciones.FilaReporte::dias).reversed());

        Map<String, Double> porEmpresaMap = new LinkedHashMap<>();
        for (ReporteVacaciones.FilaReporte fila : filas) {
            porEmpresaMap.merge(fila.empresa(), fila.dias(), Double::sum);
        }
        List<ReporteVacaciones.FilaReporte> porEmpresa = porEmpresaMap.entrySet().stream()
                .map(entry -> new ReporteVacaciones.FilaReporte(
                        entry.getKey(), "", entry.getKey(), "", "", "", entry.getValue()))
                .toList();

        String alcance = switch (tipo == null ? "GENERAL" : tipo.toUpperCase()) {
            case "PERSONA" -> "Por persona — "
                    + (persona == null || persona.isBlank() ? "todas las personas" : persona);
            case "EMPRESA" -> "Por empresa — "
                    + (empresa == null || empresa.isBlank() ? "todas las empresas" : empresa);
            default -> "General — todas las personas y empresas";
        };

        int personas = (int) filas.stream()
                .map(ReporteVacaciones.FilaReporte::nombre)
                .distinct()
                .count();

        return new ReporteVacaciones(
                alcance,
                periodoTexto,
                total,
                personas,
                porEmpresa.size(),
                "Del 1 al " + corte.getDayOfMonth() + " de "
                        + capitalizar(corte.getMonth().getDisplayName(TextStyle.FULL, ES))
                        + " de " + corte.getYear(),
                filas.size() + (filas.size() == 1
                        ? " registro en el periodo"
                        : " registros en el periodo"),
                String.join(" y ", porEmpresaMap.keySet()),
                porEmpresa,
                filas);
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
