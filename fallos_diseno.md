# Auditoría de UI/UX, Responsividad y Accesibilidad — FastHomeTv

- [x] **Número:** 1
  - **Prioridad:** Alta
  - **Ubicación:** `app/src/main/res/drawable/bg_card.xml`, líneas 3-11 y `app/src/main/res/layout/item_app.xml`, líneas 41-45.
  - **Problema:** En Tema Claro (`lightMode = true`), el borde de foco de las aplicaciones (`focusBorder` usando `bg_card.xml`) es blanco puro (`#FFFFFFFF`) de solo `3dp` sin halo exterior ni sombra contrastante sobre un contenedor `dockContainer` también blanco (`#D8FFFFFF`), haciendo casi invisible saber qué aplicación está seleccionada en pantalla.

- [x] **Número:** 2
  - **Prioridad:** Alta
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/AppAdapter.kt`, líneas 116-121 y `app/src/main/res/layout/item_app.xml`, líneas 18-22.
  - **Problema:** Al seleccionar una aplicación, la escala es apenas de `1.07f` y el borde `focusBorder` está pegado por dentro del `tileBox` sin anillo exterior luminoso ni cambio de fondo del contenedor `card`, dificultando distinguir a distancia de televisor (3 metros) cuál aplicación tiene el foco activo, especialmente cuando tiene un banner colorido.

- [x] **Número:** 3
  - **Prioridad:** Alta
  - **Ubicación:** `app/src/main/res/layout/activity_main.xml`, líneas 292-293 (`dockContainer`).
  - **Problema:** `dockContainer` tiene `android:clipChildren="true"`, lo que recorta por arriba y por los lados el escalado (`scaleX/scaleY = 1.07f`) y la sombra (`elevation = 16f`) de los íconos del Dock cuando reciben el foco del control remoto.

- [x] **Número:** 4
  - **Prioridad:** Alta
  - **Ubicación:** `app/src/main/res/layout/activity_main.xml`, líneas 464-468 (contenedor `FrameLayout` de `allGrid`).
  - **Problema:** El `FrameLayout` que envuelve a `allGrid` tiene `android:clipChildren="true"` y `android:clipToPadding="true"`, cortando el borde superior/lateral y la sombra de elevación de las aplicaciones de la primera fila y columnas extremas al ampliarse con el foco.

- [x] **Número:** 5
  - **Prioridad:** Alta
  - **Ubicación:** `app/src/main/res/layout/activity_main.xml`, líneas 259-265 (`spotlightStatus`).
  - **Problema:** El `TextView` `spotlightStatus` no tiene `android:maxLines="1"`, ni `android:ellipsize="end"`, ni ancho controlado con peso; cuando el nombre de una aplicación o película es muy largo o la fuente del sistema aumenta al 200%, empuja o desborda la fila `tabsHeaderRow` en pantallas más estrechas.

- [x] **Número:** 6
  - **Prioridad:** Alta
  - **Ubicación:** `app/src/main/res/layout/activity_main.xml`, líneas 494-507 (`sideDrawerPanel`).
  - **Problema:** `sideDrawerPanel` tiene un ancho fijo rígido de `android:layout_width="410dp"`, por lo que en pantallas pequeñas o ventanas divididas de `320dp`–`380dp` de ancho el panel lateral se desborda fuera de la pantalla y corta los textos e íconos del menú de ajustes.

- [x] **Número:** 7
  - **Prioridad:** Alta
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, línea 237 (`GridLayoutManager(this, 6)`).
  - **Problema:** La cuadrícula de aplicaciones `allGrid` fuerza siempre 6 columnas fijas sin calcular el ancho disponible de pantalla; en pantallas pequeñas o resoluciones con densidad alta (ej. `320dp`–`600dp`), las tarjetas quedan comprimidas e ilegibles.

- [x] **Número:** 8
  - **Prioridad:** Alta
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, líneas 1951-1996 (`showNexxtDeviceNamesDialog`) y líneas 2133-2163 (`showHomeAssistantConfigDialog`).
  - **Problema:** Los formularios de `AlertDialog` con múltiples `EditText` usan un `LinearLayout` directo sin `ScrollView`; al abrirse el teclado virtual en pantalla en modo horizontal (Landscape) o con fuente al 200%, el teclado tapa los campos inferiores e impide ver lo que se escribe.

- [x] **Número:** 9
  - **Prioridad:** Media
  - **Ubicación:** `app/src/main/res/layout/item_drawer_option.xml`, líneas 43-49 (`drawerTitle`).
  - **Problema:** `drawerTitle` no define `android:maxLines` ni `android:ellipsize="end"`, provocando que títulos largos o nombres de paquetes extensos crezcan verticalmente sin control y desajusten la altura uniforme de las tarjetas del menú lateral.

- [x] **Número:** 10
  - **Prioridad:** Media
  - **Ubicación:** `app/src/main/res/layout/item_drawer_option.xml`, líneas 51-58 (`drawerSubtitle`).
  - **Problema:** `drawerSubtitle` carece de `android:maxLines` y `android:ellipsize="end"`, por lo que subtítulos dinámicos largos (como rutas URL de Home Assistant o resúmenes de RAM/clima) pueden expandirse a demasiadas líneas y empujar opciones fuera del área visible.

- [x] **Número:** 11
  - **Prioridad:** Media
  - **Ubicación:** `app/src/main/res/layout/item_drawer_option.xml`, líneas 61-74 (`drawerBadge`).
  - **Problema:** `drawerBadge` no tiene `android:maxLines="1"` ni `android:ellipsize="end"`, por lo que insignias dinámicas (como el nombre de un tema largo) pueden partirse en dos líneas y comprimir el texto principal de la opción.

- [x] **Número:** 12
  - **Prioridad:** Media
  - **Ubicación:** `app/src/main/res/layout/item_media_card.xml`, líneas 33-47 (`mediaTag`).
  - **Problema:** `mediaTag` carece de `android:maxLines="1"` y `android:ellipsize="end"`; en tarjetas angostas de póster (`142dp`), etiquetas largas pueden ocupar varias líneas sobre la portada.

- [x] **Número:** 13
  - **Prioridad:** Media
  - **Ubicación:** `app/src/main/res/layout/activity_main.xml`, líneas 278-283 (`mediaRow`) y `app/src/main/java/com/fasthometv/launcher/MediaAdapter.kt`, línea 113.
  - **Problema:** `mediaRow` tiene una altura fija de `248dp` mientras `posterBox` mide `196dp`, dejando solo `52dp` fijos para `mediaTitle` (`14sp`) + `mediaMeta` (`11sp`); al subir el tamaño de fuente del sistema al 200%, el subtítulo `mediaMeta` queda recortado en la parte inferior.

- [x] **Número:** 14
  - **Prioridad:** Media
  - **Ubicación:** `app/src/main/res/layout/activity_main.xml`, líneas 80-95 (`weatherPill`).
  - **Problema:** El botón interactivo `weatherPill` tiene `wrap_content` con `paddingTop="6dp"` y `paddingBottom="6dp"` y texto de `11sp` (~27dp de alto total), incumpliendo el tamaño mínimo accesible de `48dp x 48dp` para controles interactivos.

- [x] **Número:** 15
  - **Prioridad:** Media
  - **Ubicación:** `app/src/main/res/layout/activity_main.xml`, líneas 111-130 (`networkPill`).
  - **Problema:** El botón `networkPill` tiene una altura efectiva menor a `48dp` (padding vertical de `6dp` + texto `11sp`) y carece de `android:minHeight="48dp"` y `android:minWidth="48dp"`.

- [x] **Número:** 16
  - **Prioridad:** Media
  - **Ubicación:** `app/src/main/res/layout/activity_main.xml`, líneas 132-151 (`inputsPill`).
  - **Problema:** El botón `inputsPill` tiene una altura efectiva menor a `48dp` sin `minHeight="48dp"`, dificultando la interacción táctil o con puntero aéreo (Air Mouse).

- [x] **Número:** 17
  - **Prioridad:** Media
  - **Ubicación:** `app/src/main/res/layout/activity_main.xml`, líneas 153-171 (`settings`).
  - **Problema:** El botón `settings` tiene una altura menor a `48dp` sin `minHeight="48dp"`, por debajo del estándar de accesibilidad de Android.

- [x] **Número:** 18
  - **Prioridad:** Media
  - **Ubicación:** `app/src/main/res/layout/activity_main.xml`, líneas 187-252 (`tabExplore`, `tabMovies`, `tabShows`, `tabSeries`).
  - **Problema:** Las cuatro pestañas de navegación multimedia tienen `paddingTop="5dp"`, `paddingBottom="5dp"` y `textSize="12sp"` (~26dp de altura), quedando muy por debajo del objetivo mínimo de `48dp` de altura accesible.

- [x] **Número:** 19
  - **Prioridad:** Media
  - **Ubicación:** `app/src/main/res/layout/activity_main.xml`, líneas 365-447 (`catAll`, `catRecent`, `catStreaming`, `catMedia`, `catTools`).
  - **Problema:** Los cinco filtros de categorías tienen `paddingTop="3dp"`, `paddingBottom="3dp"` y `textSize="10sp"` (~20dp de altura), tamaño excesivamente pequeño tanto para lectura en TV con baja visión como para el estándar táctil de `48dp`, y además la fila no está dentro de un `HorizontalScrollView` si el texto crece al 200%.

- [x] **Número:** 20
  - **Prioridad:** Media
  - **Ubicación:** `app/src/main/res/layout/item_app.xml`, líneas 24-30 y 32-38 (`banner` e `icon`), y `app/src/main/java/com/fasthometv/launcher/AppAdapter.kt`, líneas 93-101.
  - **Problema:** Tanto `banner` como `icon` tienen `android:contentDescription="@null"` y el adaptador no asigna una descripción accesible con `app.label` al contenedor o ícono para lectores de pantalla (TalkBack).

- [x] **Número:** 21
  - **Prioridad:** Media
  - **Ubicación:** `app/src/main/res/layout/item_media_card.xml`, líneas 19-24 (`posterImage`) y `app/src/main/java/com/fasthometv/launcher/MediaAdapter.kt`, líneas 129-131.
  - **Problema:** `posterImage` tiene `android:contentDescription="@null"` sin descripción dinámica del título y categoría de la película/serie para TalkBack.

- [x] **Número:** 22
  - **Prioridad:** Media
  - **Ubicación:** `app/src/main/res/layout/item_drawer_option.xml`, líneas 27-34 (`drawerIcon`).
  - **Problema:** `drawerIcon` define `android:contentDescription="@null"`, y aunque es decorativo junto al texto, `importantForAccessibility="no"` no está declarado explícitamente en los elementos decorativos del ítem.

- [x] **Número:** 23
  - **Prioridad:** Baja
  - **Ubicación:** `app/src/main/res/layout/activity_main.xml`, línea 328 (`pullDownHint`).
  - **Problema:** El color inicial en XML `#80FFFFFF` (blanco al 50% de opacidad) presenta bajo contraste sobre fondos intermedios antes de aplicar el tema, y usa texto hardcodeado `"⌄  Presiona ABAJO para revelar todas las aplicaciones"` fuera de `strings.xml`.

- [x] **Número:** 24
  - **Prioridad:** Baja
  - **Ubicación:** `app/src/main/res/layout/activity_main.xml`, líneas 66, 93, 128, 149, 169 (`greeting`, `weatherPill`, `networkPill`, `inputsPill`, `settings`).
  - **Problema:** Textos hardcodeados directamente en el XML de cabecera (`"Buenas tardes"`, `"⛅ Clima"`, `"Red"`, `"Entradas"`, `"Ajustes"`) en lugar de referenciar `@string/...` en `strings.xml` (incluso cuando `@string/network`, `@string/inputs` y `@string/settings` ya existen en `strings.xml`).

- [x] **Número:** 25
  - **Prioridad:** Baja
  - **Ubicación:** `app/src/main/res/layout/activity_main.xml`, líneas 200, 217, 234, 250 (`tabExplore`, `tabMovies`, `tabShows`, `tabSeries`).
  - **Problema:** Textos hardcodeados en XML (`"EXPLORA"`, `"PELÍCULAS"`, `"SHOWS"`, `"SERIES"`) fuera de `strings.xml`, impidiendo la localización a otros idiomas.

- [x] **Número:** 26
  - **Prioridad:** Baja
  - **Ubicación:** `app/src/main/res/layout/activity_main.xml`, líneas 361, 378, 395, 412, 429, 445 (`allAppsLabel`, `catAll`, `catRecent`, `catStreaming`, `catMedia`, `catTools`).
  - **Problema:** Textos hardcodeados en la barra de categorías (`"TODAS LAS APPS"`, `"Todas"`, `"Recientes"`, `"Streaming y TV"`, `"Reproductores"`, `"Herramientas"`) fuera de `strings.xml`.

- [x] **Número:** 27
  - **Prioridad:** Baja
  - **Ubicación:** `app/src/main/res/layout/activity_main.xml`, líneas 515 y 526 (`drawerHeaderTitle` y `drawerHeaderSubtitle`).
  - **Problema:** Textos hardcodeados en el encabezado del panel lateral (`"Configuración"` y `"Ajustes del Launcher y Sistema Android TV"`) fuera de `strings.xml`.

- [x] **Número:** 28
  - **Prioridad:** Baja
  - **Ubicación:** `app/src/main/res/layout/item_media_card.xml`, línea 45 (`mediaTag`) y `app/src/main/res/layout/item_app.xml`, línea 55 (`pinBadge`).
  - **Problema:** Textos hardcodeados `"DESTACADO"` y `"★"` directamente en los layouts de celdas en vez de `strings.xml`.

- [x] **Número:** 29
  - **Prioridad:** Baja
  - **Ubicación:** `app/src/main/res/layout/activity_main.xml`, líneas 269-284 (`exploreSection`) y líneas 464-480 (contenedor de `allGrid`).
  - **Problema:** Jerarquía con contenedores envolventes redundantes: `exploreSection` es un `LinearLayout` con un único hijo (`mediaRow`), y `allGrid` está envuelto en un `FrameLayout` de un solo hijo dentro de otro `LinearLayout`, agregando pasos de medición (`measure`/`layout`) innecesarios en cada frame.

