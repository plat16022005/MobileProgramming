package com.group02.mobile.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.group02.mobile.data.model.reading.ReadingComparisonResult
import com.group02.mobile.data.model.reading.ReadingPractice
import com.group02.mobile.data.model.srs.SrsData
import com.group02.mobile.data.repository.ReadingPracticeRepository
import com.group02.mobile.utils.ReadingTextComparer
import com.group02.mobile.utils.SpeechToTextManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

enum class ReadingPracticeMode {
    PASSAGE,
    VOCABULARY
}

enum class ReadingPracticePhase {
    MODE_SELECT,
    VOCAB_SETUP,
    LOADING,
    READY,
    RECORDING,
    PROCESSING,
    RESULT,
    VOCAB_COMPLETE,
    ERROR
}

data class ReadingPracticeUiState(
    val phase: ReadingPracticePhase = ReadingPracticePhase.MODE_SELECT,
    val mode: ReadingPracticeMode? = null,
    val level: String = "N5",
    val practice: ReadingPractice? = null,
    val vocabularyWords: List<SrsData> = emptyList(),
    val vocabWordCount: Int = 10,
    val currentVocabIndex: Int = 0,
    val showTranslation: Boolean = false,
    val showRomaji: Boolean = false,
    val showVocabMeaning: Boolean = false,
    val comparisonResult: ReadingComparisonResult? = null,
    val partialRecognized: String = "",
    val errorMessage: String? = null
) {
    val currentVocabWord: SrsData?
        get() = vocabularyWords.getOrNull(currentVocabIndex)

    val vocabProgressLabel: String
        get() = if (vocabularyWords.isEmpty()) ""
        else "${currentVocabIndex + 1} / ${vocabularyWords.size}"
}

class ReadingPracticeViewModel(
    private val repository: ReadingPracticeRepository = ReadingPracticeRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReadingPracticeUiState())
    val uiState: StateFlow<ReadingPracticeUiState> = _uiState.asStateFlow()

    private var speechToTextManager: SpeechToTextManager? = null
    private var lastRecognizedText: String = ""
    private var awaitingStopResult = false
    private var recordingHandled = false

    fun initSpeech(context: Context) {
        if (speechToTextManager == null) {
            speechToTextManager = SpeechToTextManager(context)
        }
    }

    fun selectMode(mode: ReadingPracticeMode) {
        when (mode) {
            ReadingPracticeMode.PASSAGE -> {
                _uiState.update {
                    it.copy(
                        mode = mode,
                        phase = ReadingPracticePhase.LOADING,
                        errorMessage = null,
                        comparisonResult = null,
                        vocabularyWords = emptyList(),
                        currentVocabIndex = 0
                    )
                }
                loadPassage()
            }
            ReadingPracticeMode.VOCABULARY -> {
                _uiState.update {
                    it.copy(
                        mode = mode,
                        phase = ReadingPracticePhase.VOCAB_SETUP,
                        errorMessage = null,
                        comparisonResult = null,
                        practice = null
                    )
                }
            }
        }
    }

    fun setVocabWordCount(count: Int) {
        _uiState.update { it.copy(vocabWordCount = count.coerceIn(5, 50)) }
    }

    fun startVocabularyPractice() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    phase = ReadingPracticePhase.LOADING,
                    errorMessage = null,
                    comparisonResult = null,
                    currentVocabIndex = 0
                )
            }
            val level = repository.getUserStudyLevel()
            val result = repository.fetchRandomLearnedWords(_uiState.value.vocabWordCount)
            result.fold(
                onSuccess = { words ->
                    _uiState.update {
                        it.copy(
                            phase = ReadingPracticePhase.READY,
                            level = level,
                            vocabularyWords = words,
                            currentVocabIndex = 0,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            phase = ReadingPracticePhase.ERROR,
                            level = level,
                            errorMessage = e.message ?: "Không tải được từ vựng"
                        )
                    }
                }
            )
        }
    }

    fun loadPassage() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    phase = ReadingPracticePhase.LOADING,
                    errorMessage = null,
                    comparisonResult = null
                )
            }
            val level = repository.getUserStudyLevel()
            val result = repository.fetchRandomPractice(level)
            result.fold(
                onSuccess = { practice ->
                    _uiState.update {
                        it.copy(
                            phase = ReadingPracticePhase.READY,
                            level = level,
                            practice = practice,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            phase = ReadingPracticePhase.ERROR,
                            level = level,
                            errorMessage = e.message ?: "Không tải được bài luyện đọc"
                        )
                    }
                }
            )
        }
    }

    fun backToModeSelect() {
        speechToTextManager?.stopListening()
        _uiState.update {
            ReadingPracticeUiState(
                phase = ReadingPracticePhase.MODE_SELECT,
                level = it.level,
                vocabWordCount = it.vocabWordCount
            )
        }
    }

    fun toggleTranslation() {
        _uiState.update { it.copy(showTranslation = !it.showTranslation) }
    }

    fun toggleRomaji() {
        _uiState.update { it.copy(showRomaji = !it.showRomaji) }
    }

    fun toggleVocabMeaning() {
        _uiState.update { it.copy(showVocabMeaning = !it.showVocabMeaning) }
    }

    fun startRecording() {
        if (_uiState.value.phase != ReadingPracticePhase.READY) return
        if (!hasActiveContent()) return

        lastRecognizedText = ""
        awaitingStopResult = false
        recordingHandled = false
        _uiState.update {
            it.copy(
                phase = ReadingPracticePhase.RECORDING,
                comparisonResult = null,
                partialRecognized = "",
                errorMessage = null
            )
        }

        speechToTextManager?.startListening(
            onResult = { text -> handleRecognitionResult(text) },
            onError = { error -> handleRecognitionError(error) },
            onPartialResult = { partial ->
                if (partial.isNotBlank()) {
                    lastRecognizedText = partial
                    _uiState.update { it.copy(partialRecognized = partial) }
                }
            }
        )
    }

    fun stopRecording() {
        if (_uiState.value.phase != ReadingPracticePhase.RECORDING) return

        awaitingStopResult = true
        _uiState.update {
            it.copy(phase = ReadingPracticePhase.PROCESSING, errorMessage = null)
        }
        speechToTextManager?.stopListening()

        viewModelScope.launch {
            delay(3500)
            if (!recordingHandled && awaitingStopResult) {
                completeWithBestAvailableText()
            }
        }
    }

    private fun handleRecognitionResult(text: String) {
        if (recordingHandled) return
        if (_uiState.value.phase != ReadingPracticePhase.RECORDING &&
            _uiState.value.phase != ReadingPracticePhase.PROCESSING
        ) {
            return
        }
        val finalText = text.ifBlank { lastRecognizedText }
        if (finalText.isNotBlank()) {
            recordingHandled = true
            awaitingStopResult = false
            finishRecording(finalText)
        } else if (!awaitingStopResult) {
            recordingHandled = true
            showRecognitionFailed()
        }
    }

    private fun handleRecognitionError(error: String) {
        if (recordingHandled) return

        if (awaitingStopResult && isBenignStopError(error)) {
            return
        }

        if (lastRecognizedText.isNotBlank()) {
            recordingHandled = true
            awaitingStopResult = false
            finishRecording(lastRecognizedText)
        } else if (!awaitingStopResult) {
            recordingHandled = true
            _uiState.update {
                it.copy(phase = ReadingPracticePhase.READY, errorMessage = error)
            }
        }
    }

    private fun completeWithBestAvailableText() {
        if (recordingHandled) return
        recordingHandled = true
        awaitingStopResult = false
        if (lastRecognizedText.isNotBlank()) {
            finishRecording(lastRecognizedText)
        } else {
            showRecognitionFailed()
        }
    }

    private fun isBenignStopError(error: String): Boolean =
        error.contains("client", ignoreCase = true) ||
            error.contains("Không nhận ra", ignoreCase = true)

    private fun showRecognitionFailed() {
        _uiState.update {
            it.copy(
                phase = ReadingPracticePhase.READY,
                errorMessage = "Chưa nhận diện được giọng nói. Hãy đọc to và rõ hơn."
            )
        }
    }

    private fun finishRecording(recognized: String) {
        val text = recognized.trim().ifBlank { lastRecognizedText.trim() }
        if (text.isEmpty()) {
            _uiState.update {
                it.copy(
                    phase = ReadingPracticePhase.READY,
                    errorMessage = "Không nhận diện được giọng nói"
                )
            }
            return
        }

        val state = _uiState.value
        val comparison = when (state.mode) {
            ReadingPracticeMode.VOCABULARY -> {
                val word = state.currentVocabWord ?: return
                ReadingTextComparer.compareVocabularyWord(
                    word = word.word,
                    hiragana = word.hiragana,
                    romaji = word.romaji,
                    recognizedText = text
                )
            }
            else -> {
                val practice = state.practice ?: return
                ReadingTextComparer.compare(practice.text, text)
            }
        }

        _uiState.update {
            it.copy(
                phase = ReadingPracticePhase.RESULT,
                comparisonResult = comparison,
                partialRecognized = text
            )
        }
    }

    fun retryCurrent() {
        awaitingStopResult = false
        recordingHandled = false
        _uiState.update {
            it.copy(
                phase = ReadingPracticePhase.READY,
                comparisonResult = null,
                partialRecognized = "",
                errorMessage = null
            )
        }
    }

    fun continueVocabulary() {
        val state = _uiState.value
        val nextIndex = state.currentVocabIndex + 1
        if (nextIndex >= state.vocabularyWords.size) {
            _uiState.update {
                it.copy(
                    phase = ReadingPracticePhase.VOCAB_COMPLETE,
                    comparisonResult = null,
                    partialRecognized = "",
                    errorMessage = null
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    phase = ReadingPracticePhase.READY,
                    currentVocabIndex = nextIndex,
                    comparisonResult = null,
                    partialRecognized = "",
                    errorMessage = null
                )
            }
        }
    }

    fun restartVocabularyWithNewWords() {
        startVocabularyPractice()
    }

    private fun hasActiveContent(): Boolean {
        val state = _uiState.value
        return when (state.mode) {
            ReadingPracticeMode.VOCABULARY -> state.currentVocabWord != null
            ReadingPracticeMode.PASSAGE -> state.practice != null
            null -> false
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechToTextManager?.destroy()
    }
}
