# Auditoría de Seguridad (AppSec / OWASP Mobile Top 10) — FastHomeTv

- [x] **Número:** 1
  - **Riesgo:** Crítico
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/SystemCommandRunner.kt`, línea 537 y líneas 539-541.
  - **Detalle:** Inyección de comandos de sistema (OS Command Injection) en `sendGoogleHomeAssistantCommand`: la entrada del usuario (`commandText` o nombres de dispositivos Nexxt) solo escapa comillas dobles (`\"`), pero se interpola dentro de comillas dobles en una cadena ejecutada por `sh`/`nc` (`--es query "$escaped"`), permitiendo ejecutar comandos arbitrarios con privilegios UID 2000 (shell) mediante sustitución `$(...)`, acentos graves `` `...` `` o cierre de sentencia si se incluyen barras invertidas.

- [x] **Número:** 2
  - **Riesgo:** Crítico
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/SystemCommandRunner.kt`, líneas 88-93.
  - **Detalle:** Conexión sin autenticación ni token de sesión a un puente de ejecución de comandos (`127.0.0.1:5039`) expuesto en localhost; cualquier otra aplicación instalada en el Android TV con `android.permission.INTERNET` puede conectarse a ese puerto local y ejecutar comandos arbitrarios como usuario `shell` (UID 2000).

- [x] **Número:** 3
  - **Riesgo:** Alto
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/SystemCommandRunner.kt`, líneas 65-75.
  - **Detalle:** Validación de seguridad fácilmente evadible en `isSafeCommand`: solo bloquea cadenas que contengan literalmente `"uninstall"`, `"disable"` o `"clear"` junto a `"com.fasthometv.launcher"`, lo cual puede eludirse mediante comodines, variables de entorno, rutas de APK o comandos como `am force-stop`, `cmd package` o `rm`.

- [x] **Número:** 4
  - **Riesgo:** Alto
  - **Ubicación:** `app/src/main/AndroidManifest.xml`, líneas 66-77.
  - **Detalle:** El componente `BootReceiver` tiene `android:exported="true"` sin exigir permisos del sistema ni restringir su invocación, y en `BootReceiver.kt` (línea 8) no valida `intent?.action`, permitiendo que cualquier app maliciosa instalada envíe un `Intent` explícito para disparar `enableAccessibilityAndDefaultHome` y forzar la apertura de `MainActivity`.

- [x] **Número:** 5
  - **Riesgo:** Alto
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, líneas 2108-2118.
  - **Detalle:** Transmisión de credenciales y eventos en texto claro (HTTP sin cifrar) hacia Home Assistant: la URL predeterminada es `http://homeassistant.local:8123` y se envía el encabezado `Authorization: Bearer $token` sin exigir HTTPS, exponiendo el token de acceso y los hábitos de uso en la red local (Ataque Man-in-the-Middle).

- [x] **Número:** 6
  - **Riesgo:** Alto
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, línea 104 y línea 2115.
  - **Detalle:** Almacenamiento inseguro de secretos en `SharedPreferences` estándar sin cifrar (`getSharedPreferences("launcher", MODE_PRIVATE)`): la clave `"ha_token"` (token Bearer de Home Assistant) se lee desde un archivo XML en texto plano en lugar de usar `EncryptedSharedPreferences` / Android Keystore.

- [x] **Número:** 7
  - **Riesgo:** Medio
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, línea 104 y líneas 2172-2173.
  - **Detalle:** Almacenamiento en texto plano de la URL interna y del identificador secreto de Webhook de Home Assistant (`"ha_url"` y `"ha_custom_webhook"`) en `SharedPreferences` sin cifrar.

- [x] **Número:** 8
  - **Riesgo:** Medio
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, líneas 2168-2174.
  - **Detalle:** Falta de validación de URL y riesgo de SSRF local en `showHomeAssistantConfigDialog`: `urlInput` acepta cualquier esquema o dirección arbitraria (como `http://127.0.0.1:5039`, `file://` o servidores externos) sin validar protocolo (`http`/`https`), formato de host ni rango permitido antes de realizar peticiones `POST`.

- [x] **Número:** 9
  - **Riesgo:** Medio
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, línea 2056 y línea 2108.
  - **Detalle:** Manipulación de ruta en URL (Path Traversal en endpoint HTTP): `ha_custom_webhook` (`targetHook`) se concatena directamente en `"$baseUrl/api/webhook/$webhookId"` sin codificar con `URLEncoder` ni validar caracteres como `../`, `?` o `#`, permitiendo redirigir la petición `POST` autenticada a otros endpoints de la API de Home Assistant.

- [x] **Número:** 10
  - **Riesgo:** Medio
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, línea 974.
  - **Detalle:** Descarga de imágenes de portada sin validar que el esquema de `resolvedUrl` sea exclusivamente `https://` (`URL(resolvedUrl).openConnection()`), permitiendo conexiones en texto plano si la API externa devuelve URLs `http://` (como ocurre frecuentemente en respuestas de imágenes o redirecciones).

- [x] **Número:** 11
  - **Riesgo:** Medio
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, línea 960.
  - **Detalle:** Construcción de ruta de archivo en caché (`File(cacheDir, "${item.id}.jpg")`) concatenando directamente `item.id` sin sanitizar separadores de directorio (`/`, `\`, `..`), lo que representa un riesgo de Path Traversal si en el futuro los identificadores provienen de una fuente remota.

- [x] **Número:** 12
  - **Riesgo:** Medio
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, líneas 3267-3275.
  - **Detalle:** Exposición innecesaria de la dirección IP pública del usuario hacia un servicio de terceros (`https://get.geojs.io/v1/ip/geo.json`) automáticamente en cada inicio de la aplicación sin consentimiento explícito ni política de privacidad previa.

- [x] **Número:** 13
  - **Riesgo:** Medio
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, líneas 2088-2104 y línea 3627.
  - **Detalle:** Fuga de privacidad por defecto: la preferencia `"ha_auto_events"` viene activada por defecto (`true`) en `notifyHomeAssistantAutoEvent`, enviando por red el nombre de cada aplicación que el usuario abre (`app_opened`) sin que el usuario haya configurado o aceptado explícitamente la telemetría domótica.

- [x] **Número:** 14
  - **Riesgo:** Bajo
  - **Ubicación:** `app/src/main/AndroidManifest.xml`, línea 68 y `app/src/main/java/com/fasthometv/launcher/BootReceiver.kt`, línea 11.
  - **Detalle:** `BootReceiver` declara `android:directBootAware="true"` y escucha `LOCKED_BOOT_COMPLETED`, ejecutando acciones antes de que el almacenamiento cifrado por credenciales (CE) esté desbloqueado, sin utilizar `createDeviceProtectedStorageContext()`.

- [x] **Número:** 15
  - **Riesgo:** Bajo
  - **Ubicación:** `app/src/main/AndroidManifest.xml`, línea 9.
  - **Detalle:** Solicitud del permiso de alto riesgo `android.permission.SYSTEM_ALERT_WINDOW` en el `AndroidManifest.xml` sin que ninguna clase del proyecto cree ventanas flotantes de sistema (`WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY`), ampliando innecesariamente la superficie de ataque.

- [x] **Número:** 16
  - **Riesgo:** Bajo
  - **Ubicación:** `app/src/main/AndroidManifest.xml`, líneas 10-12.
  - **Detalle:** Solicitud del permiso sensible `android.permission.PACKAGE_USAGE_STATS` sin que el código consulte `UsageStatsManager` en ningún punto (el historial de recientes usa marcas de tiempo propias en `SharedPreferences`), otorgando privilegios excesivos sin uso real.

- [x] **Número:** 17
  - **Riesgo:** Bajo
  - **Ubicación:** `app/src/main/AndroidManifest.xml`, línea 43.
  - **Detalle:** Uso del atributo `android:persistent="true"` en `<application>`, reservado exclusivamente para aplicaciones de sistema preinstaladas en `/system`; en apps instaladas por el usuario es ignorado o genera advertencias de seguridad en gestores de paquetes.

- [x] **Número:** 18
  - **Riesgo:** Bajo
  - **Ubicación:** `app/src/main/AndroidManifest.xml`, líneas 57 y 71.
  - **Detalle:** Uso de `android:priority="999"` en los `intent-filter` de `MainActivity` y `BootReceiver`, práctica desaconsejada en seguridad Android moderna (asociada a técnicas de secuestro de intents) y que el sistema limita automáticamente para aplicaciones no privilegiadas.

- [x] **Número:** 19
  - **Riesgo:** Bajo
  - **Ubicación:** `app/build.gradle.kts`, línea 20.
  - **Detalle:** Falta de ofuscación y reducción de código en compilaciones de distribución (`isMinifyEnabled = false` en el bloque `release`), facilitando la ingeniería inversa completa del APK, rutas internas de shell y lógica de blindaje.

- [x] **Número:** 20
  - **Riesgo:** Bajo
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/SystemCommandRunner.kt`, líneas 328-331.
  - **Detalle:** Envío de un `Broadcast` sin permiso receptor requerido (`context.sendBroadcast(Intent("com.android.tv.settings.REBOOT_DEVICE")...)`), lo que en dispositivos donde el paquete destino haya sido reemplazado o no sea de sistema podría ser interceptado.

