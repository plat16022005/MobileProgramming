package com.group02.mobile.data.repository

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.group02.mobile.data.local.ContentDatabaseHelper
import com.group02.mobile.data.model.alphabet.KanjiCompound
import com.group02.mobile.data.model.alphabet.KanjiDetail
import com.group02.mobile.data.model.content.*
import com.group02.mobile.data.model.grammar.Grammar
import com.group02.mobile.data.model.grammar.GrammarExample
import com.group02.mobile.data.model.practice.ClozePracticeItem
import com.group02.mobile.data.model.practice.ConjugationPracticeItem
import com.group02.mobile.utils.RomajiUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Offline repository backed by `nihonlish_content.db` (extracted from `assets/nihonlish_content.db.gz`).
 * Zero Firestore reads — all queries run locally on Dispatchers.IO.
 */
class ContentRepository(private val context: Context) {

    private fun db(): SQLiteDatabase = ContentDatabaseHelper.getDatabase(context)

    // ─────────────────────────────────────────────────────────────────────────
    // WORDS (23,119 JMdict entries with Vietnamese meanings, pitch, furigana)
    // ─────────────────────────────────────────────────────────────────────────

    private fun wordCategorySql(categoryFilter: String, prefix: String = ""): String =
        when (categoryFilter.uppercase()) {
            "COMMON" -> "${prefix}common = 1"
            "VERB" -> "(${prefix}pos LIKE '%v1%' OR ${prefix}pos LIKE '%v5%' OR ${prefix}pos LIKE '%vs%' OR ${prefix}pos LIKE '%vk%')"
            "ADJECTIVE" -> "${prefix}pos LIKE '%adj%'"
            "NOUN" -> "(',' || ${prefix}pos || ',') LIKE '%,n%'"
            "ATEJI" -> "${prefix}is_ateji = 1"
            else -> ""
        }

    suspend fun getWordsByLevel(
        level: String?,
        limit: Int = 40,
        offset: Int = 0,
        categoryFilter: String = "ALL"
    ): List<RichWordDetail> =
        withContext(Dispatchers.IO) {
            val normalized = normalizeJlptOrAll(level)
            val conditions = mutableListOf<String>()
            val args = mutableListOf<String>()
            if (normalized != "ALL") {
                conditions.add("jlpt = ?")
                args.add(normalized)
            }
            val catSql = wordCategorySql(categoryFilter)
            if (catSql.isNotEmpty()) conditions.add(catSql)
            val whereClause = if (conditions.isEmpty()) "" else "WHERE ${conditions.joinToString(" AND ")}"
            args.add(limit.toString())
            args.add(offset.toString())

            val sql = """
                SELECT id, kanji, kana, all_kanji, all_kana, jlpt, common, meanings_vi, senses_json, pos, pitch_json, furigana_json, freq_rank, is_ateji
                FROM words
                $whereClause
                ORDER BY CASE WHEN jlpt IS NULL THEN 1 ELSE 0 END,
                         COALESCE(freq_rank, 999999),
                         common DESC,
                         id
                LIMIT ? OFFSET ?
            """.trimIndent()
            db().rawQuery(sql, args.toTypedArray()).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(parseWordRow(cursor))
                }
            }
        }

    suspend fun searchWords(
        query: String,
        level: String? = null,
        limit: Int = 50,
        categoryFilter: String = "ALL"
    ): List<RichWordDetail> =
        withContext(Dispatchers.IO) {
            val q = query.trim()
            if (q.isEmpty()) return@withContext emptyList()
            val normalized = normalizeJlptOrAll(level)
            val hira = if (q.all { it.code < 128 && (it.isLetter() || it == '-') }) {
                RomajiUtils.toHiragana(q)
            } else ""

            val results = LinkedHashMap<String, RichWordDetail>()
            val catSql = wordCategorySql(categoryFilter)
            val catSqlW = wordCategorySql(categoryFilter, "w.")
            val catClause = if (catSql.isEmpty()) "" else "AND $catSql"
            val catClauseW = if (catSqlW.isEmpty()) "" else "AND $catSqlW"

            // 1. Exact/prefix LIKE search on kanji & kana (and romaji->hiragana)
            val likeQ = "%$q%"
            val levelClause = if (normalized == "ALL") "" else "AND jlpt = ?"
            val hiraClause = if (hira.isNotEmpty() && hira != q) "OR kana LIKE ?" else ""
            val likeSql = """
                SELECT id, kanji, kana, all_kanji, all_kana, jlpt, common, meanings_vi, senses_json, pos, pitch_json, furigana_json, freq_rank, is_ateji
                FROM words
                WHERE (kanji LIKE ? OR kana LIKE ? $hiraClause)
                  $levelClause
                  $catClause
                ORDER BY CASE WHEN kanji = ? OR kana = ? THEN 0 ELSE 1 END,
                         CASE WHEN jlpt IS NULL THEN 1 ELSE 0 END,
                         COALESCE(freq_rank, 999999)
                LIMIT ?
            """.trimIndent()
            val orderedLikeArgs = mutableListOf(likeQ, likeQ)
            if (hira.isNotEmpty() && hira != q) orderedLikeArgs.add("%$hira%")
            if (normalized != "ALL") orderedLikeArgs.add(normalized)
            orderedLikeArgs.add(q)
            orderedLikeArgs.add(q)
            orderedLikeArgs.add(limit.toString())

            db().rawQuery(likeSql, orderedLikeArgs.toTypedArray()).use { cursor ->
                while (cursor.moveToNext()) {
                    val item = parseWordRow(cursor)
                    results.putIfAbsent(item.id, item)
                }
            }

            // 2. FTS4 search on Vietnamese meanings / Japanese text
            val ftsQuery = buildFtsPhrase(q)
            if (ftsQuery != null && results.size < limit) {
                val ftsArgs = mutableListOf(ftsQuery)
                if (normalized != "ALL") ftsArgs.add(normalized)
                ftsArgs.add(limit.toString())
                val ftsSql = """
                    SELECT w.id, w.kanji, w.kana, w.all_kanji, w.all_kana, w.jlpt, w.common, w.meanings_vi, w.senses_json, w.pos, w.pitch_json, w.furigana_json, w.freq_rank, w.is_ateji
                    FROM words_fts f
                    JOIN words w ON f.word_id = w.id
                    WHERE words_fts MATCH ?
                      ${if (normalized == "ALL") "" else "AND w.jlpt = ?"}
                      $catClauseW
                    ORDER BY CASE WHEN w.jlpt IS NULL THEN 1 ELSE 0 END,
                             COALESCE(w.freq_rank, 999999)
                    LIMIT ?
                """.trimIndent()
                runCatching {
                    db().rawQuery(ftsSql, ftsArgs.toTypedArray()).use { cursor ->
                        while (cursor.moveToNext()) {
                            val item = parseWordRow(cursor)
                            results.putIfAbsent(item.id, item)
                        }
                    }
                }
            }

            // 3. Fallback LIKE on meanings_vi if FTS didn't find enough (handles substrings/accents)
            if (results.size < 10) {
                val mvArgs = mutableListOf("%$q%")
                if (normalized != "ALL") mvArgs.add(normalized)
                mvArgs.add((limit - results.size).coerceAtLeast(10).toString())
                val mvSql = """
                    SELECT id, kanji, kana, all_kanji, all_kana, jlpt, common, meanings_vi, senses_json, pos, pitch_json, furigana_json, freq_rank, is_ateji
                    FROM words
                    WHERE meanings_vi LIKE ?
                      $levelClause
                      $catClause
                    ORDER BY CASE WHEN jlpt IS NULL THEN 1 ELSE 0 END,
                             COALESCE(freq_rank, 999999)
                    LIMIT ?
                """.trimIndent()
                db().rawQuery(mvSql, mvArgs.toTypedArray()).use { cursor ->
                    while (cursor.moveToNext()) {
                        val item = parseWordRow(cursor)
                        results.putIfAbsent(item.id, item)
                    }
                }
            }

            results.values.take(limit)
        }

    suspend fun getWordDetail(wordId: String): RichWordDetail? = withContext(Dispatchers.IO) {
        val base = db().rawQuery(
            """
            SELECT id, kanji, kana, all_kanji, all_kana, jlpt, common, meanings_vi, senses_json, pos, pitch_json, furigana_json, freq_rank, is_ateji
            FROM words WHERE id = ? LIMIT 1
            """.trimIndent(),
            arrayOf(wordId)
        ).use { cursor ->
            if (cursor.moveToFirst()) parseWordRow(cursor) else null
        } ?: return@withContext null

        val sentences = getSentencesForWord(wordId, limit = 10)
        val kanjiSummaries = getKanjiSummariesForText(base.kanji)
        val conjugation = getConjugationForWord(wordId, base.kanji, base.kana)
        val relatedWords = getRelatedWordsForWord(wordId, limit = 16)
        val relatedGrammar = getGrammarForWord(wordId, limit = 12)

        base.copy(
            sentences = sentences,
            kanjiChars = kanjiSummaries,
            conjugation = conjugation,
            relatedWords = relatedWords,
            relatedGrammar = relatedGrammar
        )
    }

    suspend fun getWordsByIds(ids: List<String>): List<RichWordDetail> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyList()
        val found = HashMap<String, RichWordDetail>()
        ids.chunked(200).forEach { chunk ->
            val placeholders = chunk.joinToString(",") { "?" }
            db().rawQuery(
                """
                SELECT id, kanji, kana, all_kanji, all_kana, jlpt, common, meanings_vi, senses_json, pos, pitch_json, furigana_json, freq_rank, is_ateji
                FROM words WHERE id IN ($placeholders)
                """.trimIndent(),
                chunk.toTypedArray()
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val w = parseWordRow(cursor)
                    found[w.id] = w
                }
            }
        }
        ids.mapNotNull { found[it] }
    }

    suspend fun getRandomUnlearnedWords(
        level: String,
        excludeIds: Set<String>,
        limit: Int
    ): List<RichWordDetail> = withContext(Dispatchers.IO) {
        val normalized = normalizeJlptOrAll(level).let { if (it == "ALL") "N5" else it }
        val pool = getWordsByLevel(normalized, limit = 1000, offset = 0)
        pool.filter { it.id !in excludeIds }.shuffled().take(limit)
    }

    private fun getSentencesForWord(wordId: String, limit: Int = 10): List<SentenceItem> {
        val raw = db().rawQuery(
            """
            SELECT s.id, s.japanese, s.vietnamese, s.curated
            FROM word_sentences ws
            JOIN sentences s ON ws.sentence_id = s.id
            WHERE ws.word_id = ?
            ORDER BY s.curated DESC, length(s.japanese) ASC
            LIMIT ?
            """.trimIndent(),
            arrayOf(wordId, limit.toString())
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        SentenceItem(
                            id = cursor.getString(0) ?: "",
                            japanese = cursor.getString(1) ?: "",
                            vietnamese = cursor.getString(2) ?: "",
                            curated = cursor.getInt(3) == 1
                        )
                    )
                }
            }
        }
        return attachWordsToSentences(raw)
    }

    private fun attachWordsToSentences(sentences: List<SentenceItem>, maxPerSentence: Int = 8): List<SentenceItem> {
        if (sentences.isEmpty()) return sentences
        val ids = sentences.map { it.id }.filter { it.isNotBlank() }.distinct()
        if (ids.isEmpty()) return sentences
        val map = HashMap<String, MutableList<WordSummary>>()
        ids.chunked(200).forEach { chunk ->
            val ph = chunk.joinToString(",") { "?" }
            db().rawQuery(
                """
                SELECT sw.sentence_id, w.id, w.kanji, w.kana, w.meanings_vi, w.jlpt
                FROM sentence_words sw
                JOIN words w ON sw.word_id = w.id
                WHERE sw.sentence_id IN ($ph)
                ORDER BY CASE WHEN w.jlpt IS NULL THEN 1 ELSE 0 END, COALESCE(w.freq_rank, 999999)
                """.trimIndent(),
                chunk.toTypedArray()
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val sid = cursor.getString(0) ?: continue
                    val bucket = map.getOrPut(sid) { mutableListOf() }
                    if (bucket.size < maxPerSentence) {
                        bucket.add(
                            WordSummary(
                                id = cursor.getString(1) ?: "",
                                kanji = cursor.getString(2) ?: "",
                                kana = cursor.getString(3) ?: "",
                                meaningsVi = cursor.getString(4) ?: "",
                                jlpt = cursor.getString(5)
                            )
                        )
                    }
                }
            }
        }
        return sentences.map { s ->
            val ws = map[s.id]
            if (ws.isNullOrEmpty()) s else s.copy(words = ws)
        }
    }

    private fun getRelatedWordsForWord(wordId: String, limit: Int = 16): List<RelatedWordItem> {
        return db().rawQuery(
            """
            SELECT wr.target_id, COALESCE(NULLIF(w.kanji, ''), w.kana, wr.target_text), COALESCE(w.kana, ''), COALESCE(w.meanings_vi, ''), wr.relation, w.jlpt
            FROM word_relations wr
            LEFT JOIN words w ON wr.target_id = w.id
            WHERE wr.source_id = ?
            ORDER BY CASE WHEN wr.relation = 'antonym' THEN 0 ELSE 1 END,
                     CASE WHEN w.jlpt IS NULL THEN 1 ELSE 0 END,
                     COALESCE(w.freq_rank, 999999)
            LIMIT ?
            """.trimIndent(),
            arrayOf(wordId, limit.toString())
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        RelatedWordItem(
                            targetId = cursor.getString(0) ?: "",
                            text = cursor.getString(1) ?: "",
                            reading = cursor.getString(2) ?: "",
                            meaningsVi = cursor.getString(3) ?: "",
                            relation = cursor.getString(4) ?: "related",
                            jlpt = cursor.getString(5)
                        )
                    )
                }
            }
        }
    }

    private fun getGrammarForWord(wordId: String, limit: Int = 12): List<GrammarSummary> {
        return db().rawQuery(
            """
            SELECT g.id, g.level, g.pattern, g.meaning_vi
            FROM grammar_words gw
            JOIN grammar g ON gw.grammar_id = g.id
            WHERE gw.word_id = ?
            ORDER BY CASE g.level WHEN 'N5' THEN 1 WHEN 'N4' THEN 2 WHEN 'N3' THEN 3 WHEN 'N2' THEN 4 WHEN 'N1' THEN 5 ELSE 6 END,
                     g.id
            LIMIT ?
            """.trimIndent(),
            arrayOf(wordId, limit.toString())
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        GrammarSummary(
                            id = cursor.getString(0) ?: "",
                            level = cursor.getString(1) ?: "",
                            pattern = cursor.getString(2) ?: "",
                            meaningVi = cursor.getString(3) ?: ""
                        )
                    )
                }
            }
        }
    }

    private fun getKanjiSummariesForText(text: String): List<KanjiSummary> {
        val uniqueKanji = text.map { it.toString() }.filter { isKanjiChar(it[0]) }.distinct()
        if (uniqueKanji.isEmpty()) return emptyList()
        val placeholders = uniqueKanji.joinToString(",") { "?" }
        val map = HashMap<String, KanjiSummary>()
        db().rawQuery(
            "SELECT character, jlpt, stroke_count, meanings_vi FROM kanji WHERE character IN ($placeholders)",
            uniqueKanji.toTypedArray()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val ch = cursor.getString(0) ?: continue
                map[ch] = KanjiSummary(
                    character = ch,
                    jlpt = cursor.getString(1),
                    strokeCount = if (cursor.isNull(2)) null else cursor.getInt(2),
                    meaningsVi = cursor.getString(3) ?: ""
                )
            }
        }
        return uniqueKanji.mapNotNull { map[it] }
    }

    private fun getConjugationForWord(wordId: String, kanji: String, kana: String): ConjugationTable? {
        val byId = db().rawQuery(
            "SELECT id, dictionary_form, reading, word_class, forms_json, display_forms_json FROM conjugations WHERE id = ? LIMIT 1",
            arrayOf(wordId)
        ).use { cursor ->
            if (cursor.moveToFirst()) parseConjugationRow(cursor) else null
        }
        if (byId != null) return byId
        if (kanji.isNotEmpty()) {
            return db().rawQuery(
                "SELECT id, dictionary_form, reading, word_class, forms_json, display_forms_json FROM conjugations WHERE dictionary_form = ? AND reading = ? LIMIT 1",
                arrayOf(kanji, kana)
            ).use { cursor ->
                if (cursor.moveToFirst()) parseConjugationRow(cursor) else null
            }
        }
        return null
    }

    // ─────────────────────────────────────────────────────────────────────────
    // KANJI (13,108 entries + 6,416 KanjiVG strokes + jukugo + sentences)
    // ─────────────────────────────────────────────────────────────────────────

    suspend fun getKanjiByLevel(level: String?, limit: Int = 2500): List<KanjiDetail> =
        withContext(Dispatchers.IO) {
            val upper = level?.trim()?.uppercase()
            val (sql, args) = when {
                upper == "JOYO" -> """
                    SELECT character, unicode, jlpt, grade, stroke_count, frequency, radical, radicals_json, meanings_vi, meanings_en, onyomi, kunyomi, nanori, han_viet, mnemonic, confusables_json, kanji_set
                    FROM kanji
                    WHERE kanji_set = 'joyo'
                    ORDER BY COALESCE(grade, 99), COALESCE(frequency, 99999), COALESCE(stroke_count, 99), character
                    LIMIT ?
                """.trimIndent() to arrayOf(limit.toString())
                upper == "JINMEIYO" -> """
                    SELECT character, unicode, jlpt, grade, stroke_count, frequency, radical, radicals_json, meanings_vi, meanings_en, onyomi, kunyomi, nanori, han_viet, mnemonic, confusables_json, kanji_set
                    FROM kanji
                    WHERE kanji_set = 'jinmeiyo'
                    ORDER BY COALESCE(frequency, 99999), COALESCE(stroke_count, 99), character
                    LIMIT ?
                """.trimIndent() to arrayOf(limit.toString())
                else -> {
                    val normalized = normalizeJlptOrAll(level)
                    if (normalized == "ALL") {
                        """
                        SELECT character, unicode, jlpt, grade, stroke_count, frequency, radical, radicals_json, meanings_vi, meanings_en, onyomi, kunyomi, nanori, han_viet, mnemonic, confusables_json, kanji_set
                        FROM kanji
                        ORDER BY CASE WHEN jlpt IS NULL THEN 1 ELSE 0 END,
                                 CASE jlpt WHEN 'N5' THEN 1 WHEN 'N4' THEN 2 WHEN 'N3' THEN 3 WHEN 'N2' THEN 4 WHEN 'N1' THEN 5 ELSE 6 END,
                                 COALESCE(stroke_count, 99),
                                 character
                        LIMIT ?
                        """.trimIndent() to arrayOf(limit.toString())
                    } else {
                        """
                        SELECT character, unicode, jlpt, grade, stroke_count, frequency, radical, radicals_json, meanings_vi, meanings_en, onyomi, kunyomi, nanori, han_viet, mnemonic, confusables_json, kanji_set
                        FROM kanji
                        WHERE jlpt = ?
                        ORDER BY COALESCE(stroke_count, 99), character
                        LIMIT ?
                        """.trimIndent() to arrayOf(normalized, limit.toString())
                    }
                }
            }
            db().rawQuery(sql, args).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(parseKanjiRow(cursor))
                }
            }
        }

    suspend fun searchKanji(query: String, limit: Int = 60): List<KanjiDetail> =
        withContext(Dispatchers.IO) {
            val q = query.trim()
            if (q.isEmpty()) return@withContext emptyList()
            val results = LinkedHashMap<String, KanjiDetail>()

            // Direct character match or reading / Hán–Việt / meaning match
            val likeQ = "%$q%"
            db().rawQuery(
                """
                SELECT character, unicode, jlpt, grade, stroke_count, frequency, radical, radicals_json, meanings_vi, meanings_en, onyomi, kunyomi, nanori, han_viet, mnemonic, confusables_json, kanji_set
                FROM kanji
                WHERE character = ? OR han_viet LIKE ? OR onyomi LIKE ? OR kunyomi LIKE ? OR meanings_vi LIKE ?
                ORDER BY CASE WHEN character = ? THEN 0 WHEN jlpt IS NOT NULL THEN 1 ELSE 2 END,
                         COALESCE(frequency, 99999),
                         COALESCE(stroke_count, 99)
                LIMIT ?
                """.trimIndent(),
                arrayOf(q, likeQ, likeQ, likeQ, likeQ, q, limit.toString())
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val item = parseKanjiRow(cursor)
                    results.putIfAbsent(item.kanji, item)
                }
            }

            val ftsQuery = buildFtsPhrase(q)
            if (ftsQuery != null && results.size < limit) {
                runCatching {
                    db().rawQuery(
                        """
                        SELECT k.character, k.unicode, k.jlpt, k.grade, k.stroke_count, k.frequency, k.radical, k.radicals_json, k.meanings_vi, k.meanings_en, k.onyomi, k.kunyomi, k.nanori, k.han_viet, k.mnemonic, k.confusables_json, k.kanji_set
                        FROM kanji_fts f
                        JOIN kanji k ON f.character = k.character
                        WHERE kanji_fts MATCH ?
                        ORDER BY CASE WHEN k.jlpt IS NOT NULL THEN 0 ELSE 1 END,
                                 COALESCE(k.frequency, 99999)
                        LIMIT ?
                        """.trimIndent(),
                        arrayOf(ftsQuery, limit.toString())
                    ).use { cursor ->
                        while (cursor.moveToNext()) {
                            val item = parseKanjiRow(cursor)
                            results.putIfAbsent(item.kanji, item)
                        }
                    }
                }
            }
            results.values.take(limit)
        }

    suspend fun getKanjiDetail(character: String): KanjiDetail? = withContext(Dispatchers.IO) {
        val base = db().rawQuery(
            """
            SELECT character, unicode, jlpt, grade, stroke_count, frequency, radical, radicals_json, meanings_vi, meanings_en, onyomi, kunyomi, nanori, han_viet, mnemonic, confusables_json, kanji_set
            FROM kanji WHERE character = ? LIMIT 1
            """.trimIndent(),
            arrayOf(character)
        ).use { cursor ->
            if (cursor.moveToFirst()) parseKanjiRow(cursor) else null
        } ?: return@withContext null

        val strokes = getKanjiStrokesSync(character)
        val compounds = getCompoundsForKanjiSync(character, limit = 16)
        val sentences = getSentencesForKanjiSync(character, limit = 8)

        base.copy(
            strokePaths = strokes?.paths ?: emptyList(),
            compounds = compounds,
            sentences = sentences
        )
    }

    suspend fun getKanjiStrokes(character: String): KanjiStrokeData? = withContext(Dispatchers.IO) {
        getKanjiStrokesSync(character)
    }

    private fun getKanjiStrokesSync(character: String): KanjiStrokeData? {
        return db().rawQuery(
            "SELECT character, stroke_count, paths_json FROM kanji_strokes WHERE character = ? LIMIT 1",
            arrayOf(character)
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                val pathsJson = cursor.getString(2) ?: "[]"
                KanjiStrokeData(
                    character = cursor.getString(0) ?: character,
                    strokeCount = cursor.getInt(1),
                    paths = parseStringArray(pathsJson)
                )
            } else null
        }
    }

    private fun getCompoundsForKanjiSync(character: String, limit: Int = 16): List<KanjiCompound> {
        return db().rawQuery(
            """
            SELECT j.word_id, j.text, j.reading, j.meaning_vi, j.jlpt
            FROM kanji_jukugo kj
            JOIN jukugo j ON kj.word_id = j.word_id
            WHERE kj.kanji = ?
            ORDER BY CASE WHEN j.jlpt IS NULL THEN 1 ELSE 0 END,
                     CASE j.jlpt WHEN 'N5' THEN 1 WHEN 'N4' THEN 2 WHEN 'N3' THEN 3 WHEN 'N2' THEN 4 WHEN 'N1' THEN 5 ELSE 6 END,
                     j.kanji_count ASC
            LIMIT ?
            """.trimIndent(),
            arrayOf(character, limit.toString())
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        KanjiCompound(
                            wordId = cursor.getString(0) ?: "",
                            word = cursor.getString(1) ?: "",
                            reading = cursor.getString(2) ?: "",
                            meaning = cursor.getString(3) ?: "",
                            jlpt = cursor.getString(4)
                        )
                    )
                }
            }
        }
    }

    private fun getSentencesForKanjiSync(character: String, limit: Int = 8): List<SentenceItem> {
        val raw = db().rawQuery(
            """
            SELECT s.id, s.japanese, s.vietnamese, s.curated
            FROM kanji_sentences ks
            JOIN sentences s ON ks.sentence_id = s.id
            WHERE ks.kanji = ?
            ORDER BY s.curated DESC, length(s.japanese) ASC
            LIMIT ?
            """.trimIndent(),
            arrayOf(character, limit.toString())
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        SentenceItem(
                            id = cursor.getString(0) ?: "",
                            japanese = cursor.getString(1) ?: "",
                            vietnamese = cursor.getString(2) ?: "",
                            curated = cursor.getInt(3) == 1
                        )
                    )
                }
            }
        }
        return attachWordsToSentences(raw)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // GRAMMAR (595 Vietnamese grammar points N5–N1)
    // ─────────────────────────────────────────────────────────────────────────

    suspend fun getGrammarCountsByLevel(): Map<String, Int> = withContext(Dispatchers.IO) {
        val map = LinkedHashMap<String, Int>()
        db().rawQuery(
            "SELECT level, COUNT(*) FROM grammar GROUP BY level",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val lvl = cursor.getString(0) ?: continue
                map[lvl] = cursor.getInt(1)
            }
        }
        map
    }

    suspend fun getGrammarByLevel(level: String): List<Grammar> = withContext(Dispatchers.IO) {
        val normalized = normalizeJlptOrAll(level)
        db().rawQuery(
            """
            SELECT id, level, pattern, meaning_vi, meaning_detailed_vi, formation, formation_notes_vi, formality, related_json, examples_json
            FROM grammar
            WHERE level = ?
            ORDER BY id
            """.trimIndent(),
            arrayOf(normalized)
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(parseGrammarRow(cursor))
            }
        }
    }

    suspend fun getGrammarById(idOrTitle: String): Grammar? = withContext(Dispatchers.IO) {
        db().rawQuery(
            """
            SELECT id, level, pattern, meaning_vi, meaning_detailed_vi, formation, formation_notes_vi, formality, related_json, examples_json
            FROM grammar
            WHERE id = ? OR pattern = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(idOrTitle, idOrTitle)
        ).use { cursor ->
            if (cursor.moveToFirst()) parseGrammarRow(cursor) else null
        }
    }

    suspend fun getGrammarByIds(ids: List<String>): List<Grammar> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyList()
        val found = HashMap<String, Grammar>()
        val placeholders = ids.joinToString(",") { "?" }
        db().rawQuery(
            """
            SELECT id, level, pattern, meaning_vi, meaning_detailed_vi, formation, formation_notes_vi, formality, related_json, examples_json
            FROM grammar
            WHERE id IN ($placeholders)
            """.trimIndent(),
            ids.toTypedArray()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val g = parseGrammarRow(cursor)
                found[g.id] = g
            }
        }
        ids.mapNotNull { found[it] }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CURRICULUM (N5: 20 units / 56 lessons / 823 lesson items)
    // ─────────────────────────────────────────────────────────────────────────

    suspend fun getUnitsWithLessons(level: String = "N5"): List<CurriculumUnit> =
        withContext(Dispatchers.IO) {
            val lessonsByUnit = HashMap<String, MutableList<CurriculumLesson>>()
            db().rawQuery(
                """
                SELECT id, unit_id, level, lesson_order, title_vi, summary_vi, word_count, kanji_count, grammar_count, kana_count
                FROM lessons
                WHERE level = ?
                ORDER BY unit_id, lesson_order
                """.trimIndent(),
                arrayOf(level)
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val lesson = CurriculumLesson(
                        id = cursor.getString(0) ?: "",
                        unitId = cursor.getString(1) ?: "",
                        level = cursor.getString(2) ?: level,
                        lessonOrder = cursor.getInt(3),
                        titleVi = cursor.getString(4) ?: "",
                        summaryVi = cursor.getString(5) ?: "",
                        wordCount = cursor.getInt(6),
                        kanjiCount = cursor.getInt(7),
                        grammarCount = cursor.getInt(8),
                        kanaCount = if (cursor.columnCount > 9 && !cursor.isNull(9)) cursor.getInt(9) else 0
                    )
                    lessonsByUnit.getOrPut(lesson.unitId) { mutableListOf() }.add(lesson)
                }
            }

            db().rawQuery(
                """
                SELECT id, level, unit_order, title_vi, title_jp, description_vi
                FROM units
                WHERE level = ?
                ORDER BY unit_order
                """.trimIndent(),
                arrayOf(level)
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        val unitId = cursor.getString(0) ?: continue
                        add(
                            CurriculumUnit(
                                id = unitId,
                                level = cursor.getString(1) ?: level,
                                unitOrder = cursor.getInt(2),
                                titleVi = cursor.getString(3) ?: "",
                                titleJp = cursor.getString(4) ?: "",
                                descriptionVi = cursor.getString(5) ?: "",
                                lessons = lessonsByUnit[unitId] ?: emptyList()
                            )
                        )
                    }
                }
            }
        }

    suspend fun getLessonContent(lessonId: String): LessonContent? = withContext(Dispatchers.IO) {
        val lesson = db().rawQuery(
            """
            SELECT id, unit_id, level, lesson_order, title_vi, summary_vi, word_count, kanji_count, grammar_count, kana_count
            FROM lessons WHERE id = ? LIMIT 1
            """.trimIndent(),
            arrayOf(lessonId)
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                CurriculumLesson(
                    id = cursor.getString(0) ?: "",
                    unitId = cursor.getString(1) ?: "",
                    level = cursor.getString(2) ?: "N5",
                    lessonOrder = cursor.getInt(3),
                    titleVi = cursor.getString(4) ?: "",
                    summaryVi = cursor.getString(5) ?: "",
                    wordCount = cursor.getInt(6),
                    kanjiCount = cursor.getInt(7),
                    grammarCount = cursor.getInt(8),
                    kanaCount = if (cursor.columnCount > 9 && !cursor.isNull(9)) cursor.getInt(9) else 0
                )
            } else null
        } ?: return@withContext null

        val unit = db().rawQuery(
            "SELECT id, level, unit_order, title_vi, title_jp, description_vi FROM units WHERE id = ? LIMIT 1",
            arrayOf(lesson.unitId)
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                CurriculumUnit(
                    id = cursor.getString(0) ?: "",
                    level = cursor.getString(1) ?: "N5",
                    unitOrder = cursor.getInt(2),
                    titleVi = cursor.getString(3) ?: "",
                    titleJp = cursor.getString(4) ?: "",
                    descriptionVi = cursor.getString(5) ?: "",
                    lessons = emptyList()
                )
            } else null
        }

        val wordIds = mutableListOf<String>()
        val kanjiChars = mutableListOf<String>()
        val grammarIds = mutableListOf<String>()
        val kanaChars = mutableListOf<String>()
        db().rawQuery(
            "SELECT item_type, item_id FROM lesson_items WHERE lesson_id = ? ORDER BY item_type, item_order",
            arrayOf(lessonId)
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val type = cursor.getString(0) ?: continue
                val id = cursor.getString(1) ?: continue
                when (type) {
                    "word" -> wordIds.add(id)
                    "kanji" -> kanjiChars.add(id)
                    "grammar" -> grammarIds.add(id)
                    "kana" -> kanaChars.add(id)
                }
            }
        }

        val words = getWordsByIds(wordIds)
        val kanjiList = if (kanjiChars.isEmpty()) emptyList() else {
            val ph = kanjiChars.joinToString(",") { "?" }
            val kMap = HashMap<String, KanjiDetail>()
            db().rawQuery(
                """
                SELECT character, unicode, jlpt, grade, stroke_count, frequency, radical, radicals_json, meanings_vi, meanings_en, onyomi, kunyomi, nanori, han_viet, mnemonic, confusables_json, kanji_set
                FROM kanji WHERE character IN ($ph)
                """.trimIndent(),
                kanjiChars.toTypedArray()
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val k = parseKanjiRow(cursor)
                    kMap[k.kanji] = k
                }
            }
            kanjiChars.mapNotNull { kMap[it] }
        }
        val grammarList = getGrammarByIds(grammarIds)
        val kanaList = if (kanaChars.isEmpty()) emptyList() else {
            val ph = kanaChars.joinToString(",") { "?" }
            val knMap = HashMap<String, KanaDbInfo>()
            db().rawQuery(
                "SELECT character, script, romaji, romaji_alt_json, type, stroke_count FROM kana WHERE character IN ($ph)",
                kanaChars.toTypedArray()
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val ch = cursor.getString(0) ?: continue
                    knMap[ch] = KanaDbInfo(
                        character = ch,
                        script = cursor.getString(1) ?: "",
                        romaji = cursor.getString(2) ?: "",
                        romajiAlt = parseStringArray(cursor.getString(3) ?: "[]"),
                        type = cursor.getString(4) ?: "",
                        strokeCount = if (cursor.isNull(5)) null else cursor.getInt(5)
                    )
                }
            }
            kanaChars.mapNotNull { knMap[it] }
        }

        val exercises = db().rawQuery(
            """
            SELECT id, lesson_id, unit_id, section, target_id, exercise_order, question_type,
                   prompt, sub_prompt, context_jp, context_vi, speak_text, correct_answer, options_json, explanation
            FROM lesson_exercises
            WHERE lesson_id = ?
            ORDER BY section, exercise_order
            """.trimIndent(),
            arrayOf(lessonId)
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        CurriculumExercise(
                            id = cursor.getString(0) ?: "",
                            lessonId = cursor.getString(1) ?: "",
                            unitId = cursor.getString(2) ?: "",
                            section = cursor.getString(3) ?: "",
                            targetId = cursor.getString(4) ?: "",
                            order = cursor.getInt(5),
                            questionType = cursor.getString(6) ?: "",
                            prompt = cursor.getString(7) ?: "",
                            subPrompt = cursor.getString(8) ?: "",
                            contextJp = cursor.getString(9) ?: "",
                            contextVi = cursor.getString(10) ?: "",
                            speakText = cursor.getString(11) ?: "",
                            correctAnswer = cursor.getString(12) ?: "",
                            options = parseStringArray(cursor.getString(13) ?: "[]"),
                            explanation = cursor.getString(14) ?: ""
                        )
                    )
                }
            }
        }

        val grammarExercisesById = getGrammarExercisesForIdsSync(grammarIds)
        val kaiwaList = getLessonKaiwaSync(lessonId)

        LessonContent(
            lesson = lesson,
            unit = unit,
            words = words,
            kanji = kanjiList,
            grammar = grammarList,
            kana = kanaList,
            exercises = exercises,
            grammarExercisesById = grammarExercisesById,
            kaiwa = kaiwaList
        )
    }

    private fun getLessonKaiwaSync(lessonId: String): List<LessonKaiwaDialogue> {
        return try {
            db().rawQuery(
                """
                SELECT id, lesson_id, dialogue_order, title_vi, situation_vi, lines_json, key_phrases_json
                FROM lesson_kaiwa
                WHERE lesson_id = ?
                ORDER BY dialogue_order
                """.trimIndent(),
                arrayOf(lessonId)
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        val linesArr = try {
                            JSONArray(cursor.getString(5) ?: "[]")
                        } catch (_: Exception) {
                            JSONArray()
                        }
                        val lines = buildList {
                            for (i in 0 until linesArr.length()) {
                                val o = linesArr.optJSONObject(i) ?: continue
                                add(
                                    KaiwaLine(
                                        speaker = o.optString("speaker", ""),
                                        roleVi = o.optString("role_vi", ""),
                                        jp = o.optString("jp", ""),
                                        kana = o.optString("kana", ""),
                                        romaji = o.optString("romaji", ""),
                                        vi = o.optString("vi", ""),
                                        highlight = o.optString("highlight", "")
                                    )
                                )
                            }
                        }
                        val kpArr = try {
                            JSONArray(cursor.getString(6) ?: "[]")
                        } catch (_: Exception) {
                            JSONArray()
                        }
                        val keyPhrases = buildList {
                            for (i in 0 until kpArr.length()) {
                                val o = kpArr.optJSONObject(i) ?: continue
                                add(
                                    KaiwaKeyPhrase(
                                        jp = o.optString("jp", ""),
                                        kana = o.optString("kana", ""),
                                        vi = o.optString("vi", "")
                                    )
                                )
                            }
                        }
                        add(
                            LessonKaiwaDialogue(
                                id = cursor.getString(0) ?: "",
                                lessonId = cursor.getString(1) ?: "",
                                order = cursor.getInt(2),
                                titleVi = cursor.getString(3) ?: "",
                                situationVi = cursor.getString(4) ?: "",
                                lines = lines,
                                keyPhrases = keyPhrases
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun getGrammarExercises(grammarId: String): List<CurriculumExercise> =
        withContext(Dispatchers.IO) {
            if (grammarId.isBlank()) return@withContext emptyList()
            db().rawQuery(
                """
                SELECT id, grammar_id, level, exercise_order, question_type,
                       prompt, sub_prompt, context_jp, context_vi, speak_text, correct_answer, options_json, explanation
                FROM grammar_exercises
                WHERE grammar_id = ?
                ORDER BY exercise_order
                """.trimIndent(),
                arrayOf(grammarId)
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(parseGrammarExerciseRow(cursor))
                    }
                }
            }
        }

    suspend fun getGrammarExercisesForIds(grammarIds: List<String>): Map<String, List<CurriculumExercise>> =
        withContext(Dispatchers.IO) {
            getGrammarExercisesForIdsSync(grammarIds)
        }

    private fun getGrammarExercisesForIdsSync(grammarIds: List<String>): Map<String, List<CurriculumExercise>> {
        if (grammarIds.isEmpty()) return emptyMap()
        val placeholders = grammarIds.joinToString(",") { "?" }
        val map = LinkedHashMap<String, MutableList<CurriculumExercise>>()
        db().rawQuery(
            """
            SELECT id, grammar_id, level, exercise_order, question_type,
                   prompt, sub_prompt, context_jp, context_vi, speak_text, correct_answer, options_json, explanation
            FROM grammar_exercises
            WHERE grammar_id IN ($placeholders)
            ORDER BY grammar_id, exercise_order
            """.trimIndent(),
            grammarIds.toTypedArray()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val ex = parseGrammarExerciseRow(cursor)
                map.getOrPut(ex.targetId) { mutableListOf() }.add(ex)
            }
        }
        return map
    }

    suspend fun getGrammarExerciseCountsByLevel(level: String): Map<String, Int> =
        withContext(Dispatchers.IO) {
            val normalized = normalizeJlptOrAll(level)
            val map = HashMap<String, Int>()
            db().rawQuery(
                "SELECT grammar_id, COUNT(*) FROM grammar_exercises WHERE level = ? GROUP BY grammar_id",
                arrayOf(normalized)
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val gid = cursor.getString(0) ?: continue
                    map[gid] = cursor.getInt(1)
                }
            }
            map
        }

    private fun parseGrammarExerciseRow(cursor: android.database.Cursor): CurriculumExercise {
        val grammarId = cursor.getString(1) ?: ""
        return CurriculumExercise(
            id = cursor.getString(0) ?: "",
            lessonId = "",
            unitId = "",
            section = "grammar",
            targetId = grammarId,
            order = cursor.getInt(3),
            questionType = cursor.getString(4) ?: "",
            prompt = cursor.getString(5) ?: "",
            subPrompt = cursor.getString(6) ?: "",
            contextJp = cursor.getString(7) ?: "",
            contextVi = cursor.getString(8) ?: "",
            speakText = cursor.getString(9) ?: "",
            correctAnswer = cursor.getString(10) ?: "",
            options = parseStringArray(cursor.getString(11) ?: "[]"),
            explanation = cursor.getString(12) ?: ""
        )
    }

    suspend fun generateRandomizedPlacementTest(): List<PlacementQuestion> =
        withContext(Dispatchers.IO) {
            val bySlot = LinkedHashMap<Int, MutableList<PlacementQuestion>>()
            db().rawQuery(
                """
                SELECT id, slot_number, band, skill, question_type,
                       prompt, sub_prompt, context_jp, context_vi, speak_text,
                       correct_answer, options_json, explanation
                FROM placement_questions
                ORDER BY slot_number, id
                """.trimIndent(),
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val slot = cursor.getInt(1)
                    val q = PlacementQuestion(
                        id = cursor.getString(0) ?: "",
                        slotNumber = slot,
                        band = cursor.getString(2) ?: "N5",
                        skill = cursor.getString(3) ?: "word",
                        questionType = cursor.getString(4) ?: "",
                        prompt = cursor.getString(5) ?: "",
                        subPrompt = cursor.getString(6) ?: "",
                        contextJp = cursor.getString(7) ?: "",
                        contextVi = cursor.getString(8) ?: "",
                        speakText = cursor.getString(9) ?: "",
                        correctAnswer = cursor.getString(10) ?: "",
                        options = parseStringArray(cursor.getString(11) ?: "[]").shuffled(),
                        explanation = cursor.getString(12) ?: ""
                    )
                    bySlot.getOrPut(slot) { mutableListOf() }.add(q)
                }
            }
            bySlot.keys.sorted().mapNotNull { slot ->
                bySlot[slot]?.randomOrNull()
            }
        }

    suspend fun getUnitById(unitId: String): CurriculumUnit? = withContext(Dispatchers.IO) {
        db().rawQuery(
            "SELECT id, level, unit_order, title_vi, title_jp, description_vi FROM units WHERE id = ? LIMIT 1",
            arrayOf(unitId)
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                CurriculumUnit(
                    id = cursor.getString(0) ?: "",
                    level = cursor.getString(1) ?: "N5",
                    unitOrder = cursor.getInt(2),
                    titleVi = cursor.getString(3) ?: "",
                    titleJp = cursor.getString(4) ?: "",
                    descriptionVi = cursor.getString(5) ?: "",
                    lessons = emptyList()
                )
            } else null
        }
    }

    suspend fun getUnitTestQuestions(
        unitId: String,
        count: Int = ExerciseSampler.UNIT_TEST_SESSION_SIZE
    ): List<CurriculumExercise> = withContext(Dispatchers.IO) {
        val bank = db().rawQuery(
            """
            SELECT id, unit_id, question_order, section, question_type,
                   prompt, sub_prompt, context_jp, context_vi, speak_text, correct_answer, options_json, explanation
            FROM unit_tests
            WHERE unit_id = ?
            ORDER BY question_order
            """.trimIndent(),
            arrayOf(unitId)
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        CurriculumExercise(
                            id = cursor.getString(0) ?: "",
                            lessonId = "",
                            unitId = cursor.getString(1) ?: unitId,
                            section = cursor.getString(3) ?: "",
                            targetId = "",
                            order = cursor.getInt(2),
                            questionType = cursor.getString(4) ?: "",
                            prompt = cursor.getString(5) ?: "",
                            subPrompt = cursor.getString(6) ?: "",
                            contextJp = cursor.getString(7) ?: "",
                            contextVi = cursor.getString(8) ?: "",
                            speakText = cursor.getString(9) ?: "",
                            correctAnswer = cursor.getString(10) ?: "",
                            options = parseStringArray(cursor.getString(11) ?: "[]"),
                            explanation = cursor.getString(12) ?: ""
                        )
                    )
                }
            }
        }
        ExerciseSampler.sampleDiverse(bank, targetCount = count, balanceBySection = true)
    }

    suspend fun getUnitCounterChallenges(unitId: String): List<UnitCounterChallenge> = withContext(Dispatchers.IO) {
        val lessonIds = db().rawQuery(
            "SELECT id FROM lessons WHERE unit_id = ? ORDER BY lesson_order",
            arrayOf(unitId)
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    cursor.getString(0)?.takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }
        }
        if (lessonIds.isEmpty()) return@withContext emptyList()

        val lessonPlaceholders = lessonIds.joinToString(",") { "?" }
        val kanjiChars = LinkedHashSet<String>()
        val kanaChars = LinkedHashSet<String>()
        db().rawQuery(
            "SELECT item_type, item_id FROM lesson_items WHERE lesson_id IN ($lessonPlaceholders) AND item_type IN ('kanji', 'kana') ORDER BY item_order",
            lessonIds.toTypedArray()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val type = cursor.getString(0) ?: continue
                val id = cursor.getString(1)?.trim().orEmpty()
                if (id.isEmpty()) continue
                when (type) {
                    "kanji" -> kanjiChars.add(id)
                    "kana" -> kanaChars.add(id)
                }
            }
        }

        val kanjiChallenges = if (kanjiChars.isEmpty()) emptyList() else {
            val ph = kanjiChars.joinToString(",") { "?" }
            val allKanji = db().rawQuery(
                """
                SELECT character, unicode, jlpt, grade, stroke_count, frequency, radical, radicals_json, meanings_vi, meanings_en, onyomi, kunyomi, nanori, han_viet, mnemonic, confusables_json, kanji_set
                FROM kanji WHERE character IN ($ph)
                """.trimIndent(),
                kanjiChars.toTypedArray()
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(parseKanjiRow(cursor))
                    }
                }
            }
            val preferred = allKanji.filter { (it.strokeCount ?: 2) >= 2 }
            val source = if (preferred.isNotEmpty()) preferred else allKanji
            source.map { k ->
                UnitCounterChallenge.DrawCharacter(
                    targetChar = k.kanji,
                    hanViet = k.hanViet.ifBlank { k.kanji },
                    meaningVi = k.meanings.take(2).joinToString(" · ").ifBlank { "Chữ Kanji trong Chương" },
                    radicals = k.radicals,
                    strokeCount = k.strokeCount,
                    isKana = false
                )
            }
        }

        val seenJp = HashSet<String>()
        val kaiwaChallenges = buildList {
            for (lid in lessonIds) {
                val dialogues = getLessonKaiwaSync(lid)
                for (dialogue in dialogues) {
                    val situation = dialogue.titleVi.ifBlank { dialogue.situationVi }
                    for (line in dialogue.lines) {
                        val jp = line.jp.trim()
                        if (jp.length in 2..34 && seenJp.add(jp)) {
                            add(
                                UnitCounterChallenge.SpeakKaiwa(
                                    jp = jp,
                                    kana = line.kana.trim(),
                                    romaji = line.romaji.trim(),
                                    vi = line.vi.trim(),
                                    situationVi = situation
                                )
                            )
                        }
                    }
                }
            }
        }

        val kanaChallenges = if (kanjiChallenges.isNotEmpty() || kanaChars.isEmpty()) {
            emptyList()
        } else {
            val ph = kanaChars.joinToString(",") { "?" }
            val allKana = db().rawQuery(
                "SELECT character, romaji, stroke_count FROM kana WHERE character IN ($ph)",
                kanaChars.toTypedArray()
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        val ch = cursor.getString(0)?.trim().orEmpty()
                        val romaji = cursor.getString(1)?.trim().orEmpty()
                        val strokes = if (cursor.isNull(2)) null else cursor.getInt(2)
                        if (ch.isNotEmpty() && romaji.isNotEmpty()) {
                            add(Triple(ch, romaji, strokes))
                        }
                    }
                }
            }
            val preferred = allKana.filter { (it.third ?: 2) >= 2 }
            val source = if (preferred.isNotEmpty()) preferred else allKana
            source.map { (ch, romaji, strokes) ->
                UnitCounterChallenge.DrawCharacter(
                    targetChar = ch,
                    hanViet = romaji.uppercase(),
                    meaningVi = "Chữ Kana đọc là \"$romaji\"",
                    radicals = emptyList(),
                    strokeCount = strokes,
                    isKana = true
                )
            }
        }

        kanjiChallenges + kaiwaChallenges + kanaChallenges
    }

    // ─────────────────────────────────────────────────────────────────────────
    // REFERENCE TOOLS: Radicals (253), Counter Words (125), Expressions (13,220)
    // ─────────────────────────────────────────────────────────────────────────

    suspend fun getAllRadicals(): List<RadicalItem> = withContext(Dispatchers.IO) {
        db().rawQuery(
            "SELECT radical, stroke_count, classical_number, meanings_vi, kanji_json FROM radicals ORDER BY stroke_count, classical_number, radical",
            null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        RadicalItem(
                            radical = cursor.getString(0) ?: "",
                            strokeCount = cursor.getInt(1),
                            classicalNumber = if (cursor.isNull(2)) null else cursor.getInt(2),
                            meaningsVi = cursor.getString(3) ?: "",
                            kanjiList = parseStringArray(cursor.getString(4) ?: "[]")
                        )
                    )
                }
            }
        }
    }

    suspend fun getKanjiForRadical(kanjiChars: List<String>, limit: Int = 120): List<KanjiSummary> =
        withContext(Dispatchers.IO) {
            if (kanjiChars.isEmpty()) return@withContext emptyList()
            val found = mutableListOf<KanjiSummary>()
            kanjiChars.take(400).chunked(200).forEach { chunk ->
                val ph = chunk.joinToString(",") { "?" }
                db().rawQuery(
                    """
                    SELECT character, jlpt, stroke_count, meanings_vi
                    FROM kanji
                    WHERE character IN ($ph)
                    ORDER BY CASE WHEN jlpt IS NULL THEN 1 ELSE 0 END,
                             CASE jlpt WHEN 'N5' THEN 1 WHEN 'N4' THEN 2 WHEN 'N3' THEN 3 WHEN 'N2' THEN 4 WHEN 'N1' THEN 5 ELSE 6 END,
                             COALESCE(stroke_count, 99)
                    """.trimIndent(),
                    chunk.toTypedArray()
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        found.add(
                            KanjiSummary(
                                character = cursor.getString(0) ?: "",
                                jlpt = cursor.getString(1),
                                strokeCount = if (cursor.isNull(2)) null else cursor.getInt(2),
                                meaningsVi = cursor.getString(3) ?: ""
                            )
                        )
                    }
                }
            }
            found.sortedWith(
                compareBy(
                    { if (it.jlpt == null) 1 else 0 },
                    { jlptOrder(it.jlpt) },
                    { it.strokeCount ?: 99 }
                )
            ).take(limit)
        }

    suspend fun getCounterWords(query: String = ""): List<CounterWordItem> =
        withContext(Dispatchers.IO) {
            val q = query.trim()
            val sql: String
            val args: Array<String>?
            if (q.isEmpty()) {
                sql = """
                    SELECT word_id, text, reading, meanings_vi, jlpt
                    FROM counter_words
                    ORDER BY CASE WHEN jlpt IS NULL THEN 1 ELSE 0 END,
                             CASE jlpt WHEN 'N5' THEN 1 WHEN 'N4' THEN 2 WHEN 'N3' THEN 3 WHEN 'N2' THEN 4 WHEN 'N1' THEN 5 ELSE 6 END,
                             reading
                """.trimIndent()
                args = null
            } else {
                val like = "%$q%"
                sql = """
                    SELECT word_id, text, reading, meanings_vi, jlpt
                    FROM counter_words
                    WHERE text LIKE ? OR reading LIKE ? OR meanings_vi LIKE ?
                    ORDER BY CASE WHEN jlpt IS NULL THEN 1 ELSE 0 END, reading
                """.trimIndent()
                args = arrayOf(like, like, like)
            }
            db().rawQuery(sql, args).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(
                            CounterWordItem(
                                wordId = cursor.getString(0) ?: "",
                                text = cursor.getString(1) ?: "",
                                reading = cursor.getString(2) ?: "",
                                meaningsVi = cursor.getString(3) ?: "",
                                jlpt = cursor.getString(4)
                            )
                        )
                    }
                }
            }
        }

    suspend fun getExpressions(
        query: String = "",
        level: String = "ALL",
        limit: Int = 40,
        offset: Int = 0
    ): List<ExpressionItem> = withContext(Dispatchers.IO) {
        val q = query.trim()
        val normalized = normalizeJlptOrAll(level)
        val conditions = mutableListOf<String>()
        val args = mutableListOf<String>()

        if (normalized != "ALL") {
            conditions.add("jlpt = ?")
            args.add(normalized)
        }
        if (q.isNotEmpty()) {
            val like = "%$q%"
            conditions.add("(text LIKE ? OR reading LIKE ? OR meanings_vi LIKE ?)")
            args.add(like)
            args.add(like)
            args.add(like)
        }
        val where = if (conditions.isEmpty()) "" else "WHERE ${conditions.joinToString(" AND ")}"
        args.add(limit.toString())
        args.add(offset.toString())

        val sql = """
            SELECT id, text, reading, meanings_vi, common, jlpt
            FROM expressions
            $where
            ORDER BY CASE WHEN jlpt IS NULL THEN 1 ELSE 0 END,
                     common DESC,
                     id
            LIMIT ? OFFSET ?
        """.trimIndent()

        db().rawQuery(sql, args.toTypedArray()).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        ExpressionItem(
                            id = cursor.getString(0) ?: "",
                            text = cursor.getString(1) ?: "",
                            reading = cursor.getString(2) ?: "",
                            meaningsVi = cursor.getString(3) ?: "",
                            isCommon = cursor.getInt(4) == 1,
                            jlpt = cursor.getString(5)
                        )
                    )
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // GRAMMAR CROSS-REFS, ATEJI, & KANA
    // ─────────────────────────────────────────────────────────────────────────

    suspend fun getWordsForGrammar(grammarId: String, limit: Int = 20): List<WordSummary> =
        withContext(Dispatchers.IO) {
            db().rawQuery(
                """
                SELECT w.id, w.kanji, w.kana, w.meanings_vi, w.jlpt
                FROM grammar_words gw
                JOIN words w ON gw.word_id = w.id
                WHERE gw.grammar_id = ?
                ORDER BY CASE WHEN w.jlpt IS NULL THEN 1 ELSE 0 END,
                         COALESCE(w.freq_rank, 999999),
                         w.id
                LIMIT ?
                """.trimIndent(),
                arrayOf(grammarId, limit.toString())
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(
                            WordSummary(
                                id = cursor.getString(0) ?: "",
                                kanji = cursor.getString(1) ?: "",
                                kana = cursor.getString(2) ?: "",
                                meaningsVi = cursor.getString(3) ?: "",
                                jlpt = cursor.getString(4)
                            )
                        )
                    }
                }
            }
        }

    suspend fun getSentencesForGrammar(grammarId: String, limit: Int = 8): List<SentenceItem> =
        withContext(Dispatchers.IO) {
            val raw = db().rawQuery(
                """
                SELECT s.id, s.japanese, s.vietnamese, s.curated
                FROM grammar_sentences gs
                JOIN sentences s ON gs.sentence_id = s.id
                WHERE gs.grammar_id = ?
                ORDER BY s.curated DESC, length(s.japanese) ASC
                LIMIT ?
                """.trimIndent(),
                arrayOf(grammarId, limit.toString())
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(
                            SentenceItem(
                                id = cursor.getString(0) ?: "",
                                japanese = cursor.getString(1) ?: "",
                                vietnamese = cursor.getString(2) ?: "",
                                curated = cursor.getInt(3) == 1
                            )
                        )
                    }
                }
            }
            attachWordsToSentences(raw)
        }

    suspend fun getAtejiWords(query: String = "", level: String = "ALL"): List<AtejiItem> =
        withContext(Dispatchers.IO) {
            val q = query.trim()
            val normalized = normalizeJlptOrAll(level)
            val conditions = mutableListOf<String>()
            val args = mutableListOf<String>()
            if (normalized != "ALL") {
                conditions.add("jlpt = ?")
                args.add(normalized)
            }
            if (q.isNotEmpty()) {
                val like = "%$q%"
                conditions.add("(text LIKE ? OR reading LIKE ? OR meanings_vi LIKE ?)")
                args.add(like)
                args.add(like)
                args.add(like)
            }
            val where = if (conditions.isEmpty()) "" else "WHERE ${conditions.joinToString(" AND ")}"
            val sql = """
                SELECT word_id, text, reading, meanings_vi, jlpt
                FROM ateji
                $where
                ORDER BY CASE WHEN jlpt IS NULL THEN 1 ELSE 0 END,
                         CASE jlpt WHEN 'N5' THEN 1 WHEN 'N4' THEN 2 WHEN 'N3' THEN 3 WHEN 'N2' THEN 4 WHEN 'N1' THEN 5 ELSE 6 END,
                         reading
            """.trimIndent()
            db().rawQuery(sql, args.toTypedArray()).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(
                            AtejiItem(
                                wordId = cursor.getString(0) ?: "",
                                text = cursor.getString(1) ?: "",
                                reading = cursor.getString(2) ?: "",
                                meaningsVi = cursor.getString(3) ?: "",
                                jlpt = cursor.getString(4)
                            )
                        )
                    }
                }
            }
        }

    suspend fun getKanaInfoMap(): Map<String, KanaDbInfo> = withContext(Dispatchers.IO) {
        val map = HashMap<String, KanaDbInfo>()
        db().rawQuery(
            "SELECT character, script, romaji, romaji_alt_json, type, stroke_count FROM kana",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val ch = cursor.getString(0) ?: continue
                map[ch] = KanaDbInfo(
                    character = ch,
                    script = cursor.getString(1) ?: "",
                    romaji = cursor.getString(2) ?: "",
                    romajiAlt = parseStringArray(cursor.getString(3) ?: "[]"),
                    type = cursor.getString(4) ?: "",
                    strokeCount = if (cursor.isNull(5)) null else cursor.getInt(5)
                )
            }
        }
        map
    }

    suspend fun getDailyKaiwaPool(limit: Int = 60): List<DailyKaiwaSpotlight> = withContext(Dispatchers.IO) {
        runCatching {
            val out = mutableListOf<DailyKaiwaSpotlight>()
            val seen = HashSet<String>()
            db().rawQuery(
                "SELECT title_vi, lines_json FROM lesson_kaiwa ORDER BY id ASC LIMIT ?",
                arrayOf(limit.coerceIn(1, 200).toString())
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val topicVi = cursor.getString(0) ?: ""
                    val linesJson = cursor.getString(1) ?: continue
                    val arr = runCatching { JSONArray(linesJson) }.getOrNull() ?: continue
                    var takenFromDialogue = 0
                    for (i in 0 until arr.length()) {
                        if (takenFromDialogue >= 2) break
                        val obj = arr.optJSONObject(i) ?: continue
                        val jp = obj.optString("jp", "").trim()
                        val kana = obj.optString("kana", "").trim()
                        val romaji = obj.optString("romaji", "").trim()
                        val vi = obj.optString("vi", "").trim()
                        if (jp.length in 4..42 && vi.isNotBlank() && seen.add(jp)) {
                            out.add(
                                DailyKaiwaSpotlight(
                                    jp = jp,
                                    kana = kana,
                                    romaji = romaji,
                                    vi = vi,
                                    topicVi = topicVi
                                )
                            )
                            takenFromDialogue++
                        }
                    }
                }
            }
            out
        }.getOrDefault(emptyList())
    }

    // ─────────────────────────────────────────────────────────────────────────
    // RANDOMIZED PRACTICE POOLS (SmartPracticeScreen)
    // ─────────────────────────────────────────────────────────────────────────

    suspend fun getRandomWordsForPractice(level: String?, limit: Int = 40): List<RichWordDetail> =
        withContext(Dispatchers.IO) {
            val normalized = normalizeJlptOrAll(level)
            val (sql, args) = if (normalized == "ALL") {
                """
                SELECT id, kanji, kana, all_kanji, all_kana, jlpt, common, meanings_vi, senses_json, pos, pitch_json, furigana_json, freq_rank, is_ateji
                FROM words
                WHERE length(meanings_vi) > 0
                ORDER BY RANDOM()
                LIMIT ?
                """.trimIndent() to arrayOf(limit.toString())
            } else {
                """
                SELECT id, kanji, kana, all_kanji, all_kana, jlpt, common, meanings_vi, senses_json, pos, pitch_json, furigana_json, freq_rank, is_ateji
                FROM words
                WHERE jlpt = ? AND length(meanings_vi) > 0
                ORDER BY RANDOM()
                LIMIT ?
                """.trimIndent() to arrayOf(normalized, limit.toString())
            }
            db().rawQuery(sql, args).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(parseWordRow(cursor))
                }
            }
        }

    suspend fun getPracticeClozeItems(level: String?, limit: Int = 30): List<ClozePracticeItem> =
        withContext(Dispatchers.IO) {
            val normalized = normalizeJlptOrAll(level)
            val levelClause = if (normalized == "ALL") "" else "AND w.jlpt = ?"
            val args = if (normalized == "ALL") arrayOf(limit.toString()) else arrayOf(normalized, limit.toString())
            val sql = """
                SELECT s.id, s.japanese, s.vietnamese, w.id,
                       CASE WHEN length(w.kanji) > 0 THEN w.kanji ELSE w.kana END AS target_display,
                       w.kana, w.meanings_vi, w.jlpt
                FROM sentence_words sw
                JOIN sentences s ON sw.sentence_id = s.id
                JOIN words w ON sw.word_id = w.id
                WHERE length(s.japanese) BETWEEN 6 AND 50
                  AND length(s.vietnamese) > 0
                  AND length(w.meanings_vi) > 0
                  $levelClause
                  AND instr(s.japanese, CASE WHEN length(w.kanji) > 0 THEN w.kanji ELSE w.kana END) > 0
                ORDER BY RANDOM()
                LIMIT ?
            """.trimIndent()
            db().rawQuery(sql, args).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(
                            ClozePracticeItem(
                                sentenceId = cursor.getString(0) ?: "",
                                japanese = cursor.getString(1) ?: "",
                                vietnamese = cursor.getString(2) ?: "",
                                wordId = cursor.getString(3) ?: "",
                                targetDisplay = cursor.getString(4) ?: "",
                                targetKana = cursor.getString(5) ?: "",
                                targetMeaning = cursor.getString(6) ?: "",
                                jlpt = cursor.getString(7)
                            )
                        )
                    }
                }
            }
        }

    suspend fun getRandomConjugations(level: String?, limit: Int = 30): List<ConjugationPracticeItem> =
        withContext(Dispatchers.IO) {
            val normalized = normalizeJlptOrAll(level)
            fun query(filterLevel: Boolean): List<ConjugationPracticeItem> {
                val (sql, args) = if (filterLevel && normalized != "ALL") {
                    """
                    SELECT c.id, c.dictionary_form, c.reading, COALESCE(w.meanings_vi, ''), c.word_class,
                           c.display_forms_json, c.forms_json, w.jlpt
                    FROM conjugations c
                    LEFT JOIN words w ON c.id = w.id
                    WHERE w.jlpt = ?
                    ORDER BY RANDOM()
                    LIMIT ?
                    """.trimIndent() to arrayOf(normalized, limit.toString())
                } else {
                    """
                    SELECT c.id, c.dictionary_form, c.reading, COALESCE(w.meanings_vi, ''), c.word_class,
                           c.display_forms_json, c.forms_json, w.jlpt
                    FROM conjugations c
                    LEFT JOIN words w ON c.id = w.id
                    ORDER BY RANDOM()
                    LIMIT ?
                    """.trimIndent() to arrayOf(limit.toString())
                }
                return db().rawQuery(sql, args).use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) {
                            add(
                                ConjugationPracticeItem(
                                    wordId = cursor.getString(0) ?: "",
                                    dictionaryForm = cursor.getString(1) ?: "",
                                    reading = cursor.getString(2) ?: "",
                                    meaningVi = cursor.getString(3) ?: "",
                                    wordClass = cursor.getString(4) ?: "",
                                    displayForms = parseStringMap(cursor.getString(5) ?: "{}"),
                                    readingForms = parseStringMap(cursor.getString(6) ?: "{}"),
                                    jlpt = cursor.getString(7)
                                )
                            )
                        }
                    }
                }
            }
            val primary = query(filterLevel = true)
            if (primary.size >= 6) primary else query(filterLevel = false)
        }

    suspend fun getRandomGrammarForPractice(level: String?, limit: Int = 30): List<Grammar> =
        withContext(Dispatchers.IO) {
            val normalized = normalizeJlptOrAll(level)
            val (sql, args) = if (normalized == "ALL") {
                """
                SELECT id, level, pattern, meaning_vi, meaning_detailed_vi, formation, formation_notes_vi, formality, related_json, examples_json
                FROM grammar
                ORDER BY RANDOM()
                LIMIT ?
                """.trimIndent() to arrayOf(limit.toString())
            } else {
                """
                SELECT id, level, pattern, meaning_vi, meaning_detailed_vi, formation, formation_notes_vi, formality, related_json, examples_json
                FROM grammar
                WHERE level = ?
                ORDER BY RANDOM()
                LIMIT ?
                """.trimIndent() to arrayOf(normalized, limit.toString())
            }
            db().rawQuery(sql, args).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(parseGrammarRow(cursor))
                }
            }
        }

    suspend fun getRandomKanjiForPractice(level: String?, limit: Int = 35): List<KanjiDetail> =
        withContext(Dispatchers.IO) {
            val normalized = normalizeJlptOrAll(level)
            val (sql, args) = if (normalized == "ALL") {
                """
                SELECT character, unicode, jlpt, grade, stroke_count, frequency, radical, radicals_json, meanings_vi, meanings_en, onyomi, kunyomi, nanori, han_viet, mnemonic, confusables_json, kanji_set
                FROM kanji
                WHERE jlpt IS NOT NULL
                ORDER BY RANDOM()
                LIMIT ?
                """.trimIndent() to arrayOf(limit.toString())
            } else {
                """
                SELECT character, unicode, jlpt, grade, stroke_count, frequency, radical, radicals_json, meanings_vi, meanings_en, onyomi, kunyomi, nanori, han_viet, mnemonic, confusables_json, kanji_set
                FROM kanji
                WHERE jlpt = ?
                ORDER BY RANDOM()
                LIMIT ?
                """.trimIndent() to arrayOf(normalized, limit.toString())
            }
            db().rawQuery(sql, args).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(parseKanjiRow(cursor))
                }
            }
        }

    suspend fun getRandomAntonyms(limit: Int = 20): List<Pair<WordSummary, WordSummary>> =
        withContext(Dispatchers.IO) {
            val sql = """
                SELECT w1.id, w1.kanji, w1.kana, w1.meanings_vi, w1.jlpt,
                       w2.id, w2.kanji, w2.kana, w2.meanings_vi, w2.jlpt
                FROM word_relations wr
                JOIN words w1 ON wr.source_id = w1.id
                JOIN words w2 ON wr.target_id = w2.id
                WHERE wr.relation = 'antonym' AND wr.source_id < wr.target_id
                ORDER BY RANDOM()
                LIMIT ?
            """.trimIndent()
            db().rawQuery(sql, arrayOf(limit.toString())).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(
                            WordSummary(
                                id = cursor.getString(0) ?: "",
                                kanji = cursor.getString(1) ?: "",
                                kana = cursor.getString(2) ?: "",
                                meaningsVi = cursor.getString(3) ?: "",
                                jlpt = cursor.getString(4)
                            ) to WordSummary(
                                id = cursor.getString(5) ?: "",
                                kanji = cursor.getString(6) ?: "",
                                kana = cursor.getString(7) ?: "",
                                meaningsVi = cursor.getString(8) ?: "",
                                jlpt = cursor.getString(9)
                            )
                        )
                    }
                }
            }
        }

    // ─────────────────────────────────────────────────────────────────────────
    // Row parsers & JSON helpers
    // ─────────────────────────────────────────────────────────────────────────

    private fun parseWordRow(c: Cursor): RichWordDetail {
        val allKanjiStr = c.getString(3) ?: ""
        val allKanaStr = c.getString(4) ?: ""
        val sensesJson = c.getString(8) ?: "[]"
        val posStr = c.getString(9) ?: ""
        val pitchJson = if (c.isNull(10)) null else c.getString(10)
        val furiJson = if (c.isNull(11)) null else c.getString(11)

        return RichWordDetail(
            id = c.getString(0) ?: "",
            kanji = c.getString(1) ?: "",
            kana = c.getString(2) ?: "",
            allKanji = allKanjiStr.split("|").filter { it.isNotBlank() },
            allKana = allKanaStr.split("|").filter { it.isNotBlank() },
            jlpt = c.getString(5),
            isCommon = c.getInt(6) == 1,
            meaningsVi = c.getString(7) ?: "",
            senses = parseSenses(sensesJson),
            posList = posStr.split(",").filter { it.isNotBlank() },
            pitch = pitchJson?.let { parsePitch(it) },
            furigana = furiJson?.let { parseFurigana(it) } ?: emptyList(),
            freqRank = if (c.isNull(12)) null else c.getInt(12),
            isAteji = c.columnCount > 13 && !c.isNull(13) && c.getInt(13) == 1
        )
    }

    private fun parseKanjiRow(c: Cursor): KanjiDetail {
        val jlptStr = c.getString(2)
        val jlptInt = jlptStr?.filter { it.isDigit() }?.toIntOrNull()
        val radicalsJson = c.getString(7) ?: "[]"
        val meaningsViStr = c.getString(8) ?: ""
        val onStr = c.getString(10) ?: ""
        val kunStr = c.getString(11) ?: ""
        val nanoriStr = c.getString(12) ?: ""
        val hanVietStr = c.getString(13) ?: ""
        val mnemonicStr = c.getString(14) ?: ""
        val confusablesJson = c.getString(15) ?: "[]"

        return KanjiDetail(
            kanji = c.getString(0) ?: "",
            unicode = c.getString(1),
            jlpt = jlptInt,
            grade = if (c.isNull(3)) null else c.getInt(3),
            strokeCount = if (c.isNull(4)) null else c.getInt(4),
            frequency = if (c.isNull(5)) null else c.getInt(5),
            radicalChar = c.getString(6) ?: "",
            radicals = parseStringArray(radicalsJson),
            meanings = meaningsViStr.split(";").map { it.trim() }.filter { it.isNotEmpty() },
            onReadings = onStr.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            kunReadings = kunStr.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            nanori = nanoriStr.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            hanViet = hanVietStr,
            mnemonic = mnemonicStr,
            confusables = parseStringArray(confusablesJson),
            heisigEn = null,
            kanjiSet = if (c.columnCount > 16 && !c.isNull(16)) c.getString(16) else null
        )
    }

    private fun parseGrammarRow(c: Cursor): Grammar {
        val id = c.getString(0) ?: ""
        val level = c.getString(1) ?: ""
        val pattern = c.getString(2) ?: ""
        val meaningVi = c.getString(3) ?: ""
        val detailedVi = c.getString(4) ?: ""
        val formation = c.getString(5) ?: ""
        val formationNotes = c.getString(6) ?: ""
        val formality = c.getString(7) ?: ""
        val relatedJson = c.getString(8) ?: "[]"
        val examplesJson = c.getString(9) ?: "[]"

        val examples = parseGrammarExamples(examplesJson)
        return Grammar(
            id = id,
            level = level,
            title = pattern,
            shortExplanation = meaningVi,
            longExplanation = detailedVi,
            formation = formation,
            formationNotes = formationNotes,
            formality = formality,
            relatedIds = parseStringArray(relatedJson),
            examples = examples,
            pTag = level,
            sTag = formality
        )
    }

    private fun parseConjugationRow(c: Cursor): ConjugationTable {
        return ConjugationTable(
            id = c.getString(0) ?: "",
            dictionaryForm = c.getString(1) ?: "",
            reading = c.getString(2) ?: "",
            wordClass = c.getString(3) ?: "",
            readingForms = parseStringMap(c.getString(4) ?: "{}"),
            displayForms = parseStringMap(c.getString(5) ?: "{}")
        )
    }

    private fun parseSenses(json: String): List<WordSense> = runCatching {
        val arr = JSONArray(json)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    WordSense(
                        glosses = jsonArrayToList(o.optJSONArray("g")),
                        pos = jsonArrayToList(o.optJSONArray("p")),
                        info = jsonArrayToList(o.optJSONArray("i"))
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun parsePitch(json: String): PitchAccent? = runCatching {
        val o = JSONObject(json)
        val posArr = o.optJSONArray("pos")
        val positions = buildList {
            if (posArr != null) {
                for (i in 0 until posArr.length()) add(posArr.optInt(i))
            }
        }
        PitchAccent(positions = positions, moraCount = o.optInt("mora", 0))
    }.getOrNull()

    private fun parseFurigana(json: String): List<FuriganaSegment> = runCatching {
        val arr = JSONArray(json)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val ruby = o.optString("ruby", "")
                if (ruby.isEmpty()) continue
                val rt = if (o.has("rt") && !o.isNull("rt")) o.optString("rt").takeIf { it.isNotBlank() } else null
                add(FuriganaSegment(ruby = ruby, rt = rt))
            }
        }
    }.getOrDefault(emptyList())

    private fun parseGrammarExamples(json: String): List<GrammarExample> = runCatching {
        val arr = JSONArray(json)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val jp = o.optString("japanese", o.optString("jp", ""))
                val vi = o.optString("vietnamese", "").ifBlank {
                    o.optString("english", o.optString("en", ""))
                }
                val romaji = o.optString("romaji", "")
                if (jp.isNotBlank() || vi.isNotBlank()) {
                    add(GrammarExample(jp = jp, romaji = romaji, en = vi, grammarAudio = null))
                }
            }
        }
    }.getOrDefault(emptyList())

    private fun parseStringArray(json: String): List<String> = runCatching {
        jsonArrayToList(JSONArray(json))
    }.getOrDefault(emptyList())

    private fun jsonArrayToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "")
                if (s.isNotEmpty()) add(s)
            }
        }
    }

    private fun parseStringMap(json: String): Map<String, String> = runCatching {
        val o = JSONObject(json)
        val map = LinkedHashMap<String, String>()
        val keys = o.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = o.optString(k, "")
            if (v.isNotBlank()) map[k] = v
        }
        map
    }.getOrDefault(emptyMap())

    private fun buildFtsPhrase(raw: String): String? {
        val cleaned = raw.replace(Regex("[\"'*():^~]"), " ").trim()
        if (cleaned.isEmpty()) return null
        val tokens = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return null
        return if (tokens.size == 1) "\"${tokens[0]}\"" else "\"${tokens.joinToString(" ")}\""
    }

    private fun normalizeJlptOrAll(raw: String?): String {
        if (raw.isNullOrBlank()) return "ALL"
        val up = raw.uppercase()
        return when {
            up == "ALL" || up == "TẤT CẢ" -> "ALL"
            up.contains("1") -> "N1"
            up.contains("2") -> "N2"
            up.contains("3") -> "N3"
            up.contains("4") -> "N4"
            up.contains("5") -> "N5"
            else -> "ALL"
        }
    }

    private fun jlptOrder(jlpt: String?): Int = when (jlpt) {
        "N5" -> 1
        "N4" -> 2
        "N3" -> 3
        "N2" -> 4
        "N1" -> 5
        else -> 6
    }

    private fun isKanjiChar(c: Char): Boolean {
        val code = c.code
        return (code in 0x4E00..0x9FFF) || (code in 0x3400..0x4DBF)
    }
}
