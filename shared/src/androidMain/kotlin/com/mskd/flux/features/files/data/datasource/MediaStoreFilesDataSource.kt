package com.mskd.flux.features.files.data.datasource

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.mskd.flux.core.datastore.domain.UserDataStore
import com.mskd.flux.core.model.files.FileSource
import com.mskd.flux.core.model.files.UserFile
import com.mskd.flux.features.files.data.FileExtensions
import com.mskd.flux.features.files.domain.datasource.FilesDataSource
import com.mskd.flux.features.files.domain.datasource.SourceScanFailedException
import com.mskd.flux.features.files.domain.model.ExternalSubtitle
import com.mskd.flux.features.files.domain.model.ExternalSubtitleMatcher
import com.mskd.flux.features.files.domain.model.SubtitleCandidate
import com.mskd.flux.report.Trace
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

class MediaStoreFilesDataSource(
    private val context: Context,
    private val userDataStore: UserDataStore
) : FilesDataSource {

    companion object {
        const val TAG = "MediaStoreFilesDataSource"
        private val STANDARD_FOLDERS = listOf(
            Environment.DIRECTORY_MOVIES,
            Environment.DIRECTORY_DOWNLOADS,
        )
    }

    // Without the video read permission, MediaStore returns no video: the device storage cannot be read
    override suspend fun isAvailable(): Boolean = hasVideoPermission()

    private fun hasVideoPermission(): Boolean {
        val permission = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> Manifest.permission.READ_MEDIA_VIDEO
            else -> Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    override fun contains(file: UserFile): Boolean = file.source == FileSource.LOCAL

    override suspend fun getFiles(): List<UserFile> {

        updateMediaFolders()

        val files = mutableListOf<UserFile>()

        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.RELATIVE_PATH,
        )

        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"

        val (selection, selectionArgs) = buildRelativePathSelection()

        // A null cursor or a failing query is a failed scan, never "no files"
        val query = try {
            context.contentResolver.query(collection, projection, selection, selectionArgs, sortOrder)
        } catch (e: Exception) {
            throw SourceScanFailedException("MediaStore query failed", e)
        } ?: throw SourceScanFailedException("MediaStore query returned no cursor")

        val retriever = MediaMetadataRetriever()

        try {

            withContext(Dispatchers.IO) {

                query.use { cursor ->

                    // Cache column indices.
                    val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                    val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                    val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                    val realPathColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.RELATIVE_PATH)

                    while (cursor.moveToNext()) {

                        try {

                            // Get values of columns for a given video.
                            val id = cursor.getLong(idColumn)
                            val name = cursor.getString(nameColumn)
                            val date = cursor.getLong(dateColumn)
                            val realPath = cursor.getString(realPathColumn)

                            val contentPath = ContentUris.withAppendedId(
                                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                                id
                            ).toString()

                            // Stores column values and the contentUri in a local object
                            // that represents the media file.
                            files += UserFile(
                                name = name,
                                addedDateTime = date,
                                path = contentPath,
                                realPath = realPath + name,
                                source = FileSource.LOCAL
                            )

                        } catch (e: Exception) {

                            // One unreadable row is skipped
                            Trace.error(TAG, "Fail to get file", e)

                        }

                    }

                }

            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Any other failure of the cursor is a failed scan: a partial list must never read as "the whole Source"
            throw SourceScanFailedException("MediaStore cursor read failed", e)
        } finally {
            retriever.release()
        }

        Trace.info(TAG, "Found ${files.size} files")
        files.forEach {
            Trace.info(TAG, it.name)
        }

        return files

    }

    override suspend fun getSubtitlesFor(file: UserFile): List<ExternalSubtitle> = withContext(Dispatchers.IO) {
        if (!contains(file)) return@withContext emptyList()

        try {
            val mediaUri = file.path.toUri()
            val mediaId = mediaUri.lastPathSegment?.toLongOrNull() ?: return@withContext emptyList()

            // Get real path of file
            val videoPath = context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Video.Media.DATA),
                "${MediaStore.Video.Media._ID} = ?",
                arrayOf(mediaId.toString()),
                null
            )?.use { cursor ->
                if (cursor.moveToFirst())
                    cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA))
                else null
            } ?: return@withContext emptyList()

            val videoFile = File(videoPath)
            val parentDir = videoFile.parentFile ?: return@withContext emptyList()

            // Best-effort scan of the parent directory; Scoped Storage may hide sibling files created by other apps.
            val candidates = parentDir.listFiles()
                ?.asSequence()
                ?.filter { it.isFile }
                ?.map { SubtitleCandidate(uri = it.toUri().toString(), fileName = it.name) }
                ?.toList()
                .orEmpty()

            ExternalSubtitleMatcher.matchAll(userFileName = videoFile.name, candidates = candidates)
        } catch (e: Exception) {
            Trace.error(TAG, "Fail to get subtitles for ${file.name}", e)
            emptyList()
        }
    }

    /**
     * When you add files to your device, the Android system doesn't always update the file structure
     * immediately and may wait for a restart or file transfer.
     * This feature allows you to update the **Movies** and **Downloads** folders directly.
     */
    private suspend fun updateMediaFolders() {

        val lastSyncTime = userDataStore.getSyncTime()

        return suspendCancellableCoroutine { continuation ->

            val filesToScan =
                STANDARD_FOLDERS
                    .map { Environment.getExternalStoragePublicDirectory(it) }
                    .filter { it.exists() }
                    .flatMap { folder ->
                        folder.walkTopDown()
                            .filter { it.isFile }
                            .filter { lastSyncTime < it.lastModified() }
                            .filter { it.extension.lowercase() in FileExtensions.VIDEOS }
                            .toList()
                    }
                    .map { it.absolutePath }
                    .toTypedArray()

            if (filesToScan.isEmpty()) {
                continuation.resume(Unit)
                return@suspendCancellableCoroutine
            }

            var filesScanned = 0

            MediaScannerConnection.scanFile(
                context,
                filesToScan,
                null
            ) { _, _ ->
                filesScanned++
                if (filesScanned >= filesToScan.size) {
                    continuation.resume(Unit)
                }
            }
        }
    }

    private fun buildRelativePathSelection(): Pair<String, Array<String>> {
        val condition = STANDARD_FOLDERS.joinToString(" OR ") {
            "${MediaStore.Video.Media.RELATIVE_PATH} LIKE ?"
        }
        val args = STANDARD_FOLDERS.map { "$it/%" }.toTypedArray()
        return condition to args
    }

}