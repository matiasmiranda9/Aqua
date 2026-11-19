package cl.duoc.aquacheck.api;

import static cl.duoc.aquacheck.api.Contratos.*;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.TextNode;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import javax.imageio.ImageIO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class Registros {
    private static final int MAX_BYTES_FOTO = 5 * 1024 * 1024;
    private static final long MAX_PIXELES_FOTO = 16_000_000L;
    private static final EnumSet<Fase> EDITABLES = EnumSet.of(Fase.BORRADOR, Fase.BLOQUEADA);
    private final JdbcTemplate db;
    private final ObjectMapper json;

    Registros(JdbcTemplate db, ObjectMapper json) {
        this.db = db;
        this.json = json;
    }

    List<Registro> listar(Authentication actor, boolean incluirArchivadas) {
        return db.query(
            "SELECT documento FROM registros ORDER BY actualizado DESC, id",
            (fila, indice) -> leer(fila.getString("documento"), Registro.class)
        ).stream()
            .filter(registro -> visible(registro, actor))
            .filter(registro -> incluirArchivadas || registro.phase() != Fase.ARCHIVADA)
            .toList();
    }

    Registro obtener(String id, Authentication actor) {
        return buscar(id, false, actor).orElseThrow(() -> fallo(HttpStatus.NOT_FOUND, "Registro no encontrado"));
    }

    @Transactional
    public Registro guardar(String id, Cambio cambio, Authentication actor) {
        asegurarPermiso(cambio.action(), actor);
        var huella = huella(id, cambio);
        var repetido = recibo(id, cambio.operationId(), actor.getName(), huella);
        if (repetido.isPresent()) {
            return repetido.get();
        }

        var existente = buscar(id, true, actor).orElse(null);
        repetido = recibo(id, cambio.operationId(), actor.getName(), huella);
        if (repetido.isPresent()) {
            return repetido.get();
        }
        var versionActual = existente == null ? 0L : existente.version();
        if (cambio.version() != versionActual) {
            throw fallo(HttpStatus.CONFLICT, "La versión local difiere de la versión del servidor: " + versionActual);
        }

        var ahora = Instant.now();
        var resultado = cambiar(id, existente, cambio, actor, ahora);
        if (existente == null) {
            try {
                db.update("INSERT INTO registros (id, version, responsable, fase, actualizado, documento) VALUES (?, ?, ?, ?, ?, ?)",
                    id, resultado.registro().version(), resultado.registro().registradoPor(), resultado.registro().phase().name(),
                    OffsetDateTime.ofInstant(ahora, ZoneOffset.UTC), escribir(resultado.registro()));
            } catch (DuplicateKeyException ex) {
                return recibo(id, cambio.operationId(), actor.getName(), huella).orElseThrow(() ->
                    fallo(HttpStatus.CONFLICT, "Hay una actualización concurrente. Consulta el registro y vuelve a intentar."));
            }
        } else {
            db.update("UPDATE registros SET version = ?, fase = ?, actualizado = ?, documento = ? WHERE id = ?",
                resultado.registro().version(), resultado.registro().phase().name(),
                OffsetDateTime.ofInstant(ahora, ZoneOffset.UTC), escribir(resultado.registro()), id);
        }
        for (Imagen nueva : resultado.imagenes()) {
            db.update("INSERT INTO evidencias (registro_id, equipo, capturada, responsable, tipo, imagen) VALUES (?, ?, ?, ?, ?, ?)",
                id, nueva.equipo().name(), nueva.capturada().toString(), nueva.responsable(), nueva.tipo(), nueva.bytes());
        }
        try {
            db.update("INSERT INTO operaciones_sync (id, registro_id, responsable, huella, respuesta) VALUES (?, ?, ?, ?, ?)",
                cambio.operationId(), id, actor.getName(), huella, escribir(resultado.registro()));
        } catch (DuplicateKeyException ex) {
            throw fallo(HttpStatus.CONFLICT, "El identificador de operación ya fue utilizado.");
        }
        return resultado.registro();
    }

    private Optional<Registro> recibo(String id, String operacion, String responsable, String huella) {
        return db.query(
            "SELECT registro_id, responsable, huella, respuesta FROM operaciones_sync WHERE id = ?",
            (fila, indice) -> {
                if (!id.equals(fila.getString("registro_id")) || !responsable.equals(fila.getString("responsable"))
                    || !huella.equals(fila.getString("huella"))) {
                    throw fallo(HttpStatus.CONFLICT, "El identificador de operación ya fue utilizado.");
                }
                return leer(fila.getString("respuesta"), Registro.class);
            },
            operacion
        ).stream().findFirst();
    }

    Imagen imagen(String id, Equipo equipo, String capturada, Authentication actor) {
        var registro = obtener(id, actor);
        String referencia = capturada;
        if (referencia == null) {
            referencia = Reglas.noNulos(registro.payload().evidencias()).stream()
                .filter(evidencia -> evidencia.equipo() == equipo)
                .map(evidencia -> evidencia.capturadaEn().asText())
                .findFirst().orElseThrow(() -> fallo(HttpStatus.NOT_FOUND, "Evidencia no encontrada"));
        }
        return buscarImagen(id, equipo, instante(TextNode.valueOf(referencia)))
            .orElseThrow(() -> fallo(HttpStatus.NOT_FOUND, "Evidencia no encontrada"));
    }

    private ResultadoCambio cambiar(String id, Registro anterior, Cambio cambio, Authentication actor, Instant ahora) {
        var fase = anterior == null ? Fase.BORRADOR : anterior.phase();
        var creador = anterior == null ? actor.getName() : anterior.registradoPor();
        var version = anterior == null ? 1L : anterior.version() + 1;
        var alertas = new ArrayList<>(anterior == null ? List.<Alerta>of() : anterior.alertas());
        Datos datos = anterior == null ? null : anterior.payload();
        Evaluacion evaluacion = anterior == null ? null : new Evaluacion(anterior.semaforo(), anterior.motivos());
        var imagenes = new ArrayList<Imagen>();

        switch (cambio.action()) {
            case SAVE, APPROVE -> {
                if (!EDITABLES.contains(fase) || cambio.payload() == null) {
                    throw fallo(HttpStatus.CONFLICT, "Solo un registro abierto y con datos puede editarse.");
                }
                if (cambio.payload().bitacora() != null) {
                    throw fallo(HttpStatus.CONFLICT, "La bitácora se registra al finalizar la faena.");
                }
                datos = procesarEvidencias(id, cambio.payload(), actor.getName(), imagenes);
                evaluacion = evaluar(datos);
                fase = switch (evaluacion.semaforo()) {
                    case REQUIERE_REVISION -> Fase.BLOQUEADA;
                    case OBSERVADO -> Fase.BORRADOR;
                    case CUMPLE -> cambio.action() == Accion.APPROVE ? Fase.APROBADA : Fase.BORRADOR;
                };
                if (evaluacion.semaforo() != Semaforo.CUMPLE) {
                    agregarAlerta(alertas, cambio, "PRECHEQUEO", primeraRazon(evaluacion), ahora, actor);
                }
            }
            case START -> {
                exigir(fase, Fase.APROBADA);
                evaluacion = evaluar(datos);
                if (evaluacion.semaforo() == Semaforo.CUMPLE) {
                    fase = Fase.EN_CURSO;
                } else {
                    fase = Fase.BLOQUEADA;
                    agregarAlerta(alertas, cambio, "PRECHEQUEO", primeraRazon(evaluacion), ahora, actor);
                }
            }
            case CLOSE -> {
                exigir(fase, Fase.EN_CURSO);
                Bitacora solicitada = cambio.payload() == null ? null : cambio.payload().bitacora();
                if (!Reglas.bitacoraValida(solicitada)) {
                    throw fallo(HttpStatus.UNPROCESSABLE_ENTITY, "Completa la profundidad, tiempo, velocidades y origen de la bitácora.");
                }
                var bitacora = new Bitacora(
                    solicitada.profundidad(), solicitada.tiempoFondo(), solicitada.velocidadDescenso(),
                    solicitada.velocidadAscenso(), solicitada.origen(), solicitada.observaciones(),
                    solicitada.fecha() == null ? TextNode.valueOf(ahora.toString())
                        : TextNode.valueOf(instante(solicitada.fecha()).toString()),
                    datos.buzo(), actor.getName()
                );
                datos = datos.conBitacora(bitacora);
                fase = Fase.FINALIZADA;
                if (bitacora.velocidadDescenso() > 24.0) {
                    agregarAlerta(alertas, cambio, "DESCENSO", "Descenso superior a 24 m/min.", ahora, actor);
                }
                if (bitacora.velocidadAscenso() > 9.0) {
                    agregarAlerta(alertas, cambio, "ASCENSO", "Ascenso superior a 9 m/min.", ahora, actor);
                }
            }
            case REVIEW -> {
                boolean encontrada = false;
                for (int indice = 0; indice < alertas.size(); indice++) {
                    var alerta = alertas.get(indice);
                    boolean coincide = Reglas.vacio(cambio.alertaId())
                        ? List.of("ASCENSO", "DESCENSO").contains(alerta.tipo())
                        : alerta.id().equals(cambio.alertaId());
                    if (coincide) {
                        encontrada = true;
                        if (!alerta.revisada()) {
                            alertas.set(indice, alerta.revisar(actor.getName(), ahora));
                        }
                    }
                }
                if (!encontrada) {
                    throw fallo(HttpStatus.NOT_FOUND, "Alerta no encontrada.");
                }
            }
            case ARCHIVE -> {
                if (anterior == null) {
                    throw fallo(HttpStatus.NOT_FOUND, "Registro no encontrado.");
                }
                if (fase == Fase.EN_CURSO) {
                    throw fallo(HttpStatus.CONFLICT, "Finaliza la faena antes de archivar el registro.");
                }
                fase = Fase.ARCHIVADA;
            }
        }

        return new ResultadoCambio(new Registro(
            id, version, cambio.operationId(), evaluacion.semaforo(), fase, ahora, List.copyOf(alertas),
            evaluacion.motivos(), datos, creador, actor.getName()
        ), List.copyOf(imagenes));
    }

    private Evaluacion evaluar(Datos ficha) {
        var evaluacion = Reglas.evaluar(ficha);
        var catalogo = new ArrayList<String>();

        if (Reglas.vacio(ficha.buzoId()) || db.query("""
            SELECT edad, nombre FROM catalogo WHERE tipo = 'divers' AND id = ? AND archivado = FALSE
            """, (fila, indice) -> java.util.Objects.equals(ficha.edad(), fila.getObject("edad", Integer.class))
                && java.util.Objects.equals(ficha.buzo(), fila.getString("nombre")), ficha.buzoId()
        ).stream().noneMatch(Boolean::booleanValue)) {
            catalogo.add("La edad y el nombre deben corresponder a una ficha vigente del catálogo de buzos.");
        }
        if (Reglas.vacio(ficha.faenaId()) || db.query("""
            SELECT centro.nombre FROM catalogo faena
            JOIN catalogo centro ON centro.tipo = 'sites' AND centro.id = faena.centro_id AND centro.archivado = FALSE
            WHERE faena.tipo = 'operations' AND faena.id = ? AND faena.archivado = FALSE
            """, (fila, indice) -> java.util.Objects.equals(ficha.centro(), fila.getString("nombre")), ficha.faenaId()
        ).stream().noneMatch(Boolean::booleanValue)) {
            catalogo.add("La faena debe corresponder a un centro vigente del catálogo.");
        }

        if (catalogo.isEmpty()) {
            return evaluacion;
        }
        catalogo.addAll(evaluacion.motivos());
        return new Evaluacion(Semaforo.REQUIERE_REVISION, List.copyOf(catalogo));
    }

    private Datos procesarEvidencias(String id, Datos ficha, String actor, List<Imagen> nuevas) {
        var metadatos = new ArrayList<Evidencia>();
        var equipos = EnumSet.noneOf(Equipo.class);
        for (Evidencia evidencia : Reglas.noNulos(ficha.evidencias())) {
            if (evidencia.equipo() == null || !equipos.add(evidencia.equipo())) {
                throw fallo(HttpStatus.UNPROCESSABLE_ENTITY, "Envía una sola evidencia por equipo.");
            }
            var momento = instante(evidencia.capturadaEn());
            var anterior = buscarImagen(id, evidencia.equipo(), momento);
            if (!Reglas.vacio(evidencia.imagenBase64())) {
                var bytes = imagenValida(evidencia.imagenBase64());
                if (anterior.isPresent()) {
                    if (!MessageDigest.isEqual(bytes, anterior.get().bytes())) {
                        throw fallo(HttpStatus.CONFLICT, "La evidencia existente requiere una nueva fecha de captura para reemplazarla.");
                    }
                } else {
                    nuevas.add(new Imagen(evidencia.equipo(), momento, actor, mime(bytes), bytes));
                }
            } else if (anterior.isEmpty()) {
                continue;
            }
            metadatos.add(new Evidencia(evidencia.id(), evidencia.equipo(), TextNode.valueOf(momento.toString()),
                anterior.map(Imagen::responsable).orElse(actor),
                evidencia.estado(), evidencia.observaciones(), null));
        }
        return ficha.conEvidencias(List.copyOf(metadatos));
    }

    private Optional<Registro> buscar(String id, boolean bloquear, Authentication actor) {
        return db.query("SELECT documento FROM registros WHERE id = ?" + (bloquear ? " FOR UPDATE" : ""),
            (fila, indice) -> leer(fila.getString("documento"), Registro.class), id
        ).stream().findFirst().map(registro -> {
            if (!visible(registro, actor)) {
                throw fallo(HttpStatus.NOT_FOUND, "Registro no encontrado.");
            }
            return registro;
        });
    }

    private Optional<Imagen> buscarImagen(String id, Equipo equipo, Instant captura) {
        return db.query("SELECT responsable, tipo, imagen FROM evidencias WHERE registro_id = ? AND equipo = ? AND capturada = ?",
            (fila, indice) -> new Imagen(equipo, captura, fila.getString("responsable"), fila.getString("tipo"), fila.getBytes("imagen")),
            id, equipo.name(), captura.toString()
        ).stream().findFirst();
    }

    private boolean visible(Registro registro, Authentication actor) {
        return !tieneRol(actor, "BUZO") || actor.getName().equals(registro.registradoPor());
    }

    private void asegurarPermiso(Accion accion, Authentication actor) {
        boolean permitido = switch (accion) {
            case SAVE -> tieneRol(actor, "BUZO") || tieneRol(actor, "SUPERVISOR");
            case APPROVE, START, CLOSE -> tieneRol(actor, "SUPERVISOR");
            case REVIEW, ARCHIVE -> tieneRol(actor, "JEFE");
        };
        if (!permitido) {
            throw fallo(HttpStatus.FORBIDDEN, "El perfil no permite esta acción.");
        }
    }

    static boolean tieneRol(Authentication actor, String rol) {
        return actor.getAuthorities().stream().anyMatch(permiso -> permiso.getAuthority().equals("ROLE_" + rol));
    }

    private void exigir(Fase actual, Fase requerida) {
        if (actual != requerida) {
            throw fallo(HttpStatus.CONFLICT, "La acción exige la fase " + requerida + ".");
        }
    }

    private String primeraRazon(Evaluacion evaluacion) {
        return evaluacion.motivos().isEmpty() ? "Revisión de prechequeo." : String.join(" ", evaluacion.motivos());
    }

    private void agregarAlerta(List<Alerta> alertas, Cambio cambio, String tipo, String motivo, Instant ahora, Authentication actor) {
        alertas.add(new Alerta(cambio.operationId() + "-" + tipo, tipo, motivo, ahora, actor.getName(), false, null, null));
    }

    private byte[] imagenValida(String base64) {
        if (base64.length() > ((MAX_BYTES_FOTO + 2) / 3) * 4) {
            throw fallo(HttpStatus.PAYLOAD_TOO_LARGE, "Cada evidencia puede ocupar hasta 5 MB.");
        }
        byte[] bytes;
        try {
            int separador = base64.startsWith("data:") ? base64.indexOf(',') : -1;
            bytes = Base64.getDecoder().decode(base64.substring(separador + 1));
        } catch (IllegalArgumentException ex) {
            throw fallo(HttpStatus.UNPROCESSABLE_ENTITY, "La evidencia no contiene Base64 válido.");
        }
        if (bytes.length > MAX_BYTES_FOTO) {
            throw fallo(HttpStatus.PAYLOAD_TOO_LARGE, "Cada evidencia puede ocupar hasta 5 MB.");
        }
        validarContenidoImagen(bytes);
        return bytes;
    }

    private void validarContenidoImagen(byte[] bytes) {
        try (var entrada = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            var lectores = ImageIO.getImageReaders(entrada);
            if (lectores.hasNext()) {
                var lector = lectores.next();
                try {
                    lector.setInput(entrada, true, true);
                    if ((long) lector.getWidth(0) * lector.getHeight(0) <= MAX_PIXELES_FOTO && lector.read(0) != null) {
                        return;
                    }
                } finally {
                    lector.dispose();
                }
            }
        } catch (IOException | RuntimeException ex) {
            throw fallo(HttpStatus.UNPROCESSABLE_ENTITY, "El archivo de evidencia no contiene una imagen legible.");
        }
        throw fallo(HttpStatus.UNPROCESSABLE_ENTITY, "Usa una imagen JPEG o PNG legible de hasta 16 megapíxeles.");
    }

    private String mime(byte[] bytes) {
        if (bytes.length >= 4 && bytes[0] == (byte) 0xff && bytes[1] == (byte) 0xd8 && bytes[2] == (byte) 0xff
            && bytes[bytes.length - 2] == (byte) 0xff && bytes[bytes.length - 1] == (byte) 0xd9) {
            return "image/jpeg";
        }
        if (bytes.length >= 24 && bytes[0] == (byte) 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G'
            && bytes[4] == 13 && bytes[5] == 10 && bytes[6] == 26 && bytes[7] == 10) {
            return "image/png";
        }
        throw fallo(HttpStatus.UNPROCESSABLE_ENTITY, "La evidencia debe ser una imagen JPEG o PNG.");
    }

    private Instant instante(JsonNode nodo) {
        try {
            if (nodo == null) {
                throw new DateTimeException("Fecha ausente");
            }
            if (nodo.isIntegralNumber() && nodo.canConvertToLong()) {
                return Instant.ofEpochMilli(nodo.longValue());
            }
            return Instant.parse(nodo.asText());
        } catch (DateTimeException ex) {
            throw fallo(HttpStatus.UNPROCESSABLE_ENTITY, "Usa una fecha ISO 8601 o milisegundos de época.");
        }
    }

    private String huella(String id, Cambio cambio) {
        try (var salida = new DigestOutputStream(OutputStream.nullOutputStream(), MessageDigest.getInstance("SHA-256"))) {
            salida.write((id + "|").getBytes(StandardCharsets.UTF_8));
            json.writeValue(salida, cambio);
            return HexFormat.of().formatHex(salida.getMessageDigest().digest());
        } catch (IOException | NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private <T> T leer(String contenido, Class<T> tipo) {
        try {
            return json.readValue(contenido, tipo);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("No se pudo recuperar el registro.", ex);
        }
    }

    private String escribir(Object valor) {
        try {
            return json.writeValueAsString(valor);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("No se pudo guardar el registro.", ex);
        }
    }

    static ResponseStatusException fallo(HttpStatus status, String razon) {
        return new ResponseStatusException(status, razon);
    }

    record Imagen(Equipo equipo, Instant capturada, String responsable, String tipo, byte[] bytes) {}
    private record ResultadoCambio(Registro registro, List<Imagen> imagenes) {}
}
