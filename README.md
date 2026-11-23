# AquaCheck Buceo

Aplicación Android para digitalizar el control preventivo de equipos y faenas de buceo en centros de cultivo de AquaChile. Proyecto de la **Evaluación Parcial 4 · DSY1105 Desarrollo de Aplicaciones Móviles** (Duoc UC).

> Simulación académica: todos los buzos, exámenes, faenas y registros son **ficticios**. El semáforo representa reglas del ejercicio y no constituye un diagnóstico médico ni una autorización real de inmersión.

## Integrante

| Integrante | Rol en el proyecto |
| --- | --- |
| Matías Miranda | Desarrollo completo: app Android, backend Spring Boot, pruebas, documentación y gestión del proyecto |

Proyecto individual · Asignatura: DSY1105 · Sección: _por completar_

## Problemática

Antes de una faena de buceo, el supervisor debe verificar la condición del buzo y de los equipos críticos. Hoy ese control se hace en papel, lo que provoca omisiones, falta de evidencia y poca trazabilidad. AquaCheck permite:

- Calcular un **semáforo automático** (verde, amarillo, rojo) con edad, IMC, examen preocupacional, puntaje de la Escuela de Calbuco, encuesta preventiva, test de esfuerzo y estado de equipos.
- **Bloquear** la faena ante incumplimientos críticos, con el motivo a la vista, y verificar la misma regla en el servidor.
- Exigir **fotografías** de la maleta de suministro de aire, filtros del compresor, aletas y dispositivo Census, y compararlas con la inspección anterior.
- Registrar la **bitácora post-inmersión** y alertar al jefe de centro si el descenso supera 24 m/min o el ascenso supera 9 m/min.
- **Trabajar sin conexión** y sincronizar los registros pendientes al recuperar internet, sin perder información.

## Funcionalidades

- Inicio de sesión con perfiles de buzo, supervisor y jefe de centro, con permisos por rol.
- Catálogo de centros, faenas y fichas de buzos ficticios.
- Prechequeo con checklist simplificado (botones Cumple / No cumple y «Marcar todo como Cumple»).
- Evidencia fotográfica por equipo crítico, con ID de faena, fecha, hora y responsable.
- Historial con búsqueda y filtros por semáforo.
- Flujo de aprobación e inicio de faena confirmado por el servidor.
- Bitácora post-inmersión y panel de alertas con revisión del jefe de centro.
- Panel principal con indicadores del semáforo, gráfico semanal y estado de conexión y sincronización. Al tocar «Pendiente de sincronizar» se lanza la sincronización.
- API externa: clima de Calbuco (Open-Meteo) como dato contextual. No autoriza ni bloquea faenas.

## Arquitectura

```
Compose UI  →  ViewModel  →  Repository  →  Room (local, fuente de lectura)
                                         →  Retrofit  →  Spring Boot  →  H2 (base de datos)
                                         →  Retrofit  →  Open-Meteo (API externa, solo informativa)
DataStore: sesión y preferencias   ·   WorkManager: cola de sincronización con reintentos
```

| Capa | Tecnología |
| --- | --- |
| Android | Kotlin, Jetpack Compose, Material 3, MVVM, Navigation Compose |
| Persistencia local | Room, DataStore |
| Red y sincronización | Retrofit, corrutinas, WorkManager |
| Backend | Java 17, Spring Boot 3.5, Spring Security (HTTP Basic con roles), JDBC, H2 |
| Documentación de API | Springdoc OpenAPI / Swagger UI |
| Pruebas | JUnit, MockK, Compose UI Test, JaCoCo |

Los registros se guardan primero en Room junto con su operación de sincronización. Cada operación tiene un ID estable para evitar duplicados y un registro pendiente nunca se trata como aprobación definitiva: la aprobación la confirma el servidor.

## Backend y endpoints

Requiere JDK 17+ y Maven 3.9+.

```bash
cd backend
mvn spring-boot:run
```

- **Swagger UI:** http://localhost:8080/swagger-ui/index.html
- **OpenAPI JSON:** http://localhost:8080/v3/api-docs
- **Salud del servicio:** http://localhost:8080/api/v1/health

| Método y ruta | Descripción |
| --- | --- |
| `GET /api/v1/health` | Disponibilidad del servicio. |
| `GET /api/v1/{tipo}` | Lista el catálogo. `tipo`: `sites`, `operations`, `divers`, `equipment`. |
| `GET /api/v1/{tipo}/{id}` | Consulta un elemento del catálogo. |
| `PUT /api/v1/{tipo}/{id}` | Crea o actualiza una entrada del catálogo (rol jefe). |
| `DELETE /api/v1/{tipo}/{id}` | Archiva una entrada del catálogo (rol jefe). |
| `GET /api/v1/records` | Lista prechequeos, bitácoras y alertas. |
| `GET /api/v1/records/{id}` | Consulta un registro. |
| `PUT /api/v1/records/{id}` | Guarda, aprueba, inicia, cierra o revisa un registro según rol, estado y versión. |
| `DELETE /api/v1/records/{id}` | Archiva un registro (rol jefe). |
| `GET /api/v1/records/{id}/evidence/{equipment}` | Consulta la evidencia de un equipo. |

Las reglas del semáforo y la bitácora también se validan en el servidor. Los usuarios de demostración son `buzo`, `supervisor` y `jefe`, todos con el código ficticio `1234`. Se pueden cambiar con las variables `AQUACHECK_BUZO_PASSWORD`, `AQUACHECK_SUPERVISOR_PASSWORD` y `AQUACHECK_JEFE_PASSWORD`.

## Ejecutar la app Android

1. Abre la raíz del repositorio en Android Studio (JDK 17+ y Android SDK instalado).
2. Con el backend corriendo:
   - **Emulador:** ejecuta la variante `debug`. Usa `http://10.0.2.2:8080/`.
   - **Teléfono por USB:** activa la depuración USB, ejecuta `adb reverse tcp:8080 tcp:8080` y compila con `-PAQUACHECK_API_URL=http://localhost:8080/`.
   - **Teléfono por WiFi:** usa la IP del computador, por ejemplo `-PAQUACHECK_API_URL=http://192.168.1.10:8080/`.
3. Inicia sesión como `supervisor` con el código `1234`.

## Instalar la APK firmada

```bash
adb install -r app-release.apk
```

La APK es la variante `release`, firmada y versionada (`versionName 1.4.0`, `versionCode 4`). Para generarla se necesita un almacén de claves propio, que **no se incluye en el repositorio**:

```bash
export AQUACHECK_KEYSTORE=ruta/al/aquacheck.jks
export AQUACHECK_STORE_PASSWORD=...
export AQUACHECK_KEY_ALIAS=...
export AQUACHECK_KEY_PASSWORD=...
./gradlew :app:assembleRelease -PAQUACHECK_API_URL=http://localhost:8080/
apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
```

También se puede usar un archivo local `keystore.properties` con `storeFile`, `storePassword`, `keyAlias` y `keyPassword`. Está en `.gitignore`.

## Pruebas y cobertura

```bash
./gradlew :app:testDebugUnitTest        # pruebas unitarias (JUnit + MockK)
./gradlew :app:businessCoverage         # reporte JaCoCo de ViewModel, Repository y dominio
./gradlew :app:connectedDebugAndroidTest # Compose UI Test y Room (requiere dispositivo)
mvn -f backend/pom.xml test             # pruebas del backend
```

- Reporte de cobertura: `app/build/reports/jacoco/businessCoverage/html/index.html`.
- La prueba de Compose verifica que un incumplimiento crítico muestre el aviso de bloqueo y deshabilite el botón de cierre.
- Capturas del reporte de pruebas y de cobertura: ver `docs/evidencias/`.

## Gestión del proyecto

- **Trello:** [Tablero AquaCheck Buceo](https://trello.com/b/QaraBhPO/aquacheck-buceo)
- **Control de versiones:** ramas por funcionalidad, commits técnicos y Pull Requests. La actividad se ve en *Insights → Commits* y *Pull requests*.
- **Documentación técnica y guion de defensa:** [docs/EA4.md](docs/EA4.md)

## Seguridad

- Todos los datos son ficticios.
- Las llaves `.jks`, `keystore.properties` y contraseñas **no se suben** al repositorio.
- Los códigos `1234` son credenciales de demostración y se pueden reemplazar con variables de entorno.
