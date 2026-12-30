package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettings
import com.example.emulator.DetectedEmulator
import com.example.emulator.GamepadState

@Composable
fun SettingsScreen(
    settings: AppSettings,
    gamepadState: GamepadState,
    installedEmulators: List<DetectedEmulator>,
    onRefreshEmulators: () -> Unit,
    onSelectEmulator: (String) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleControllerHints: (Boolean) -> Unit,
    onSelectChip8Theme: (String) -> Unit,
    onToggleChip8Sound: (Boolean) -> Unit,
    onChip8SpeedChange: (Int) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Console & Emulação", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(2.dp))
            Text(
                "APK 100% nativo em Kotlin/Compose · sem WebView, sem JS e sem WebGL.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Physical controller status
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Gamepad,
                        contentDescription = null,
                        tint = if (gamepadState.isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (gamepadState.isConnected) {
                                "${gamepadState.connectedCount} controle(s) conectado(s)"
                            } else {
                                "Nenhum controle detectado"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = gamepadState.primaryName ?: "Conecte via Bluetooth ou USB · L1/R1 troca abas, D-Pad navega.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Native External Emulator target
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Memory,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text("Emulador nativo externo", style = MaterialTheme.typography.titleMedium)
                        }
                        IconButton(onClick = onRefreshEmulators) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reescanear emuladores")
                        }
                    }

                    Text(
                        "ROMs .ch8 rodam no motor nativo Canvas embutido. Outros sistemas (NES, SNES, GBA, PS1, PSP, NDS, N64, Arcade) abrem diretamente no emulador Android escolhido via Intent/FileProvider.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RadioButton(
                            selected = settings.preferredEmulatorPackage == "auto",
                            onClick = { onSelectEmulator("auto") }
                        )
                        Column {
                            Text("Automático (recomendado)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Escolhe RetroArch ou standalone ideal por sistema",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (installedEmulators.isEmpty()) {
                        Text(
                            "Nenhum emulador externo detectado neste dispositivo (RetroArch, Lemuroid, PPSSPP, DuckStation, melonDS).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    } else {
                        installedEmulators.forEach { emu ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                RadioButton(
                                    selected = settings.preferredEmulatorPackage == emu.packageName,
                                    onClick = { onSelectEmulator(emu.packageName) }
                                )
                                Column {
                                    Text(emu.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        emu.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Built-in CHIP-8 native VM settings
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Motor CHIP-8 Nativo (Canvas)", style = MaterialTheme.typography.titleMedium)
                    Text("Paleta de fósforo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("teal" to "Teal", "amber" to "Âmbar", "emerald" to "CRT", "mono" to "Mono").forEach { (id, label) ->
                            FilterChip(
                                selected = settings.chip8PhosphorTheme == id,
                                onClick = { onSelectChip8Theme(id) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Som beep (AudioTrack)", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = settings.chip8SoundEnabled, onCheckedChange = onToggleChip8Sound)
                    }

                    Column {
                        Text(
                            "Velocidade da CPU: ${settings.chip8CyclesPerFrame} ciclos/frame",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = settings.chip8CyclesPerFrame.toFloat(),
                            onValueChange = { onChip8SpeedChange(it.toInt()) },
                            valueRange = 4f..24f,
                            steps = 19
                        )
                    }
                }
            }
        }

        // Interface & ergonomics
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Ergonomia & Controle", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Vibration, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Resposta háptica no toque", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = settings.enableHaptics, onCheckedChange = onToggleHaptics)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Mostrar dicas de botões (A/B/L1/R1)", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.enableControllerHints, onCheckedChange = onToggleControllerHints)
                    }
                }
            }
        }

        // GitHub Actions APK Workflow Info
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Build automático no GitHub", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "O workflow .github/workflows/android-build.yml já está incluído no projeto para compilar e gerar o arquivo app-debug.apk automaticamente a cada push ou execução manual.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
