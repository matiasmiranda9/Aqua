package cl.duoc.aquacheck.api;

import static cl.duoc.aquacheck.api.Contratos.EntradaCatalogo;
import static cl.duoc.aquacheck.api.Registros.fallo;
import static cl.duoc.aquacheck.api.Registros.tieneRol;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class CatalogoController {
    private static final String CATALOGO = "/api/v1/{tipo:sites|operations|divers|equipment}";
    private static final String COMPONENTE = "/{id}";
    private final JdbcTemplate db;

    CatalogoController(JdbcTemplate db) {
        this.db = db;
    }

    @GetMapping(CATALOGO)
    @Operation(summary = "Lista los centros, faenas, buzos o equipos del catálogo",
        description = "Tipos disponibles: sites, operations, divers, equipment.")
    List<EntradaCatalogo> listar(@PathVariable String tipo) {
        return db.query("""
            SELECT id, nombre, centro_id, edad, detalle FROM catalogo
            WHERE tipo = ? AND archivado = FALSE ORDER BY nombre, id
            """, CatalogoController::entrada, tipo);
    }

    @GetMapping(CATALOGO + COMPONENTE)
    @Operation(summary = "Consulta un elemento del catálogo")
    EntradaCatalogo obtener(
        @PathVariable String tipo,
        @PathVariable @Pattern(regexp = "[A-Za-z0-9_-]{1,128}") String id
    ) {
        return db.query("""
            SELECT id, nombre, centro_id, edad, detalle FROM catalogo
            WHERE tipo = ? AND id = ? AND archivado = FALSE
            """, CatalogoController::entrada, tipo, id).stream().findFirst()
            .orElseThrow(() -> fallo(HttpStatus.NOT_FOUND, "Elemento del catálogo no encontrado."));
    }

    @PutMapping(CATALOGO + COMPONENTE)
    @Operation(summary = "Crea o actualiza un elemento del catálogo con perfil jefe")
    EntradaCatalogo guardar(
        @PathVariable String tipo,
        @PathVariable @Pattern(regexp = "[A-Za-z0-9_-]{1,128}") String id,
        @RequestBody @Valid EntradaCatalogo entrada,
        Authentication actor
    ) {
        exigirJefe(actor);
        if (entrada.id() != null && !id.equals(entrada.id())) {
            throw fallo(HttpStatus.BAD_REQUEST, "El ID del cuerpo debe coincidir con el de la ruta.");
        }
        if ("operations".equals(tipo)) {
            if (Reglas.vacio(entrada.centroId())) {
                throw fallo(HttpStatus.UNPROCESSABLE_ENTITY, "La faena debe pertenecer a un centro del catálogo.");
            }
            obtener("sites", entrada.centroId());
        }
        if ("divers".equals(tipo) && (entrada.edad() == null || entrada.edad() < 18 || entrada.edad() > 75)) {
            throw fallo(HttpStatus.UNPROCESSABLE_ENTITY, "La ficha simulada requiere una edad entre 18 y 75 años.");
        }
        db.update("""
            MERGE INTO catalogo (tipo, id, nombre, centro_id, edad, detalle, archivado)
            KEY (tipo, id) VALUES (?, ?, ?, ?, ?, ?, FALSE)
            """, tipo, id, entrada.nombre(), entrada.centroId(), entrada.edad(), entrada.detalle());
        return obtener(tipo, id);
    }

    @DeleteMapping(CATALOGO + COMPONENTE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Archiva un elemento del catálogo con perfil jefe")
    void archivar(
        @PathVariable String tipo,
        @PathVariable @Pattern(regexp = "[A-Za-z0-9_-]{1,128}") String id,
        Authentication actor
    ) {
        exigirJefe(actor);
        var cantidad = db.update("UPDATE catalogo SET archivado = TRUE WHERE tipo = ? AND id = ?", tipo, id);
        if (cantidad == 0) {
            throw fallo(HttpStatus.NOT_FOUND, "Elemento del catálogo no encontrado.");
        }
    }

    private static EntradaCatalogo entrada(ResultSet fila, int indice) throws SQLException {
        return new EntradaCatalogo(fila.getString("id"), fila.getString("nombre"), fila.getString("centro_id"),
            fila.getObject("edad", Integer.class), fila.getString("detalle"));
    }

    private void exigirJefe(Authentication actor) {
        if (!tieneRol(actor, "JEFE")) {
            throw fallo(HttpStatus.FORBIDDEN, "Esta acción requiere el perfil jefe.");
        }
    }
}
