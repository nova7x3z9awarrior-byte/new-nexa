package com.nexaplay.video.data.media

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.nexaplay.video.data.model.FolderItem
import com.nexaplay.video.data.model.VideoItem
import com.nexaplay.video.data.prefs.PrefsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class ScanOutput(
    val videos: List<VideoItem>,
    val folders: List<FolderItem>,
    val fromCache: Boolean = false,
    val permissionDenied: Boolean = false
)

class MediaScanner(
    private val context: Context,
    private val prefs: PrefsRepository
) {
    private val appContext = context.applicationContext
    private val cacheFile = File(appContext.filesDir, "library_cache_v4.json")

    fun hasMediaPermission(): Boolean {
        return when {
            Build.VERSION.SDK_INT >= 34 -> {
                ContextCompat.checkSelfPermission(appContext, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(appContext, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
            }
            Build.VERSION.SDK_INT >= 33 -> {
                ContextCompat.checkSelfPermission(appContext, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
            }
            else -> {
                ContextCompat.checkSelfPermission(appContext, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            }
        }
    }

    suspend fun loadCached(): ScanOutput = withContext(Dispatchers.IO) {
        if (!cacheFile.isFile) return@withContext ScanOutput(emptyList(), emptyList(), fromCache = true)
        return@withContext try {
            val raw = cacheFile.readText(Charsets.UTF_8)
            val arr = JSONArray(raw)
            val snap = prefs.settings.value
            val videos = mutableListOf<VideoItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val v = VideoItem(
                    id = o.optString("id").takeIf { it.isNotEmpty() },
                    title = o.optString("t"),
                    path = o.optString("p"),
                    uriString = o.optString("u").takeIf { it.isNotEmpty() },
                    folderId = o.optString("fid"),
                    folderName = o.optString("fn"),
                    durationMs = o.optLong("d"),
                    sizeBytes = o.optLong("s"),
                    dateAddedSec = o.optLong("da"),
                    dateModifiedSec = o.optLong("dm"),
                    width = o.optInt("w"),
                    height = o.optInt("h"),
                    hasSubtitle = o.optBoolean("sub"),
                    isSafItem = o.optBoolean("saf"),
                    mimeType = o.optString("mt").takeIf { it.isNotEmpty() }
                )
                if (!isExcludedOrHidden(v.folderId, v.folderName, v.title, snap.excludedFolders, snap.showHiddenFiles)) {
                    videos.add(v)
                }
            }
            ScanOutput(videos, buildFolders(videos), fromCache = true)
        } catch (_: Exception) {
            ScanOutput(emptyList(), emptyList(), fromCache = true)
        }
    }

    suspend fun scanLibrary(): ScanOutput = withContext(Dispatchers.IO) {
        val snap = prefs.settings.value
        val hasPerm = hasMediaPermission()
        val hasSaf = snap.safFolderUris.isNotEmpty()
        if (!hasPerm && !hasSaf) {
            // Do not wipe cached library on temporary permission loss
            val cached = loadCached()
            return@withContext cached.copy(permissionDenied = true)
        }

        val scanned = mutableListOf<VideoItem>()
        val seenKeys = HashSet<String>()

        if (hasPerm) {
            scanMediaStore(snap.excludedFolders, snap.showHiddenFiles, scanned, seenKeys)
        }
        if (hasSaf) {
            scanSafTrees(snap.safFolderUris, snap.excludedFolders, snap.showHiddenFiles, scanned, seenKeys)
        }

        // Persist raw unfiltered cache when scan succeeded, or filtered cache
        saveCache(scanned)

        // Update genuinely new media baseline
        val sevenDaysAgoSec = System.currentTimeMillis() / 1000L - 604800L
        val recentByTimestamp = scanned.filter { it.dateAddedSec >= sevenDaysAgoSec }.map { it.stableKey }
        prefs.updateDiscoveredVideos(scanned.map { it.stableKey }, recentByTimestamp)

        ScanOutput(
            videos = scanned,
            folders = buildFolders(scanned),
            fromCache = false,
            permissionDenied = false
        )
    }

    private fun scanMediaStore(
        excluded: Set<String>,
        showHidden: Boolean,
        out: MutableList<VideoItem>,
        seenKeys: HashSet<String>
    ) {
        val proj = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.BUCKET_ID,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.MIME_TYPE
        )
        try {
            appContext.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                proj,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { c ->
                val iId = c.getColumnIndex(MediaStore.Video.Media._ID)
                val iName = c.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val iData = c.getColumnIndex(MediaStore.Video.Media.DATA)
                val iDur = c.getColumnIndex(MediaStore.Video.Media.DURATION)
                val iSize = c.getColumnIndex(MediaStore.Video.Media.SIZE)
                val iAdded = c.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
                val iMod = c.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED)
                val iBucketId = c.getColumnIndex(MediaStore.Video.Media.BUCKET_ID)
                val iBucketName = c.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val iWidth = c.getColumnIndex(MediaStore.Video.Media.WIDTH)
                val iHeight = c.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                val iMime = c.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)

                while (c.moveToNext()) {
                    val rawId = if (iId >= 0) c.getLong(iId) else -1L
                    val path = if (iData >= 0) c.getString(iData) else null
                    val contentUri = if (rawId >= 0) {
                        ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, rawId).toString()
                    } else null
                    val stablePath = path ?: contentUri ?: continue
                    val fileObj = if (path != null) File(path) else null
                    // Never surface private vault files in normal library
                    if (stablePath.contains("/.NexaVault/") || stablePath.contains("/files/vault/")) continue

                    val title = (if (iName >= 0) c.getString(iName) else null) ?: fileObj?.name ?: "Video"
                    val folderName = (if (iBucketName >= 0) c.getString(iBucketName) else null)
                        ?: fileObj?.parentFile?.name ?: "Internal Storage"
                    val parentPath = fileObj?.parent ?: ""
                    val bucketId = if (iBucketId >= 0) c.getString(iBucketId) else null
                    val folderId = if (parentPath.isNotEmpty()) "dir:$parentPath" else "bucket:${bucketId ?: folderName}"

                    if (isExcludedOrHidden(folderId, folderName, title, excluded, showHidden)) continue
                    if (!seenKeys.add(stablePath)) continue

                    val matchingSubs = if (path != null) findMatchingSubtitles(path) else emptyList()

                    out.add(
                        VideoItem(
                            id = if (rawId >= 0) rawId.toString() else null,
                            title = title,
                            path = stablePath,
                            uriString = contentUri,
                            folderId = folderId,
                            folderName = folderName,
                            durationMs = if (iDur >= 0) c.getLong(iDur) else 0L,
                            sizeBytes = if (iSize >= 0) c.getLong(iSize) else 0L,
                            dateAddedSec = if (iAdded >= 0) c.getLong(iAdded) else 0L,
                            dateModifiedSec = if (iMod >= 0) c.getLong(iMod) else 0L,
                            width = if (iWidth >= 0) c.getInt(iWidth) else 0,
                            height = if (iHeight >= 0) c.getInt(iHeight) else 0,
                            hasSubtitle = matchingSubs.isNotEmpty(),
                            matchedSubtitlePaths = matchingSubs,
                            isVaultItem = false,
                            isSafItem = false,
                            mimeType = if (iMime >= 0) c.getString(iMime) else "video/*"
                        )
                    )
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun scanSafTrees(
        treeUris: List<String>,
        excluded: Set<String>,
        showHidden: Boolean,
        out: MutableList<VideoItem>,
        seenKeys: HashSet<String>
    ) {
        for (uriStr in treeUris) {
            try {
                val treeUri = Uri.parse(uriStr)
                val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
                val rootName = rootDocId.substringAfterLast(':').substringAfterLast('/').ifEmpty { "Selected Folder" }
                val folderId = "saf:$uriStr"
                if (isExcludedOrHidden(folderId, rootName, "", excluded, showHidden)) continue
                traverseSafDoc(treeUri, rootDocId, folderId, rootName, excluded, showHidden, out, seenKeys, 0)
            } catch (_: Exception) {
            }
        }
    }

    private fun traverseSafDoc(
        treeUri: Uri,
        docId: String,
        folderId: String,
        folderName: String,
        excluded: Set<String>,
        showHidden: Boolean,
        out: MutableList<VideoItem>,
        seenKeys: HashSet<String>,
        depth: Int
    ) {
        if (depth > 4) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
        val proj = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        try {
            appContext.contentResolver.query(childrenUri, proj, null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val childId = c.getString(0) ?: continue
                    val name = c.getString(1) ?: continue
                    val mime = c.getString(2) ?: ""
                    val size = c.getLong(3)
                    val modifiedSec = c.getLong(4) / 1000L

                    if (!showHidden && name.startsWith(".")) continue
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        val subFolderId = "saf:$treeUri#$childId"
                        if (!isExcludedOrHidden(subFolderId, name, "", excluded, showHidden)) {
                            traverseSafDoc(treeUri, childId, subFolderId, name, excluded, showHidden, out, seenKeys, depth + 1)
                        }
                    } else if (mime.startsWith("video/") || isVideoExtension(name)) {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId).toString()
                        if (seenKeys.add(docUri)) {
                            out.add(
                                VideoItem(
                                    id = null,
                                    title = name,
                                    path = docUri,
                                    uriString = docUri,
                                    folderId = folderId,
                                    folderName = folderName,
                                    durationMs = 0L,
                                    sizeBytes = size,
                                    dateAddedSec = modifiedSec,
                                    dateModifiedSec = modifiedSec,
                                    isSafItem = true,
                                    mimeType = mime.ifEmpty { "video/*" }
                                )
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun isExcludedOrHidden(
        folderId: String,
        folderName: String,
        fileName: String,
        excluded: Set<String>,
        showHidden: Boolean
    ): Boolean {
        if (excluded.contains(folderId) || excluded.contains(folderName)) return true
        if (!showHidden) {
            if (folderName.startsWith(".") || fileName.startsWith(".")) return true
            if (folderId.contains("/.")) return true
        }
        return false
    }

    private fun buildFolders(videos: List<VideoItem>): List<FolderItem> {
        val grouped = LinkedHashMap<String, MutableList<VideoItem>>()
        val names = LinkedHashMap<String, String>()
        val isSafMap = LinkedHashMap<String, Boolean>()
        for (v in videos) {
            grouped.getOrPut(v.folderId) { mutableListOf() }.add(v)
            names[v.folderId] = v.folderName
            isSafMap[v.folderId] = v.isSafItem
        }
        return grouped.map { (fid, list) ->
            val firstPath = list.firstOrNull()?.path ?: ""
            val folderPath = if (fid.startsWith("dir:")) fid.removePrefix("dir:") else File(firstPath).parent ?: firstPath
            FolderItem(
                id = fid,
                name = names[fid] ?: "Folder",
                path = folderPath,
                videos = list,
                isSafFolder = isSafMap[fid] == true
            )
        }
    }

    private fun saveCache(videos: List<VideoItem>) {
        try {
            val arr = JSONArray()
            for (v in videos) {
                arr.put(JSONObject().apply {
                    putOpt("id", v.id)
                    put("t", v.title)
                    put("p", v.path)
                    putOpt("u", v.uriString)
                    put("fid", v.folderId)
                    put("fn", v.folderName)
                    put("d", v.durationMs)
                    put("s", v.sizeBytes)
                    put("da", v.dateAddedSec)
                    put("dm", v.dateModifiedSec)
                    put("w", v.width)
                    put("h", v.height)
                    put("sub", v.hasSubtitle)
                    put("saf", v.isSafItem)
                    putOpt("mt", v.mimeType)
                })
            }
            val tmp = File(appContext.filesDir, "library_cache_v4.json.tmp")
            tmp.writeText(arr.toString(), Charsets.UTF_8)
            tmp.renameTo(cacheFile)
        } catch (_: Exception) {
        }
    }

    companion object {
        private val VIDEO_EXTS = setOf(
            "mp4", "mkv", "avi", "mov", "m4v", "3gp", "webm", "flv",
            "ts", "m2ts", "mts", "vob", "mpg", "mpeg", "wmv", "asf", "divx"
        )
        val SUBTITLE_EXTS = listOf("srt", "ass", "ssa", "vtt", "sub", "smi", "sami", "ttml", "txt")

        fun isVideoExtension(name: String): Boolean {
            val ext = name.substringAfterLast('.', "").lowercase()
            return ext in VIDEO_EXTS
        }

        fun findMatchingSubtitles(videoPath: String): List<String> {
            val file = File(videoPath)
            val parent = file.parentFile ?: return emptyList()
            if (!parent.isDirectory) return emptyList()
            val baseName = file.nameWithoutExtension
            val matches = mutableListOf<String>()
            try {
                parent.listFiles()?.forEach { candidate ->
                    if (candidate.isFile) {
                        val ext = candidate.extension.lowercase()
                        if (ext in SUBTITLE_EXTS) {
                            val candBase = candidate.nameWithoutExtension
                            if (candBase.equals(baseName, ignoreCase = true) ||
                                candBase.startsWith("$baseName.", ignoreCase = true)
                            ) {
                                matches.add(candidate.absolutePath)
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            }
            return matches.sorted()
        }
    }
}
