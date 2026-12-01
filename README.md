# AquaCheck Buceo

App Android para revisar que un buzo y sus equipos estén en condiciones antes de una faena de buceo en un centro de cultivo de AquaChile. Es un proyecto académico de Duoc UC (DSY1105, Evaluación Parcial 4) y todos los datos son inventados.

**Autor:** Matías Miranda

## ¿Qué problema resuelve?

Antes de zarpar, el supervisor tiene que revisar al buzo y los equipos críticos. Si eso se hace en papel, es fácil olvidar algo y no queda evidencia de lo que se revisó.

AquaCheck lo hace desde el teléfono:

- Muestra un **semáforo** (verde, amarillo o rojo) según la edad, el IMC, los exámenes, la encuesta y el estado de los equipos.
- Si hay un problema grave, **bloquea la faena** y explica el motivo.
- Pide **fotos** de los equipos importantes: maleta de aire, filtros del compresor, aletas y Census.
- Guarda la **bitácora** después de bucear y avisa al jefe de centro si el descenso o el ascenso fueron demasiado rápidos.
- Aplica reglas de **profundidad, buzo de emergencia, descanso de 24 horas y Capitanía de Puerto**.
- Genera un **informe PDF** por faena.
- Incluye información del **clima de Calbuco**, con fines informativos.
- Funciona **sin internet** y sincroniza cuando vuelve la conexión.

> El semáforo es solo para el ejercicio. No reemplaza a un supervisor ni a personal médico.

## ¿Cómo está hecho?

```text
App Android  →  Servidor Spring Boot  →  Base de datos H2
     │
     └──────→  Open-Meteo (clima de Calbuco, solo informativo)
```

- **App:** Kotlin, Jetpack Compose y MVVM. Guarda los datos en el teléfono con Room y DataStore, y los envía al servidor con Retrofit. WorkManager reintenta la sincronización cuando hay internet.
- **Servidor:** Java 17 y Spring Boot. Valida las reglas del semáforo y controla qué puede hacer cada rol.
- **Clima:** consulta Open-Meteo para mostrar información meteorológica.
- **Documentación de la API:** Swagger.

## Gestión de usuarios y permisos

La aplicación contempla distintos cargos, con opciones disponibles según las responsabilidades de cada usuario.

- **Buzo:** registra prechequeos y adjunta fotografías.
- **Supervisor:** revisa registros, aprueba y gestiona las faenas,