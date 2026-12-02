package com.GHCorp.gestor_vacaciones.service;

import com.GHCorp.gestor_vacaciones.dto.Pagina;
import com.GHCorp.gestor_vacaciones.dto.Comprobante;
import com.GHCorp.gestor_vacaciones.dto.EstadoRegistro;
import com.GHCorp.gestor_vacaciones.dto.Periodo;
import com.GHCorp.gestor_vacaciones.entity.Anulacion;
import com.GHCorp.gestor_vacaciones.entity.ComprobanteDoc;
import com.GHCorp.gestor_vacaciones.entity.DistribucionFifo;
import com.GHCorp.gestor_vacaciones.entity.Empleado;
import com.GHCorp.gestor_vacaciones.entity.EstadoVacacion;
import com.GHCorp.gestor_vacaciones.entity.TipoComprobante;
import com.GHCorp.gestor_vacaciones.entity.UsuarioRrhh;
import com.GHCorp.gestor_vacaciones.entity.VacacionRegistro;
import com.GHCorp.gestor_vacaciones.repository.AnulacionRepository;
import com.GHCorp.gestor_vacaciones.repository.ComprobanteRepository;
import com.GHCorp.gestor_vacaciones.repository.DistribucionFifoRepository;
import com.GHCorp.gestor_vacaciones.repository.UsuarioRrhhRepository;
import com.GHCorp.gestor_vacaciones.repository.VacacionRegistroRepository;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** Consulta de comprobantes emitidos (solicitudes y constancias históricas). */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ComprobanteService {

    private final ComprobanteRepository comprobanteRepository;
    private final AnulacionRepository anulacionRepository;
    private final DistribucionFifoRepository distribucionRepository;
    private final VacationCalculatorService calculator;
    private final VacacionRegistroRepository registroRepository;
    private final UsuarioRrhhRepository usuarioRepository;

    @Transactional
    public Long obtenerOCrearIdPorRegistro(Long registroId) {
        List<ComprobanteDoc> existentes = comprobanteRepository.findByVacacionRegistroId(registroId);
        if (!existentes.isEmpty()) {
            return existentes.get(0).getId();
        }
        VacacionRegistro reg = registroRepository.findById(registroId)
                .orElseThrow(() -> new IllegalArgumentException("No existe el registro con ID " + registroId));
        Empleado emp = reg.getEmpleado();
        UsuarioRrhh usuario = reg.getUsuarioRegistro();
        if (usuario == null) {
            usuario = usuarioRepository.findFirstByActivoTrueOrderByNombreCompletoAsc()
                    .or(usuarioRepository::findFirstByOrderByIdAsc)
                    .orElse(null);
        }

        String periodo = null;
        try {
            var res = calculator.calcularResultado(emp.getId());
            if (res != null && res.periodoPorRegistro() != null) {
                periodo = res.periodoPorRegistro().get(reg.getId());
            }
        } catch (Exception ignored) {
        }
        if (periodo == null || periodo.isBlank() || "—".equals(periodo)) {
            periodo = periodoDesdeDistribucion(reg.getId());
        }
        if (periodo == null || periodo.isBlank()) {
            periodo = "—";
        }

        String folio = "CV-" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        ComprobanteDoc nuevo = ComprobanteDoc.builder()
                .tipo(TipoComprobante.GOCE)
                .vacacionRegistro(reg)
                .empleado(emp)
                .usuarioEmitio(usuario)
                .codigoVerificacion(folio)
                .fechaEmision(reg.getFechaRegistro() != null ? reg.getFechaRegistro() : java.time.LocalDateTime.now())
                .fechaInicio(reg.getFechaInicio())
                .fechaFin(reg.getFechaFin())
                .diasDescontados(reg.getDiasDescontados() != null ? reg.getDiasDescontados() : java.math.BigDecimal.valueOf(1.0))
                .periodoOrigen(periodo)
                .notas(reg.getNotas() != null ? reg.getNotas() : "Goce de vacaciones registrado en el expediente del colaborador.")
                .anulado(reg.getEstado() == EstadoVacacion.ANULADA)
                .build();
        nuevo = comprobanteRepository.save(nuevo);
        return nuevo.getId();
    }

    public Pagina<Comprobante> buscarComprobantes(String empresa, String texto, String departamento,
            LocalDate desde, LocalDate hasta,
            String estado, String filtro,
            int page, int size) {
        int tamano = Math.max(1, size);
        boolean soloHoy = "hoy".equalsIgnoreCase(filtro);
        boolean tieneTexto = texto != null && !texto.isBlank();
        Sort orden = Sort.by(Sort.Order.desc("fechaEmision"), Sort.Order.desc("id"));

        List<ComprobanteDoc> paginaDocs;
        int pagina;
        int total;
        int totalPages;

        if (tieneTexto) {
            Specification<ComprobanteDoc> filtroSql = construirFiltro(empresa, null, departamento,
                    desde, hasta, estado, soloHoy);
            List<ComprobanteDoc> filtrados = comprobanteRepository.findAll(filtroSql, orden).stream()
                    .filter(doc -> {
                        Empleado emp = doc.getEmpleado();
                        String objetivo = emp.getNombreCompleto() + " "
                                + (emp.getPuesto() != null ? emp.getPuesto() : "") + " "
                                + emp.getDepartamento().getNombre() + " "
                                + emp.getEmpresa().getNombre();
                        return com.GHCorp.gestor_vacaciones.util.TextoUtils.coincideBusqueda(objetivo, texto);
                    })
                    .toList();
            total = filtrados.size();
            totalPages = Math.max(1, (int) Math.ceil(total / (double) tamano));
            pagina = Math.min(Math.max(0, page), totalPages - 1);
            int desdeIdx = Math.min(pagina * tamano, total);
            int hastaIdx = Math.min((pagina + 1) * tamano, total);
            paginaDocs = filtrados.subList(desdeIdx, hastaIdx);
        } else {
            Specification<ComprobanteDoc> filtroSql = construirFiltro(empresa, null, departamento,
                    desde, hasta, estado, soloHoy);
            Page<ComprobanteDoc> resultado = comprobanteRepository.findAll(
                    filtroSql, PageRequest.of(Math.max(0, page), tamano, orden));

            totalPages = Math.max(1, resultado.getTotalPages());
            pagina = Math.min(Math.max(0, page), totalPages - 1);
            if (resultado.getTotalPages() > 0 && pagina != resultado.getNumber()) {
                resultado = comprobanteRepository.findAll(
                        filtroSql, PageRequest.of(pagina, tamano, orden));
            }
            paginaDocs = resultado.getContent();
            total = (int) resultado.getTotalElements();
        }

        Cache cache = new Cache();
        cache.cargarAnulaciones(paginaDocs);
        cache.cargarResultados(paginaDocs);
        List<Comprobante> items = paginaDocs.stream()
                .map(doc -> mapear(doc, cache))
                .toList();

        return new Pagina<>(items, pagina, tamano, total, totalPages);
    }

    /**
     * Filtros aplicados en SQL para no cargar toda la tabla de comprobantes en
     * memoria. La búsqueda de texto usa LIKE sobre nombre, puesto, empresa y
     * departamento.
     */
    private static Specification<ComprobanteDoc> construirFiltro(String empresa, String texto,
            String departamento, LocalDate desde, LocalDate hasta,
            String estado, boolean soloHoy) {
        return (root, query, cb) -> {
            List<Predicate> predicados = new ArrayList<>();
            var empleado = root.join("empleado", JoinType.LEFT);
            var empresaJoin = empleado.join("empresa", JoinType.LEFT);
            var departamentoJoin = empleado.join("departamento", JoinType.LEFT);

            if (empresa != null && !empresa.isBlank() && !"TODAS".equalsIgnoreCase(empresa)) {
                predicados.add(cb.equal(cb.lower(empresaJoin.get("nombre")),
                        empresa.trim().toLowerCase(Locale.ROOT)));
            }
            if (departamento != null && !departamento.isBlank()
                    && !"TODOS".equalsIgnoreCase(departamento)) {
                predicados.add(cb.equal(cb.lower(departamentoJoin.get("nombre")),
                        departamento.trim().toLowerCase(Locale.ROOT)));
            }

            if (!soloHoy) {
                if (desde != null) {
                    predicados.add(cb.greaterThanOrEqualTo(root.get("fechaEmision"),
                            desde.atStartOfDay()));
                }
                if (hasta != null) {
                    predicados.add(cb.lessThan(root.get("fechaEmision"),
                            hasta.plusDays(1).atStartOfDay()));
                }
            }

            if (estado != null && !estado.isBlank() && !"TODOS".equalsIgnoreCase(estado)) {
                var registro = root.join("vacacionRegistro", JoinType.LEFT);
                Predicate noAnulado = cb.isFalse(root.get("anulado"));
                switch (estado.trim().toUpperCase(Locale.ROOT)) {
                    case "ANULADO" -> predicados.add(cb.or(
                            cb.isTrue(root.get("anulado")),
                            cb.equal(registro.get("estado"), EstadoVacacion.ANULADA)));
                    case "PROXIMO" -> predicados.add(cb.and(noAnulado,
                            cb.equal(registro.get("estado"), EstadoVacacion.REGISTRADA)));
                    case "EN_CURSO" -> predicados.add(cb.and(noAnulado,
                            cb.equal(registro.get("estado"), EstadoVacacion.EN_CURSO)));
                    case "FINALIZADO" -> predicados.add(cb.and(noAnulado,
                            cb.or(cb.isNull(registro.get("id")),
                                    cb.equal(registro.get("estado"), EstadoVacacion.FINALIZADA))));
                    default -> {
                        // Estado desconocido: se ignora para no romper el listado.
                    }
                }
            }

            if (soloHoy) {
                predicados.add(cb.isFalse(root.get("anulado")));
                predicados.add(cb.lessThanOrEqualTo(root.get("fechaInicio"),
                        VacationCalculatorService.HOY));
                predicados.add(cb.greaterThanOrEqualTo(root.get("fechaFin"),
                        VacationCalculatorService.HOY));
            }

            if (texto != null && !texto.isBlank()) {
                String[] tokens = texto.trim().toLowerCase(Locale.ROOT).split("\\s+");
                for (String token : tokens) {
                    String patron = patronLike(token);
                    predicados.add(cb.or(
                            cb.like(cb.lower(empleado.get("nombreCompleto")), patron, '\\'),
                            cb.like(cb.lower(empleado.get("puesto")), patron, '\\'),
                            cb.like(cb.lower(departamentoJoin.get("nombre")), patron, '\\'),
                            cb.like(cb.lower(empresaJoin.get("nombre")), patron, '\\')));
                }
            }

            return cb.and(predicados.toArray(Predicate[]::new));
        };
    }

    private static String patronLike(String valor) {
        String escapado = valor.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escapado + "%";
    }

    public Comprobante obtenerPorId(Long id) {
        Cache cache = new Cache();
        ComprobanteDoc doc = comprobanteRepository.findById(id)
                .orElseGet(() -> comprobanteRepository.findFirstByOrderByFechaEmisionDesc()
                        .orElseThrow(() -> new IllegalArgumentException("No existen comprobantes.")));
        cache.cargarAnulaciones(List.of(doc));
        cache.cargarResultados(List.of(doc));
        return mapear(doc, cache);
    }

    public record FilaDesgloseFifo(String etiqueta, LocalDate acreditacion,
                                   double disponiblesAntes, double aplicados, double restante) {}

    public List<FilaDesgloseFifo> obtenerDesgloseFifo(Long comprobanteId, List<Periodo> periodos) {
        if (comprobanteId == null) return List.of();
        ComprobanteDoc doc = comprobanteRepository.findById(comprobanteId).orElse(null);
        if (doc == null || doc.getVacacionRegistro() == null) return List.of();

        List<DistribucionFifo> dists = distribucionRepository
                .findByVacacionRegistroId(doc.getVacacionRegistro().getId());
        if (dists.isEmpty()) return List.of();

        Map<Long, Periodo> porId = new HashMap<>();
        if (periodos != null) {
            for (Periodo p : periodos) {
                if (p.id() != null) porId.put(p.id(), p);
            }
        }

        // Agrupar por periodoAcreditadoId por si un saldo negativo generó 2 filas sobre el mismo periodo
        Map<Long, DistribucionFifo> agrupado = new java.util.LinkedHashMap<>();
        Map<Long, Double> aplicadosPorPeriodo = new java.util.LinkedHashMap<>();
        dists.stream()
                .sorted((a, b) -> Integer.compare(
                        a.getPeriodoAcreditado().getNumeroAniversario(),
                        b.getPeriodoAcreditado().getNumeroAniversario()))
                .forEach(d -> {
                    Long pid = d.getPeriodoAcreditado().getId();
                    agrupado.putIfAbsent(pid, d);
                    double cant = d.getDiasAplicados() != null ? d.getDiasAplicados().doubleValue() : 0;
                    aplicadosPorPeriodo.merge(pid, cant, Double::sum);
                });

        return agrupado.entrySet().stream()
                .map(entry -> {
                    Long pid = entry.getKey();
                    DistribucionFifo d = entry.getValue();
                    Periodo p = porId.get(pid);
                    double aplicados = VacationCalculatorService.redondear(aplicadosPorPeriodo.getOrDefault(pid, 0.0));
                    double restante = p != null ? p.pendientes() : 0;
                    double disponiblesAntes = Math.max(0, VacationCalculatorService.redondear(restante + aplicados));
                    String etiqueta = p != null ? p.etiqueta() : (d.getPeriodoAcreditado().getFechaInicio().getYear()
                            + "–" + d.getPeriodoAcreditado().getFechaFin().getYear());
                    LocalDate acred = p != null ? p.acreditacion() : d.getPeriodoAcreditado().getFechaAcreditacion();
                    return new FilaDesgloseFifo(etiqueta, acred, disponiblesAntes, aplicados, restante);
                })
                .toList();
    }

    private String periodoDesdeDistribucion(Long registroId) {
        return distribucionRepository.findByVacacionRegistroId(registroId).stream()
                .min(Comparator.comparingInt(d -> d.getPeriodoAcreditado().getNumeroAniversario()))
                .map(d -> VacationCalculatorService.etiquetaPeriodo(d.getPeriodoAcreditado()))
                .orElse(null);
    }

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
        if (periodoOrigen == null || periodoOrigen.isBlank() || "—".equals(periodoOrigen)) {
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
                if (periodoOrigen == null || periodoOrigen.isBlank() || "—".equals(periodoOrigen)) {
                    periodoOrigen = periodoDesdeDistribucion(registro.getId());
                }
            }
        }
        if (periodoOrigen == null || periodoOrigen.isBlank()) {
            periodoOrigen = cache.periodoPorDefecto(empleado.getId());
        }

        LocalDate fechaInicio = doc.getFechaInicio() != null
                ? doc.getFechaInicio()
                : (registro == null ? null : registro.getFechaInicio());
        LocalDate fechaFin = doc.getFechaFin() != null
                ? doc.getFechaFin()
                : (registro == null ? null : registro.getFechaFin());
        LocalDate fechaRegreso = registro != null && registro.getFechaRegreso() != null
                ? registro.getFechaRegreso()
                : (fechaFin == null ? null : fechaFin.plusDays(1));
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
                estado == EstadoRegistro.ANULADO ? dias : 0,
                fechaRegreso,
                doc.getFechaEmision(),
                doc.getUsuarioEmitio() == null ? null : doc.getUsuarioEmitio().getNombreCompleto());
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

    /** Caché por request: resultados del calculador y anulaciones precargadas. */
    private final class Cache {
        private final Map<Long, VacationCalculatorService.Resultado> resultados = new HashMap<>();
        private final Map<Long, Anulacion> anulaciones = new HashMap<>();

        private void cargarAnulaciones(List<ComprobanteDoc> documentos) {
            List<Long> registroIds = documentos.stream()
                    .map(ComprobanteDoc::getVacacionRegistro)
                    .filter(Objects::nonNull)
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

        private void cargarResultados(List<ComprobanteDoc> documentos) {
            List<Long> empleadoIds = documentos.stream()
                    .map(ComprobanteDoc::getEmpleado)
                    .filter(Objects::nonNull)
                    .map(Empleado::getId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .toList();
            if (!empleadoIds.isEmpty()) {
                resultados.putAll(calculator.calcularResultadosPorIds(empleadoIds));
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
