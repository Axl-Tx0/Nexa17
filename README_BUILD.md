# NEXA17 · CREATE · SYNC · EXPORT

Aplicación Android nativa (Kotlin + Jetpack Compose + Material 3 + Android Media3 + Room + Firebase AI Logic) para crear videos musicales MP4 con letras sincronizadas automáticamente.

## 1. Compilación y generación de APK / AAB
- **JDK**: 11+
- **Android Gradle Plugin**: 9.1.1 / `compileSdk = 36` / `minSdk = 24`
- Compilar APK Debug:
  ```bash
  gradle :app:assembleDebug
  ```
- Compilar APK Release / Bundle AAB:
  ```bash
  gradle :app:assembleRelease
  gradle :app:bundleRelease
  ```
- Ejecutar pruebas unitarias:
  ```bash
  gradle :app:testDebugUnitTest
  ```

## 2. Seguridad y claves API
- NEXA17 **no almacena claves API privadas** dentro del APK.
- La sincronización **ONLINE** usa **Firebase AI Logic** protegido por **Firebase App Check** (Debug Token en desarrollo, reCAPTCHA Enterprise en producción).

## 3. API opcional de servidor propio de alineación vocal (WhisperX / MFA)
Si deseas usar tu propio backend de alineación forzada en lugar del servicio en la nube por defecto, configura su URL HTTPS en **Configuración → Servidor propio de alineación**.

### Contrato HTTP esperado
- **Método**: `POST` (`multipart/form-data`)
- **Campos**:
  - `audio`: archivo binario de audio (`audio/mp4`, `audio/mpeg` o `audio/wav`)
  - `lyrics`: texto plano de la letra completa
  - `granularity`: `WORD_BY_WORD` o `PHRASE_BY_PHRASE`
  - `durationMs`: duración en milisegundos
- **Respuesta JSON (`200 OK`)**:
```json
{
  "phrases": [
    {
      "text": "Primera línea cantada",
      "startMs": 1240,
      "endMs": 3850,
      "confidence": 0.94,
      "words": [
        { "text": "Primera", "startMs": 1240, "endMs": 1900, "confidence": 0.95 },
        { "text": "línea", "startMs": 1920, "endMs": 2610, "confidence": 0.93 },
        { "text": "cantada", "startMs": 2650, "endMs": 3850, "confidence": 0.94 }
      ]
    }
  ]
}
```
