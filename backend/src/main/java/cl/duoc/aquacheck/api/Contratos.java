package cl.duoc.aquacheck.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

final class Contratos {
    private Contratos() {}

    enum Accion { SAVE, APPROVE, START, CLOSE, REVIEW, ARCHIVE }
    enum Fase { BORRADOR, BLOQUEADA, APROBADA, EN_CURSO, FINALIZADA, ARCHIVADA }
    enum Semaforo { CUMPLE, OBSERVADO, REQUIERE_REVISION }
    enum Equipo { AIRE, FILTROS, ALETAS, CENSUS }
    enum Estado { PENDIENTE, CUMPLE, NO_CUMPLE, NO_APLICA, OBSERVADO }

    record Cambio(
        @NotBlank @Size(max = 128) String operationId,
        @NotNull @PositiveOrZero Long version,
        @NotNull Accion action,
        @Valid Datos payload,
        @Size(max = 160) String alertaId
    ) {}

    record Datos(
        @Size(max = 128) String faenaId,
        @Size(max = 160) String centro,
        @Size(max = 160) String buzo,
        @Size(max = 128) String buzoId,
        @Size(max = 160) String supervisor,
        @Size(max = 64) String fecha,
        @Size(max = 9) List<Estado> estados,
        @Size(max = 3000) String observaciones,
        Integer edad,
        Double imc,
        Boolean examenVigente,
        Integer puntajeCalbuco,
        Boolean testEsfuerzoVigente,
        Boolean encuestaRespondida,
        Integer sistolica,
        Integer diastolica,
        Integer saturacion,
        Double temperatura,
        Integer frecuenciaCardiaca,
        Integer glicemia,
        @Size(max = 3) List<@Size(max = 160) String> alertasEncuesta,
        @Size(max = 4) List<@Valid Evidencia> evidencias,
        @Valid Bitacora bitacora,
        @Size(max = 16) String rangoProfundidad,
        @Size(max = 128) String emergenciaId,
        Boolean emergenciaListo,
        Boolean puertoCerrado,
        @Size(max = 32) String puertoOrigen
    ) {
        Datos conEvidencias(List<Evidencia> nuevas) {
            return new Datos(faenaId, centro, buzo, buzoId, supervisor, fecha, estados, observaciones,
                edad, imc, examenVigente, puntajeCalbuco, testEsfuerzoVigente, encuestaRespondida,
                sistolica, diastolica, saturacion, temperatura, frecuenciaCardiaca, glicemia,
                alertasEncuesta, nuevas, bitacora,
                rangoProfundidad, emergenciaId, emergenciaListo, puertoCerrado, puertoOrigen);
        }

        Datos conBitacora(Bitacora nueva) {
            return new Datos(faenaId, centro, buzo, buzoId, supervisor, fecha, estados, observaciones,
                edad, imc, examenVigente, puntajeCalbuco, testEsfuerzoVigente, encuestaRespondida,
                sistolica, diastolica, saturacion, temperatura, frecuenciaCardiaca, glicemia,
                alertasEncuesta, evidencias, nueva,
                rangoProfundidad, emergenciaId, emergenciaListo, puertoCerrado, puertoOrigen);
        }
    }

    record Evidencia(
        @Size(max = 128) String id,
        @NotNull Equipo equipo,
        @NotNull JsonNode capturadaEn,
        @Size(max = 160) String responsable,
        Estado estado,
        @Size(max = 3000) String observaciones,
        @JsonInclude(JsonInclude.Include.NON_NULL) String imagenBase64
    ) {
        Evidencia sinImagen() {
            return new Evidencia(id, equipo, capturadaEn, responsable, estado, observaciones, null);
        }
    }

    record Bitacora(
        Double profundidad,
        Integer tiempoFondo,
        Double velocidadDescenso,
        Double velocidadAscenso,
        @Size(max = 50) String origen,
        @Size(max = 3000) String observaciones,
        JsonNode fecha,
        @Size(max = 160) String buzo,
        @Size(max = 160) String responsable
    ) {}

    record Evaluacion(Semaforo semaforo, List<String> motivos) {}

    record Alerta(
        String id, String tipo, String motivo, Instant fecha, String responsable,
        boolean revisada, String revisadaPor, Instant revisadaEn
    ) {
        Alerta revisar(String revisor, Instant momento) {
            return new Alerta(id, tipo, motivo, fecha, responsable, true, revisor, momento);
        }
    }

    record Registro(
        String id, long version, String operationId, Semaforo semaforo, Fase phase, Instant updatedAt,
        List<Alerta> alertas, List<String> motivos, Datos payload, String registradoPor, String actualizadoPor
    ) {}

    record EntradaCatalogo(
        String id, @NotBlank @Size(max = 160) String nombre, @Size(max = 128) String centroId,
        Integer edad, @Size(max = 240) String detalle
    ) {}
}
