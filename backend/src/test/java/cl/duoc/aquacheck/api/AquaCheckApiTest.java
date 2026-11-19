package cl.duoc.aquacheck.api;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:ea4-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class AquaCheckApiTest {
    private static final String BASE = "/api/v1";
    private static final String PIN_DEMO = "1234";

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Test
    void documentaLaApiYProtegeElCatalogoPorPerfil() throws Exception {
        mvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.info.title").value("AquaCheck API"))
            .andExpect(jsonPath("$.paths['/api/v1/records/{id}'].put").exists());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get(BASE + "/operations")).andExpect(status().isUnauthorized());
        mvc.perform(get(BASE + "/operations").with(httpBasic("buzo", PIN_DEMO)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].id", containsInAnyOrder("fc-101", "fq-202", "fch-303")));
        var id = "centro-" + UUID.randomUUID();
        var centro = json.createObjectNode().put("nombre", "Centro de pruebas");
        mvc.perform(put(BASE + "/sites/" + id).with(httpBasic("supervisor", PIN_DEMO))
                .contentType(MediaType.APPLICATION_JSON).content(centro.toString()))
            .andExpect(status().isForbidden());
        mvc.perform(put(BASE + "/sites/" + id).with(httpBasic("jefe", PIN_DEMO))
                .contentType(MediaType.APPLICATION_JSON).content(centro.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id));
        mvc.perform(delete(BASE + "/sites/" + id).with(httpBasic("jefe", PIN_DEMO)))
            .andExpect(status().isNoContent());
        mvc.perform(get(BASE + "/sites/" + id).with(httpBasic("buzo", PIN_DEMO)))
            .andExpect(status().isNotFound());
    }

    @Test
    void registraFotosAutorizaSinDuplicarYTrazaAlertasHastaElArchivo() throws Exception {
        var id = UUID.randomUUID().toString();
        var ficha = ficha("bz-01", "Alicia Rojas", 34);
        var borrador = cambio("SAVE", 0, ficha);
        enviar(id, "buzo", borrador)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.phase").value("BORRADOR"))
            .andExpect(jsonPath("$.version").value(1))
            .andExpect(jsonPath("$.payload.evidencias[0].imagenBase64").doesNotExist());
        enviar(id, "buzo", borrador)
            .andExpect(status().isOk()).andExpect(jsonPath("$.version").value(1));
        enviar(id, "supervisor", cambio("APPROVE", 0, ficha))
            .andExpect(status().isConflict());
        enviar(id, "buzo", cambio("APPROVE", 1, ficha))
            .andExpect(status().isForbidden());
        enviar(id, "supervisor", cambio("APPROVE", 1, ficha))
            .andExpect(status().isOk()).andExpect(jsonPath("$.phase").value("APROBADA"));
        mvc.perform(get(BASE + "/records/" + id + "/evidence/FILTROS").with(httpBasic("jefe", PIN_DEMO)))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.IMAGE_PNG))
            .andExpect(content().bytes(foto()));

        enviar(id, "supervisor", cambio("START", 2, null))
            .andExpect(status().isOk()).andExpect(jsonPath("$.phase").value("EN_CURSO"));
        var mediciones = json.createObjectNode();
        var bitacora = mediciones.putObject("bitacora");
        bitacora.put("profundidad", 18.5).put("tiempoFondo", 25)
            .put("velocidadDescenso", 25.0).put("velocidadAscenso", 10.0).put("origen", "CENSUS");
        enviar(id, "supervisor", cambio("CLOSE", 3, mediciones))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.phase").value("FINALIZADA"))
            .andExpect(jsonPath("$.alertas[*].tipo", containsInAnyOrder("DESCENSO", "ASCENSO")))
            .andExpect(jsonPath("$.payload.bitacora.buzo").value("Alicia Rojas"));
        enviar(id, "supervisor", cambio("REVIEW", 4, null)).andExpect(status().isForbidden());
        enviar(id, "jefe", cambio("REVIEW", 4, null))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.alertas[?(@.revisada == true)]", hasSize(2)))
            .andExpect(jsonPath("$.alertas[0].revisadaPor").value("jefe"));
        mvc.perform(delete(BASE + "/records/" + id).with(httpBasic("jefe", PIN_DEMO))
                .param("operationId", UUID.randomUUID().toString()).param("version", "5"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.phase").value("ARCHIVADA"))
            .andExpect(jsonPath("$.alertas", hasSize(2)));
    }

    @Test
    void impideAprobarSiHayFallaCriticaSiFaltaFotoOSiLaEdadNoCoincide() throws Exception {
        var critica = ficha("bz-02", "Martín Soto", 48);
        critica.withArray("estados").set(2, json.getNodeFactory().textNode("NO_CUMPLE"));
        critica.withArray("evidencias").remove(0);
        enviar(UUID.randomUUID().toString(), "supervisor", cambio("APPROVE", 0, critica))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.phase").value("BLOQUEADA"))
            .andExpect(jsonPath("$.semaforo").value("REQUIERE_REVISION"))
            .andExpect(jsonPath("$.motivos", hasSize(3)));

        var edadAlterada = ficha("bz-02", "Martín Soto", 34);
        enviar(UUID.randomUUID().toString(), "supervisor", cambio("APPROVE", 0, edadAlterada))
            .andExpect(status().isOk()).andExpect(jsonPath("$.phase").value("BLOQUEADA"))
            .andExpect(jsonPath("$.motivos[0]").value("La edad y el nombre deben corresponder a una ficha vigente del catálogo de buzos."));

        var amarilla = ficha("bz-01", "Alicia Rojas", 34);
        amarilla.withArray("estados").set(5, json.getNodeFactory().textNode("OBSERVADO"));
        enviar(UUID.randomUUID().toString(), "supervisor", cambio("APPROVE", 0, amarilla))
            .andExpect(status().isOk()).andExpect(jsonPath("$.phase").value("BORRADOR"))
            .andExpect(jsonPath("$.semaforo").value("OBSERVADO"));
    }

    private ResultActions enviar(String id, String rol, ObjectNode datos) throws Exception {
        return mvc.perform(put(BASE + "/records/" + id).with(httpBasic(rol, PIN_DEMO))
            .contentType(MediaType.APPLICATION_JSON).content(datos.toString()));
    }

    private ObjectNode cambio(String accion, int version, ObjectNode ficha) {
        var cambio = json.createObjectNode().put("operationId", UUID.randomUUID().toString())
            .put("version", version).put("action", accion);
        if (ficha != null) cambio.set("payload", ficha);
        return cambio;
    }

    private ObjectNode ficha(String id, String nombre, int edad) throws Exception {
        var ahora = Instant.now().toString();
        var resultado = json.createObjectNode().put("faenaId", "fc-101").put("centro", "Centro Calbuco")
            .put("buzo", nombre).put("buzoId", id).put("supervisor", "Supervisor simulado")
            .put("fecha", ahora).put("edad", edad).put("imc", 22.5).put("examenVigente", true)
            .put("puntajeCalbuco", 83).put("testEsfuerzoVigente", false).put("encuestaRespondida", true)
            .put("sistolica", 120).put("diastolica", 80).put("saturacion", 98).put("temperatura", 36.5)
            .put("frecuenciaCardiaca", 75).put("glicemia", 95);
        var estados = resultado.putArray("estados");
        for (var indice = 0; indice < 9; indice++) estados.add("CUMPLE");
        var evidencias = resultado.putArray("evidencias");
        var base64 = Base64.getEncoder().encodeToString(foto());
        for (var equipo : List.of("AIRE", "FILTROS", "ALETAS", "CENSUS")) {
            evidencias.addObject().put("equipo", equipo).put("estado", "CUMPLE")
                .put("capturadaEn", ahora).put("imagenBase64", base64);
        }
        return resultado;
    }

    private byte[] foto() throws Exception {
        var imagen = new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB);
        imagen.setRGB(4, 4, 0x1166aa);
        try (var salida = new ByteArrayOutputStream()) {
            ImageIO.write(imagen, "png", salida);
            return salida.toByteArray();
        }
    }
}
