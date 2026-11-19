# Descargas de AquaCheck EA4 1.4.0

- [APK Android firmado](AquaCheck-EA4-1.4.0-release.apk)
- [Microservicio Spring Boot](aquacheck-api-1.0.0.jar)
- [Evidencias técnicas y fotos sintéticas](AquaCheck-EA4-evidencias.zip)
- [Sumas de verificación](SHA256SUMS.txt)

Para usar la sincronización del APK en un teléfono, ejecuta el microservicio con `java -jar aquacheck-api-1.0.0.jar` y conecta el teléfono con depuración USB. Ejecuta `adb reverse tcp:8080 tcp:8080` y luego instala el APK. El acceso de demostración admite `buzo`, `supervisor` y `jefe` con PIN `1234`.

[Código y guía técnica EA4](https://github.com/matiasmiranda9/Aqua/blob/codex/aquacheck-ea4/docs/EA4.md)
