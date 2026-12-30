package com.example.emulator

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.example.data.local.RomItemEntity
import com.example.data.model.ConsoleSystem
import java.io.File

data class DetectedEmulator(
    val id: String,
    val displayName: String,
    val packageName: String,
    val activityName: String?,
    val isRetroArch: Boolean = false
)

sealed class LaunchResult {
    data object LaunchedBuiltinChip8 : LaunchResult()
    data class LaunchedExternal(val emulatorName: String) : LaunchResult()
    data class MissingEmulator(val message: String) : LaunchResult()
    data class Error(val message: String) : LaunchResult()
}

class EmulatorLauncher(private val context: Context) {

    private val knownEmulators = listOf(
        DetectedEmulator(
            id = "retroarch64",
            displayName = "RetroArch (64-bit)",
            packageName = "com.retroarch.aarch64",
            activityName = "com.retroarch.browser.retroactivity.RetroActivityFuture",
            isRetroArch = true
        ),
        DetectedEmulator(
            id = "retroarch",
            displayName = "RetroArch",
            packageName = "com.retroarch",
            activityName = "com.retroarch.browser.retroactivity.RetroActivityFuture",
            isRetroArch = true
        ),
        DetectedEmulator(
            id = "retroarch32",
            displayName = "RetroArch (32-bit)",
            packageName = "com.retroarch.ra32",
            activityName = "com.retroarch.browser.retroactivity.RetroActivityFuture",
            isRetroArch = true
        ),
        DetectedEmulator(
            id = "lemuroid",
            displayName = "Lemuroid",
            packageName = "com.swordfish.lemuroid",
            activityName = null
        ),
        DetectedEmulator(
            id = "ppsspp",
            displayName = "PPSSPP",
            packageName = "org.ppsspp.ppsspp",
            activityName = null
        ),
        DetectedEmulator(
            id = "ppsspp_gold",
            displayName = "PPSSPP Gold",
            packageName = "org.ppsspp.ppssppgold",
            activityName = null
        ),
        DetectedEmulator(
            id = "duckstation",
            displayName = "DuckStation",
            packageName = "com.github.stenzek.duckstation",
            activityName = null
        ),
        DetectedEmulator(
            id = "dolphin",
            displayName = "Dolphin",
            packageName = "org.dolphinemu.dolphinemu",
            activityName = null
        ),
        DetectedEmulator(
            id = "melonds",
            displayName = "melonDS",
            packageName = "me.magnum.melonds",
            activityName = null
        ),
        DetectedEmulator(
            id = "drastic",
            displayName = "DraStic",
            packageName = "com.dsemu.drastic",
            activityName = null
        ),
        DetectedEmulator(
            id = "snes9x",
            displayName = "Snes9x EX+",
            packageName = "com.explusalpha.Snes9xPlus",
            activityName = null
        ),
        DetectedEmulator(
            id = "myboy",
            displayName = "My Boy!",
            packageName = "com.fastemulator.gba",
            activityName = null
        )
    )

    fun getInstalledEmulators(): List<DetectedEmulator> {
        val pm = context.packageManager
        return knownEmulators.filter { emu -> isPackageInstalled(pm, emu.packageName) }
    }

    fun launchRom(rom: RomItemEntity, preferredPackage: String = "auto"): LaunchResult {
        val system = ConsoleSystem.fromWebRcadeType(rom.systemId)
        val file = File(rom.localFilePath)
        if (!file.exists()) {
            return LaunchResult.Error("Arquivo ROM não encontrado no armazenamento do app.")
        }

        // Built-in native Kotlin CHIP-8 VM (zero WebGL)
        if (system == ConsoleSystem.CHIP8 || rom.fileName.endsWith(".ch8", true) || rom.fileName.endsWith(".c8", true)) {
            return LaunchResult.LaunchedBuiltinChip8
        }

        val installed = getInstalledEmulators()
        val chosen = if (preferredPackage != "auto") {
            installed.firstOrNull { it.packageName == preferredPackage } ?: pickBestForSystem(system, installed)
        } else {
            pickBestForSystem(system, installed)
        }

        val contentUri: Uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrElse {
            return LaunchResult.Error("Falha ao preparar URI segura da ROM.")
        }

        if (chosen != null) {
            return runCatching {
                val intent = if (chosen.isRetroArch && chosen.activityName != null) {
                    Intent(Intent.ACTION_MAIN).apply {
                        component = ComponentName(chosen.packageName, chosen.activityName)
                        putExtra("ROM", file.absolutePath)
                        if (system.retroArchCore.isNotBlank()) {
                            putExtra(
                                "LIBRETRO",
                                "/data/data/${chosen.packageName}/cores/${system.retroArchCore}"
                            )
                        }
                        putExtra("CONFIGFILE", "/storage/emulated/0/Android/data/${chosen.packageName}/files/retroarch.cfg")
                        data = contentUri
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                } else {
                    Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(contentUri, "application/octet-stream")
                        setPackage(chosen.packageName)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(intent)
                LaunchResult.LaunchedExternal(chosen.displayName)
            }.getOrElse {
                trySystemChooser(contentUri, rom.title)
            }
        }

        return trySystemChooser(contentUri, rom.title)
    }

    private fun trySystemChooser(uri: Uri, title: String): LaunchResult {
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/octet-stream")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val canResolve = viewIntent.resolveActivity(context.packageManager) != null
        return if (canResolve) {
            runCatching {
                val chooser = Intent.createChooser(viewIntent, "Abrir $title com...").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
                LaunchResult.LaunchedExternal("App externo")
            }.getOrElse {
                LaunchResult.MissingEmulator("Nenhum emulador nativo compatível instalado.")
            }
        } else {
            LaunchResult.MissingEmulator(
                "Instale um emulador nativo (RetroArch, Lemuroid, PPSSPP, DuckStation ou melonDS) para executar esta ROM sem WebGL."
            )
        }
    }

    private fun pickBestForSystem(
        system: ConsoleSystem,
        installed: List<DetectedEmulator>
    ): DetectedEmulator? {
        return when (system) {
            ConsoleSystem.PSP -> installed.firstOrNull { it.packageName.contains("ppsspp") }
            ConsoleSystem.PSX -> installed.firstOrNull { it.packageName.contains("duckstation") }
            ConsoleSystem.NDS -> installed.firstOrNull { it.packageName.contains("melonds") || it.packageName.contains("drastic") }
            ConsoleSystem.SNES -> installed.firstOrNull { it.packageName.contains("Snes9x") }
            ConsoleSystem.GBA -> installed.firstOrNull { it.packageName.contains("fastemulator") }
            else -> null
        } ?: installed.firstOrNull { it.isRetroArch } ?: installed.firstOrNull()
    }

    private fun isPackageInstalled(pm: PackageManager, packageName: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        }.getOrDefault(false)
    }
}
