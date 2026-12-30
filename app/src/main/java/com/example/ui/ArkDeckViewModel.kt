package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.AppSettings
import com.example.data.local.ArkDeckDatabase
import com.example.data.local.FeedEntity
import com.example.data.local.RomItemEntity
import com.example.data.model.ConsoleSystem
import com.example.data.remote.DownloadStatus
import com.example.data.remote.RaGameProgress
import com.example.data.remote.RaGameSearchResult
import com.example.data.remote.RaRecentGame
import com.example.data.remote.RaUserProfile
import com.example.data.remote.RetroAchievementsRepository
import com.example.data.remote.RomDownloadManager
import com.example.data.remote.WebRcadeFeed
import com.example.data.remote.WebRcadeItem
import com.example.data.remote.WebRcadeParser
import com.example.emulator.DetectedEmulator
import com.example.emulator.EmulatorLauncher
import com.example.emulator.LaunchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ConsoleTab(val index: Int) {
    LIBRARY(0),
    STORE(1),
    ACHIEVEMENTS(2),
    SETTINGS(3)
}

data class StoreUiState(
    val selectedFeedId: Long? = null,
    val parsedFeed: WebRcadeFeed? = null,
    val selectedCategoryIndex: Int = 0,
    val searchQuery: String = "",
    val isLoadingFeed: Boolean = false,
    val feedError: String? = null
)

data class RetroAchUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val profile: RaUserProfile? = null,
    val recentGames: List<RaRecentGame> = emptyList(),
    val activeGameProgress: RaGameProgress? = null,
    val isLoadingGameProgress: Boolean = false,
    val searchResults: List<RaGameSearchResult> = emptyList(),
    val isSearchingGames: Boolean = false
)

class ArkDeckViewModel(application: Application) : AndroidViewModel(application) {
    private val db = ArkDeckDatabase.getInstance(application)
    private val feedDao = db.feedDao()
    private val romDao = db.romDao()
    private val preferences = AppPreferences(application)
    private val webRcadeParser = WebRcadeParser()
    private val downloadManager = RomDownloadManager(application, romDao)
    private val raRepository = RetroAchievementsRepository()
    private val emulatorLauncher = EmulatorLauncher(application)

    val settings: StateFlow<AppSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val feeds: StateFlow<List<FeedEntity>> = feedDao.observeAllFeeds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val libraryRoms: StateFlow<List<RomItemEntity>> = romDao.observeAllRoms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<Map<String, DownloadStatus>> = downloadManager.downloads

    private val _currentTab = MutableStateFlow(ConsoleTab.LIBRARY)
    val currentTab: StateFlow<ConsoleTab> = _currentTab.asStateFlow()

    private val _storeState = MutableStateFlow(StoreUiState())
    val storeState: StateFlow<StoreUiState> = _storeState.asStateFlow()

    private val _raState = MutableStateFlow(RetroAchUiState())
    val raState: StateFlow<RetroAchUiState> = _raState.asStateFlow()

    private val _activeChip8Rom = MutableStateFlow<RomItemEntity?>(null)
    val activeChip8Rom: StateFlow<RomItemEntity?> = _activeChip8Rom.asStateFlow()

    private val _installedEmulators = MutableStateFlow<List<DetectedEmulator>>(emptyList())
    val installedEmulators: StateFlow<List<DetectedEmulator>> = _installedEmulators.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        refreshInstalledEmulators()
        viewModelScope.launch {
            val savedFeeds = feedDao.observeAllFeeds().first()
            if (savedFeeds.isNotEmpty()) {
                selectFeed(savedFeeds.first())
            }
        }
        viewModelScope.launch {
            val prefs = preferences.settingsFlow.first()
            if (prefs.raUsername.isNotBlank() && prefs.raApiKey.isNotBlank()) {
                refreshRetroAchievements(prefs.raUsername, prefs.raApiKey)
            }
        }
    }

    fun selectTab(tab: ConsoleTab) {
        _currentTab.value = tab
    }

    fun cycleTab(delta: Int) {
        val tabs = ConsoleTab.entries
        val next = (tabs.indexOf(_currentTab.value) + delta + tabs.size) % tabs.size
        _currentTab.value = tabs[next]
    }

    fun refreshInstalledEmulators() {
        _installedEmulators.value = emulatorLauncher.getInstalledEmulators()
    }

    // --- Store / WebRCade JSON ---

    fun importFeedFromUrl(url: String) {
        if (url.isBlank()) {
            _storeState.update { it.copy(feedError = "Cole uma URL HTTPS válida de feed JSON WebRCade.") }
            return
        }
        viewModelScope.launch {
            _storeState.update { it.copy(isLoadingFeed = true, feedError = null) }
            webRcadeParser.fetchFeedFromUrl(url)
                .onSuccess { (feed, rawJson) ->
                    val existing = feedDao.getBySourceUrl(feed.sourceUrl)
                    val entity = FeedEntity(
                        id = existing?.id ?: 0L,
                        title = feed.title,
                        description = feed.description,
                        sourceUrl = feed.sourceUrl,
                        thumbnailUrl = feed.thumbnailUrl,
                        itemCount = feed.totalItems,
                        rawJson = rawJson,
                        isLocalFile = false,
                        lastSyncedAt = System.currentTimeMillis()
                    )
                    val savedId = feedDao.upsertFeed(entity)
                    _storeState.update {
                        it.copy(
                            selectedFeedId = savedId,
                            parsedFeed = feed,
                            selectedCategoryIndex = 0,
                            isLoadingFeed = false,
                            feedError = null
                        )
                    }
                    _messages.tryEmit("Feed \"${feed.title}\" carregado (${feed.totalItems} ROMs).")
                }
                .onFailure { err ->
                    _storeState.update {
                        it.copy(
                            isLoadingFeed = false,
                            feedError = err.localizedMessage ?: "Não foi possível carregar o JSON."
                        )
                    }
                }
        }
    }

    fun importFeedFromLocalUri(uri: Uri) {
        viewModelScope.launch {
            _storeState.update { it.copy(isLoadingFeed = true, feedError = null) }
            runCatching {
                val rawJson = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        ?: error("Não foi possível ler o arquivo JSON.")
                }
                val sourceKey = "local:${uri.lastPathSegment ?: System.currentTimeMillis()}"
                val feed = webRcadeParser.parseJson(rawJson, sourceKey)
                val existing = feedDao.getBySourceUrl(sourceKey)
                val entity = FeedEntity(
                    id = existing?.id ?: 0L,
                    title = feed.title,
                    description = feed.description,
                    sourceUrl = sourceKey,
                    thumbnailUrl = feed.thumbnailUrl,
                    itemCount = feed.totalItems,
                    rawJson = rawJson,
                    isLocalFile = true,
                    lastSyncedAt = System.currentTimeMillis()
                )
                val savedId = feedDao.upsertFeed(entity)
                savedId to feed
            }.onSuccess { (savedId, feed) ->
                _storeState.update {
                    it.copy(
                        selectedFeedId = savedId,
                        parsedFeed = feed,
                        selectedCategoryIndex = 0,
                        isLoadingFeed = false,
                        feedError = null
                    )
                }
                _messages.tryEmit("Feed local \"${feed.title}\" importado (${feed.totalItems} ROMs).")
            }.onFailure { err ->
                _storeState.update {
                    it.copy(
                        isLoadingFeed = false,
                        feedError = err.localizedMessage ?: "JSON inválido ou incompatível com WebRCade."
                    )
                }
            }
        }
    }

    fun selectFeed(feedEntity: FeedEntity) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.Default) {
                    webRcadeParser.parseJson(feedEntity.rawJson, feedEntity.sourceUrl)
                }
            }.onSuccess { parsed ->
                _storeState.update {
                    it.copy(
                        selectedFeedId = feedEntity.id,
                        parsedFeed = parsed,
                        selectedCategoryIndex = 0,
                        feedError = null
                    )
                }
            }.onFailure {
                if (!feedEntity.isLocalFile) {
                    importFeedFromUrl(feedEntity.sourceUrl)
                } else {
                    _storeState.update { it.copy(feedError = "Erro ao reabrir feed local.") }
                }
            }
        }
    }

    fun syncSelectedFeed() {
        val currentId = _storeState.value.selectedFeedId ?: return
        viewModelScope.launch {
            val entity = feedDao.getById(currentId) ?: return@launch
            if (!entity.isLocalFile) {
                importFeedFromUrl(entity.sourceUrl)
            } else {
                _messages.tryEmit("Feeds locais não têm URL remota para sincronizar.")
            }
        }
    }

    fun deleteFeed(feedEntity: FeedEntity) {
        viewModelScope.launch {
            feedDao.deleteFeedById(feedEntity.id)
            if (_storeState.value.selectedFeedId == feedEntity.id) {
                val remaining = feedDao.observeAllFeeds().first()
                if (remaining.isNotEmpty()) {
                    selectFeed(remaining.first())
                } else {
                    _storeState.update { StoreUiState() }
                }
            }
            _messages.tryEmit("Feed removido.")
        }
    }

    fun selectStoreCategory(index: Int) {
        _storeState.update { it.copy(selectedCategoryIndex = index) }
    }

    fun updateStoreSearch(query: String) {
        _storeState.update { it.copy(searchQuery = query) }
    }

    fun downloadRom(item: WebRcadeItem) {
        viewModelScope.launch {
            downloadManager.downloadAndAddToLibrary(item)
                .onSuccess { rom ->
                    _messages.tryEmit("\"${rom.title}\" baixado e adicionado à biblioteca.")
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Falha no download.")
                }
        }
    }

    fun cancelDownload(uniqueKey: String) {
        downloadManager.cancelDownload(uniqueKey)
        _messages.tryEmit("Download cancelado.")
    }

    fun importLocalRom(uri: Uri) {
        viewModelScope.launch {
            downloadManager.importLocalRom(uri)
                .onSuccess { rom ->
                    _messages.tryEmit("\"${rom.title}\" adicionado à biblioteca.")
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Erro ao importar ROM local.")
                }
        }
    }

    // --- Library & Launch ---

    fun launchRom(rom: RomItemEntity) {
        viewModelScope.launch {
            romDao.markPlayed(rom.id, System.currentTimeMillis())
        }
        when (val result = emulatorLauncher.launchRom(rom, settings.value.preferredEmulatorPackage)) {
            is LaunchResult.LaunchedBuiltinChip8 -> {
                _activeChip8Rom.value = rom
            }
            is LaunchResult.LaunchedExternal -> {
                _messages.tryEmit("Abrindo com ${result.emulatorName}...")
            }
            is LaunchResult.MissingEmulator -> {
                _messages.tryEmit(result.message)
            }
            is LaunchResult.Error -> {
                _messages.tryEmit(result.message)
            }
        }
    }

    fun closeChip8Player() {
        _activeChip8Rom.value = null
    }

    fun toggleFavorite(rom: RomItemEntity) {
        viewModelScope.launch {
            romDao.setFavorite(rom.id, !rom.isFavorite)
        }
    }

    fun deleteRom(rom: RomItemEntity) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                downloadManager.deleteRomFile(rom)
            }
            romDao.deleteRomById(rom.id)
            if (rom.sourceKey.isNotBlank()) {
                downloadManager.clearDownloadState(rom.sourceKey)
            }
            _messages.tryEmit("\"${rom.title}\" removido.")
        }
    }

    fun linkRomToRetroAchievements(rom: RomItemEntity, raGameId: Int?) {
        viewModelScope.launch {
            romDao.setRaGameId(rom.id, raGameId)
            _messages.tryEmit(
                if (raGameId != null) "ID RetroAchievements #$raGameId vinculado."
                else "Vínculo RetroAchievements removido."
            )
        }
    }

    // --- RetroAchievements ---

    fun saveAndLoadRetroAchievements(username: String, apiKey: String) {
        if (username.isBlank() || apiKey.isBlank()) {
            _raState.update { it.copy(error = "Informe seu usuário e sua Web API Key do RetroAchievements.") }
            return
        }
        viewModelScope.launch {
            preferences.saveRetroAchievements(username, apiKey)
            refreshRetroAchievements(username.trim(), apiKey.trim())
        }
    }

    fun refreshRetroAchievements(
        username: String = settings.value.raUsername,
        apiKey: String = settings.value.raApiKey
    ) {
        if (username.isBlank() || apiKey.isBlank()) return
        viewModelScope.launch {
            _raState.update { it.copy(isLoading = true, error = null) }
            val profileRes = raRepository.fetchUserProfile(username, apiKey)
            val recentRes = raRepository.fetchRecentlyPlayed(username, apiKey)

            if (profileRes.isFailure) {
                _raState.update {
                    it.copy(
                        isLoading = false,
                        error = profileRes.exceptionOrNull()?.localizedMessage ?: "Falha ao conectar."
                    )
                }
                return@launch
            }

            _raState.update {
                it.copy(
                    isLoading = false,
                    error = null,
                    profile = profileRes.getOrNull(),
                    recentGames = recentRes.getOrDefault(emptyList())
                )
            }
        }
    }

    fun disconnectRetroAchievements() {
        viewModelScope.launch {
            preferences.clearRetroAchievements()
            _raState.value = RetroAchUiState()
            _messages.tryEmit("Conta RetroAchievements desconectada.")
        }
    }

    fun loadGameAchievements(gameId: Int) {
        val creds = settings.value
        if (creds.raUsername.isBlank() || creds.raApiKey.isBlank()) {
            _messages.tryEmit("Conecte sua conta na aba Conquistas primeiro.")
            return
        }
        viewModelScope.launch {
            _raState.update { it.copy(isLoadingGameProgress = true, activeGameProgress = null, error = null) }
            raRepository.fetchGameProgress(creds.raUsername, creds.raApiKey, gameId)
                .onSuccess { progress ->
                    _raState.update {
                        it.copy(isLoadingGameProgress = false, activeGameProgress = progress)
                    }
                }
                .onFailure { err ->
                    _raState.update {
                        it.copy(
                            isLoadingGameProgress = false,
                            error = err.localizedMessage ?: "Erro ao buscar conquistas."
                        )
                    }
                }
        }
    }

    fun clearActiveGameProgress() {
        _raState.update { it.copy(activeGameProgress = null) }
    }

    fun searchRaGames(system: ConsoleSystem, query: String) {
        val creds = settings.value
        val consoleId = system.raConsoleId
        if (creds.raUsername.isBlank() || creds.raApiKey.isBlank()) {
            _messages.tryEmit("Conecte sua conta RetroAchievements primeiro.")
            return
        }
        if (consoleId == null) {
            _messages.tryEmit("Este sistema não possui ID oficial no RetroAchievements.")
            return
        }
        viewModelScope.launch {
            _raState.update { it.copy(isSearchingGames = true) }
            raRepository.searchGamesByConsole(creds.raUsername, creds.raApiKey, consoleId, query)
                .onSuccess { results ->
                    _raState.update { it.copy(isSearchingGames = false, searchResults = results) }
                }
                .onFailure { err ->
                    _raState.update { it.copy(isSearchingGames = false) }
                    _messages.tryEmit(err.localizedMessage ?: "Erro na busca RetroAchievements.")
                }
        }
    }

    fun clearRaSearchResults() {
        _raState.update { it.copy(searchResults = emptyList()) }
    }

    // --- Settings ---

    fun setPreferredEmulator(packageName: String) {
        viewModelScope.launch { preferences.setPreferredEmulator(packageName) }
    }

    fun setEnableHaptics(enabled: Boolean) {
        viewModelScope.launch { preferences.setEnableHaptics(enabled) }
    }

    fun setControllerHints(enabled: Boolean) {
        viewModelScope.launch { preferences.setControllerHints(enabled) }
    }

    fun setChip8Theme(theme: String) {
        viewModelScope.launch { preferences.setChip8Theme(theme) }
    }

    fun setChip8Sound(enabled: Boolean) {
        viewModelScope.launch { preferences.setChip8Sound(enabled) }
    }

    fun setChip8Speed(cycles: Int) {
        viewModelScope.launch { preferences.setChip8Speed(cycles) }
    }
}
