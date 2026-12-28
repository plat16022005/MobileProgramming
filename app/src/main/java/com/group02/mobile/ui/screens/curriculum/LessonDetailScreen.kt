package com.group02.mobile.ui.screens.curriculum

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.data.model.alphabet.KanaCharacter
import com.group02.mobile.data.model.alphabet.KanaType
import com.group02.mobile.data.model.content.CurriculumExercise
import com.group02.mobile.data.model.content.KanaDbInfo
import com.group02.mobile.data.model.content.LessonContent
import com.group02.mobile.data.repository.KanaRepository
import com.group02.mobile.ui.components.JlptBadge
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.CurriculumViewModel
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonDetailScreen(
    lessonId: String,
    viewModel: CurriculumViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToWord: (String) -> Unit,
    onNavigateToKanji: (String) -> Unit,
    onNavigateToGrammar: (String) -> Unit,
    onNavigateToKanaHub: (KanaType) -> Unit = {}
) {
    val context = LocalContext.current
    val content by viewModel.currentLessonContent.collectAsState()
    val isLoading by viewModel.isLessonLoading.collectAsState()
    val completedIds by viewModel.completedLessonIds.collectAsState()
    val isCompleting by viewModel.isCompleting.collectAsState()
    val completionMessage by viewModel.completionMessage.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeExercises by remember { mutableStateOf<List<CurriculumExercise>?>(null) }
    var activeExerciseTitle by remember { mutableStateOf("") }

    LaunchedEffect(lessonId) {
        TtsManager.init(context)
        SoundEffectManager.init(context)
        viewModel.loadLesson(lessonId)
    }

    val isCompleted = lessonId in completedIds

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = content?.lesson?.titleVi ?: "Bài học",
                        fontFamily = NotoSansJP,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = InkDark)
            )
        },
        bottomBar = {
            val loaded = content
            if (loaded != null) {
                Surface(
                    color = InkDark,
                    tonalElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val (targetList, title) = if (loaded.kana.isNotEmpty()) {
                                    loaded.exercises.filter { it.section == "kana" } to "Khảo bảng chữ cái"
                                } else when (selectedTab) {
                                    0 -> loaded.exercises.filter { it.section == "word" } to "Bài tập Từ vựng"
                                    1 -> loaded.exercises.filter { it.section == "kanji" } to "Bài tập Kanji"
                                    else -> loaded.exercises.filter { it.section == "grammar" } to "Bài tập Ngữ pháp"
                                }
                                val finalList = if (targetList.isNotEmpty()) targetList else loaded.exercises
                                if (finalList.isNotEmpty()) {
                                    activeExerciseTitle = title
                                    activeExercises = finalList
                                }
                            },
                            enabled = loaded.exercises.isNotEmpty(),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SakuraPink)
                        ) {
                            Icon(Icons.Default.Quiz, contentDescription = null, tint = SakuraPink, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bài tập", color = SakuraPink, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { viewModel.completeLesson(loaded, markItemsLearned = true) },
                            enabled = !isCompleting,
                            modifier = Modifier.weight(1.3f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCompleted) SuccessGreen else GoldAccent,
                                contentColor = if (isCompleted) TextPrimary else InkDark
                            )
                        ) {
                            if (isCompleting) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = InkDark)
                            } else {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isCompleted) "Đã hoàn thành" else "Hoàn thành bài",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        },
        containerColor = InkBlack
    ) { innerPadding ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = GoldAccent)
                }
            }
            content == null -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Không tải được nội dung bài học.", color = TextSecondary, fontFamily = NotoSansJP)
                }
            }
            else -> {
                val loaded = content!!
                Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    completionMessage?.let { msg ->
                        Surface(
                            color = SuccessGreen.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .clickable { viewModel.clearCompletionMessage() }
                        ) {
                            Text(
                                text = msg,
                                color = SuccessGreen,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (loaded.kana.isNotEmpty()) {
                        val kanaExercises = remember(loaded.exercises) { loaded.exercises.filter { it.section == "kana" } }
                        KanaLessonContent(
                            kanaList = loaded.kana,
                            kanaExerciseCount = kanaExercises.size,
                            onStartKanaExercises = {
                                if (kanaExercises.isNotEmpty()) {
                                    activeExerciseTitle = "Khảo bảng chữ cái (${kanaExercises.size} câu)"
                                    activeExercises = kanaExercises
                                }
                            },
                            onNavigateToKanaHub = onNavigateToKanaHub
                        )
                    } else {
                        val wordExercises = remember(loaded.exercises) { loaded.exercises.filter { it.section == "word" } }
                        val kanjiExercises = remember(loaded.exercises) { loaded.exercises.filter { it.section == "kanji" } }
                        val grammarExercises = remember(loaded.exercises) { loaded.exercises.filter { it.section == "grammar" } }

                        val tabs = listOf(
                            "Từ vựng (${loaded.words.size})",
                            "Kanji (${loaded.kanji.size})",
                            "Ngữ pháp (${loaded.grammar.size})"
                        )
                        TabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = InkDark,
                            contentColor = GoldAccent
                        ) {
                            tabs.forEachIndexed { idx, label ->
                                Tab(
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    text = {
                                        Text(
                                            text = label,
                                            fontSize = 13.sp,
                                            fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selectedTab == idx) GoldAccent else TextSecondary
                                        )
                                    }
                                )
                            }
                        }

                        when (selectedTab) {
                            0 -> LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (wordExercises.isNotEmpty()) {
                                    item {
                                        Button(
                                            onClick = {
                                                activeExerciseTitle = "Bài tập Từ vựng"
                                                activeExercises = wordExercises
                                            },
                                            modifier = Modifier.fillMaxWidth().height(48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = InkDark)
                                        ) {
                                            Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Làm bài tập Từ vựng (${wordExercises.size} câu)", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                items(loaded.words, key = { it.id }) { word ->
                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = InkDark),
                                        border = BorderStroke(1.dp, CardBorder),
                                        modifier = Modifier.fillMaxWidth().clickable { onNavigateToWord(word.id) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = word.displayWord,
                                                        fontSize = 22.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = TextPrimary,
                                                        fontFamily = NotoSansJP
                                                    )
                                                    word.pitch?.badgeText()?.takeIf { it.isNotEmpty() }?.let { badge ->
                                                        Text(badge, color = GoldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                if (word.kanji.isNotEmpty() && word.kana.isNotEmpty()) {
                                                    Text(word.kana, color = SakuraPink, fontSize = 14.sp, fontFamily = NotoSansJP)
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(word.meaningsVi, color = TextSecondary, fontSize = 14.sp, maxLines = 2)
                                            }
                                            IconButton(onClick = { TtsManager.speak(context, word.kana.ifEmpty { word.kanji }, "") }) {
                                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Nghe", tint = SakuraPink)
                                            }
                                        }
                                    }
                                }
                            }

                            1 -> if (loaded.kanji.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("Bài này không có chữ Kanji mới.", color = TextSecondary)
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    if (kanjiExercises.isNotEmpty()) {
                                        item {
                                            Button(
                                                onClick = {
                                                    activeExerciseTitle = "Bài tập Kanji"
                                                    activeExercises = kanjiExercises
                                                },
                                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = NihonRedLight, contentColor = TextPrimary)
                                            ) {
                                                Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Làm bài tập Kanji (${kanjiExercises.size} câu)", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    items(loaded.kanji, key = { it.kanji }) { k ->
                                        Card(
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(containerColor = InkDark),
                                            border = BorderStroke(1.dp, CardBorder),
                                            modifier = Modifier.fillMaxWidth().clickable { onNavigateToKanji(k.kanji) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = k.kanji,
                                                    fontSize = 36.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = GoldAccent,
                                                    fontFamily = NotoSansJP
                                                )
                                                Spacer(modifier = Modifier.width(14.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(k.meanings.joinToString(" • "), color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                                    if (k.onReadings.isNotEmpty()) {
                                                        Text("On: ${k.onReadings.joinToString(", ")}", color = SakuraPink, fontSize = 12.sp, fontFamily = NotoSansJP)
                                                    }
                                                    if (k.kunReadings.isNotEmpty()) {
                                                        Text("Kun: ${k.kunReadings.joinToString(", ")}", color = TextSecondary, fontSize = 12.sp, fontFamily = NotoSansJP)
                                                    }
                                                }
                                                k.strokeCount?.let {
                                                    Text("$it nét", color = TextHint, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            2 -> if (loaded.grammar.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("Bài này không có ngữ pháp mới.", color = TextSecondary)
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    if (grammarExercises.isNotEmpty()) {
                                        item {
                                            Button(
                                                onClick = {
                                                    activeExerciseTitle = "Bài tập toàn bộ Ngữ pháp"
                                                    activeExercises = grammarExercises
                                                },
                                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = SakuraPink, contentColor = InkDark)
                                            ) {
                                                Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Làm bài tập tất cả Ngữ pháp (${grammarExercises.size} câu)", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    items(loaded.grammar, key = { it.id.ifBlank { it.title } }) { g ->
                                        val perGrammar = grammarExercises.filter { it.targetId == g.id }
                                        Card(
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(containerColor = InkDark),
                                            border = BorderStroke(1.dp, CardBorder),
                                            modifier = Modifier.fillMaxWidth().clickable {
                                                onNavigateToGrammar(g.id.ifBlank { g.title })
                                            }
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    if (g.level.isNotBlank()) JlptBadge(g.level)
                                                    Text(
                                                        text = g.title,
                                                        color = SakuraPink,
                                                        fontSize = 16.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = NotoSansJP
                                                    )
                                                }
                                                Text(g.shortExplanation, color = TextPrimary, fontSize = 14.sp)
                                                if (perGrammar.isNotEmpty()) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            activeExerciseTitle = g.title
                                                            activeExercises = perGrammar
                                                        },
                                                        shape = RoundedCornerShape(10.dp),
                                                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                        modifier = Modifier.height(34.dp)
                                                    ) {
                                                        Icon(Icons.Default.Quiz, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(15.dp))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = "Bài tập riêng (${perGrammar.size} câu)",
                                                            color = GoldAccent,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val exToRun = activeExercises
    if (exToRun != null && exToRun.isNotEmpty()) {
        CurriculumExerciseDialog(
            title = activeExerciseTitle.ifBlank { "Bài tập" },
            exercises = exToRun,
            onDismiss = { activeExercises = null }
        )
    }
}

@Composable
private fun KanaLessonContent(
    kanaList: List<KanaDbInfo>,
    kanaExerciseCount: Int,
    onStartKanaExercises: () -> Unit,
    onNavigateToKanaHub: (KanaType) -> Unit
) {
    val context = LocalContext.current
    val isKatakana = kanaList.firstOrNull()?.script.equals("katakana", ignoreCase = true)
    val kanaType = if (isKatakana) KanaType.KATAKANA else KanaType.HIRAGANA

    val exampleMap = remember(isKatakana) {
        val out = HashMap<String, KanaCharacter>()
        KanaRepository.getAllRows().forEach { row ->
            row.characters.forEach { ch ->
                val key = if (isKatakana) ch.katakana else ch.hiragana
                if (key.isNotEmpty()) out[key] = ch
            }
        }
        out
    }

    val groupedSections = remember(kanaList) {
        val labelForType: (String) -> String = { t ->
            when (t) {
                "base" -> "Chữ cơ bản"
                "dakuten" -> "Âm đục (゛)"
                "handakuten" -> "Âm bán đục (゜)"
                "yoon" -> "Âm ghép (Yōon)"
                "yoon_dakuten" -> "Âm ghép đục"
                "yoon_handakuten" -> "Âm ghép bán đục"
                else -> "Khác"
            }
        }
        val order = listOf("base", "dakuten", "handakuten", "yoon", "yoon_dakuten", "yoon_handakuten", "other")
        kanaList.groupBy { it.type }
            .entries
            .sortedBy { order.indexOf(it.key).let { idx -> if (idx == -1) 99 else idx } }
            .map { (type, chars) -> labelForType(type) to chars }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = InkDark),
                border = BorderStroke(1.dp, SakuraPink.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isKatakana) "Bảng chữ cứng Katakana" else "Bảng chữ mềm Hiragana",
                                color = SakuraPink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP
                            )
                            Text(
                                text = "${kanaList.size} ký tự · Chạm từng ô để nghe phát âm",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    if (kanaExerciseCount > 0) {
                        Button(
                            onClick = onStartKanaExercises,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = InkDark),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Làm bài tập khảo chữ cái ($kanaExerciseCount câu)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { onNavigateToKanaHub(kanaType) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, GoldAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Brush, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Luyện viết & Flashcard ${if (isKatakana) "Katakana" else "Hiragana"}",
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        groupedSections.forEach { (title, chars) ->
            if (groupedSections.size > 1) {
                item {
                    Text(
                        text = "$title (${chars.size})",
                        color = GoldAccent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            items(chars.chunked(3)) { rowChars ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowChars.forEach { kn ->
                        val ex = exampleMap[kn.character]
                        val sampleWord = if (isKatakana) ex?.exampleWordKatakana else ex?.exampleWord
                        val sampleMeaning = if (isKatakana) ex?.exampleWordKatakanaMeaning else ex?.exampleWordMeaning
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = InkDark,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { TtsManager.speak(context, kn.character, kn.romaji) }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = kn.character,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    fontFamily = NotoSansJP
                                )
                                Text(
                                    text = kn.romaji,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SakuraPink,
                                    fontFamily = NotoSansJP
                                )
                                if (kn.romajiAlt.isNotEmpty()) {
                                    Text(
                                        text = kn.romajiAlt.joinToString("/"),
                                        fontSize = 10.sp,
                                        color = TextHint,
                                        maxLines = 1
                                    )
                                }
                                kn.strokeCount?.takeIf { it > 0 }?.let { st ->
                                    Text(
                                        text = "$st nét",
                                        fontSize = 10.sp,
                                        color = GoldAccent
                                    )
                                }
                                if (!sampleWord.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = sampleWord,
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                        fontFamily = NotoSansJP,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!sampleMeaning.isNullOrBlank()) {
                                        Text(
                                            text = sampleMeaning,
                                            fontSize = 10.sp,
                                            color = TextHint,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    repeat(3 - rowChars.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CurriculumExerciseDialog(
    title: String,
    exercises: List<CurriculumExercise>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var idx by remember(exercises) { mutableIntStateOf(0) }
    var score by remember(exercises) { mutableIntStateOf(0) }
    var selected by remember(exercises, idx) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = InkDark,
        title = {
            Column {
                Text(
                    text = title,
                    color = SakuraPink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (idx < exercises.size) "Câu ${idx + 1} / ${exercises.size}" else "Kết quả bài tập",
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            if (idx >= exercises.size) {
                val pct = if (exercises.isEmpty()) 0 else (score * 100) / exercises.size
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("$score / ${exercises.size}", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = GoldAccent)
                    Text("$pct%", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = if (pct >= 70) SuccessGreen else SakuraPink)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when {
                            pct == 100 -> "Xuất sắc! Bạn nắm bài rất chắc!"
                            pct >= 70 -> "Làm tốt lắm! Tiếp tục phát huy nhé."
                            else -> "Ôn lại phần này thêm chút nữa nhé!"
                        },
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val q = exercises[idx]
                val isListening = q.questionType == "listening"
                LaunchedEffect(q.id) {
                    if (isListening && q.speakText.isNotBlank()) {
                        delay(200)
                        TtsManager.speak(context, q.speakText, "", 1.0f)
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isListening && selected == null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { TtsManager.speak(context, q.speakText, "", 1.0f) },
                                colors = ButtonDefaults.buttonColors(containerColor = SakuraPink, contentColor = InkDark),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("1.0x", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { TtsManager.speak(context, q.speakText, "", 0.65f) },
                                border = BorderStroke(1.dp, GoldAccent),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.SlowMotionVideo, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("0.65x", fontSize = 12.sp, color = GoldAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Text(
                                text = q.prompt,
                                fontSize = if (q.prompt.length <= 6) 30.sp else 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontFamily = NotoSansJP,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (q.speakText.isNotBlank()) {
                                IconButton(onClick = { TtsManager.speak(context, q.speakText, "", 1.0f) }) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Nghe", tint = SakuraPink)
                                }
                            }
                        }
                    }
                    if (q.subPrompt.isNotBlank()) {
                        Text(q.subPrompt, fontSize = 12.sp, color = SakuraPink, fontFamily = NotoSansJP, textAlign = TextAlign.Center)
                    }
                    if (q.contextJp.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = InkMedium, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(q.contextJp, color = TextPrimary, fontSize = 15.sp, fontFamily = NotoSansJP)
                                if (q.contextVi.isNotBlank()) {
                                    Text(q.contextVi, color = TextSecondary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    q.options.forEach { opt ->
                        val isPicked = selected == opt
                        val isCorrect = opt == q.correctAnswer
                        val bg = when {
                            selected == null -> InkMedium
                            isCorrect -> SuccessGreen.copy(alpha = 0.28f)
                            isPicked -> ErrorRed.copy(alpha = 0.28f)
                            else -> InkMedium
                        }
                        val border = when {
                            selected == null -> CardBorder
                            isCorrect -> SuccessGreen
                            isPicked -> ErrorRed
                            else -> CardBorder
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable(enabled = selected == null) {
                                selected = opt
                                val ok = opt == q.correctAnswer
                                if (ok) score++
                                SoundEffectManager.playSound(ok)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = bg,
                            border = BorderStroke(1.dp, border)
                        ) {
                            Text(
                                text = opt,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontFamily = NotoSansJP,
                                modifier = Modifier.padding(11.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    if (selected != null && q.explanation.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = InkBlack, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = q.explanation,
                                color = TextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                fontFamily = NotoSansJP,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (idx < exercises.size && selected != null) {
                Button(
                    onClick = {
                        idx++
                        selected = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = InkDark)
                ) {
                    Text(if (idx == exercises.lastIndex) "Xem điểm" else "Câu tiếp", fontWeight = FontWeight.Bold)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Đóng", color = SakuraPink)
                }
            }
        }
    )
}
