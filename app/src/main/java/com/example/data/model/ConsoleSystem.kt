package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class ConsoleSystem(
    val id: String,
    val displayName: String,
    val shortName: String,
    val webRcadeTypes: List<String>,
    val extensions: List<String>,
    val retroArchCore: String,
    val raConsoleId: Int?,
    val badgeColorHex: Long,
    val isBuiltInNative: Boolean = false
) {
    CHIP8(
        id = "chip8",
        displayName = "CHIP-8 Nativo",
        shortName = "CH8",
        webRcadeTypes = listOf("chip8", "ch8", "c8"),
        extensions = listOf("ch8", "c8", "rom"),
        retroArchCore = "",
        raConsoleId = null,
        badgeColorHex = 0xFFFFFFFF,
        isBuiltInNative = true
    ),
    NES(
        id = "nes",
        displayName = "Nintendo (NES)",
        shortName = "NES",
        webRcadeTypes = listOf("nes", "fceumm", "famicom"),
        extensions = listOf("nes", "fds", "unf", "unif", "zip"),
        retroArchCore = "fceumm_libretro_android.so",
        raConsoleId = 7,
        badgeColorHex = 0xFFE6E6E6
    ),
    SNES(
        id = "snes",
        displayName = "Super Nintendo",
        shortName = "SNES",
        webRcadeTypes = listOf("snes", "snes9x", "sfc"),
        extensions = listOf("sfc", "smc", "fig", "swc", "zip"),
        retroArchCore = "snes9x_libretro_android.so",
        raConsoleId = 3,
        badgeColorHex = 0xFFD9D9D9
    ),
    GBA(
        id = "gba",
        displayName = "Game Boy Advance",
        shortName = "GBA",
        webRcadeTypes = listOf("gba", "mgba", "vba"),
        extensions = listOf("gba", "agb", "zip"),
        retroArchCore = "mgba_libretro_android.so",
        raConsoleId = 5,
        badgeColorHex = 0xFFCCCCCC
    ),
    GB(
        id = "gb",
        displayName = "Game Boy",
        shortName = "GB",
        webRcadeTypes = listOf("gb", "gambatte"),
        extensions = listOf("gb", "zip"),
        retroArchCore = "gambatte_libretro_android.so",
        raConsoleId = 4,
        badgeColorHex = 0xFFC0C0C0
    ),
    GBC(
        id = "gbc",
        displayName = "Game Boy Color",
        shortName = "GBC",
        webRcadeTypes = listOf("gbc"),
        extensions = listOf("gbc", "zip"),
        retroArchCore = "gambatte_libretro_android.so",
        raConsoleId = 6,
        badgeColorHex = 0xFFE0E0E0
    ),
    GENESIS(
        id = "genesis",
        displayName = "Mega Drive / Genesis",
        shortName = "MD",
        webRcadeTypes = listOf("genesis", "md", "megadrive", "genplusgx"),
        extensions = listOf("md", "gen", "smd", "bin", "zip"),
        retroArchCore = "genesis_plus_gx_libretro_android.so",
        raConsoleId = 1,
        badgeColorHex = 0xFFD4D4D4
    ),
    SMS(
        id = "sms",
        displayName = "Master System",
        shortName = "SMS",
        webRcadeTypes = listOf("sms", "mastersystem"),
        extensions = listOf("sms", "zip"),
        retroArchCore = "genesis_plus_gx_libretro_android.so",
        raConsoleId = 11,
        badgeColorHex = 0xFFC8C8C8
    ),
    GG(
        id = "gg",
        displayName = "Game Gear",
        shortName = "GG",
        webRcadeTypes = listOf("gg", "gamegear"),
        extensions = listOf("gg", "zip"),
        retroArchCore = "genesis_plus_gx_libretro_android.so",
        raConsoleId = 15,
        badgeColorHex = 0xFFBDBDBD
    ),
    N64(
        id = "n64",
        displayName = "Nintendo 64",
        shortName = "N64",
        webRcadeTypes = listOf("n64", "parallel-n64", "mupen64plus"),
        extensions = listOf("n64", "z64", "v64", "zip"),
        retroArchCore = "mupen64plus_next_gles3_libretro_android.so",
        raConsoleId = 2,
        badgeColorHex = 0xFFEDEDED
    ),
    PSX(
        id = "psx",
        displayName = "PlayStation",
        shortName = "PS1",
        webRcadeTypes = listOf("psx", "ps1", "pcsx", "mednafen_psx"),
        extensions = listOf("chd", "cue", "bin", "iso", "pbp", "m3u"),
        retroArchCore = "swanstation_libretro_android.so",
        raConsoleId = 12,
        badgeColorHex = 0xFFD6D6D6
    ),
    PSP(
        id = "psp",
        displayName = "PlayStation Portable",
        shortName = "PSP",
        webRcadeTypes = listOf("psp", "ppsspp"),
        extensions = listOf("iso", "cso", "chd", "pbp"),
        retroArchCore = "ppsspp_libretro_android.so",
        raConsoleId = 41,
        badgeColorHex = 0xFFE8E8E8
    ),
    NDS(
        id = "nds",
        displayName = "Nintendo DS",
        shortName = "NDS",
        webRcadeTypes = listOf("nds", "desmume", "melonds"),
        extensions = listOf("nds", "zip"),
        retroArchCore = "melonds_libretro_android.so",
        raConsoleId = 18,
        badgeColorHex = 0xFFCFCFCF
    ),
    ARCADE(
        id = "arcade",
        displayName = "Arcade / FBN / Neo Geo",
        shortName = "ARC",
        webRcadeTypes = listOf("fbneo", "arcade", "neogeo", "mame", "cps1", "cps2", "cps3"),
        extensions = listOf("zip", "7z"),
        retroArchCore = "fbneo_libretro_android.so",
        raConsoleId = 27,
        badgeColorHex = 0xFFFAFAFA
    ),
    PCE(
        id = "pce",
        displayName = "PC Engine / TurboGrafx",
        shortName = "PCE",
        webRcadeTypes = listOf("pce", "tg16", "pcefast"),
        extensions = listOf("pce", "chd", "zip"),
        retroArchCore = "mednafen_pce_fast_libretro_android.so",
        raConsoleId = 8,
        badgeColorHex = 0xFFD0D0D0
    ),
    ATARI2600(
        id = "a2600",
        displayName = "Atari 2600",
        shortName = "2600",
        webRcadeTypes = listOf("a2600", "atari2600", "stella"),
        extensions = listOf("a26", "bin", "zip"),
        retroArchCore = "stella_libretro_android.so",
        raConsoleId = 25,
        badgeColorHex = 0xFFC2C2C2
    ),
    OTHER(
        id = "other",
        displayName = "Outro Sistema",
        shortName = "ROM",
        webRcadeTypes = emptyList(),
        extensions = emptyList(),
        retroArchCore = "",
        raConsoleId = null,
        badgeColorHex = 0xFFB5B5B5
    );

    val accentColor: Color
        get() = Color(badgeColorHex)

    companion object {
        fun fromWebRcadeType(rawType: String?): ConsoleSystem {
            val normalized = rawType?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { sys ->
                sys.id == normalized || sys.webRcadeTypes.any { it == normalized }
            } ?: OTHER
        }

        fun fromFileName(fileName: String): ConsoleSystem {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            return when (ext) {
                "ch8", "c8" -> CHIP8
                "nes", "fds", "unf", "unif" -> NES
                "sfc", "smc", "fig", "swc" -> SNES
                "gba", "agb" -> GBA
                "gb" -> GB
                "gbc" -> GBC
                "md", "gen", "smd" -> GENESIS
                "sms" -> SMS
                "gg" -> GG
                "n64", "z64", "v64" -> N64
                "nds" -> NDS
                "pce" -> PCE
                "a26" -> ATARI2600
                "cso" -> PSP
                "cue", "chd", "pbp", "m3u" -> PSX
                else -> OTHER
            }
        }
    }
}
