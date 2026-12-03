package com.GHCorp.gestor_vacaciones.web.api;

import com.GHCorp.gestor_vacaciones.dto.ImportacionRequest;
import com.GHCorp.gestor_vacaciones.dto.Periodo;
import com.GHCorp.gestor_vacaciones.dto.RegistroVacacion;
import com.GHCorp.gestor_vacaciones.dto.ResultadoImportacion;
import com.GHCorp.gestor_vacaciones.service.EmpleadoService;
import com.GHCorp.gestor_vacaciones.service.ImportacionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * API REST del importador de Excel.
 * Los errores se serializan de forma uniforme vía {@code ApiExceptionHandler}
 * con el contrato {@code { "ok": false, "error": "..." }}.
 */
@RestController
public class ImportacionApiController {

    private final ImportacionService importacionService;
    private final EmpleadoService empleadoService;

    public ImportacionApiController(ImportacionService importacionService, EmpleadoService empleadoService) {
        this.importacionService = importacionService;
        this.empleadoService = empleadoService;
    }

    @GetMapping("/api/v1/empleados/{id}/periodos")
    public ResponseEntity<?> obtenerPeriodos(@PathVariable Long id) {
        List<Periodo> periodos = empleadoService.obtenerPeriodosSoloLectura(id);
        List<RegistroVacacion> registros = empleadoService.obtenerRegistros(id).stream()
                .filter(r -> !r.isAnulado())
                .toList();
        return ResponseEntity.ok(Map.of(
                "ok", true,
                "periodos", periodos,
                "registros", registros));
    }

    @PostMapping("/api/v1/importacion")
    public ResponseEntity<?> guardar(@Valid @RequestBody ImportacionRequest solicitud) {
        ResultadoImportacion resultado = importacionService.importar(solicitud);
        return ResponseEntity.ok(Map.of(
                "ok", true,
                "empleadoId", resultado.empleadoId(),
                "empleado", resultado.empleado(),
                "periodosCreados", resultado.periodosCreados(),
                "registrosCreados", resultado.registrosCreados(),
                "comprobantesCreados", resultado.comprobantesCreados(),
                "registrosOmitidos", resultado.registrosOmitidos()));
    }
}
