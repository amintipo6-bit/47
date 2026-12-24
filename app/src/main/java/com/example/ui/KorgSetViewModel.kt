package com.example.ui

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.Cp858Decoder
import com.example.core.LegacyPasswordExtractor
import com.example.core.SafFileReader
import com.example.core.SetFileEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class InspectorTab {
    CP858_TEXT,
    HEX_DUMP
}

enum class ErrorKind {
    CANNOT_OPEN,
    INVALID_FOLDER,
    NO_SET_FILES,
    GENERIC
}

data class LoadedDocument(
    val displayLabel: String,
    val fileName: String,
    val selectedUri: Uri,
    val byteLength: Long,
    val isStreamedLargeFile: Boolean,
    val previewBytesShown: Int,
    val cp858Preview: String,
    val hexPreview: String,
    val extraction: LegacyPasswordExtractor.ExtractionResult
)

data class FolderScanEntryResult(
    val entry: SetFileEntry,
    val status: LegacyPasswordExtractor.ExtractionStatus,
    val password: String
)

sealed interface ReaderStatus {
    data object Idle : ReaderStatus
    data object Loading : ReaderStatus
    data class Loaded(val document: LoadedDocument) : ReaderStatus
    data class Error(val kind: ErrorKind, val detail: String? = null) : ReaderStatus
}

data class KorgReaderUiState(
    val status: ReaderStatus = ReaderStatus.Idle,
    val isPlatformCharset: Boolean = Cp858Decoder.isPlatformCharsetAvailable(),
    val darkTheme: Boolean = true,
    val inspectorTab: InspectorTab = InspectorTab.CP858_TEXT,
    val passwordVisible: Boolean = true,
    val folderName: String? = null,
    val folderFiles: List<SetFileEntry> = emptyList(),
    val folderScanResults: List<FolderScanEntryResult> = emptyList(),
    val isScanningFolder: Boolean = false,
    val activeUri: Uri? = null
)

class KorgSetViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(KorgReaderUiState())
    val uiState: StateFlow<KorgReaderUiState> = _uiState.asStateFlow()

    private var readJob: Job? = null

    fun toggleTheme() {
        _uiState.update { it.copy(darkTheme = !it.darkTheme) }
    }

    fun selectInspectorTab(tab: InspectorTab) {
        _uiState.update { it.copy(inspectorTab = tab) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun clearSelection() {
        readJob?.cancel()
        _uiState.update {
            it.copy(
                status = ReaderStatus.Idle,
                folderName = null,
                folderFiles = emptyList(),
                folderScanResults = emptyList(),
                isScanningFolder = false,
                activeUri = null,
                passwordVisible = true
            )
        }
    }

    fun loadSingleFile(contentResolver: ContentResolver, uri: Uri) {
        readJob?.cancel()
        readJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    status = ReaderStatus.Loading,
                    folderName = null,
                    folderFiles = emptyList(),
                    folderScanResults = emptyList(),
                    isScanningFolder = false,
                    activeUri = uri
                )
            }
            try {
                val doc = withContext(Dispatchers.IO) {
                    val fileName = SafFileReader.queryDisplayName(contentResolver, uri)
                    readAndDecode(
                        contentResolver = contentResolver,
                        uri = uri,
                        displayLabel = fileName,
                        fileName = fileName,
                        knownSizeBytes = -1L
                    )
                }
                _uiState.update {
                    it.copy(
                        status = ReaderStatus.Loaded(doc),
                        passwordVisible = true
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (ex: Exception) {
                _uiState.update {
                    it.copy(status = ReaderStatus.Error(ErrorKind.CANNOT_OPEN, ex.message))
                }
            }
        }
    }

    fun loadSetFolder(contentResolver: ContentResolver, treeUri: Uri) {
        readJob?.cancel()
        readJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    status = ReaderStatus.Loading,
                    folderScanResults = emptyList(),
                    isScanningFolder = false
                )
            }
            try {
                val listing = withContext(Dispatchers.IO) {
                    SafFileReader.listSetFolder(contentResolver, treeUri)
                }
                val target = listing.recommendedFile
                if (target == null) {
                    _uiState.update {
                        it.copy(
                            status = ReaderStatus.Error(ErrorKind.NO_SET_FILES),
                            folderName = listing.folderName,
                            folderFiles = emptyList(),
                            activeUri = null
                        )
                    }
                    return@launch
                }

                val label = "${listing.folderName}/${target.name}"
                val doc = withContext(Dispatchers.IO) {
                    readAndDecode(
                        contentResolver = contentResolver,
                        uri = target.uri,
                        displayLabel = label,
                        fileName = target.name,
                        knownSizeBytes = target.sizeBytes
                    )
                }
                _uiState.update {
                    it.copy(
                        status = ReaderStatus.Loaded(doc),
                        folderName = listing.folderName,
                        folderFiles = listing.files,
                        activeUri = target.uri,
                        passwordVisible = true
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: IllegalArgumentException) {
                _uiState.update { it.copy(status = ReaderStatus.Error(ErrorKind.INVALID_FOLDER)) }
            } catch (ex: Exception) {
                _uiState.update {
                    it.copy(status = ReaderStatus.Error(ErrorKind.GENERIC, ex.message))
                }
            }
        }
    }

    fun selectFolderFile(contentResolver: ContentResolver, entry: SetFileEntry) {
        val currentFolder = _uiState.value.folderName ?: return
        readJob?.cancel()
        readJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    status = ReaderStatus.Loading,
                    activeUri = entry.uri
                )
            }
            try {
                val doc = withContext(Dispatchers.IO) {
                    readAndDecode(
                        contentResolver = contentResolver,
                        uri = entry.uri,
                        displayLabel = "$currentFolder/${entry.name}",
                        fileName = entry.name,
                        knownSizeBytes = entry.sizeBytes
                    )
                }
                _uiState.update {
                    it.copy(
                        status = ReaderStatus.Loaded(doc),
                        passwordVisible = true
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (ex: Exception) {
                _uiState.update {
                    it.copy(status = ReaderStatus.Error(ErrorKind.CANNOT_OPEN, ex.message))
                }
            }
        }
    }

    /**
     * Explicit scan & extract action.
     * - If a SET folder with multiple files is loaded, scans every readable file in the
     *   folder via streamed read-only header inspection and publishes a full summary.
     * - Otherwise re-scans and extracts the currently selected file.
     */
    fun scanCurrentSelection(contentResolver: ContentResolver) {
        val snapshot = _uiState.value
        val files = snapshot.folderFiles
        val folder = snapshot.folderName

        if (files.size > 1 && folder != null) {
            readJob?.cancel()
            readJob = viewModelScope.launch {
                _uiState.update { it.copy(isScanningFolder = true) }
                try {
                    val results = withContext(Dispatchers.IO) {
                        files.map { entry ->
                            runCatching {
                                val sample = SafFileReader.readHeaderSample(
                                    contentResolver = contentResolver,
                                    uri = entry.uri,
                                    knownSizeBytes = entry.sizeBytes
                                )
                                val cp858 = Cp858Decoder.decode(sample.headerBytes)
                                val extraction = LegacyPasswordExtractor.extract(sample.headerBytes, cp858)
                                FolderScanEntryResult(
                                    entry = entry,
                                    status = extraction.status,
                                    password = extraction.password
                                )
                            }.getOrElse {
                                FolderScanEntryResult(
                                    entry = entry,
                                    status = LegacyPasswordExtractor.ExtractionStatus.NOT_FOUND,
                                    password = ""
                                )
                            }
                        }
                    }

                    val firstFound = results.firstOrNull {
                        it.status == LegacyPasswordExtractor.ExtractionStatus.FOUND
                    }?.entry

                    _uiState.update {
                        it.copy(
                            folderScanResults = results,
                            isScanningFolder = false
                        )
                    }

                    if (firstFound != null && firstFound.uri != snapshot.activeUri) {
                        selectFolderFile(contentResolver, firstFound)
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    _uiState.update { it.copy(isScanningFolder = false) }
                }
            }
        } else {
            val uri = snapshot.activeUri ?: return
            loadSingleFile(contentResolver, uri)
        }
    }

    private fun readAndDecode(
        contentResolver: ContentResolver,
        uri: Uri,
        displayLabel: String,
        fileName: String,
        knownSizeBytes: Long
    ): LoadedDocument {
        val sample = SafFileReader.readHeaderSample(
            contentResolver = contentResolver,
            uri = uri,
            knownSizeBytes = knownSizeBytes
        )
        val headerBytes = sample.headerBytes
        val cp858Text = Cp858Decoder.decode(headerBytes)
        val previewLimit = minOf(headerBytes.size, PREVIEW_BYTE_LIMIT)
        val preview = Cp858Decoder.toPrintablePreview(headerBytes, PREVIEW_BYTE_LIMIT)
        val hexDump = Cp858Decoder.toHexDump(headerBytes, HEX_PREVIEW_BYTE_LIMIT, bytesPerRow = 8)
        val extraction = LegacyPasswordExtractor.extract(headerBytes, cp858Text)
        return LoadedDocument(
            displayLabel = displayLabel,
            fileName = fileName,
            selectedUri = uri,
            byteLength = sample.reportedSizeBytes,
            isStreamedLargeFile = sample.isTruncated,
            previewBytesShown = previewLimit,
            cp858Preview = preview,
            hexPreview = hexDump,
            extraction = extraction
        )
    }

    companion object {
        const val PREVIEW_BYTE_LIMIT: Int = 2048
        const val HEX_PREVIEW_BYTE_LIMIT: Int = 512
    }
}
