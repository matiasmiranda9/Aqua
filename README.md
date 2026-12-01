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
- Aplica reglas de **profundidad, buzo de emergencia, descanso de 24 h y Capitanía de Puerto**, y genera un **informe PDF** por faena.
- Funciona **sin internet** y sincroniza cuando vuelve la conexión.

> El semáforo es solo para el ejercicio. No reemplaza a un supervisor ni a personal médico.

## ¿Cómo está hecho?

```
App Android  →  Servidor Spring Boot  →  Base de datos H2
     │
     └──────→  Open-Meteo (clima de Calbuco, solo informativo)
```

- **App:** Kotlin, Jetpack Compose y MVVM. Guarda los datos en el teléfono con Room y DataStore, y los envía al servidor con Retrofit. WorkManager reintenta la sincronización cuando hay internet.
- **Servidor:** Java 17 y Spring Boot. Valida las mismas reglas del semáforo y controla qué puede hacer cada rol.
- **Documentación de la API:** Swagger.

## Cómo probarlo

### 1. Levantar el servidor

Necesitas Java 17 o superior y Maven.

```bash
cd backend
mvn spring-boot:run
```

Cuando termine de arrancar, abre **Swagger** en http://localhost:8080/swagger-ui/index.html.
Para probar, pulsa *Authorize* e ingresa con el usuario `supervisor` y el código `1234`.

### 2. Instalar la app en el teléfono

1. Activa la depuración USB en el teléfono y conéctalo al computador.
2. Instala la APK:
   ```bash
   adb install -r app-release.apk
   ```
3. Conecta el teléfono con el servidor:
   ```bash
   adb reverse tcp:8080 tcp:8080
   ```
4. Abre la app e ingresa como `supervisor` con el código `1234`.

También puedes abrir el proyecto en Android Studio y ejecutarlo en un emulador.

### Usuarios de prueba

| Usuario | Qué puede hacer |
| --- | --- |
| `buzo` | Registrar un prechequeo y adjuntar fotos. |
| `supervisor` | Registrar, aprobar, iniciar la faena y llenar la bitácora. |
| `jefe` | Consultar registros y revisar las alertas. |

El código de los tres es `1234`. Son datos de práctica.

## Endpoints principales

| Ruta | Para qué sirve |
| --- | --- |
| `GET /api/v1/health` | Ver si el servidor está funcionando. |
| `GET /api/v1/sites`, `/operations`, `/divers`, `/equipment` | Listar centros, faenas, buzos y equipos. |
| `GET /api/v1/records` | Listar los registros de prechequeo, bitácora y alertas. |
| `GET /api/v1/records/{id}` | Ver un registro. |
| `PUT /api/v1/records/{id}` | Guardar, aprobar, iniciar, cerrar o revisar un registro. |
| `DELETE /api/v1/records/{id}` | Archivar un registro (solo el jefe). |

La lista completa está en Swagger.

## Pruebas

```bash
./gradlew :app:testDebugUnitTest      # pruebas de la app
./gradlew :app:businessCoverage       # reporte de cobertura
mvn -f backend/pom.xml test           # pruebas del servidor
```

El reporte de cobertura queda en `app/build/reports/jacoco/businessCoverage/html/index.html`.

## Organización del trabajo

- Tareas en Trello: [tablero AquaCheck Buceo](https://trello.com/b/QaraBhPO/aquacheck-buceo)
- Más detalles técnicos y guion de la defensa: [docs/EA4.md](docs/EA4.md)
- Evaluación final (reglas de profundidad, descanso, puerto, PDF): [docs/EFT.md](docs/EFT.md)

## Importante

Todos los buzos, exámenes y faenas son ficticios. La llave de firma (`.jks`) y las contraseñas reales no están en el repositorio.
