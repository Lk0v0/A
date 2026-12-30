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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.FeedEntity
import com.example.data.local.RomItemEntity
import com.example.data.remote.DownloadStatus
import com.example.data.remote.WebRcadeItem
import com.example.data.remote.WebRcadeParser
import com.example.ui.StoreUiState
import com.example.ui.components.ConsoleFocusSurface
import com.example.ui.components.DrawableBannerImage
import com.example.ui.components.EmptyConsoleState
import com.example.ui.components.SystemBadgePill
import com.example.ui.components.formatFileSize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreScreen(
    storeState: StoreUiState,
    savedFeeds: List<FeedEntity>,
    libraryRoms: List<RomItemEntity>,
    downloads: Map<String, DownloadStatus>,
    onImportUrl: (String) -> Unit,
    onImportLocalJson: (android.net.Uri) -> Unit,
    onSelectFeed: (FeedEntity) -> Unit,
    onSyncSelectedFeed: () -> Unit,
    onDeleteFeed: (FeedEntity) -> Unit,
    onSelectCategory: (Int) -> Unit,
    onSearchChange: (String) -> Unit,
    onDownloadRom: (WebRcadeItem) -> Unit,
    onCancelDownload: (String) -> Unit,
    onOpenLibraryRom: (RomItemEntity) -> Unit
) {
    var showUrlDialog by remember { mutableStateOf(false) }
    var showSchemaSheet by remember { mutableStateOf(false) }
    var urlInput by remember { mutableStateOf("") }

    val jsonPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportLocalJson(uri)
    }

    val installedByKey = remember(libraryRoms) {
        libraryRoms.associateBy { it.sourceKey }
    }

    val parsedFeed = storeState.parsedFeed
    val activeCategory = parsedFeed?.categories?.getOrNull(storeState.selectedCategoryIndex)
    val visibleItems = remember(activeCategory, storeState.searchQuery) {
        val items = activeCategory?.items.orEmpty()
        val q = storeState.searchQuery.trim().lowercase()
        if (q.isBlank()) items else items.filter {
            it.title.lowercase().contains(q) ||
                it.system.shortName.lowercase().contains(q) ||
                it.system.displayName.lowercase().contains(q)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Store header vault banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                ) {
                    DrawableBannerImage(
                        resId = R.drawable.img_store_banner_1798656173217,
                        contentDescription = "Store WebRCade JSON",
                        monochrome = true,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xF0000000), Color(0xB3000000), Color(0x4D000000))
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
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "WEBRCADE JSON STORE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = { showSchemaSheet = true },
                                modifier = Modifier.testTag("store_schema_help_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Code,
                                    contentDescription = "Ver formato JSON",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = parsedFeed?.title ?: "Loja de Feeds JSON",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (parsedFeed != null) {
                                    "${parsedFeed.totalItems} ROMs em ${parsedFeed.categories.size} categorias · toque para baixar"
                                } else {
                                    "Cole a URL HTTPS ou abra um arquivo .json do WebRCade."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            // Saved feeds switcher
            if (savedFeeds.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        savedFeeds.forEach { feed ->
                            val selected = storeState.selectedFeedId == feed.id
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectFeed(feed) },
                                label = {
                                    Text(
                                        "${feed.title} (${feed.itemCount})",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                            if (selected) {
                                IconButton(
                                    onClick = { onDeleteFeed(feed) },
                                    modifier = Modifier.testTag("store_delete_feed_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Remover feed",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        if (storeState.selectedFeedId != null) {
                            IconButton(
                                onClick = onSyncSelectedFeed,
                                modifier = Modifier.testTag("store_sync_feed_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = "Atualizar feed",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Loading / Error banner
            if (storeState.isLoadingFeed) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text("Carregando e validando feed WebRCade...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            if (storeState.feedError != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = storeState.feedError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            // Category chips & search
            if (parsedFeed != null) {
                item {
                    OutlinedTextField(
                        value = storeState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Filtrar ROMs no feed...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = if (storeState.searchQuery.isNotBlank()) {
                            {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Limpar")
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("store_search_input")
                    )
                }

                if (parsedFeed.categories.size > 1) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            parsedFeed.categories.forEachIndexed { idx, cat ->
                                FilterChip(
                                    selected = idx == storeState.selectedCategoryIndex,
                                    onClick = { onSelectCategory(idx) },
                                    label = { Text("${cat.title} (${cat.items.size})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                )
                            }
                        }
                    }
                }

                items(visibleItems, key = { it.uniqueKey }) { item ->
                    StoreRomRowCard(
                        item = item,
                        installedRom = installedByKey[item.uniqueKey],
                        downloadStatus = downloads[item.uniqueKey],
                        onDownload = { onDownloadRom(item) },
                        onCancel = { onCancelDownload(item.uniqueKey) },
                        onOpenInstalled = { installedByKey[item.uniqueKey]?.let(onOpenLibraryRom) }
                    )
                }
            } else if (!storeState.isLoadingFeed) {
                item {
                    EmptyConsoleState(
                        icon = Icons.Default.Storefront,
                        title = "Nenhum feed JSON carregado",
                        description = "Use os botões abaixo para colar a URL de um feed WebRCade ou abrir um arquivo .json do seu dispositivo. Cada jogo pode ser baixado e enviado à Biblioteca em um toque."
                    )
                }
            }
        }

        // Bottom thumb-zone import deck
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
                    )
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { jsonPicker.launch(arrayOf("application/json", "text/plain", "*/*")) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("store_open_json_file_button")
            ) {
                Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Abrir JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Button(
                onClick = { showUrlDialog = true },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("store_import_url_button")
            ) {
                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Colar URL JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    if (showUrlDialog) {
        AlertDialog(
            onDismissRequest = { showUrlDialog = false },
            title = { Text("Importar Feed WebRCade") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Cole o link HTTPS direto para o arquivo .json do feed WebRCade.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        placeholder = { Text("https://exemplo.com/feed.json") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("store_url_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportUrl(urlInput)
                        showUrlDialog = false
                        urlInput = ""
                    },
                    modifier = Modifier.testTag("store_url_confirm_button")
                ) {
                    Text("Carregar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUrlDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showSchemaSheet) {
        val clipboard = LocalClipboardManager.current
        ModalBottomSheet(
            onDismissRequest = { showSchemaSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Estrutura JSON WebRCade", style = MaterialTheme.typography.titleLarge)
                Text(
                    "O ArkDeck aceita feeds com categorias (categories[]) ou lista plana (items[]). O link da ROM é lido de props.rom e salvo no armazenamento interno seguro do app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = WebRcadeParser.SAMPLE_STRUCTURE_JSON,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(WebRcadeParser.SAMPLE_STRUCTURE_JSON))
                        showSchemaSheet = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Copiar modelo JSON")
                }
            }
        }
    }
}

@Composable
private fun StoreRomRowCard(
    item: WebRcadeItem,
    installedRom: RomItemEntity?,
    downloadStatus: DownloadStatus?,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onOpenInstalled: () -> Unit
) {
    val isDownloading = downloadStatus is DownloadStatus.Downloading
    ConsoleFocusSurface(
        onClick = {
            when {
                installedRom != null -> onOpenInstalled()
                isDownloading -> onCancel()
                else -> onDownload()
            }
        },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(item.system.accentColor.copy(alpha = 0.2f))
                ) {
                    if (item.thumbnailUrl.isNotBlank()) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = null,
                            tint = item.system.accentColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SystemBadgePill(system = item.system)
                        if (installedRom != null) {
                            Text(
                                text = "NA BIBLIOTECA",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = item.longTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.description.isNotBlank()) {
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Action button on right
                when {
                    installedRom != null -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            onClick = onOpenInstalled,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Na biblioteca",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    "Jogar",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    isDownloading -> {
                        IconButton(onClick = onCancel) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cancelar download",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    else -> {
                        Button(
                            onClick = onDownload,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "Baixar ROM",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Baixar")
                        }
                    }
                }
            }

            if (downloadStatus is DownloadStatus.Downloading) {
                val progress = downloadStatus.progress
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (progress != null) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                    Text(
                        text = if (downloadStatus.totalBytes > 0L) {
                            "Baixando: ${formatFileSize(downloadStatus.bytesRead)} / ${formatFileSize(downloadStatus.totalBytes)}"
                        } else {
                            "Baixando: ${formatFileSize(downloadStatus.bytesRead)}..."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else if (downloadStatus is DownloadStatus.Failed) {
                Text(
                    text = downloadStatus.message,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
