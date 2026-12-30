package com.example.data.remote

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.RomDao
import com.example.data.local.RomItemEntity
import com.example.data.model.ConsoleSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URLDecoder
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

sealed class DownloadStatus {
    data class Downloading(
        val bytesRead: Long,
        val totalBytes: Long
    ) : DownloadStatus() {
        val progress: Float?
            get() = if (totalBytes > 0L) (bytesRead.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
    }

    data class Completed(val romId: Long) : DownloadStatus()
    data class Failed(val message: String) : DownloadStatus()
}

class RomDownloadManager(
    private val context: Context,
    private val romDao: RomDao,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val _downloads = MutableStateFlow<Map<String, DownloadStatus>>(emptyMap())
    val downloads: StateFlow<Map<String, DownloadStatus>> = _downloads.asStateFlow()

    private val activeJobs = ConcurrentHashMap<String, Job>()

    fun romsRootDir(): File = File(context.filesDir, "roms").apply { mkdirs() }

    suspend fun downloadAndAddToLibrary(item: WebRcadeItem): Result<RomItemEntity> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(item.romUrl.startsWith("https://")) {
                    "Por segurança, apenas downloads HTTPS são suportados."
                }
                coroutineContext[Job]?.let { activeJobs[item.uniqueKey] = it }

                _downloads.update { it + (item.uniqueKey to DownloadStatus.Downloading(0L, -1L)) }

                val request = Request.Builder()
                    .url(item.romUrl)
                    .header("User-Agent", "ArkDeck-Android/1.0")
                    .build()

                val safeSystemDir = File(romsRootDir(), sanitizeSegment(item.system.id)).apply { mkdirs() }
                val fileName = deriveSafeFileName(item)
                val targetFile = File(safeSystemDir, fileName)
                val tempFile = File(safeSystemDir, "$fileName.part")

                val digest = MessageDigest.getInstance("MD5")
                var totalRead = 0L

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("Falha no download (HTTP ${response.code}).")
                    }
                    val body = response.body ?: error("Servidor retornou resposta vazia.")
                    val contentLength = body.contentLength()
                    val input = body.byteStream()
                    val buffer = ByteArray(16 * 1024)

                    FileOutputStream(tempFile).use { output ->
                        var lastEmit = 0L
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            totalRead += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit > 120L) {
                                lastEmit = now
                                _downloads.update {
                                    it + (item.uniqueKey to DownloadStatus.Downloading(totalRead, contentLength))
                                }
                            }
                        }
                        output.flush()
                    }
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }

                val md5 = digest.digest().joinToString("") { "%02x".format(it) }
                val entity = RomItemEntity(
                    sourceKey = item.uniqueKey,
                    title = item.title,
                    description = item.description,
                    systemId = item.system.id,
                    thumbnailUrl = item.thumbnailUrl,
                    backgroundUrl = item.backgroundUrl,
                    sourceUrl = item.romUrl,
                    feedTitle = item.feedTitle,
                    localFilePath = targetFile.absolutePath,
                    fileName = fileName,
                    fileSizeBytes = totalRead,
                    md5Hash = md5
                )
                val insertedId = romDao.upsertRom(entity)
                val saved = entity.copy(id = insertedId)
                _downloads.update { it + (item.uniqueKey to DownloadStatus.Completed(insertedId)) }
                saved
            }.onFailure { err ->
                _downloads.update {
                    it + (item.uniqueKey to DownloadStatus.Failed(
                        err.localizedMessage ?: "Erro ao baixar ROM."
                    ))
                }
            }.also {
                activeJobs.remove(item.uniqueKey)
            }
        }

    suspend fun importLocalRom(uri: Uri): Result<RomItemEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val originalName = queryDisplayName(uri) ?: "jogo_${System.currentTimeMillis()}.rom"
            val safeName = sanitizeFileName(originalName)
            val system = ConsoleSystem.fromFileName(safeName)
            val safeDir = File(romsRootDir(), sanitizeSegment(system.id)).apply { mkdirs() }
            val destFile = File(safeDir, safeName)

            val digest = MessageDigest.getInstance("MD5")
            var totalBytes = 0L

            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        totalBytes += read
                    }
                    output.flush()
                }
            } ?: error("Não foi possível abrir o arquivo selecionado.")

            val md5 = digest.digest().joinToString("") { "%02x".format(it) }
            val cleanTitle = safeName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ')
            val entity = RomItemEntity(
                sourceKey = "local:${system.id}:${safeName.lowercase()}:$md5",
                title = cleanTitle.ifBlank { safeName },
                description = "Importada localmente (${system.displayName})",
                systemId = system.id,
                sourceUrl = "",
                feedTitle = "Arquivo local",
                localFilePath = destFile.absolutePath,
                fileName = safeName,
                fileSizeBytes = totalBytes,
                md5Hash = md5
            )
            val id = romDao.upsertRom(entity)
            entity.copy(id = id)
        }
    }

    fun cancelDownload(uniqueKey: String) {
        activeJobs[uniqueKey]?.cancel()
        activeJobs.remove(uniqueKey)
        _downloads.update { it - uniqueKey }
    }

    fun clearDownloadState(uniqueKey: String) {
        _downloads.update { it - uniqueKey }
    }

    fun deleteRomFile(rom: RomItemEntity) {
        runCatching {
            val file = File(rom.localFilePath)
            if (file.exists() && file.canonicalPath.startsWith(romsRootDir().canonicalPath)) {
                file.delete()
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }

    private fun deriveSafeFileName(item: WebRcadeItem): String {
        val rawFromUrl = runCatching {
            URLDecoder.decode(item.romUrl.substringAfterLast('/').substringBefore('?'), "UTF-8")
        }.getOrDefault(item.title)

        val fallbackExt = item.system.extensions.firstOrNull() ?: "rom"
        val candidate = if (rawFromUrl.contains('.')) rawFromUrl else "${item.title}.$fallbackExt"
        return sanitizeFileName(candidate)
    }

    private fun sanitizeFileName(name: String): String {
        val base = name.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^a-zA-Z0-9._()\\- ]"), "_")
            .trim()
            .take(100)
        return if (base.isBlank() || base == "." || base == "..") {
            "rom_${System.currentTimeMillis()}.bin"
        } else {
            base
        }
    }

    private fun sanitizeSegment(segment: String): String {
        return segment.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "other" }
    }
}
