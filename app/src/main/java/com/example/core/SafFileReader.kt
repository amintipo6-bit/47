package com.example.core

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.Locale

data class SetFileEntry(
    val uri: Uri,
    val name: String,
    val sizeBytes: Long,
    val isPriorityCandidate: Boolean
)

data class SetFolderListing(
    val folderName: String,
    val files: List<SetFileEntry>,
    val recommendedFile: SetFileEntry?
)

data class FileHeaderSample(
    val headerBytes: ByteArray,
    val reportedSizeBytes: Long,
    val isTruncated: Boolean
)

object SafFileReader {

    /**
     * Maximum bytes buffered when scanning the header lines of a Korg SET file.
     * Large SET files (100 MB+) are streamed read-only without loading the whole
     * file into memory, preventing OutOfMemoryError while still capturing all
     * 5 header lines used by LegacyPasswordExtractor.
     */
    const val MAX_HEADER_BUFFER_BYTES: Int = 1024 * 1024 // 1 MB header cap
    private const val MIN_PREVIEW_BYTES: Int = 2048
    private const val CHUNK_BYTES: Int = 16 * 1024

    fun readHeaderSample(
        contentResolver: ContentResolver,
        uri: Uri,
        knownSizeBytes: Long = -1L
    ): FileHeaderSample {
        val queriedSize = if (knownSizeBytes >= 0L) knownSizeBytes else queryFileSize(contentResolver, uri)
        val stream = contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open InputStream for URI")

        return stream.use { input ->
            readHeaderSampleFromStream(
                input = input,
                knownSizeBytes = queriedSize,
                minBytes = MIN_PREVIEW_BYTES,
                maxBytes = MAX_HEADER_BUFFER_BYTES
            )
        }
    }

    /**
     * Streams bytes from [input] until either:
     *  - EOF is reached, OR
     *  - at least [minBytes] have been read AND 5 line terminators (LF/CR) have been seen, OR
     *  - [maxBytes] have been buffered.
     *
     * Handles CR, LF, and CRLF identically to java.io.BufferedReader.readLine().
     */
    fun readHeaderSampleFromStream(
        input: InputStream,
        knownSizeBytes: Long = -1L,
        minBytes: Int = MIN_PREVIEW_BYTES,
        maxBytes: Int = MAX_HEADER_BUFFER_BYTES
    ): FileHeaderSample {
        val buffer = ByteArrayOutputStream(minOf(maxBytes, 64 * 1024))
        val chunk = ByteArray(minOf(CHUNK_BYTES, maxBytes.coerceAtLeast(1)))
        var totalRead = 0
        var lineBreaks = 0
        var prevWasCr = false
        var hitEof = false

        while (totalRead < maxBytes) {
            val remaining = maxBytes - totalRead
            val toRead = minOf(chunk.size, remaining)
            val read = input.read(chunk, 0, toRead)
            if (read == -1) {
                hitEof = true
                break
            }
            buffer.write(chunk, 0, read)
            for (i in 0 until read) {
                val b = chunk[i].toInt() and 0xFF
                when (b) {
                    0x0D -> { // CR
                        lineBreaks++
                        prevWasCr = true
                    }
                    0x0A -> { // LF
                        if (!prevWasCr) {
                            lineBreaks++
                        }
                        prevWasCr = false
                    }
                    else -> prevWasCr = false
                }
            }
            totalRead += read
            if (totalRead >= minBytes && lineBreaks >= 5 && !prevWasCr) {
                break
            }
        }

        val resolvedSize = when {
            hitEof -> totalRead.toLong()
            knownSizeBytes >= totalRead.toLong() -> knownSizeBytes
            else -> totalRead.toLong()
        }
        return FileHeaderSample(
            headerBytes = buffer.toByteArray(),
            reportedSizeBytes = resolvedSize,
            isTruncated = !hitEof
        )
    }

    fun queryDisplayName(contentResolver: ContentResolver, uri: Uri): String {
        return try {
            contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
            uri.lastPathSegment ?: "KORG_FILE"
        } catch (_: RuntimeException) {
            uri.lastPathSegment ?: "KORG_FILE"
        }
    }

    fun queryFileSize(contentResolver: ContentResolver, uri: Uri): Long {
        return try {
            contentResolver.query(
                uri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) {
                        return cursor.getLong(idx)
                    }
                }
            }
            -1L
        } catch (_: RuntimeException) {
            -1L
        }
    }

    fun listSetFolder(contentResolver: ContentResolver, treeUri: Uri): SetFolderListing {
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val folderDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
        val folderName = queryDocumentName(contentResolver, folderDocUri)
            ?: treeUri.lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/')
            ?: "SET"

        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE
        )

        val entries = mutableListOf<SetFileEntry>()
        contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)

            while (cursor.moveToNext()) {
                val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                val name = (if (nameIdx >= 0) cursor.getString(nameIdx) else null) ?: docId
                val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else -1L
                val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                val upper = name.uppercase(Locale.ROOT)
                val isPriority = upper.contains("GLOBAL") || upper.endsWith(".KRS") || upper.endsWith(".SET")
                entries.add(
                    SetFileEntry(
                        uri = fileUri,
                        name = name,
                        sizeBytes = size,
                        isPriorityCandidate = isPriority
                    )
                )
            }
        }

        val sorted = entries.sortedWith(
            compareByDescending<SetFileEntry> { it.isPriorityCandidate }
                .thenBy { it.name.lowercase(Locale.ROOT) }
        )

        return SetFolderListing(
            folderName = folderName,
            files = sorted,
            recommendedFile = sorted.firstOrNull()
        )
    }

    private fun queryDocumentName(contentResolver: ContentResolver, documentUri: Uri): String? {
        return try {
            contentResolver.query(
                documentUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        } catch (_: RuntimeException) {
            null
        }
    }
}
