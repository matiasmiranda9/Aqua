# AquaCheck Buceo

<img src="docs/diseno/logo.png" alt="Logotipo AquaCheck" width="120" />

AquaCheck registra los controles de una faena de buceo simulada, desde la selección del centro y del buzo hasta la bitácora post-inmersión. El proyecto usa datos ficticios y criterios académicos. Cualquier decisión sobre una inmersión real corresponde a los profesionales y autoridades responsables.

## Qué permite hacer

- Consultar faenas, fichas de buzos y el historial por centro, persona o estado.
- Evaluar el prechequeo mediante semáforo, checklist y alertas con motivos explícitos.
- Capturar fotografías de la maleta de suministro de aire, los filtros del compresor, las aletas y el dispositivo Census. Las evidencias se asocian a la inspección y se pueden comparar con una referencia cuando existe.
- Registrar la bitácora con profundidad, tiempo de fondo y velocidades reportadas. El jefe de centro puede revisar los avisos derivados de la bitácora.
- Consultar el panel de actividad, los estados de persistencia y la meteorología contextual de centros ficticios.

## Arquitectura

```mermaid
flowchart LR
    UI[Jetpack Compose y Material 3] --> VM[ViewModel]
    VM --> Repo[Repositorios Android]
    Repo --> Room[(Room)]
    Repo --> DS[(DataStore)]
    Room --> Worker[WorkManager]
    Worker --> REST[Retrofit]
    REST --> Boot[Spring Boot]
    Boot --> BD[(Base de datos)]
    Boot --> Swagger[Swagger UI y OpenAPI]
    Repo --> Meteo[API meteorológica pública vía Retrofit]
```

| Componente | Ubicación |
| --- | --- |
| App Android, lógica Kotlin y pantallas Compose | `app/` |
| Microservicio Spring Boot y pruebas de API | `backend/` |
| Guía de ejecución, pruebas, firma y demostración | [Guía EA4](docs/EA4.md) |
| Fotografías sintéticas para probar adjuntos y comparación | [Equipos de muestra](docs/ejemplos-ea4) |
| Material de las primeras iteraciones | [Diseño](docs/diseno) · [Evidencias de clases](docs/evidencias) |

## Inicio rápido

1. Inicia Spring Boot desde `backend/` y abre Swagger UI en tu equipo. [Comandos de la guía EA4](docs/EA4.md#ejecutar-el-microservicio)
2. Abre la raíz del proyecto en Android Studio, completa la instalación del SDK y selecciona la configuración `app`.
3. Para probar la sincronización desde un teléfono, configura la URL del equipo que ejecuta Spring Boot y conecta ambos dispositivos a la misma red. En el emulador de Android Studio, el alias para el equipo anfitrión es `10.0.2.2`.
4. Abre AquaCheck con un perfil de demostración y selecciona una faena y un buzo ficticios. [Guion de demostración EA4](docs/EA4.md#guion-de-demostración)

## Equipo y planificación

Matías Miranda figura como integrante en las evidencias históricas. El tablero conserva el seguimiento de las tareas del proyecto. [AquaCheck Buceo en Trello](https://trello.com/b/QaraBhPO/aquacheck-buceo)
