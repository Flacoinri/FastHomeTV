# Auditoría de Lógica, Estabilidad y Prevención de Crashes — FastHomeTv

- [x] **Número:** 1
  - **Gravedad:** Crítica (cierra la app)
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, método `closeSideDrawer`, línea 1263.
  - **Problema:** Uso inseguro del operador `!!` sobre `window.currentFocus` (`isDescendantOf(window.currentFocus!!, drawerList)`): `window.currentFocus` es una propiedad dinámica que consulta el árbol de vistas en cada llamada; si el foco cambia a `null` justo entre la comprobación `window.currentFocus == null` y la segunda lectura `window.currentFocus!!` (por ejemplo, al abrir otra Activity o cambiar visibilidad), lanza `NullPointerException` y cierra el launcher.

- [x] **Número:** 2
  - **Gravedad:** Alta
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, propiedad `bgExecutor` (línea 109) y método `onDestroy` (líneas 431-439).
  - **Problema:** Fuga de hilos y memoria (`ExecutorService` leak): `bgExecutor` (`Executors.newSingleThreadExecutor()`) nunca se cierra con `bgExecutor.shutdownNow()` en `onDestroy()`, manteniendo viva la referencia a la instancia destruida de `MainActivity` mientras haya tareas de red o comandos ADB en cola.

- [x] **Número:** 3
  - **Gravedad:** Alta
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, propiedades `mediaCatalog` (línea 126), `seedCuratedMedia` (línea 910) y `fetchMediaArtworkAsync` (líneas 953-996).
  - **Problema:** Condición de carrera y mutación no sincronizada entre hilos: `mediaCatalog` se limpia y modifica en el hilo principal (`seedCuratedMedia`) mientras `bgExecutor` muta `item.bitmap` en segundo plano; además, `bitmapCache` guarda `Bitmap` sin límite de memoria (`LruCache`) y si se recicla o acumula tras rotaciones prolongadas puede provocar `OutOfMemoryError` en decodificadores con 1 GB de RAM.

- [x] **Número:** 4
  - **Gravedad:** Alta
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, método `loadAppsFromPackageManager` (líneas 3861-3887), llamado desde `refresh()` en `onResume()` (línea 3376) y `pkgReceiver` (línea 149).
  - **Problema:** Operación pesada de I/O y gráficos en el hilo principal (riesgo de ANR / congelamiento de pantalla): cuando `cachedRawApps` es `null` (al iniciar la app o instalar/desinstalar cualquier paquete), `queryIntentActivities`, `loadLabel`, `loadIcon`, `loadBanner` y la lectura píxel por píxel de `extractAccentColor` se ejecutan síncronamente en el Main Thread.

- [x] **Número:** 5
  - **Gravedad:** Alta
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, métodos `showPerformanceDrawer` (línea 1599) y `showUnifiedSettingsDrawer` (línea 1294), llamando a `SystemCommandRunner.getFreeStorageMb()` (línea 410).
  - **Problema:** Lectura de sistema de archivos `StatFs(Environment.getDataDirectory().path)` y consultas a `PackageManager` (`isDefaultHomeLauncher`) ejecutadas directamente en el hilo principal cada vez que el usuario abre el menú de Configuración.

- [x] **Número:** 6
  - **Gravedad:** Alta
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/SystemCommandRunner.kt`, método `execShellCommand`, líneas 107-111 y líneas 118-121.
  - **Problema:** Bloqueo indefinido de hilos (Deadlock) al ejecutar `Runtime.getRuntime().exec(...)`: se llama a `p.waitFor()` sin límite de tiempo (`waitFor(timeout, TimeUnit.MILLISECONDS)`), sin cerrar ni drenar `errorStream`, y sin destruir el proceso (`p.destroyForcibly()`). Si `su` o `sh` espera confirmación o llena el buffer de `stderr`, el hilo único `bgExecutor` queda colgado permanentemente y dejan de funcionar el clima, las portadas y todas las funciones ADB.

- [x] **Número:** 7
  - **Gravedad:** Alta
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, métodos `fetchMediaArtworkAsync` (líneas 974-1001), `resolveLiveArtworkUrl` (líneas 1021-1080) y `fetchLiveWeather` (líneas 3267-3322).
  - **Problema:** Fuga de conexiones y descriptores de red (`HttpURLConnection` leak): `conn.disconnect()` no está dentro de un bloque `finally`, y `conn.inputStream` no se cierra con `.use { ... }`; si ocurre una excepción de red o timeout a mitad de lectura, los sockets quedan abiertos sin cerrarse.

- [x] **Número:** 8
  - **Gravedad:** Media
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, callbacks de `mainHandler.post` en `showPerformanceDrawer` (líneas 1626-1630, 1644-1647, 1661-1664), `showForceStopAppsDrawer` (línea 1784), `triggerHomeAssistantWebhook` (línea 2073), `showDefaultLauncherDrawer` (línea 2522) y `showAdbOptimizationDrawer` (línea 2728).
  - **Problema:** Actualización de vistas y apertura de `Toast` / paneles sobre una `Activity` potencialmente finalizada: los `Runnable` enviados desde `bgExecutor` a `mainHandler.post` no comprueban `if (isFinishing || isDestroyed) return@post` antes de tocar vistas o llamar a `show...Drawer()`.

- [x] **Número:** 9
  - **Gravedad:** Media
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, métodos `showNexxtDeviceNamesDialog` (línea 1997), `showCustomGoogleHomeCommandDialog` (línea 2036) y `showHomeAssistantConfigDialog` (línea 2164).
  - **Problema:** Posible crash `WindowManager$BadTokenException` y fuga de ventana (`WindowLeaked`): las referencias a los `AlertDialog` abiertos no se guardan ni se cierran con `dismiss()` en `onDestroy()`, y tampoco se verifica `!isFinishing && !isDestroyed` antes de invocar `.show()`.

- [x] **Número:** 10
  - **Gravedad:** Media
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, métodos `showPerformanceDrawer` (línea 1620), `showAdbOptimizationDrawer` (línea 2722) y `showDefaultLauncherDrawer` (línea 2519).
  - **Problema:** Ejecución duplicada por pulsaciones repetidas (doble clic en botón OK del control remoto): no existe bandera de bloqueo (`isTaskRunning`) mientras corre `runTurboBoostAll` o `runFullAdbOptimizationSuite`, permitiendo encolar múltiples desinstalaciones/compilaciones ART pesadas seguidas si el usuario presiona OK varias veces.

- [x] **Número:** 11
  - **Gravedad:** Media
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/AppAdapter.kt` (línea 42) y `app/src/main/java/com/fasthometv/launcher/MediaAdapter.kt` (línea 39).
  - **Problema:** Riesgo de colisión de IDs estables en `RecyclerView`: `getItemId` devuelve `pkg.hashCode().toLong()` e `id.hashCode().toLong()` (un `Int` de 32 bits convertido a `Long`); si dos paquetes producen el mismo `hashCode()` de 32 bits con `setHasStableIds(true)`, `RecyclerView` lanza `IllegalStateException` o mezcla vistas al actualizar la lista.

- [x] **Número:** 12
  - **Gravedad:** Media
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, métodos `saveFavList` (línea 3648) y `getOrderedFavList` (línea 3636).
  - **Problema:** Serialización frágil de listas mediante `joinToString(",")` y `split(",")` sin validación de delimitadores, además de mutar o guardar `StringSet` en `SharedPreferences` en varios puntos sin garantizar inmutabilidad defensiva previa en todas las lecturas.

- [x] **Número:** 13
  - **Gravedad:** Media
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/LauncherAccessibilityService.kt`, línea 15 (`var instance: LauncherAccessibilityService? = null`).
  - **Problema:** Referencia estática directa a una instancia de `Service` (`Context`) en un `companion object`; aunque se limpia en `onUnbind` y `onDestroy`, si el sistema mata o recrea conexiones concurrentes (bind/unbind solapados), `onUnbind` de una instancia anterior puede poner `instance = null` sobrescribiendo una nueva instancia recién conectada (`if (instance === this) instance = null`).

- [x] **Número:** 14
  - **Gravedad:** Media
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, línea 252 (`registerReceiver(pkgReceiver, pkgFilter)`).
  - **Problema:** En Android 14 (API 34, `compileSdk = 34` / `targetSdk = 34`), llamar a `registerReceiver` sin especificar explícitamente `Context.RECEIVER_EXPORTED` o `Context.RECEIVER_NOT_EXPORTED` puede provocar problemas de compatibilidad o `SecurityException` si se modifica el filtro a acciones no protegidas por el sistema.

- [x] **Número:** 15
  - **Gravedad:** Media
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, método `dispatchKeyEvent` (línea 3573).
  - **Problema:** Lógica rígida de columnas asumiendo siempre 6 columnas (`if (pos in 0..5)`): si en algún momento cambia el `spanCount` del `GridLayoutManager`, la navegación hacia arriba desde la primera fila fallará o subirá desde la segunda fila por usar el literal `5` en vez de leer `(allGrid.layoutManager as? GridLayoutManager)?.spanCount`.

- [x] **Número:** 16
  - **Gravedad:** Baja
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, método `extractAccentColor` (líneas 3891-3894).
  - **Problema:** Mutación directa de los límites (`drawable.setBounds(0, 0, 24, 24)`) sobre el mismo `Drawable` de ícono o banner que luego se asigna a los `ImageView` de la lista (`AppEntry`), sin restaurar sus `bounds` originales ni usar `drawable.mutate()`, lo que puede alterar el renderizado de ciertos `Drawable` compartidos.

- [x] **Número:** 17
  - **Gravedad:** Baja
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, método `onCreate` (líneas 162-163) y restauración de estado.
  - **Problema:** Pérdida de estado transitorio al recrear la `Activity` (por ejemplo al pulsar "Reiniciar Interfaz de FastHomeTv" con `recreate()` o cambios de configuración): `isAppsExpanded` y `selectedCategory` no se guardan en `onSaveInstanceState`, reiniciando siempre la vista contraída y el filtro a `"ALL"`.

- [x] **Número:** 18
  - **Gravedad:** Baja
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/ClockDream.kt`, método `driftClock` (líneas 94-105) y `onDreamingStopped` (líneas 83-86).
  - **Problema:** Al detenerse el salvapantallas (`onDreamingStopped`), se cancela `moveRunnable` del `Handler`, pero no se cancela la animación en curso de `clockContainer.animate().cancel()`, dejando activo el callback `withEndAction` sobre la vista desconectada.

- [x] **Número:** 19
  - **Gravedad:** Baja
  - **Ubicación:** `app/src/main/java/com/fasthometv/launcher/MainActivity.kt`, método `showPowerDrawer` (líneas 2199-2201, 2222-2224, 2235-2237).
  - **Problema:** Los `Runnable` anónimos creados con `mainHandler.postDelayed({ ... }, 100L)` no se guardan ni se limpian en `onDestroy()`, reteniendo implícitamente `this` (`MainActivity`) si la actividad se cierra durante esa ventana.

