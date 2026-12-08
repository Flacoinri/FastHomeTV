package com.fasthometv.launcher

import android.app.ActivityManager
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.provider.Settings
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.PrintWriter
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object SystemCommandRunner {

    private const val LOCAL_BRIDGE_PORT = 5039

    /**
     * Lista blindada: JAMÁS permitir que ningún comando ADB desinstale, deshabilite, borre o cierre FastHomeTv.
     */
    val PROTECTED_PACKAGES = setOf(
        "com.fasthometv.launcher"
    )

    private val PACKAGE_NAME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$")

    val DEBLOAT_DISABLE_PACKAGES = listOf(
        "com.ipgglobe.upgrade",
        "com.ipgglobe.apkupgrade",
        "android.autoinstalls.config.com.ipgglobe",
        "com.ipg.apkadapter",
        "com.ipgglobe.stbcheck",
        "com.ipgglobe.bleremoteupgrade",
        "com.ipgglobe.agentService"
    )

    val DEBLOAT_UNINSTALL_PACKAGES = listOf(
        "com.ipgglobe.upgrade",
        "com.ipgglobe.apkupgrade",
        "android.autoinstalls.config.com.ipgglobe",
        "com.ipg.apkadapter",
        "com.ipgglobe.stbcheck",
        "com.ipgglobe.bleremoteupgrade",
        "com.ipgglobe.agentService",
        "com.google.android.tvlauncher",
        "com.amazon.amazonvideo.livingroom",
        "com.szjiuzhou.setupcustomizer",
        "com.google.android.videos",
        "com.google.android.play.games",
        "com.google.android.feedback",
        "com.google.android.backdrop"
    )

    fun isValidPackageName(pkg: String): Boolean {
        return PACKAGE_NAME_REGEX.matches(pkg)
    }

    /**
     * Escapa de forma estricta cualquier argumento de texto para shell POSIX usando comillas simples,
     * impidiendo sustitución de comandos $(...), `...`, variables $VAR o saltos de línea.
     */
    fun shellQuoteSingle(raw: String): String {
        val cleaned = raw.replace("\u0000", "").replace("\r", " ").replace("\n", " ")
        return "'" + cleaned.replace("'", "'\"'\"'") + "'"
    }

    /**
     * Verifica de forma estricta que ningún comando intente desinstalar, deshabilitar, limpiar,
     * forzar cierre o eliminar archivos de FastHomeTv, bloqueando también comodines y metacaracteres evasivos.
     */
    private fun isSafeCommand(cmd: String): Boolean {
        val normalized = cmd.lowercase().replace("\\s+".toRegex(), " ")
        if (normalized.contains("\u0000")) return false

        val destructiveVerbs = listOf(
            "uninstall",
            "disable",
            "disable-user",
            "disable-until-used",
            "pm clear",
            "cmd package clear",
            "force-stop",
            "am kill",
            "rm ",
            "rm\t",
            "rmdir",
            "suspend"
        )

        for (protectedPkg in PROTECTED_PACKAGES) {
            val target = protectedPkg.lowercase()
            val shortToken = "fasthometv"
            val mentionsProtected = normalized.contains(target) || normalized.contains(shortToken)
            if (mentionsProtected && destructiveVerbs.any { normalized.contains(it) }) {
                return false
            }
            // Bloquear evasión con comodines sobre comandos destructivos de paquetes
            if (destructiveVerbs.any { normalized.contains(it) } &&
                (normalized.contains("*") || normalized.contains("?") || normalized.contains("$(") || normalized.contains("`"))
            ) {
                return false
            }
        }
        return true
    }

    /**
     * Ejecuta un comando de sistema exigiendo un token criptográfico no vacío para cualquier puente local
     * (impidiendo ejecución sin autenticación por apps de terceros en localhost), o delegando en root (su) / sh
     * estándar con timeout estricto y drenaje de streams para evitar deadlocks.
     */
    fun execShellCommand(cmd: String, timeoutMs: Int = 4500, bridgeToken: String? = null): Pair<Boolean, String> {
        if (!isSafeCommand(cmd)) {
            return false to "Bloqueado por protección anti-desinstalación de FastHomeTv"
        }

        // 1. Puente ADB Shell Local (127.0.0.1:5039) SOLO si se provee un token criptográfico explícito no vacío
        if (!bridgeToken.isNullOrBlank()) {
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress("127.0.0.1", LOCAL_BRIDGE_PORT), 650)
                    socket.soTimeout = timeoutMs
                    val writer = PrintWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8), true)
                    val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                    writer.println("AUTH ${shellQuoteSingle(bridgeToken)}")
                    writer.println("$cmd; echo __EOF__; exit")
                    val response = StringBuilder()
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        if (line == "__EOF__") break
                        if (line == "__UNAUTHORIZED__") {
                            return false to "No autorizado en puente local"
                        }
                        response.append(line).append("\n")
                    }
                    return true to response.toString().trim()
                }
            } catch (_: Exception) {
            }
        }

        // 2. Intento con su (para TV Boxes rooteados) con timeout y drenaje seguro
        runProcessWithTimeout(arrayOf("su", "-c", cmd), timeoutMs)?.let { (ok, out) ->
            if (ok) return true to out
        }

        // 3. Intento con sh estándar con timeout y drenaje seguro
        return runProcessWithTimeout(arrayOf("sh", "-c", cmd), timeoutMs)
            ?: (false to "timeout")
    }

    private fun runProcessWithTimeout(command: Array<String>, timeoutMs: Int): Pair<Boolean, String>? {
        var process: Process? = null
        return try {
            process = ProcessBuilder(*command)
                .redirectErrorStream(true)
                .start()
            val p = process
            val outputBuilder = StringBuilder()
            val readerThread = Thread {
                try {
                    p.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                        var line: String?
                        while (reader.readLine().also { line = it } != null) {
                            if (outputBuilder.length < 16_384) {
                                outputBuilder.append(line).append('\n')
                            }
                        }
                    }
                } catch (_: Exception) {
                }
            }
            readerThread.isDaemon = true
            readerThread.start()

            val finished = p.waitFor(timeoutMs.toLong().coerceAtLeast(500L), TimeUnit.MILLISECONDS)
            if (!finished) {
                p.destroyForcibly()
                return false to "timeout"
            }
            readerThread.join(300L)
            (p.exitValue() == 0) to outputBuilder.toString().trim()
        } catch (e: Exception) {
            process?.destroyForcibly()
            null
        }
    }

    fun isBatteryOptimizationIgnored(context: Context): Boolean {
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun isDefaultHomeLauncher(context: Context): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val res = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            res?.activityInfo?.packageName == context.packageName
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Activa automáticamente el Servicio de Accesibilidad, el lector de sesiones multimedia (Spotify/SoundCloud),
     * protege FastHomeTv contra cierre o desinstalación y otorga permisos de sistema.
     */
    fun enableAccessibilityAndDefaultHome(context: Context): Boolean {
        val pkg = context.packageName
        if (!isValidPackageName(pkg)) return false
        val accComponent = "$pkg/${LauncherAccessibilityService::class.java.name}"
        val notifComponent = "$pkg/${MediaSessionBridgeService::class.java.name}"
        var ok = false

        val shellCmd = buildString {
            append("pm enable $pkg; ")
            append("pm grant $pkg android.permission.WRITE_SECURE_SETTINGS; ")
            append("pm grant $pkg android.permission.MEDIA_CONTENT_CONTROL; ")
            append("appops set $pkg ACCESS_RESTRICTED_SETTINGS allow; ")
            append("cmd appops set $pkg ACCESS_RESTRICTED_SETTINGS allow; ")
            append("cmd appops set $pkg RUN_IN_BACKGROUND allow; ")
            append("cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow; ")
            append("settings put secure enabled_accessibility_services $accComponent; ")
            append("settings put secure accessibility_enabled 1; ")
            append("cmd notification allow_listener $notifComponent; ")
            append("settings put secure enabled_notification_listeners $notifComponent; ")
            append("cmd package set-home-activity $pkg/.MainActivity; ")
            append("dumpsys deviceidle whitelist +$pkg; ")
            append("settings put secure screensaver_components $pkg/.ClockDream; ")
            append("settings put secure screensaver_enabled 1")
        }
        val (shellOk, _) = execShellCommand(shellCmd)

        try {
            val cr = context.contentResolver
            val currentAcc = Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
            val updatedAcc = when {
                currentAcc.isBlank() -> accComponent
                !currentAcc.contains(accComponent) -> "$currentAcc:$accComponent"
                else -> currentAcc
            }
            Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, updatedAcc)
            Settings.Secure.putInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 1)

            val currentNotif = Settings.Secure.getString(cr, "enabled_notification_listeners") ?: ""
            val updatedNotif = when {
                currentNotif.isBlank() -> notifComponent
                !currentNotif.contains(notifComponent) -> "$currentNotif:$notifComponent"
                else -> currentNotif
            }
            Settings.Secure.putString(cr, "enabled_notification_listeners", updatedNotif)
            ok = true
        } catch (_: Exception) {
        }

        return ok || shellOk || LauncherAccessibilityService.isEnabled(context)
    }

    /**
     * Ejecuta TODOS los comandos ADB de optimización, desinstalación de bloatware,
     * bloqueo de actualizaciones OTA, mejora de velocidad 0.5x y blindaje de FastHomeTv.
     */
    fun runFullAdbOptimizationSuite(
        context: Context,
        onProgress: (String) -> Unit
    ): String {
        val myPkg = context.packageName
        if (!isValidPackageName(myPkg)) return "Nombre de paquete inválido"
        onProgress("1/5 Blindando FastHomeTv ($myPkg) y aplicando bloqueo OTA + velocidad 0.5x...")
        try {
            val cr = context.contentResolver
            Settings.Global.putInt(cr, "ota_disable_automatic_update", 1)
            Settings.Global.putInt(cr, "auto_update_apps", 0)
            Settings.Global.putFloat(cr, Settings.Global.WINDOW_ANIMATION_SCALE, 0.5f)
            Settings.Global.putFloat(cr, Settings.Global.TRANSITION_ANIMATION_SCALE, 0.5f)
            Settings.Global.putFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 0.5f)
        } catch (_: Exception) {
        }

        execShellCommand(
            "pm enable $myPkg; " +
                "dumpsys deviceidle whitelist +$myPkg; " +
                "settings put global ota_disable_automatic_update 1; " +
                "settings put global auto_update_apps 0; " +
                "settings put global window_animation_scale 0.5; " +
                "settings put global transition_animation_scale 0.5; " +
                "settings put global animator_duration_scale 0.5"
        )

        onProgress("2/5 Desactivando servicios de telemetría y actualización de operadora...")
        for (pkg in DEBLOAT_DISABLE_PACKAGES) {
            if (pkg == myPkg || pkg in PROTECTED_PACKAGES || !isValidPackageName(pkg)) continue
            execShellCommand("pm disable-user --user 0 $pkg")
        }

        onProgress("3/5 Desinstalando bloatware (protegiendo siempre a FastHomeTv)...")
        for (pkg in DEBLOAT_UNINSTALL_PACKAGES) {
            if (pkg == myPkg || pkg in PROTECTED_PACKAGES || !isValidPackageName(pkg)) continue
            execShellCommand("pm uninstall --user 0 $pkg")
        }

        onProgress("4/5 Forzando FastHomeTv (Accesibilidad + Media + Launcher Predeterminado)...")
        enableAccessibilityAndDefaultHome(context)

        onProgress("5/5 Limpiando caché (2G) y compilando paquetes en speed-profile...")
        execShellCommand("pm trim-caches 2G", timeoutMs = 6000)
        execShellCommand("cmd package compile -m speed-profile -a", timeoutMs = 15000)

        return "Optimización completada (FastHomeTv blindado • OTA bloqueado • Animaciones 0.5x • Bloatware limpio)"
    }

    /**
     * Suspender / Apagar pantalla del dispositivo (Deco / TV Box / Google TV).
     */
    fun sleepDevice(context: Context) {
        Thread {
            val (ok, _) = execShellCommand("input keyevent 223")
            if (ok) return@Thread

            enableAccessibilityAndDefaultHome(context)
            if (LauncherAccessibilityService.lockScreen()) {
                return@Thread
            }

            try {
                context.startActivity(
                    Intent(Intent.ACTION_MAIN)
                        .setClassName("com.android.systemui", "com.android.systemui.Somnambulator")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
            }
        }.start()
    }

    /**
     * Reiniciar físicamente el Decodificador / TV Box / Android TV.
     */
    fun rebootDevice(context: Context) {
        Thread {
            val (ok, _) = execShellCommand("svc power reboot || reboot")
            if (ok) return@Thread

            try {
                val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                pm?.reboot(null)
                return@Thread
            } catch (_: Exception) {
            }

            // Broadcast restringido exclusivamente con permiso de sistema para evitar intercepción por terceros
            try {
                context.sendBroadcast(
                    Intent("com.android.tv.settings.REBOOT_DEVICE")
                        .setClassName("com.android.tv.settings", "com.android.tv.settings.DeviceSettingBroadcastReceiver"),
                    "android.permission.REBOOT"
                )
            } catch (_: Exception) {
            }

            enableAccessibilityAndDefaultHome(context)
            if (!LauncherAccessibilityService.showPowerDialog()) {
                try {
                    context.startActivity(
                        Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (_: Exception) {
                }
            }
        }.start()
    }

    /**
     * Apagar el Decodificador / Abrir el menú nativo de Apagado y Reinicio de Android TV.
     */
    fun showSystemPowerMenuOrShutdown(context: Context, directShutdown: Boolean = false) {
        Thread {
            if (directShutdown) {
                val (ok, _) = execShellCommand("svc power shutdown || reboot -p || input keyevent 26")
                if (ok) return@Thread
            }

            enableAccessibilityAndDefaultHome(context)
            if (LauncherAccessibilityService.showPowerDialog()) {
                return@Thread
            }

            val (ok, _) = execShellCommand("input keyevent --longpress 26")
            if (ok) return@Thread

            try {
                context.startActivity(
                    Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
            }
        }.start()
    }

    fun getRamAndStorageSummary(context: Context): String {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val freeRamMb = (memInfo.availMem / (1024 * 1024)).coerceAtLeast(0)
        val totalRamMb = (memInfo.totalMem / (1024 * 1024)).coerceAtLeast(1)
        val usedRamMb = (totalRamMb - freeRamMb).coerceAtLeast(0)
        val usedPct = ((usedRamMb * 100) / totalRamMb).coerceIn(0, 100)

        val freeDiskMb = getFreeStorageMb()
        return "RAM Libre: ${freeRamMb} MB / ${totalRamMb} MB (${usedPct}% en uso) • Espacio libre: ${freeDiskMb} MB"
    }

    fun getFreeRamMb(context: Context): Long {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            (memInfo.availMem / (1024 * 1024)).coerceAtLeast(0)
        } catch (_: Exception) {
            0L
        }
    }

    fun getFreeStorageMb(): Long {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            (stat.availableBytes / (1024 * 1024)).coerceAtLeast(0)
        } catch (_: Exception) {
            0L
        }
    }

    fun clearAllAppsCache(context: Context): String {
        val beforeDiskMb = getFreeStorageMb()
        try {
            context.cacheDir?.deleteRecursively()
            context.externalCacheDir?.deleteRecursively()
        } catch (_: Exception) {
        }
        execShellCommand("pm trim-caches 999G; pm trim-caches 32G; pm trim-caches 4G", timeoutMs = 8000)
        val afterDiskMb = getFreeStorageMb()
        val gainedMb = (afterDiskMb - beforeDiskMb).coerceAtLeast(0)
        return if (gainedMb > 0) {
            "Caché de todas las apps eliminado (+${gainedMb} MB recuperados • ${afterDiskMb} MB libres)"
        } else {
            "Caché de todas las aplicaciones vaciado (${afterDiskMb} MB disponibles en disco)"
        }
    }

    fun optimizeRamAndCloseBackgroundApps(
        context: Context,
        installedPackages: List<String>
    ): String {
        val beforeRam = getFreeRamMb(context)
        val myPkg = context.packageName
        val systemKeep = setOf(
            myPkg,
            "com.fasthometv.launcher",
            "com.android.systemui",
            "com.android.tv.settings",
            "com.droidlogic.tv.settings",
            "com.google.android.katniss",
            "com.google.android.gms",
            "com.google.android.gsf",
            "android"
        )

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        var closedCount = 0
        val shellForceStops = StringBuilder("am kill-all")

        for (pkg in installedPackages) {
            if (pkg in systemKeep || pkg in PROTECTED_PACKAGES || !isValidPackageName(pkg)) continue
            try {
                am?.killBackgroundProcesses(pkg)
                closedCount++
            } catch (_: Exception) {
            }
            shellForceStops.append("; am force-stop ").append(pkg)
        }

        execShellCommand(shellForceStops.toString(), timeoutMs = 8000)
        System.gc()
        Runtime.getRuntime().gc()

        try {
            Thread.sleep(250)
        } catch (_: Exception) {
        }

        val afterRam = getFreeRamMb(context)
        val freedMb = (afterRam - beforeRam).coerceAtLeast(0)
        return if (freedMb > 0) {
            "¡RAM optimizada! $closedCount apps cerradas en 2do plano (+${freedMb} MB liberados • ${afterRam} MB libres)"
        } else {
            "¡RAM optimizada! $closedCount apps en 2do plano cerradas (${afterRam} MB libres)"
        }
    }

    fun runTurboBoostAll(
        context: Context,
        installedPackages: List<String>,
        onProgress: (String) -> Unit
    ): String {
        val beforeRam = getFreeRamMb(context)
        val beforeDisk = getFreeStorageMb()

        onProgress("1/3 Cerrando aplicaciones abiertas en segundo plano...")
        optimizeRamAndCloseBackgroundApps(context, installedPackages)

        onProgress("2/3 Eliminando caché de todas las aplicaciones instaladas...")
        clearAllAppsCache(context)

        onProgress("3/3 Compactando memoria RAM y acelerando interfaz a 0.5x...")
        try {
            val cr = context.contentResolver
            Settings.Global.putFloat(cr, Settings.Global.WINDOW_ANIMATION_SCALE, 0.5f)
            Settings.Global.putFloat(cr, Settings.Global.TRANSITION_ANIMATION_SCALE, 0.5f)
            Settings.Global.putFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 0.5f)
        } catch (_: Exception) {
        }
        execShellCommand(
            "settings put global window_animation_scale 0.5; " +
                "settings put global transition_animation_scale 0.5; " +
                "settings put global animator_duration_scale 0.5"
        )
        System.gc()

        val afterRam = getFreeRamMb(context)
        val afterDisk = getFreeStorageMb()
        val ramDiff = (afterRam - beforeRam).coerceAtLeast(0)
        val diskDiff = (afterDisk - beforeDisk).coerceAtLeast(0)

        return "¡Turbo Boost completado! RAM libre: ${afterRam} MB (+${ramDiff} MB) • Disco libre: ${afterDisk} MB (+${diskDiff} MB)"
    }

    /**
     * Envía una orden directa al Asistente de Google integrado en el Android TV (com.google.android.katniss)
     * usando Intents nativos seguros y comillas simples POSIX estrictas para impedir cualquier inyección de comandos.
     */
    fun sendGoogleHomeAssistantCommand(context: Context, commandText: String) {
        val sanitized = commandText.trim().take(160)
        if (sanitized.isBlank()) return

        Thread {
            // 1. Primero intento por Intent nativo de Android (sin pasar por shell)
            val intents = listOf(
                Intent("com.google.android.googlequicksearchbox.GOOGLE_SEARCH").apply {
                    setPackage("com.google.android.katniss")
                    putExtra(SearchManager.QUERY, sanitized)
                    putExtra(SearchManager.USER_QUERY, sanitized)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
                Intent("android.speech.action.WEB_SEARCH").apply {
                    setPackage("com.google.android.katniss")
                    putExtra(SearchManager.QUERY, sanitized)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://assistant.google.com/search?q=${URLEncoder.encode(sanitized, "UTF-8")}")
                ).apply {
                    setPackage("com.google.android.katniss")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            for (intent in intents) {
                try {
                    val resolved = context.packageManager.resolveActivity(intent, 0)
                    if (resolved != null) {
                        context.startActivity(intent)
                        return@Thread
                    }
                } catch (_: Exception) {
                }
            }

            // 2. Fallback vía Shell local usando comillas simples POSIX estrictas (sin expansión de $ ni ` `)
            val safeQuoted = shellQuoteSingle(sanitized)
            val cmd = "am start -n com.google.android.katniss/com.google.android.apps.tvsearch.app.launch.trampoline.SearchActivityTrampoline " +
                "-a com.google.android.googlequicksearchbox.GOOGLE_SEARCH " +
                "--es query $safeQuoted --es ${SearchManager.USER_QUERY} $safeQuoted"
            val (ok, _) = execShellCommand(cmd)
            if (ok) return@Thread

            try {
                context.startActivity(Intent(Intent.ACTION_ASSIST).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
            }
        }.start()
    }

    /**
     * Envía un evento de tecla multimedia universal (Play/Pause, Next, Previous) compatible con cualquier reproductor.
     */
    fun dispatchMediaKeyFallback(context: Context, keyCode: Int) {
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
            if (am != null) {
                val down = android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, keyCode)
                val up = android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, keyCode)
                am.dispatchMediaKeyEvent(down)
                am.dispatchMediaKeyEvent(up)
                return
            }
        } catch (_: Exception) {
        }
        val safeCode = keyCode.coerceIn(0, 300)
        Thread {
            execShellCommand("input keyevent $safeCode")
        }.start()
    }
}
