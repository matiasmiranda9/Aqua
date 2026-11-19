package cl.duoc.aquacheck.api;

import static cl.duoc.aquacheck.api.Contratos.*;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
class RegistrosController {
    private final Registros registros;

    RegistrosController(Registros registros) {
        this.registros = registros;
    }

    @GetMapping("/health")
    @Operation(summary = "Comprueba que la API está disponible", security = {})
    Map<String, String> estado() {
        return Map.of("status", "UP");
    }

    @GetMapping("/records")
    @Operation(summary = "Consulta el historial visible por perfil")
    List<Registro> listar(
        Authentication actor,
        @RequestParam(defaultValue = "false") boolean incluirArchivadas
    ) {
        return registros.listar(actor, incluirArchivadas);
    }

    @GetMapping("/records/{id}")
    @Operation(summary = "Lee un registro con su checklist, evidencias, alertas y bitácora")
    Registro obtener(@PathVariable @Pattern(regexp = "[A-Za-z0-9_-]{1,128}") String id, Authentication actor) {
        return registros.obtener(id, actor);
    }

    @PutMapping("/records/{id}")
    @Operation(summary = "Sincroniza un cambio mediante identificador idempotente y versión")
    Registro guardar(
        @PathVariable @Pattern(regexp = "[A-Za-z0-9_-]{1,128}") String id,
        @RequestBody @Valid Cambio cambio,
        Authentication actor
    ) {
        return registros.guardar(id, cambio, actor);
    }

    @DeleteMapping("/records/{id}")
    @Operation(summary = "Archiva un registro sin borrar evidencias ni alertas")
    Registro archivar(
        @PathVariable @Pattern(regexp = "[A-Za-z0-9_-]{1,128}") String id,
        @RequestParam @NotBlank @Size(max = 128) String operationId,
        @RequestParam @PositiveOrZero long version,
        Authentication actor
    ) {
        return registros.guardar(id, new Cambio(operationId, version, Accion.ARCHIVE, null, null), actor);
    }

    @GetMapping(value = "/records/{id}/evidence/{equipment}", produces = {"image/jpeg", "image/png"})
    @Operation(summary = "Descarga una evidencia actual o histórica del equipo")
    ResponseEntity<byte[]> evidencia(
        @PathVariable @Pattern(regexp = "[A-Za-z0-9_-]{1,128}") String id,
        @PathVariable Equipo equipment,
        @RequestParam(required = false) @Size(max = 64) String capturadaEn,
        Authentication actor
    ) {
        var imagen = registros.imagen(id, equipment, capturadaEn, actor);
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .contentType(MediaType.parseMediaType(imagen.tipo()))
            .body(imagen.bytes());
    }
}
