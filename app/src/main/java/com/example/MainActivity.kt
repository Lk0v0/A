package com.example

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.emulator.GamepadState
import com.example.emulator.GamepadTracker
import com.example.ui.ArkDeckViewModel
import com.example.ui.ConsoleTab
import com.example.ui.components.ConsoleGlyphStrip
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.Chip8PlayerScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.theme.ArkDeckTheme

class MainActivity : ComponentActivity() {
    private val viewModel: ArkDeckViewModel by viewModels()
    private lateinit var gamepadTracker: GamepadTracker

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        gamepadTracker = GamepadTracker(this)

        setContent {
            ArkDeckTheme {
                val gamepadState by gamepadTracker.state.collectAsStateWithLifecycle()
                ArkDeckApp(viewModel = viewModel, gamepadState = gamepadState)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        gamepadTracker.start()
        viewModel.refreshInstalledEmulators()
    }

    override fun onStop() {
        gamepadTracker.stop()
        super.onStop()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (viewModel.activeChip8Rom.value == null) {
            when (keyCode) {
                KeyEvent.KEYCODE_BUTTON_L1 -> {
                    viewModel.cycleTab(-1)
                    return true
                }
                KeyEvent.KEYCODE_BUTTON_R1 -> {
                    viewModel.cycleTab(1)
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }
}

private data class NavDestination(
    val tab: ConsoleTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(
        tab = ConsoleTab.LIBRARY,
        label = "Biblioteca",
        selectedIcon = Icons.Filled.SportsEsports,
        unselectedIcon = Icons.Outlined.SportsEsports,
        testTag = "nav_library"
    ),
    NavDestination(
        tab = ConsoleTab.STORE,
        label = "Store",
        selectedIcon = Icons.Filled.Storefront,
        unselectedIcon = Icons.Outlined.Storefront,
        testTag = "nav_store"
    ),
    NavDestination(
        tab = ConsoleTab.ACHIEVEMENTS,
        label = "Conquistas",
        selectedIcon = Icons.Filled.EmojiEvents,
        unselectedIcon = Icons.Outlined.EmojiEvents,
        testTag = "nav_achievements"
    ),
    NavDestination(
        tab = ConsoleTab.SETTINGS,
        label = "Ajustes",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

@Composable
private fun ArkDeckApp(
    viewModel: ArkDeckViewModel,
    gamepadState: GamepadState
) {
    val activeChip8Rom by viewModel.activeChip8Rom.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    if (activeChip8Rom != null) {
        Chip8PlayerScreen(
            rom = activeChip8Rom!!,
            settings = settings,
            onClose = viewModel::closeChip8Player
        )
        return
    }

    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val feeds by viewModel.feeds.collectAsStateWithLifecycle()
    val libraryRoms by viewModel.libraryRoms.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val storeState by viewModel.storeState.collectAsStateWithLifecycle()
    val raState by viewModel.raState.collectAsStateWithLifecycle()
    val installedEmulators by viewModel.installedEmulators.collectAsStateWithLifecycle()
    val hasRaCredentials = settings.raUsername.isNotBlank() && settings.raApiKey.isNotBlank()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        if (settings.enableControllerHints) {
                            ConsoleGlyphStrip(
                                hints = listOf(
                                    "L1/R1" to "Abas",
                                    "D-Pad" to "Navegar",
                                    "A" to "Abrir",
                                    "B" to "Voltar"
                                )
                            )
                        }
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.background,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets(0, 0, 0, 0)
                        ) {
                            NAV_DESTINATIONS.forEach { dest ->
                                val selected = currentTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.background,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        Spacer(Modifier.height(12.dp))
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    // Compact handheld status top bar
                    ConsoleTopStatusBar(
                        gamepadState = gamepadState,
                        raPoints = raState.profile?.totalPoints
                    )

                    Crossfade(
                        targetState = currentTab,
                        label = "consoleTabCrossfade",
                        modifier = Modifier.weight(1f)
                    ) { tab ->
                        when (tab) {
                            ConsoleTab.LIBRARY -> LibraryScreen(
                                roms = libraryRoms,
                                raState = raState,
                                hasRaCredentials = hasRaCredentials,
                                onLaunchRom = viewModel::launchRom,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onDeleteRom = viewModel::deleteRom,
                                onImportLocalRom = viewModel::importLocalRom,
                                onOpenStore = { viewModel.selectTab(ConsoleTab.STORE) },
                                onSearchRaGames = viewModel::searchRaGames,
                                onClearRaSearch = viewModel::clearRaSearchResults,
                                onLinkRaGame = viewModel::linkRomToRetroAchievements,
                                onLoadRaGameProgress = { gameId ->
                                    viewModel.loadGameAchievements(gameId)
                                    viewModel.selectTab(ConsoleTab.ACHIEVEMENTS)
                                }
                            )

                            ConsoleTab.STORE -> StoreScreen(
                                storeState = storeState,
                                savedFeeds = feeds,
                                libraryRoms = libraryRoms,
                                downloads = downloads,
                                onImportUrl = viewModel::importFeedFromUrl,
                                onImportLocalJson = viewModel::importFeedFromLocalUri,
                                onSelectFeed = viewModel::selectFeed,
                                onSyncSelectedFeed = viewModel::syncSelectedFeed,
                                onDeleteFeed = viewModel::deleteFeed,
                                onSelectCategory = viewModel::selectStoreCategory,
                                onSearchChange = viewModel::updateStoreSearch,
                                onDownloadRom = viewModel::downloadRom,
                                onCancelDownload = viewModel::cancelDownload,
                                onOpenLibraryRom = viewModel::launchRom
                            )

                            ConsoleTab.ACHIEVEMENTS -> AchievementsScreen(
                                settings = settings,
                                raState = raState,
                                onConnect = viewModel::saveAndLoadRetroAchievements,
                                onRefresh = { viewModel.refreshRetroAchievements() },
                                onDisconnect = viewModel::disconnectRetroAchievements,
                                onOpenGameProgress = viewModel::loadGameAchievements,
                                onCloseGameProgress = viewModel::clearActiveGameProgress
                            )

                            ConsoleTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                gamepadState = gamepadState,
                                installedEmulators = installedEmulators,
                                onRefreshEmulators = viewModel::refreshInstalledEmulators,
                                onSelectEmulator = viewModel::setPreferredEmulator,
                                onToggleHaptics = viewModel::setEnableHaptics,
                                onToggleControllerHints = viewModel::setControllerHints,
                                onSelectChip8Theme = viewModel::setChip8Theme,
                                onToggleChip8Sound = viewModel::setChip8Sound,
                                onChip8SpeedChange = viewModel::setChip8Speed
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsoleTopStatusBar(
    gamepadState: GamepadState,
    raPoints: Int?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Text(
                text = "ARKDECK",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (raPoints != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "Pontos RetroAchievements",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "$raPoints",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (gamepadState.isConnected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainer
                    )
                    .border(
                        width = 1.dp,
                        color = if (gamepadState.isConnected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Gamepad,
                    contentDescription = if (gamepadState.isConnected) "Controle conectado" else "Modo toque",
                    tint = if (gamepadState.isConnected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(1.dp))
                Text(
                    text = if (gamepadState.isConnected) "PAD" else "TOUCH",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (gamepadState.isConnected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
