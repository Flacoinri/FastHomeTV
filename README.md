# FastHomeTv (`com.fasthometv.launcher`)

![FastHomeTv Banner](FastHomeTv_Social_1280x640.png)

**FastHomeTv** es un Launcher universal de alto rendimiento para **Android TV, Google TV, TV Box y Decodificadores (como Deco Mundo GO)**, diseñado con una arquitectura híbrida inspirada en [Gathin23/cleanyourtv](https://github.com/Gathin23/cleanyourtv) y [simbasjungles/free-my-tv](https://github.com/simbasjungles/free-my-tv).

---

## Novedades de la Versión v0.2 (Actualización de Diciembre)

### Nuevas Funciones
- **Reproductor Multimedia Universal Dinámico (`MediaSessionBridgeService`)**:
  - Compatible con **Spotify, SoundCloud, YouTube Music, Deezer, TIDAL, Apple Music, VLC, Kodi, Plex** y cualquier app que publique sesiones multimedia en Android TV.
  - **Visibilidad inteligente**: permanece completamente oculto cuando no hay música sonando (ignorando sesiones antiguas en pausa o servicios del sistema) y aparece automáticamente en la segunda fila (junto a `EXPLORA | PELÍCULAS | SHOWS | SERIES`) en cuanto empieza la reproducción, sin ocultar el saludo ni la fecha.
  - Muestra carátula del álbum en vivo, título, artista/plataforma y controles directos de **Anterior**, **Reproducir/Pausar** y **Siguiente**, además de un selector rápido de plataformas musicales.
- **Efecto Glow / Brillo Adaptativo al Seleccionar Apps (`GlowDrawable`)**:
  - Reemplaza los marcos genéricos por un resplandor suave y pulsante que adopta automáticamente el color vivo del ícono de cada aplicación (con respaldo cian para íconos neutros), acompañado de un borde fino de luz blanca y nombre en negrita.

### Mejoras de Diseño, UI/UX y Navegación (29/29 correcciones)
- **Dock y Grilla de Aplicaciones corregidos**: se ajustó el recorte (`clipChildren="true"`) y las alturas compactas en `allGrid` y `item_app.xml` para evitar que las aplicaciones de la bandeja inferior se superpongan sobre la barra de categorías o el Dock.
- **Menú contextual con `OK` mantenido / Menú / Info**: manejo directo por tecla en `AppAdapter` para garantizar que mantener presionado `OK` (o pulsar `Menú` / `Info` en controles Bluetooth) abra siempre el menú de opciones de la app (fijar/quitar del Dock, reordenar, ocultar, desinstalar) sin abrir la app accidentalmente al soltar.
- **Etiquetas de carátulas de alto contraste (`bg_media_tag.xml`)**: fondo oscuro semitransparente con borde fino y tipografía en negrita para leer con total claridad etiquetas como `ACLAMADA` o `DESTACADO · FINAL` sobre pósters muy claros.
- **Accesibilidad y responsividad completa**: todos los textos externalizados a `strings.xml`, áreas mínimas de `48dp x 48dp` en botones y pestañas, `contentDescription` para TalkBack, soporte para escala de fuente al 200%, `HorizontalScrollView` en filtros, `ScrollView` en todos los diálogos y grilla/panel lateral adaptativos.

### Seguridad y Privacidad — OWASP Mobile Top 10 (20/20 correcciones)
- **Bóveda Cifrada (`SecureVault.kt`)**: cifrado **AES-256-GCM** respaldado por `AndroidKeyStore` para tokens y webhooks de Home Assistant, con migración y eliminación automática de secretos heredados en texto plano.
- **Eliminación de inyección de comandos y puertos sin autenticación**: escape POSIX estricto (`shellQuoteSingle`), prioridad por `Intent` nativo en Google Assistant, endurecimiento de `isSafeCommand` contra comodines/metacaracteres y eliminación del listener `nc` sin autenticación en los scripts y en `SystemCommandRunner`.
- **Manifiesto y Red endurecidos**: `usesCleartextTraffic="false"`, `BootReceiver` no exportado con lista blanca de acciones, permisos innecesarios removidos, validación anti-SSRF/HTTPS para Home Assistant, consentimiento explícito para geolocalización por IP (`geojs.io`), sanitización anti-*Path Traversal* en caché y ofuscación **R8** habilitada en `release` (`proguard-rules.pro`).

### Estabilidad, Rendimiento y Concurrencia (19/19 correcciones)
- **Cero cierres inesperados y menor uso de memoria**: eliminación del riesgo de `NullPointerException` en el cierre del panel lateral, `LruCache` acotado a 12 MB para bitmaps, sincronización de `mediaCatalog` y protección contra doble clic en tareas pesadas.
- **Interfaz más fluida**: carga asíncrona de paquetes, extracción de colores y estadísticas de RAM/almacenamiento fuera del hilo principal, timeouts con drenaje de streams en `ProcessBuilder` para evitar bloqueos y limpieza completa de animadores, receptores y ejecutores en `onDestroy` / `onViewRecycled`.
- **Compatibilidad Android 13 / 14 TV**: soporte seguro para *Direct Boot* en `BootReceiver`, registro de receptores con `RECEIVER_NOT_EXPORTED` y desbloqueo automático de `ACCESS_RESTRICTED_SETTINGS` para que el servicio de Accesibilidad no se desactive solo.

---

## Capturas de la Actualización v0.2

### Nuevo Inicio (Tema Morado + Reproductor Compacto + Etiquetas de Alto Contraste)
![Inicio v0.2](Capturas%20App/ACTUALIZACION%20V0.2/INICIO.jpeg?raw=true)

### Reproductor Multimedia Universal en Barra Superior
![Reproductor](Capturas%20App/ACTUALIZACION%20V0.2/REPRODUCTOR.jpeg?raw=true)

### Controles Directos del Reproductor
![Botón Reproductor](Capturas%20App/ACTUALIZACION%20V0.2/BOTON%20REPRODUCTOR.jpeg?raw=true)

### Selector Rápido de Plataformas Musicales
![Menú Reproductor](Capturas%20App/ACTUALIZACION%20V0.2/menu%20reproductor.jpeg?raw=true)

### Efecto Glow / Brillo Adaptativo al Seleccionar Apps
![Efecto Glow](Capturas%20App/ACTUALIZACION%20V0.2/EFECTO%20GLOW.jpeg?raw=true)

### Opción para Ocultar/Mostrar Botón Entradas en Decodificadores
![Botón Ocultar Entradas](Capturas%20App/ACTUALIZACION%20V0.2/boton%20ocultar%20entradas.jpeg?raw=true)

---

## Capturas de Pantalla

### Pantalla de Inicio y Vitrina Multimedia
![Pantalla de Inicio](INICIO?raw=true)

### Dock y Cajón de Aplicaciones
![Dock y Aplicaciones](DOCK?raw=true)

### Panel de Configuración y Rendimiento
![Configuración](CONFIGURACION?raw=true)

### Clima en Vivo (Open-Meteo)
![Clima en Vivo](CLIMA?raw=true)

### Selector de 10 Temas Dinámicos
![Temas Dinámicos](TEMA?raw=true)

### Gestión del Dock y Visibilidad de Apps
![Información de App](INFORMACION_APP?raw=true)

### Salvapantallas OLED Negro Puro
![Pantalla de Bloqueo OLED](PANTALLA_BLOQUEO?raw=true)

## Características Principales
- **Identidad Visual Única (`FastHomeTv` • `com.fasthometv.launcher`)**: Ícono vectorial exclusivo ([`ic_launcher.xml`](app/src/main/res/drawable/ic_launcher.xml)) y banner `16:9` nativo para Android TV ([`ic_banner.xml`](app/src/main/res/drawable/ic_banner.xml)).
- **12 Temas Dinámicos de Sistema Completo**: Tema Claro, Auto Día/Noche (Open-Meteo), Obsidiana OLED, Azul Zafiro, Púrpura Nébula, Esmeralda Aurora, Rojo Carmesí, Dorado Ámbar, Cian Ártico, Gris Titanio, **Lavanda Neón** y **Amatista Oscuro**.
- **Vitrina Multimedia Automática (`EXPLORA | PELÍCULAS | SHOWS | SERIES`)**: Rotación automática de catálogo con memoria de foco por pestaña y caché en disco.
- **Salvapantallas OLED Propio Integrado (Activo por defecto • 5 min)**: Reloj, fecha y clima flotante sobre negro puro `#000000` sin depender de `com.google.android.backdrop`.
- **Clima en Vivo (Open-Meteo)**: Pronóstico meteorológico actualizado en la cabecera y en el salvapantallas.
- **Módulo de Rendimiento, RAM y Caché (`Turbo Boost`)**: Limpieza en 1 clic del caché de todas las apps, cierre de apps en segundo plano, aceleración de animaciones (`0.5x` / `0.0x`) y compilación `ART speed-profile`.
- **Google Home, Nexxt Home y Domótica Smart TV**: Control de luces inteligentes **Nexxt Home**, interruptores y cámaras vía Google Assistant o Home Assistant.
- **Servicio de Accesibilidad (`FastHomeTv Override`) y Menú de Energía Universal**: Intercepta el botón `HOME` y ofrece suspensión, reinicio, apagado y pantalla negra anti-quemado.
- **Módulo de Optimización y Debloat ADB Integrado**: Limpieza de bloatware y bloqueo de actualizaciones OTA protegiendo siempre a `com.fasthometv.launcher`.

---

## Comandos ADB de Instalación Rápida
```powershell
$adb = "C:\Users\italo\AppData\Local\Android\Sdk\platform-tools\adb.exe"
$dev = "192.168.1.25:5555"

& $adb connect $dev
& $adb -s $dev install -r FastHomeTv.apk
& $adb -s $dev shell pm grant com.fasthometv.launcher android.permission.WRITE_SECURE_SETTINGS
& $adb -s $dev shell appops set com.fasthometv.launcher ACCESS_RESTRICTED_SETTINGS allow
& $adb -s $dev shell cmd notification allow_listener com.fasthometv.launcher/com.fasthometv.launcher.MediaSessionBridgeService
& $adb -s $dev shell settings put secure enabled_accessibility_services com.fasthometv.launcher/com.fasthometv.launcher.LauncherAccessibilityService
& $adb -s $dev shell settings put secure accessibility_enabled 1
& $adb -s $dev shell cmd package set-home-activity com.fasthometv.launcher/.MainActivity
& $adb -s $dev shell dumpsys deviceidle whitelist +com.fasthometv.launcher
```

## Scripts Incluidos
- [`optimizar_mundogo.ps1`](optimizar_mundogo.ps1): Aplica los comandos ADB de optimización, desinstalación de bloatware y activación completa de `FastHomeTv`.
- [`instalar_192_168_1_3.ps1`](instalar_192_168_1_3.ps1): Script de instalación y activación rápida con espera de autorización USB.
- [`restore_tv.ps1`](restore_tv.ps1): Restaura los paquetes originales desde el respaldo en `backup/`.
