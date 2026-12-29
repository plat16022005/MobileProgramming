package com.group02.mobile.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.data.model.reading.ReadingPractice
import com.group02.mobile.data.model.srs.SrsData
import com.group02.mobile.data.remote.NihonlishBackendClient

class ReadingPracticeRepository {
    private val auth = FirebaseAuth.getInstance()

    suspend fun getUserStudyLevel(): String {
        if (auth.currentUser == null) return "N5"
        return try {
            val profile = NihonlishBackendClient.getProfileDetails()
            normalizeLevel(profile?.studyLevel ?: "N5")
        } catch (_: Exception) {
            "N5"
        }
    }

    suspend fun fetchRandomPractice(level: String): Result<ReadingPractice> {
        return try {
            val normalizedLevel = normalizeLevel(level)
            val items = NihonlishBackendClient.getReadingPracticeByLevel(normalizedLevel)
            if (items.isEmpty()) {
                return Result.failure(
                    Exception("Chưa có bài luyện đọc cho cấp $normalizedLevel")
                )
            }
            Result.success(items.random())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchRandomLearnedWords(count: Int): Result<List<SrsData>> {
        return try {
            if (auth.currentUser == null) {
                return Result.failure(Exception("Bạn cần đăng nhập để luyện từ vựng"))
            }
            val words = NihonlishBackendClient.getLearnedWords().filter {
                it.word.isNotBlank() || it.hiragana.isNotBlank()
            }
            if (words.isEmpty()) {
                return Result.failure(Exception("Bạn chưa có từ vựng đã học"))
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
