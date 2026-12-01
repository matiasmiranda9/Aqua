package cl.duoc.aquacheck.api;

import static cl.duoc.aquacheck.api.Contratos.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class Reglas {
    private static final List<String> EQUIPOS = List.of(
        "Máscara facial con comunicaciones",
        "Umbilical",
        "Compresor y filtros",
        "Dispositivo de control Census",
        "Buzo de emergencia",
        "AST planificado",
        "Condiciones del entorno",
        "Maleta de suministro de aire",
        "Aletas"
    );
    private static final Set<Integer> CRITICOS = Set.of(0, 1, 2, 3, 4, 7, 8);
    private static final Map<Equipo, Integer> FOTO_DE_ITEM = Map.of(
        Equipo.AIRE, 7, Equipo.FILTROS, 2, Equipo.ALETAS, 8, Equipo.CENSUS, 3
    );
    private static final Set<String> RANGOS = Set.of("R1_10", "R11_20", "R21_30", "R31_40");
    private static final String ENCUESTA_DESCANSO = "¿Durmió menos de 6 horas?";

    private Reglas() {}

    static Evaluacion evaluar(Datos ficha) {
        var criticos = new ArrayList<String>();
        var observados = new ArrayList<String>();

        if (vacio(ficha.faenaId()) || vacio(ficha.centro()) || vacio(ficha.buzo()) || vacio(ficha.buzoId())) {
            criticos.add("Identifica la faena, el centro y el buzo.");
        }
        if (!entre(ficha.edad(), 18, 75)) {
            criticos.add("La edad falta o está fuera del rango de la simulación.");
        } else if (ficha.edad() > 45 && !Boolean.TRUE.equals(ficha.testEsfuerzoVigente())) {
            criticos.add("El buzo mayor de 45 años requiere test de esfuerzo vigente.");
        }
        if (!entre(ficha.imc(), 18.5, Math.nextDown(30.0))) {
            criticos.add("El IMC falta o está fuera del rango de la simulación.");
        }
        if (!Boolean.TRUE.equals(ficha.examenVigente())) {
            criticos.add("Falta un examen preocupacional vigente.");
        }
        if (!entre(ficha.puntajeCalbuco(), 70, 100)) {
            criticos.add("El puntaje de la Escuela de Calbuco falta o está fuera del rango.");
        }
        if (!vitalesValidos(ficha)) {
            criticos.add("Los parámetros de salud faltan o están fuera del rango de la simulación.");
        }
        if (!Boolean.TRUE.equals(ficha.encuestaRespondida())) {
            criticos.add("Falta responder la encuesta preventiva.");
        }
        for (String respuesta : noNulos(ficha.alertasEncuesta())) {
            if (ENCUESTA_DESCANSO.equals(respuesta)) {
                observados.add(respuesta);
            } else {
                criticos.add("Revisar condición declarada en la encuesta: " + respuesta);
            }
        }

        // Reglas EFT: solo se validan si el cliente informa el dato (null = cliente antiguo).
        if (ficha.rangoProfundidad() != null && !RANGOS.contains(ficha.rangoProfundidad())) {
            criticos.add("Debe elegir un rango de profundidad válido.");
        }
        if (ficha.emergenciaId() != null || ficha.emergenciaListo() != null) {
            if (vacio(ficha.emergenciaId())) {
                criticos.add("Debe designar un buzo de emergencia.");
            } else if (ficha.emergenciaId().equals(ficha.buzoId())) {
                criticos.add("El buzo de emergencia debe ser distinto del buzo principal.");
            } else if (!Boolean.TRUE.equals(ficha.emergenciaListo())) {
                criticos.add("El buzo de emergencia debe estar disponible y con su equipo listo.");
            }
        }
        if (Boolean.TRUE.equals(ficha.puertoCerrado())) {
            criticos.add("Capitanía de Puerto cerrada: no se puede zarpar.");
        }

        var estados = ficha.estados() == null ? Collections.<Estado>emptyList() : ficha.estados();
        for (int indice = 0; indice < EQUIPOS.size(); indice++) {
            Estado estado = indice < estados.size() ? estados.get(indice) : Estado.PENDIENTE;
            if (estado == Estado.CUMPLE) {
                continue;
            }
            if (CRITICOS.contains(indice)) {
                criticos.add(EQUIPOS.get(indice) + " requiere estado Cumple.");
            } else if (estado != Estado.NO_APLICA) {
                observados.add(EQUIPOS.get(indice) + " requiere revisión.");
            }
        }

        var fotos = new EnumMap<Equipo, Evidencia>(Equipo.class);
        noNulos(ficha.evidencias()).forEach(evidencia -> fotos.put(evidencia.equipo(), evidencia));
        for (Equipo equipo : Equipo.values()) {
            var evidencia = fotos.get(equipo);
            var nombre = EQUIPOS.get(FOTO_DE_ITEM.get(equipo));
            if (evidencia == null) {
                criticos.add("Falta evidencia de " + nombre + ".");
            } else if (evidencia.estado() != Estado.CUMPLE) {
                criticos.add("La evidencia de " + nombre + " requiere estado Cumple.");
            }
        }

        if (!criticos.isEmpty()) {
            criticos.addAll(observados);
            return new Evaluacion(Semaforo.REQUIERE_REVISION, List.copyOf(criticos));
        }
        if (!observados.isEmpty()) {
            return new Evaluacion(Semaforo.OBSERVADO, List.copyOf(observados));
        }
        return new Evaluacion(Semaforo.CUMPLE, List.of());
    }

    static boolean bitacoraValida(Bitacora bitacora) {
        return bitacora != null
            && entre(bitacora.profundidad(), Math.nextUp(0.0), Double.MAX_VALUE)
            && entre(bitacora.tiempoFondo(), 1, Integer.MAX_VALUE)
            && entre(bitacora.velocidadDescenso(), 0, Double.MAX_VALUE)
            && entre(bitacora.velocidadAscenso(), 0, Double.MAX_VALUE)
            && bitacora.origen() != null
            && Set.of("SIMULACION", "CENSUS").contains(bitacora.origen());
    }

    static boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

    static <T> List<T> noNulos(List<T> valores) {
        if (valores == null) {
            return List.of();
        }
        return valores.stream().filter(java.util.Objects::nonNull).toList();
    }

    private static boolean vitalesValidos(Datos ficha) {
        return entre(ficha.sistolica(), 90, 139)
            && entre(ficha.diastolica(), 60, 89)
            && entre(ficha.saturacion(), 95, 100)
            && entre(ficha.temperatura(), 35.0, 37.5)
            && entre(ficha.frecuenciaCardiaca(), 50, 100)
            && entre(ficha.glicemia(), 70, 140);
    }

    private static boolean entre(Number numero, double minimo, double maximo) {
        return numero != null && Double.isFinite(numero.doubleValue())
            && numero.doubleValue() >= minimo && numero.doubleValue() <= maximo;
    }
}
