# Guía técnica y de defensa EA4

AquaCheck es una simulación académica del flujo de inspección en centros de cultivo. Usa exclusivamente fichas de buzos, exámenes, faenas y fotos ficticias. Los estados que se muestran aplican a la evaluación del ejercicio.

## Ejecutar el microservicio

Usa JDK 17 o posterior y Maven 3.9 o posterior. Ejecuta desde la raíz del repositorio.

```bash
cd backend
mvn test
mvn spring-boot:run
```

Con el servidor en `localhost:8080`, abre Swagger UI y el documento OpenAPI. Para la sincronización, usa la misma instancia desde Android y desde Swagger. Por defecto la base H2 conserva los registros en `backend/data/` cuando se inicia desde `backend/`. [Swagger UI](http://localhost:8080/swagger-ui/index.html) · [OpenAPI](http://localhost:8080/v3/api-docs)

| Ruta | Operación |
| --- | --- |
| `GET /api/v1/health` | Consultar disponibilidad. |
| `GET /api/v1/sites`, `/api/v1/divers`, `/api/v1/operations`, `/api/v1/equipment` | Listar centros, buzos, faenas y equipos. Cada recurso admite consulta por ID. |
| `PUT` y `DELETE /api/v1/{catalogo}/{id}` | Crear, actualizar o retirar entradas del catálogo con el rol jefe. |
| `GET /api/v1/records` y `GET /api/v1/records/{id}` | Consultar registros de prechequeo, bitácora y alertas. |
| `PUT /api/v1/records/{id}` | Guardar, solicitar aprobación, iniciar, cerrar, revisar o archivar según rol, estado y versión. |
| `GET /api/v1/records/{id}/evidence/{equipo}` | Consultar la evidencia asociada a un equipo. |
| `DELETE /api/v1/records/{id}` | Archivar por versión y operación con el rol jefe. |

Para verificar una operación desde Swagger, pulsa **Authorize**, entra como `supervisor` con el código de demostración `1234`, abre `GET /api/v1/operations` y selecciona **Try it out → Execute**. Debe responder `200` con las faenas de muestra. Desde la terminal se puede repetir la consulta.

```bash
curl --fail http://localhost:8080/api/v1/health
curl --fail --user supervisor http://localhost:8080/api/v1/operations
```

`curl` solicita el código al ejecutar la segunda consulta. Los roles de la API se validan mediante HTTP Basic. Usa las credenciales ficticias en la red de laboratorio. Configurar cuentas distintas en el servidor requiere adaptar también el acceso de la app.

## Ejecutar Android

1. Abre la raíz en Android Studio, configura JDK 25 para Gradle e instala Android SDK 37 para compilar. La app requiere Android 8.0 (API 26) o posterior.
2. En el emulador de Android Studio, la compilación predeterminada usa `http://10.0.2.2:8080/`. El APK de la entrega se configura para conectarse por USB usando `adb reverse`. Si compilas para una red LAN, sustituye `192.168.1.10` por la IP del equipo con Spring Boot y comprueba desde el teléfono que responda `/api/v1/health`.
3. Configura `AQUACHECK_API_URL` en las propiedades de Gradle o pásala durante la compilación. Usa una URL HTTPS para una instancia remota y termina la dirección con `/`.
4. Ejecuta la variante `debug` durante el desarrollo. Para la defensa instala el APK de `release` firmado que se genera más abajo.

```bash
./gradlew :app:assembleDebug -PAQUACHECK_API_URL=http://192.168.1.10:8080/
```

## Roles y estados

| Perfil | Usuario de demostración | Acciones |
| --- | --- | --- |
| Buzo | `buzo` | Registrar un prechequeo y adjuntar evidencia en la faena simulada. |
| Supervisor | `supervisor` | Registrar y validar controles, iniciar una faena habilitada y registrar la bitácora. |
| Jefe de centro | `jefe` | Consultar registros y revisar las alertas de la bitácora. |

Las cuentas de demostración usan el código `1234`.

| Indicador | Decisión |
| --- | --- |
| Verde | Los datos locales cumplen los requisitos académicos. El servidor debe confirmar la aprobación y el inicio de la faena. |
| Amarillo | Existe una observación que requiere revisión. |
| Rojo | Existe un antecedente indispensable faltante o un incumplimiento crítico. La pantalla muestra el motivo y el cierre está bloqueado. |

El motor evalúa la edad, el IMC, el examen preocupacional, la evaluación de Calbuco, la encuesta, el examen de esfuerzo y el estado del equipo. Una edad superior a 45 años con un test de esfuerzo faltante o vencido, un incumplimiento crítico de equipo o un faltante de evidencia obligatoria bloquean la validación. El compresor y la disponibilidad del buzo de emergencia se incluyen en el checklist.

Room guarda el registro y su operación de sincronización en una transacción. WorkManager ejecuta la cola al recuperar la conexión. DataStore mantiene preferencias de la app. Cada operación tiene un ID estable y usa la versión confirmada por el servidor para evitar duplicados y sobrescrituras. La interfaz distingue registros pendientes, sincronizados, con error y en conflicto. Un guardado local, incluso verde, sigue siendo provisional hasta la confirmación del servicio.

El semáforo se calcula exclusivamente con los datos ingresados en el ejercicio y las reglas académicas. El panel principal muestra el estado de conectividad y sincronización y un recuadro de **clima en Calbuco** obtenido de la API pública Open-Meteo mediante Retrofit (`weather/`). El último dato se guarda con DataStore para verlo sin conexión. En la EFT el clima además **sugiere el estado de la Capitanía de Puerto** (ráfagas ≥ 50 km/h o tormenta eléctrica ⇒ puerto cerrado). Es una simulación: el supervisor puede cambiar el estado manualmente y un puerto cerrado bloquea la faena. Se diferencia de los endpoints propios de Spring Boot.

## Probar

Desde la raíz del repositorio:

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.aquacheckBackend=http://10.0.2.2:8080/
./gradlew :app:businessCoverage
mvn -f backend/pom.xml test
```

Conecta un emulador o un dispositivo Android antes de `connectedDebugAndroidTest`. La prueba contra Spring Boot requiere una instancia de pruebas con los datos del catálogo inicial. Si omites `aquacheckBackend`, se ejecutan las pruebas locales de Compose, Room y evidencias, y se omite el escenario con servidor. Los resultados de JUnit para Android se encuentran en `app/build/reports/tests/testDebugUnitTest/` y los del microservicio en `backend/target/surefire-reports/`. Abre `app/build/reports/jacoco/businessCoverage/html/index.html` para consultar la cobertura medida. Incluye JUnit y las ejecuciones instrumentadas disponibles. La meta de la pauta es superior al 90%.

## Firmar el APK de entrega

La variante usa `versionName` `1.4.0` y `versionCode` `4`. Configura la firma de `release` con un almacén de claves de evaluación ubicado fuera del repositorio y credenciales ingresadas localmente. Si generas uno nuevo, mantén el mismo almacén para los APK que usarás como actualizaciones. En Android Studio, el asistente **Build → Generate Signed App Bundle or APK → APK → release** permite crear o seleccionar el almacén y compilar el APK.

Para firmar desde la terminal, proporciona la ruta del almacén y las credenciales mediante `AQUACHECK_KEYSTORE`, `AQUACHECK_STORE_PASSWORD`, `AQUACHECK_KEY_ALIAS` y `AQUACHECK_KEY_PASSWORD`. También puedes usar `keystore.properties` local con las claves `storeFile`, `storePassword`, `keyAlias` y `keyPassword`. Mantén ese archivo fuera de los commits. Con la firma configurada, ejecuta el siguiente comando con la IP de tu servidor.

```bash
./gradlew :app:assembleRelease -PAQUACHECK_API_URL=http://192.168.1.10:8080/
```

Comprueba la firma del APK antes de instalarlo. Usa el `apksigner` de la versión de Android Build Tools instalada en tu SDK. Con un teléfono por USB y la depuración activada, confirma que aparece en `adb devices`.

```bash
apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
adb install -r app/build/outputs/apk/release/app-release.apk
```

Guarda la salida que verifica la firma y la versión de la app instalada. Comparte el APK, el informe de pruebas y las capturas del ejercicio. Conserva la clave privada y las contraseñas en el equipo de quien firma.

### Artefactos de instalación

El repositorio no incluye actualmente un APK ni un JAR de backend precompilados. Para probar la entrega, compila Android desde Android Studio o con Gradle y ejecuta el microservicio desde `backend` con Maven, siguiendo los comandos de las secciones anteriores. No se debe asumir que existe un APK firmado disponible hasta generarlo y verificar su firma localmente.

## Guion de demostración

1. Inicia la app en el teléfono y abre el panel. Muestra el resumen de prechequeos, el estado de conectividad y sincronización y el recuadro de clima de la API externa (pulsa **Actualizar**; sin red muestra el último dato guardado).
2. Elige una faena con un perfil que pueda registrar. Selecciona un buzo ficticio mayor de 45 años sin test vigente o marca el compresor como **No cumple**. Verifica el estado rojo, su motivo y el bloqueo del botón de cierre. Guarda el registro para conservar la trazabilidad.
3. Usa una inspección distinta con datos válidos de simulación y una foto sintética de cada equipo obligatorio. Deja una observación en un ítem no crítico para ver el amarillo. Marca luego el ítem como **Cumple** y confirma el verde local. Cuando haya una inspección anterior de referencia, abre la comparación fotográfica. [Cuatro fotos sintéticas de muestra](ejemplos-ea4)
4. Corta la conexión, guarda el prechequeo y abre el historial. Reinicia la app para comprobar que el registro sigue pendiente. Reconecta y espera el resultado del servicio. Usa el perfil supervisor para continuar con la faena cuando se confirme su aprobación.
5. Registra la profundidad, el tiempo de fondo, la fuente de los datos y velocidades de `25 m/min` en descenso y `10 m/min` en ascenso. Abre el panel de alertas como jefe de centro y registra su revisión. Los límites académicos generan alertas solo al superar `24 m/min` y `9 m/min`, respectivamente.
6. Abre Swagger y consulta la misma faena. Verifica que conserva sus estados y que puedes consultar su información después de reiniciar Spring Boot.
7. Guarda capturas de los tres semáforos, las cuatro evidencias, el estado antes y después de sincronizar, la bitácora, la revisión de una alerta, una respuesta de Swagger y los resultados reales de pruebas y firma.

## Entrega y colaboración

- Adjunta en la entrega grupal de AVA el código Android y Spring Boot, el APK firmado, este documento, las evidencias de funcionamiento y el enlace GitHub, según el plazo de la asignatura.
- Completa la activación individual de AVA con tus datos y tu equipo.
- Registra las tareas y responsables reales en Trello. Usa las ramas, commits y revisiones de GitHub para acreditar los aportes de los integrantes, según corresponda a tu equipo. [Tablero AquaCheck](https://trello.com/b/QaraBhPO/aquacheck-buceo)
- La pauta pide un repositorio público antes de la defensa. Revisa archivos y metadatos del historial antes de elegir qué repositorio publicar. Usa evidencias de demostración con datos ficticios.
