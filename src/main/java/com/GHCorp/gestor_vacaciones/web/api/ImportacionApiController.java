package com.GHCorp.gestor_vacaciones.web.api;

import com.GHCorp.gestor_vacaciones.dto.ImportacionRequest;
import com.GHCorp.gestor_vacaciones.dto.ResultadoImportacion;
import com.GHCorp.gestor_vacaciones.service.ImportacionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * API REST del importador de Excel.
 * Los errores se serializan de forma uniforme vía {@code ApiExceptionHandler}
 * con el contrato {@code { "ok": false, "error": "..." }}.
 */
@RestController
public class ImportacionApiController {

    private final ImportacionService importacionService;

    public ImportacionApiController(ImportacionService importacionService) {
        this.importacionService = importacionService;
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
