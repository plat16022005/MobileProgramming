package com.group02.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.group02.mobile.data.model.alphabet.KanjiDetail
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class KanjiViewModel : ViewModel() {
    private val db = FirebaseFirestore.getInstance()
    private val levelsOrder = listOf("N5", "N4", "N3", "N2", "N1")

    private val levelListCache = mutableMapOf<String, List<String>>()
    private val detailCache = mutableMapOf<String, KanjiDetail>()

    private val _kanjiList = MutableStateFlow<List<String>>(emptyList())
    val kanjiList: StateFlow<List<String>> = _kanjiList

    private val _currentJlptLevel = MutableStateFlow<String?>(null)
    val currentJlptLevel: StateFlow<String?> = _currentJlptLevel

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _kanjiDetail = MutableStateFlow<KanjiDetail?>(null)
    val kanjiDetail: StateFlow<KanjiDetail?> = _kanjiDetail

    private val _isDetailLoading = MutableStateFlow(false)
    val isDetailLoading: StateFlow<Boolean> = _isDetailLoading

    private val _detailError = MutableStateFlow<String?>(null)
    val detailError: StateFlow<String?> = _detailError

    private fun normalizeLevel(raw: String): String {
        val digit = raw.filter { it.isDigit() }
        return when (digit) {
            "1" -> "N1"
            "2" -> "N2"
            "3" -> "N3"
            "4" -> "N4"
            else -> "N5"
        }
    }

    private fun readStringList(doc: DocumentSnapshot, field: String): List<String> {
        val raw = doc.get(field) as? List<*> ?: return emptyList()
        return raw.mapNotNull { it as? String }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    private fun docToKanjiDetail(doc: DocumentSnapshot): KanjiDetail? {
        if (!doc.exists()) return null
        val kanji = doc.getString("kanji")?.trim().takeUnless { it.isNullOrEmpty() } ?: doc.id
        if (kanji.isEmpty()) return null

        val grade = doc.getLong("grade")?.toInt()
        val strokeCount = doc.getLong("strokeCount")?.toInt()
        val jlpt = doc.getLong("jlpt")?.toInt()
        val unicode = doc.getString("unicode")?.takeIf { it.isNotBlank() }
        val heisigEn = doc.getString("heisigEn")?.takeIf { it.isNotBlank() }

        return KanjiDetail(
            kanji = kanji,
            grade = grade,
            strokeCount = strokeCount,
            meanings = readStringList(doc, "meanings"),
            kunReadings = readStringList(doc, "kunReadings"),
            onReadings = readStringList(doc, "onReadings"),
            jlpt = jlpt,
            unicode = unicode,
            heisigEn = heisigEn
        )
    }

    private suspend fun fetchLevelFromFirestore(level: String): List<String> {
        levelListCache[level]?.let { return it }

        val snapshot = db.collection("Kanji_$level").get().await()
        val items = snapshot.documents
            .mapNotNull { docToKanjiDetail(it) }
            .sortedWith(compareBy({ it.strokeCount ?: Int.MAX_VALUE }, { it.kanji }))

        items.forEach { detail ->
            detailCache[detail.kanji] = detail
        }

        val chars = items.map { it.kanji }
        levelListCache[level] = chars
        return chars
    }

    fun fetchAllKanji(jlptLevel: String? = null) {
        if (_kanjiList.value.isNotEmpty() && _currentJlptLevel.value == jlptLevel) return
        _currentJlptLevel.value = jlptLevel

        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val list = if (jlptLevel != null) {
                    val normalized = normalizeLevel(jlptLevel)
                    fetchLevelFromFirestore(normalized)
                } else {
                    levelListCache["ALL"] ?: coroutineScope {
                        val perLevel = levelsOrder.map { lvl ->
                            async { fetchLevelFromFirestore(lvl) }
                        }.awaitAll()
                        val combined = perLevel.flatten().distinct()
                        levelListCache["ALL"] = combined
                        combined
                    }
                }
                _kanjiList.value = list
            } catch (e: Exception) {
                _error.value = e.message ?: "Không thể tải danh sách Kanji từ Firestore"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun fetchKanjiDetail(kanji: String) {
        viewModelScope.launch {
            _isDetailLoading.value = true
            _detailError.value = null
            _kanjiDetail.value = null
            try {
                val cached = detailCache[kanji]
                if (cached != null) {
                    _kanjiDetail.value = cached
                    return@launch
                }

                val found = coroutineScope {
                    levelsOrder.map { lvl ->
                        async {
                            try {
                                val doc = db.collection("Kanji_$lvl").document(kanji).get().await()
                                docToKanjiDetail(doc)
                            } catch (_: Exception) {
                                null
                            }
                        }
                    }.awaitAll().firstOrNull { it != null }
                }

                if (found != null) {
                    detailCache[found.kanji] = found
                    _kanjiDetail.value = found
                } else {
                    _detailError.value = "Không tìm thấy thông tin Kanji $kanji"
                }
            } catch (e: Exception) {
                _detailError.value = e.message ?: "Không thể tải chi tiết Kanji"
            } finally {
                _isDetailLoading.value = false
            }
        }
    }
}
