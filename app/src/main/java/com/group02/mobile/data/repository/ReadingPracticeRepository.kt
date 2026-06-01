package com.group02.mobile.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.group02.mobile.data.model.reading.ReadingPractice
import com.group02.mobile.data.model.srs.SrsData
import kotlinx.coroutines.tasks.await

class ReadingPracticeRepository {
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    suspend fun getUserStudyLevel(): String {
        val userId = auth.currentUser?.uid ?: return "N5"
        val profileDoc = db.collection("profiles").document(userId).get().await()
        val studyLevel = profileDoc.getString("studyLevel") ?: "N5"
        return normalizeLevel(studyLevel)
    }

    suspend fun fetchRandomPractice(level: String): Result<ReadingPractice> {
        return try {
            val normalizedLevel = normalizeLevel(level)
            val snapshot = db.collection("reading_practice")
                .whereEqualTo("level", normalizedLevel)
                .get()
                .await()

            if (snapshot.isEmpty) {
                return Result.failure(
                    Exception("Chưa có bài luyện đọc cho cấp $normalizedLevel")
                )
            }

            val doc = snapshot.documents.random()
            Result.success(
                ReadingPractice(
                    id = doc.id,
                    level = doc.getString("level") ?: normalizedLevel,
                    title = doc.getString("title") ?: "",
                    text = doc.getString("text") ?: "",
                    romaji = doc.getString("romaji") ?: "",
                    vietnamTranslation = doc.getString("vietnam_translation") ?: ""
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchRandomLearnedWords(count: Int): Result<List<SrsData>> {
        return try {
            val userId = auth.currentUser?.uid
                ?: return Result.failure(Exception("Bạn cần đăng nhập để luyện từ vựng"))

            val snapshot = db.collection("users").document(userId)
                .collection("learned_words")
                .get()
                .await()

            if (snapshot.isEmpty) {
                return Result.failure(Exception("Bạn chưa có từ vựng đã học"))
            }

            val words = snapshot.documents.mapNotNull { doc ->
                val word = doc.getString("word") ?: ""
                val hiragana = doc.getString("hiragana") ?: ""
                if (word.isBlank() && hiragana.isBlank()) return@mapNotNull null
                SrsData(
                    wordId = doc.id,
                    word = word,
                    hiragana = hiragana,
                    romaji = doc.getString("romaji") ?: "",
                    meanings = doc.getString("meanings") ?: ""
                )
            }

            if (words.isEmpty()) {
                return Result.failure(Exception("Không tìm thấy từ vựng hợp lệ"))
            }

            val takeCount = count.coerceIn(1, words.size)
            Result.success(words.shuffled().take(takeCount))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun normalizeLevel(raw: String): String = when {
        raw.startsWith("N1", ignoreCase = true) -> "N1"
        raw.startsWith("N2", ignoreCase = true) -> "N2"
        raw.startsWith("N3", ignoreCase = true) -> "N3"
        raw.startsWith("N4", ignoreCase = true) -> "N4"
        else -> "N5"
    }
}
