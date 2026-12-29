package com.group02.mobile.data.repository

import android.content.Context
import com.group02.mobile.data.model.content.CurriculumExercise
import com.group02.mobile.data.model.content.SentenceItem
import com.group02.mobile.data.model.content.WordSummary
import com.group02.mobile.data.model.grammar.Grammar

/**
 * Backed by the offline SQLite `nihonlish_content.db` (`grammar` table, 595 Vietnamese points N5–N1).
 */
class GrammarRepository(context: Context) {
    private val contentRepository = ContentRepository(context.applicationContext)

    suspend fun getGrammarList(level: String): List<Grammar> =
        contentRepository.getGrammarByLevel(level)

    suspend fun getGrammarCountsByLevel(): Map<String, Int> =
        contentRepository.getGrammarCountsByLevel()

    suspend fun getGrammarById(idOrTitle: String): Grammar? =
        contentRepository.getGrammarById(idOrTitle)

    suspend fun getGrammarByIds(ids: List<String>): List<Grammar> =
        contentRepository.getGrammarByIds(ids)

    suspend fun getWordsForGrammar(grammarId: String, limit: Int = 20): List<WordSummary> =
        contentRepository.getWordsForGrammar(grammarId, limit)

    suspend fun getSentencesForGrammar(grammarId: String, limit: Int = 8): List<SentenceItem> =
        contentRepository.getSentencesForGrammar(grammarId, limit)

    suspend fun getGrammarExercises(grammarId: String): List<CurriculumExercise> =
        contentRepository.getGrammarExercises(grammarId)

    suspend fun getGrammarExerciseCountsByLevel(level: String): Map<String, Int> =
        contentRepository.getGrammarExerciseCountsByLevel(level)
}
