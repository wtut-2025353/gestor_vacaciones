package com.GHCorp.gestor_vacaciones.service;

import com.GHCorp.gestor_vacaciones.util.TextoUtils;
import com.GHCorp.gestor_vacaciones.dto.Pagina;
import com.GHCorp.gestor_vacaciones.dto.Comprobante;
import com.GHCorp.gestor_vacaciones.dto.EstadoRegistro;
import com.GHCorp.gestor_vacaciones.dto.Periodo;
import com.GHCorp.gestor_vacaciones.entity.Anulacion;
import com.GHCorp.gestor_vacaciones.entity.ComprobanteDoc;
import com.GHCorp.gestor_vacaciones.entity.Empleado;
import com.GHCorp.gestor_vacaciones.entity.EstadoVacacion;
import com.GHCorp.gestor_vacaciones.entity.VacacionRegistro;
import com.GHCorp.gestor_vacaciones.repository.AnulacionRepository;
import com.GHCorp.gestor_vacaciones.repository.ComprobanteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Consulta de comprobantes emitidos (solicitudes y constancias históricas). */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ComprobanteService {

    private final ComprobanteRepository comprobanteRepository;
    private final AnulacionRepository anulacionRepository;
    private final VacationCalculatorService calculator;

    public Pagina<Comprobante> buscarComprobantes(String empresa, String texto, String departamento,
            LocalDate desde, LocalDate hasta,
            String estado, String filtro,
            int page, int size) {
        int tamano = Math.max(1, size);
        String consulta = TextoUtils.normalizar(texto);
        String[] tokens = consulta.isBlank() ? new String[0] : consulta.split("\\s+");
        boolean soloHoy = "hoy".equalsIgnoreCase(filtro);

        Cache cache = new Cache();
        List<com.GHCorp.gestor_vacaciones.entity.ComprobanteDoc> documentos =
                comprobanteRepository.findAllByOrderByFechaEmisionDesc();
        cache.cargarAnulaciones(documentos);
        List<Comprobante> filtrados = documentos.stream()
                .map(doc -> mapear(doc, cache))
                .filter(comprobante -> {
                    if (soloHoy
                            && (comprobante.estado() == EstadoRegistro.ANULADO
                                    || comprobante.goceInicio() == null
                                    || comprobante.goceFin() == null
                                    || VacationCalculatorService.HOY.isBefore(comprobante.goceInicio())
                                    || VacationCalculatorService.HOY.isAfter(comprobante.goceFin()))) {
                        return false;
                    }
                    return true;
                })
                .filter(comprobante -> empresa == null || empresa.isBlank() || "TODAS".equalsIgnoreCase(empresa)
                        || empresa.equals(comprobante.empresa()))
                .filter(comprobante -> departamento == null || departamento.isBlank()
                        || "TODOS".equalsIgnoreCase(departamento)
                        || departamento.equals(comprobante.departamento()))
                .filter(comprobante -> coincideTexto(comprobante, tokens))
                .filter(comprobante -> soloHoy || desde == null
                        || !comprobante.emision().isBefore(desde))
                .filter(comprobante -> soloHoy || hasta == null
                        || !comprobante.emision().isAfter(hasta))
                .filter(comprobante -> estado == null || estado.isBlank()
                        || "TODOS".equalsIgnoreCase(estado)
                        || estado.equals(comprobante.estado().name()))
                .toList();

        int total = filtrados.size();
        int totalPages = Math.max(1, (int) Math.ceil(total / (double) tamano));
        int pagina = Math.min(Math.max(0, page), totalPages - 1);
        int inicio = Math.min(pagina * tamano, total);
        int fin = Math.min((pagina + 1) * tamano, total);

        return new Pagina<>(filtrados.subList(inicio, fin), pagina, tamano, total, totalPages);
    }

    public Comprobante obtenerPorId(Long id) {
        Cache cache = new Cache();
        ComprobanteDoc doc = comprobanteRepository.findById(id)
                .orElseGet(() -> comprobanteRepository.findAllByOrderByFechaEmisionDesc().stream()
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("No existen comprobantes.")));
        return mapear(doc, cache);
    }

    public long totalDocumentos() {
        return comprobanteRepository.count();
    }

    // ------------------------------------------------------------------ mapeo a la
    // vista

    private Comprobante mapear(ComprobanteDoc doc, Cache cache) {
        Empleado empleado = doc.getEmpleado();
        VacacionRegistro registro = doc.getVacacionRegistro();
        Anulacion anulacion = registro == null ? null : cache.anulacion(registro.getId());

        EstadoRegistro estado;
        if (doc.isAnulado() || (registro != null && registro.getEstado() == EstadoVacacion.ANULADA)) {
            estado = EstadoRegistro.ANULADO;
        } else if (registro == null) {
            estado = EstadoRegistro.FINALIZADO;
        } else {
            estado = mapearEstado(registro.getEstado());
        }

        String periodoOrigen = doc.getPeriodoOrigen();
        if (periodoOrigen == null || periodoOrigen.isBlank()) {
            if (registro != null) {
                VacationCalculatorService.Resultado resultado = cache.resultado(empleado.getId());
                periodoOrigen = resultado.periodoPorRegistro().get(registro.getId());
                if (periodoOrigen == null && registro.getFechaInicio() != null) {
                    periodoOrigen = resultado.periodos().stream()
                            .filter(periodo -> !periodo.futuro())
                            .filter(periodo -> !registro.getFechaInicio().isBefore(periodo.inicio())
                                    && !registro.getFechaInicio().isAfter(periodo.fin()))
                            .map(Periodo::etiqueta)
                            .findFirst()
                            .orElse(null);
                }
            }
        }
        if (periodoOrigen == null) {
            periodoOrigen = cache.periodoPorDefecto(empleado.getId());
        }

        LocalDate fechaInicio = doc.getFechaInicio() != null
                ? doc.getFechaInicio()
                : (registro == null ? null : registro.getFechaInicio());
        LocalDate fechaFin = doc.getFechaFin() != null
                ? doc.getFechaFin()
                : (registro == null ? null : registro.getFechaFin());
        double dias = doc.getDiasDescontados() != null
                ? doc.getDiasDescontados().doubleValue()
                : (registro == null || registro.getDiasDescontados() == null
                        ? 0
                        : registro.getDiasDescontados().doubleValue());

        String motivoAnulacion = anulacion == null ? doc.getMotivoAnulacion() : anulacion.getMotivo();
        String anuladoPor = anulacion == null ? doc.getAnuladoPor() : anulacion.getUsuarioAnulo().getNombreCompleto();
        LocalDate fechaAnulacion = anulacion == null
                ? (doc.getFechaAnulacion() == null ? null : doc.getFechaAnulacion().toLocalDate())
                : anulacion.getFechaAnulacion().toLocalDate();
        String notas = doc.getNotas() != null
                ? doc.getNotas()
                : (registro == null ? "Constancia histórica de vacaciones." : registro.getNotas());

        return new Comprobante(
                doc.getId(),
                doc.getCodigoVerificacion(),
                empleado.getId(),
                empleado.getNombreCompleto(),
                "",
                empleado.getEmpresa().getNombre(),
                empleado.getDepartamento().getNombre(),
                empleado.getPuesto(),
                empleado.getFechaIngreso(),
                doc.getFechaEmision() == null ? null : doc.getFechaEmision().toLocalDate(),
                fechaInicio,
                fechaFin,
                dias,
                estado,
                periodoOrigen,
                notas,
                motivoAnulacion,
                anuladoPor,
                fechaAnulacion,
                estado == EstadoRegistro.ANULADO ? dias : 0);
    }

    private static boolean coincideTexto(Comprobante comprobante, String[] tokens) {
        if (tokens.length == 0) {
            return true;
        }
        String texto = TextoUtils.normalizar(
                comprobante.empleado() + " "
                        + valor(comprobante.departamento()) + " "
                        + valor(comprobante.empresa()) + " "
                        + valor(comprobante.puesto()));
        for (String token : tokens) {
            if (!texto.contains(token)) {
                return false;
            }
        }
        return true;
    }

    private static EstadoRegistro mapearEstado(EstadoVacacion estado) {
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

    private static String valor(String texto) {
        return texto == null ? "" : texto;
    }

    /** Caché por request: resultados del calculador y anulaciones precargadas. */
    private final class Cache {
        private final Map<Long, VacationCalculatorService.Resultado> resultados = new HashMap<>();
        private final Map<Long, Anulacion> anulaciones = new HashMap<>();

        private void cargarAnulaciones(List<com.GHCorp.gestor_vacaciones.entity.ComprobanteDoc> documentos) {
            List<Long> registroIds = documentos.stream()
                    .map(com.GHCorp.gestor_vacaciones.entity.ComprobanteDoc::getVacacionRegistro)
                    .filter(java.util.Objects::nonNull)
                    .map(VacacionRegistro::getId)
                    .distinct()
                    .toList();
            if (registroIds.isEmpty()) {
                return;
            }
            for (Anulacion anulacion : anulacionRepository.findByVacacionRegistroIdIn(registroIds)) {
                anulaciones.put(anulacion.getVacacionRegistro().getId(), anulacion);
            }
        }

        private Anulacion anulacion(Long registroId) {
            if (anulaciones.containsKey(registroId)) {
                return anulaciones.get(registroId);
            }
            Anulacion anulacion = anulacionRepository.findByVacacionRegistroId(registroId).orElse(null);
            anulaciones.put(registroId, anulacion);
            return anulacion;
        }

        private VacationCalculatorService.Resultado resultado(Long empleadoId) {
            return resultados.computeIfAbsent(empleadoId, calculator::calcularResultado);
        }

        private String periodoPorDefecto(Long empleadoId) {
            List<Periodo> periodos = resultado(empleadoId).periodos();
            List<Periodo> acreditados = new ArrayList<>(periodos.stream()
                    .filter(periodo -> !periodo.futuro())
                    .toList());
            return acreditados.isEmpty() ? "—" : acreditados.get(acreditados.size() - 1).etiqueta();
        }
    }
}
