# AquaCheck Buceo

Aplicación Android para digitalizar el control preventivo de equipos y faenas de buceo en centros de cultivo, mediante datos ficticios para una simulación académica.

## Funcionalidades

- Inicio de sesión con perfiles de buzo, supervisor y jefe de centro.
- Selección de centros, buzos y faenas desde un catálogo.
- Registro de prechequeos con validaciones y semáforo académico.
- Checklist de equipos con evidencia fotográfica.
- Historial con búsqueda y filtros.
- Flujo de aprobación e inicio de faena según rol y estado confirmado por el servidor.
- Registro de bitácora post-inmersión y revisión de alertas.
- Persistencia local con Room y cola de sincronización para trabajar sin conexión.
- Clima de Calbuco (API externa Open-Meteo vía Retrofit) como dato contextual en el panel, con caché en DataStore.
- Backend REST con Spring Boot, seguridad por roles, base H2 y documentación OpenAPI.

## Tecnologías

- Android: Kotlin, Jetpack Compose, Material 3, MVVM, Room, DataStore, WorkManager y Retrofit.
- Backend: Java 17, Spring Boot, Spring Security, JDBC y H2.
- Pruebas: JUnit, MockK, pruebas instrumentadas y JaCoCo.

## Ejecutar el proyecto

Consulta **[docs/EA4.md](docs/EA4.md)** para conocer los requisitos de entorno, configuración de la URL del backend, cuentas de demostración, comandos de ejecución y pruebas.

Resumen:

```bash
cd backend
mvn test
mvn spring-boot:run
```

En Android Studio, abre la raíz del repositorio y ejecuta la variante `debug`. La guía explica cómo configurar `AQUACHECK_API_URL` para emulador o dispositivo físico.

## Interfaz

La identidad visual utiliza azul marino y naranja. Las capturas de diseño y recursos gráficos se encuentran en `docs/diseno/`.

## Gestión del proyecto

El seguimiento se organiza en Trello con las columnas **Pendientes**, **En proceso** y **Terminadas**.

- [Tablero AquaCheck Buceo](https://trello.com/b/QaraBhPO/aquacheck-buceo)

## Alcance académico

Todos los buzos, exámenes, faenas y registros usados en la simulación son ficticios. El semáforo representa reglas del ejercicio y no constituye un diagnóstico médico ni una autorización productiva real.
