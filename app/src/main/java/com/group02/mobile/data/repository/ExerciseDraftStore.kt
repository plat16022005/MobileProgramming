package com.group02.mobile.data.repository

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.data.model.content.CurriculumExercise
import org.json.JSONArray
import org.json.JSONObject

data class ExerciseDraft(
    val exerciseIds: List<String>,
    val nextIndex: Int,
    val score: Int,
    val mistakeIds: List<String>,
    val isRetryMode: Boolean
)

data class ResolvedExerciseDraft(
    val exercises: List<CurriculumExercise>,
    val nextIndex: Int,
    val score: Int,
    val mistakes: List<CurriculumExercise>,
    val isRetryMode: Boolean
)

object ExerciseDraftStore {
    private const val PREFS_NAME = "nihonlish_exercise_drafts"

    private fun userKeyPrefix(): String {
        val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: "guest"
        return "u_${uid}_"
    }

    fun sessionKey(lessonId: String, section: String, grammarId: String? = null): String =
        "${userKeyPrefix()}${lessonId}_${section}_${grammarId.orEmpty()}"

    fun save(context: Context, key: String, draft: ExerciseDraft) {
        if (key.isBlank() || draft.exerciseIds.isEmpty()) return
        val json = JSONObject().apply {
            put("exerciseIds", JSONArray().apply { draft.exerciseIds.forEach { put(it) } })
            put("nextIndex", draft.nextIndex)
            put("score", draft.score)
            put("mistakeIds", JSONArray().apply { draft.mistakeIds.forEach { put(it) } })
            put("isRetryMode", draft.isRetryMode)
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(key, json.toString())
            .apply()
    }

    fun load(context: Context, key: String): ExerciseDraft? {
        if (key.isBlank()) return null
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(key, null)
            ?.takeIf { it.isNotBlank() }
            ?: return null
        return runCatching {
            val json = JSONObject(raw)
            val idsArr = json.optJSONArray("exerciseIds") ?: return null
            val ids = buildList {
                for (i in 0 until idsArr.length()) {
                    val id = idsArr.optString(i).trim()
                    if (id.isNotEmpty()) add(id)
                }
            }
            if (ids.isEmpty()) return null
            val mistakesArr = json.optJSONArray("mistakeIds") ?: JSONArray()
            val mistakeIds = buildList {
                for (i in 0 until mistakesArr.length()) {
                    val id = mistakesArr.optString(i).trim()
                    if (id.isNotEmpty()) add(id)
                }
            }
            val nextIndex = json.optInt("nextIndex", 0)
            val score = json.optInt("score", 0)
            val isRetryMode = json.optBoolean("isRetryMode", false)
            ExerciseDraft(
                exerciseIds = ids,
                nextIndex = nextIndex,
                score = score,
                mistakeIds = mistakeIds,
                isRetryMode = isRetryMode
            )
        }.getOrNull()
    }

    fun clear(context: Context, key: String) {
        if (key.isBlank()) return
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(key)
            .apply()
    }

    fun resolveSession(
        context: Context,
        key: String,
        bank: List<CurriculumExercise>
    ): ResolvedExerciseDraft? {
        val draft = load(context, key) ?: return null
        val byId = bank.associateBy { it.id }
        val resolved = draft.exerciseIds.mapNotNull { byId[it] }
        if (resolved.size != draft.exerciseIds.size ||
            resolved.isEmpty() ||
            draft.nextIndex !in 1 until resolved.size
        ) {
            clear(context, key)
            return null
        }
        val mistakes = draft.mistakeIds.mapNotNull { byId[it] }
        return ResolvedExerciseDraft(
            exercises = resolved,
            nextIndex = draft.nextIndex,
            score = draft.score.coerceIn(0, draft.nextIndex),
            mistakes = mistakes,
            isRetryMode = draft.isRetryMode
        )
    }
}
