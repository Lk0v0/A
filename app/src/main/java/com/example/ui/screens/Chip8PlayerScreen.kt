package com.example.ui.screens

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettings
import com.example.data.local.RomItemEntity
import com.example.emulator.Chip8Engine
import com.example.emulator.Chip8TonePlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

private val CHIP8_KEYPAD_LAYOUT = listOf(
    listOf(0x1 to "1", 0x2 to "2", 0x3 to "3", 0xC to "C"),
    listOf(0x4 to "4", 0x5 to "5", 0x6 to "6", 0xD to "D"),
    listOf(0x7 to "7", 0x8 to "8", 0x9 to "9", 0xE to "E"),
    listOf(0xA to "A", 0x0 to "0", 0xB to "B", 0xF to "F")
)

@Composable
fun Chip8PlayerScreen(
    rom: RomItemEntity,
    settings: AppSettings,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val haptics = LocalHapticFeedback.current
    val focusRequester = remember { FocusRequester() }
    val engine = remember(rom.id) { Chip8Engine() }
    val tonePlayer = remember { Chip8TonePlayer() }

    var framebuffer by remember { mutableStateOf(BooleanArray(Chip8Engine.WIDTH * Chip8Engine.HEIGHT)) }
    var paused by remember { mutableStateOf(false) }
    var soundEnabled by remember(settings.chip8SoundEnabled) { mutableStateOf(settings.chip8SoundEnabled) }
    var loadError by remember { mutableStateOf<String?>(null) }

    val (pixelColor, screenBgColor) = remember(settings.chip8PhosphorTheme) {
        when (settings.chip8PhosphorTheme) {
            "amber" -> Color(0xFFF5B73B) to Color(0xFF0A0702)
            "emerald" -> Color(0xFF5BF27A) to Color(0xFF020904)
            "teal" -> Color(0xFF33E1C8) to Color(0xFF020A0A)
            else -> Color(0xFFFFFFFF) to Color(0xFF000000)
        }
    }

    LaunchedEffect(rom.localFilePath) {
        runCatching {
            withContext(Dispatchers.IO) {
                File(rom.localFilePath).readBytes()
            }
        }.onSuccess { bytes ->
            engine.loadRom(bytes)
            loadError = null
        }.onFailure { err ->
            loadError = err.localizedMessage ?: "Erro ao carregar ROM CHIP-8."
        }
        focusRequester.requestFocus()
    }

    DisposableEffect(Unit) {
        onDispose {
            tonePlayer.release()
        }
    }

    LaunchedEffect(paused, soundEnabled, settings.chip8CyclesPerFrame, loadError) {
        if (loadError != null) return@LaunchedEffect
        while (!paused) {
            engine.stepFrame(settings.chip8CyclesPerFrame)
            framebuffer = engine.snapshotDisplay()
            tonePlayer.setBeeping(soundEnabled && engine.isBeeping)
            delay(16L)
        }
        tonePlayer.setBeeping(false)
    }

    fun mapHardwareKey(keyCode: Int): Int? = when (keyCode) {
        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W -> 0x2
        KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_S -> 0x8
        KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> 0x4
        KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> 0x6
        KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_SPACE -> 0x5
        KeyEvent.KEYCODE_BUTTON_B -> 0x0
        KeyEvent.KEYCODE_BUTTON_X -> 0x7
        KeyEvent.KEYCODE_BUTTON_Y -> 0x9
        KeyEvent.KEYCODE_BUTTON_L1 -> 0x1
        KeyEvent.KEYCODE_BUTTON_R1 -> 0x3
        KeyEvent.KEYCODE_BUTTON_START -> 0xA
        KeyEvent.KEYCODE_BUTTON_SELECT -> 0xB
        else -> null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                val nativeEvent = event.nativeKeyEvent
                val mapped = mapHardwareKey(nativeEvent.keyCode)
                if (mapped != null) {
                    val pressed = event.type == KeyEventType.KeyDown
                    engine.setKey(mapped, pressed)
                    true
                } else {
                    false
                }
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Minimal top console chrome
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("chip8_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar à biblioteca",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column {
                    Text(
                        text = rom.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "CHIP-8 NATIVO · CANVAS 64×32",
                        style = MaterialTheme.typography.labelSmall,
                        color = pixelColor
                    )
                }
            }

            Row {
                IconButton(
                    onClick = { soundEnabled = !soundEnabled },
                    modifier = Modifier.testTag("chip8_sound_toggle")
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        contentDescription = "Alternar som",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(
                    onClick = {
                        engine.reset()
                        framebuffer = engine.snapshotDisplay()
                    },
                    modifier = Modifier.testTag("chip8_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reiniciar jogo",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(
                    onClick = { paused = !paused },
                    modifier = Modifier.testTag("chip8_pause_button")
                ) {
                    Icon(
                        imageVector = if (paused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = if (paused) "Continuar" else "Pausar",
                        tint = pixelColor
                    )
                }
            }
        }

        // Upper screen viewport (no WebGL!)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .aspectRatio(2f)
                .clip(RoundedCornerShape(16.dp))
                .background(screenBgColor)
                .border(2.dp, pixelColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                .padding(6.dp)
        ) {
            if (loadError != null) {
                Text(
                    text = loadError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cellW = size.width / Chip8Engine.WIDTH
                    val cellH = size.height / Chip8Engine.HEIGHT
                    val gap = minOf(cellW, cellH) * 0.08f

                    for (y in 0 until Chip8Engine.HEIGHT) {
                        for (x in 0 until Chip8Engine.WIDTH) {
                            val idx = y * Chip8Engine.WIDTH + x
                            if (framebuffer[idx]) {
                                drawRect(
                                    color = pixelColor,
                                    topLeft = Offset(x * cellW + gap, y * cellH + gap),
                                    size = Size(cellW - gap * 2f, cellH - gap * 2f)
                                )
                            }
                        }
                    }

                    // Subtle CRT horizontal scanline shimmer
                    val scanColor = Color.Black.copy(alpha = 0.14f)
                    var sy = 0f
                    while (sy < size.height) {
                        drawLine(
                            color = scanColor,
                            start = Offset(0f, sy),
                            end = Offset(size.width, sy),
                            strokeWidth = 1f
                        )
                        sy += 4f
                    }
                }
            }
        }

        // Bottom thumb-zone keypad deck (designed for bottom-screen handheld grip)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Controles CHIP-8 (Toque ou Controle)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (paused) "PAUSADO" else "${settings.chip8CyclesPerFrame} c/f",
                    style = MaterialTheme.typography.labelSmall,
                    color = pixelColor
                )
            }

            CHIP8_KEYPAD_LAYOUT.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { (keyCode, label) ->
                        var pressed by remember { mutableStateOf(false) }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (pressed) pixelColor.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (pressed) 2.dp else 1.dp,
                                color = if (pressed) pixelColor else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .pointerInput(keyCode) {
                                    detectTapGestures(
                                        onPress = {
                                            pressed = true
                                            engine.setKey(keyCode, true)
                                            if (settings.enableHaptics) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            tryAwaitRelease()
                                            pressed = false
                                            engine.setKey(keyCode, false)
                                        }
                                    )
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (pressed) pixelColor else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Text(
                text = "D-Pad: 2/8/4/6 · A: 5 · B: 0 · L1/R1: 1/3",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}
