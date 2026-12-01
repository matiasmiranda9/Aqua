# Evaluación Final Transversal (EFT) · AquaCheck Buceo

Autor: Matías Miranda. Todo es simulación académica con datos ficticios.

## Qué se agregó sobre la EA4

| Requisito | Dónde está | Cómo se ve |
| --- | --- | --- |
| Rangos de profundidad (1-10, 11-20, 21-30, 31-40 m) | `domain/ReglasEFT.kt` (`RangoProfundidad`), formulario *Nuevo prechequeo* | Chips de selección; sin rango la faena queda bloqueada |
| Foto obligatoria de la maleta de aire sobre 20 m | `Reglas.kt` | Mensaje específico y no se puede cerrar la faena |
| Buzo de emergencia distinto, disponible y con equipo listo | `Reglas.kt`, formulario | Debe ser otro buzo del catálogo y marcarse "equipo listo" |
| Descanso de 24 h | `Descanso` + `SyncDao.ultimaInmersion` | Se calcula con la última bitácora del buzo; muestra horas restantes |
| Capitanía de Puerto cerrada | `PuertoCapitania.sugerir` | El clima sugiere el estado; el supervisor puede cambiarlo; cerrado = bloqueada |
| Ficha del buzo y elegibilidad | `FichaBuzo`, `Elegibilidad`, `CatalogoScreen` | Puntaje, habilitación, centros, documentos e historial; asignación bloqueada con motivo |
| Resultados visibles | `Enums.kt` | Aprobada para revisión / Observada / Bloqueada |
| Informe PDF por faena | `report/InformePdf.kt`, `DetalleScreen` | Botones *Descargar PDF* y *Compartir* |
| Backend espejo | `backend/.../Reglas.java`, `Contratos.java` | Valida rango, emergencia y puerto (si el dato llega) |
| Base de datos | `Migraciones.kt` (3→4) | Agrega 6 columnas sin perder datos |

## Reglas de negocio (resumen)

- Elegible: tiene puntaje de escuela, está habilitado y está asociado al centro de la faena.
- Descanso: no puede bucear si pasaron menos de 24 h desde su última inmersión registrada.
- Puerto: ráfagas ≥ 50 km/h o códigos de tormenta 95/96/99 sugieren "cerrado".
- Más de 20 m: la foto de la maleta de aire es obligatoria.
- Emergencia: otro buzo distinto del principal y con equipo listo.
- Cualquier bloqueo ⇒ resultado "Bloqueada" y no se puede cerrar la faena.

## Guion de demostración

1. **Verde:** Alicia Rojas + Calbuco, rango 11-20 m, emergencia Martín Soto (listo), todo Cumple, 4 fotos.
2. **Buzo no elegible:** en *Buzos* aparece Daniela Lagos "No habilitada" con el motivo; se puede "Registrar faena bloqueada".
3. **Fuera del centro:** Martín Soto en Quemchi ⇒ no está asociado.
4. **Puerto cerrado:** marcar "Puerto cerrado" ⇒ Bloqueada.
5. **Sobre 20 m:** rango 21-30 sin foto de maleta ⇒ mensaje de evidencia obligatoria.
6. **Descanso:** registrar bitácora de un buzo y crear otro prechequeo con él ⇒ muestra horas restantes.
7. **PDF:** abrir el detalle y pulsar *Descargar PDF* o *Compartir*.

## Pruebas

```
./gradlew :app:testDebugUnitTest
mvn -f backend/pom.xml test
```

`ReglasEftTest` y `NuevoViewModelTest` cubren las reglas nuevas.

## Limitaciones honestas

- El estado del puerto es una simulación derivada del clima; no consulta a la Capitanía real.
- Los documentos del buzo son textos ficticios, no archivos.
- Si instalas sobre una versión anterior, la base migra sola de la versión 3 a la 4.
