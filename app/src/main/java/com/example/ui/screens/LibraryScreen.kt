package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.RomItemEntity
import com.example.data.model.ConsoleSystem
import com.example.ui.RetroAchUiState
import com.example.ui.components.ConsoleFocusSurface
import com.example.ui.components.DrawableBannerImage
import com.example.ui.components.EmptyConsoleState
import com.example.ui.components.SystemBadgePill
import com.example.ui.components.formatFileSize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    roms: List<RomItemEntity>,
    raState: RetroAchUiState,
    hasRaCredentials: Boolean,
    onLaunchRom: (RomItemEntity) -> Unit,
    onToggleFavorite: (RomItemEntity) -> Unit,
    onDeleteRom: (RomItemEntity) -> Unit,
    onImportLocalRom: (android.net.Uri) -> Unit,
    onOpenStore: () -> Unit,
    onSearchRaGames: (ConsoleSystem, String) -> Unit,
    onClearRaSearch: () -> Unit,
    onLinkRaGame: (RomItemEntity, Int?) -> Unit,
    onLoadRaGameProgress: (Int) -> Unit
) {
    var selectedSystemFilter by remember { mutableStateOf<String?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var selectedRom by remember { mutableStateOf<RomItemEntity?>(null) }

    val romPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportLocalRom(uri)
    }

    val availableSystems = remember(roms) {
        roms.map { ConsoleSystem.fromWebRcadeType(it.systemId) }.distinct()
    }

    val filteredRoms = remember(roms, selectedSystemFilter, favoritesOnly) {
        roms.filter { rom ->
            val matchSys = selectedSystemFilter == null || rom.systemId == selectedSystemFilter
            val matchFav = !favoritesOnly || rom.isFavorite
            matchSys && matchFav
        }
    }

    val heroRom = remember(roms) {
        roms.maxByOrNull { it.lastPlayedAt }?.takeIf { it.lastPlayedAt > 0L } ?: roms.firstOrNull()
    }

    // Keep sheet entity up-to-date when favorite or RA link mutates
    val activeSheetRom = remember(selectedRom, roms) {
        selectedRom?.let { current -> roms.firstOrNull { it.id == current.id } }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 156.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Hero showcase at top of screen
            item(span = { GridItemSpan(maxLineSpan) }) {
                LibraryHeroBanner(
                    heroRom = heroRom,
                    totalRoms = roms.size,
                    favoriteCount = roms.count { it.isFavorite },
                    onPlayHero = { heroRom?.let(onLaunchRom) },
                    onOpenHeroDetails = { selectedRom = heroRom }
                )
            }

            // Filter chip strip
            if (roms.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = selectedSystemFilter == null && !favoritesOnly,
                            onClick = {
                                selectedSystemFilter = null
                                favoritesOnly = false
                            },
                            label = { Text("Todos (${roms.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                        FilterChip(
                            selected = favoritesOnly,
                            onClick = { favoritesOnly = !favoritesOnly },
                            label = { Text("Favoritos") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        )
                        availableSystems.forEach { sys ->
                            FilterChip(
                                selected = selectedSystemFilter == sys.id,
                                onClick = {
                                    selectedSystemFilter = if (selectedSystemFilter == sys.id) null else sys.id
                                },
                                label = { Text(sys.shortName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = sys.accentColor.copy(alpha = 0.25f),
                                    selectedLabelColor = sys.accentColor
                                )
                            )
                        }
                    }
                }
            }

            if (filteredRoms.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyConsoleState(
                        icon = Icons.Default.SportsEsports,
                        title = if (roms.isEmpty()) "Sua estante está vazia" else "Nenhum jogo neste filtro",
                        description = if (roms.isEmpty()) {
                            "Baixe ROMs direto de um feed JSON na Store WebRCade ou importe um arquivo ROM local (.ch8, .nes, .sfc, .gba, .iso…)."
                        } else {
                            "Limpe o filtro para ver todos os jogos instalados."
                        }
                    )
                }
            } else {
                items(filteredRoms, key = { it.id }) { rom ->
                    RomCartridgeCard(
                        rom = rom,
                        onClick = { selectedRom = rom },
                        onFavoriteClick = { onToggleFavorite(rom) }
                    )
                }
            }
        }

        // Bottom thumb-zone quick action dock
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.background.copy(alpha = 0.96f)
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { romPicker.launch(arrayOf("*/*")) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("library_import_rom_button")
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("ROM local", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Button(
                onClick = onOpenStore,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("library_open_store_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Storefront,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Store JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    if (activeSheetRom != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                selectedRom = null
                onClearRaSearch()
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            RomDetailSheetContent(
                rom = activeSheetRom,
                raState = raState,
                hasRaCredentials = hasRaCredentials,
                onPlay = {
                    onLaunchRom(activeSheetRom)
                    selectedRom = null
                },
                onToggleFavorite = { onToggleFavorite(activeSheetRom) },
                onDelete = {
                    onDeleteRom(activeSheetRom)
                    selectedRom = null
                },
                onSearchRaGames = { query ->
                    onSearchRaGames(ConsoleSystem.fromWebRcadeType(activeSheetRom.systemId), query)
                },
                onLinkRaGame = { id -> onLinkRaGame(activeSheetRom, id) },
                onOpenRaProgress = { gameId ->
                    onLoadRaGameProgress(gameId)
                    selectedRom = null
                }
            )
        }
    }
}

@Composable
private fun LibraryHeroBanner(
    heroRom: RomItemEntity?,
    totalRoms: Int,
    favoriteCount: Int,
    onPlayHero: () -> Unit,
    onOpenHeroDetails: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
    ) {
        if (heroRom != null && (heroRom.backgroundUrl.isNotBlank() || heroRom.thumbnailUrl.isNotBlank())) {
            AsyncImage(
                model = heroRom.backgroundUrl.ifBlank { heroRom.thumbnailUrl },
                contentDescription = heroRom.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            DrawableBannerImage(
                resId = R.drawable.img_oled_hero_1798657627998,
                contentDescription = "Banner ArkDeck OLED",
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xF0000000),
                            Color(0xB8000000),
                            Color(0x33000000)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (heroRom != null) {
                    SystemBadgePill(system = ConsoleSystem.fromWebRcadeType(heroRom.systemId))
                    Text(
                        text = if (heroRom.lastPlayedAt > 0L) "CONTINUAR" else "DESTAQUE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Text(
                        text = "CONSOLE NATIVO · ZERO WEBGL",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = heroRom?.title ?: "ArkDeck Launcher",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (heroRom != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onPlayHero,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hero_play_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Jogar")
                        }
                        OutlinedButton(
                            onClick = onOpenHeroDetails,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hero_details_button")
                        ) {
                            Text("Detalhes")
                        }
                    }
                } else {
                    Text(
                        text = "Suporte a controle físico, feeds JSON WebRCade e RetroAchievements.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
            }
        }

        // Compact numeric readout pill on top-right
        if (totalRoms > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xCC000000))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$totalRoms ROMs · ★$favoriteCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun RomCartridgeCard(
    rom: RomItemEntity,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit
) {
    val system = ConsoleSystem.fromWebRcadeType(rom.systemId)
    ConsoleFocusSurface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rom_card_${rom.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                system.accentColor.copy(alpha = 0.22f),
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        )
                    )
            ) {
                if (rom.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = rom.thumbnailUrl,
                        contentDescription = rom.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = null,
                            tint = system.accentColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = system.shortName,
                            style = MaterialTheme.typography.labelMedium,
                            color = system.accentColor
                        )
                    }
                }

                SystemBadgePill(
                    system = system,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                )

                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(0xB8000000))
                    ) {
                        Icon(
                            imageVector = if (rom.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (rom.isFavorite) "Remover favorito" else "Favoritar",
                            tint = if (rom.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (rom.raGameId != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .padding(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "RetroAchievements vinculado",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = rom.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatFileSize(rom.fileSizeBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (rom.playCount > 0) {
                        Text(
                            text = "${rom.playCount}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RomDetailSheetContent(
    rom: RomItemEntity,
    raState: RetroAchUiState,
    hasRaCredentials: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onSearchRaGames: (String) -> Unit,
    onLinkRaGame: (Int?) -> Unit,
    onOpenRaProgress: (Int) -> Unit
) {
    val system = ConsoleSystem.fromWebRcadeType(rom.systemId)
    var raQuery by remember(rom.id) { mutableStateOf(rom.title) }
    var showRaLinkSearch by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(system.accentColor.copy(alpha = 0.2f))
                ) {
                    if (rom.thumbnailUrl.isNotBlank()) {
                        AsyncImage(
                            model = rom.thumbnailUrl,
                            contentDescription = rom.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = null,
                            tint = system.accentColor,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SystemBadgePill(system = system)
                    Text(
                        text = rom.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatFileSize(rom.fileSizeBytes)} · ${if (system.isBuiltInNative) "Emulador nativo embutido" else "Via RetroArch / Emulador nativo"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (rom.description.isNotBlank()) {
            item {
                Text(
                    text = rom.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Arquivo: ${rom.fileName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (rom.md5Hash.isNotBlank()) {
                        Text("MD5: ${rom.md5Hash}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    if (rom.feedTitle.isNotBlank()) {
                        Text("Origem: ${rom.feedTitle}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Primary actions at thumb reach
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPlay,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("sheet_play_rom_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (system.isBuiltInNative) "Jogar agora" else "Abrir no emulador")
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Icon(
                        imageVector = if (rom.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favoritar",
                        tint = if (rom.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.tertiaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Excluir ROM",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        // RetroAchievements link panel
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "RetroAchievements",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (rom.raGameId != null) {
                            Text(
                                text = "ID #${rom.raGameId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    if (rom.raGameId != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onOpenRaProgress(rom.raGameId) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Ver conquistas")
                            }
                            OutlinedButton(
                                onClick = { onLinkRaGame(null) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Desvincular")
                            }
                        }
                    } else if (hasRaCredentials && system.raConsoleId != null) {
                        OutlinedButton(
                            onClick = { showRaLinkSearch = !showRaLinkSearch },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Vincular jogo no RetroAchievements")
                        }
                    } else {
                        Text(
                            text = if (system.raConsoleId == null) {
                                "Este sistema não possui suporte oficial no RetroAchievements."
                            } else {
                                "Conecte sua conta na aba Conquistas para vincular troféus."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (showRaLinkSearch) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = raQuery,
                                onValueChange = { raQuery = it },
                                label = { Text("Buscar título") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onSearchRaGames(raQuery) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(52.dp)
                            ) {
                                if (raState.isSearchingGames) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(Icons.Default.Search, contentDescription = "Buscar")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showRaLinkSearch && raState.searchResults.isNotEmpty()) {
            items(raState.searchResults.take(8), key = { it.gameId }) { res ->
                Surface(
                    onClick = {
                        onLinkRaGame(res.gameId)
                        showRaLinkSearch = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AsyncImage(
                            model = res.iconUrl,
                            contentDescription = res.title,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(res.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${res.numAchievements} conquistas · ${res.points} pts",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Icon(Icons.Default.Add, contentDescription = "Vincular", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
