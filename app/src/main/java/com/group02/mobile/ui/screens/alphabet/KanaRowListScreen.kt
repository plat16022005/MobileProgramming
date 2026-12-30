package com.group02.mobile.ui.screens.alphabet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.group02.mobile.data.model.alphabet.KanaCharacter
import com.group02.mobile.data.model.alphabet.KanaRow
import com.group02.mobile.data.model.alphabet.KanaType
import com.group02.mobile.data.model.content.KanaDbInfo
import com.group02.mobile.data.repository.ContentRepository
import com.group02.mobile.data.repository.KanaRepository
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.TtsManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KanaRowListScreen(
    kanaType: KanaType,
    onNavigateBack: () -> Unit,
    onRowSelected: (KanaRow, KanaType) -> Unit,
    onNavigateToWriting: (KanaRow, KanaType) -> Unit = { row, type -> onRowSelected(row, type) }
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val basicRows = remember { KanaRepository.getBasicRows() }
    val dakutenRows = remember { KanaRepository.getDakutenRows() }
    val youonRows = remember { KanaRepository.getYouonRows() }

    var activeType by remember(kanaType) { mutableStateOf(kanaType) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCounterpart by remember { mutableStateOf(true) }
    var isGridMode by remember { mutableStateOf(true) }
    var inspectedItem by remember { mutableStateOf<Pair<KanaRow, KanaCharacter>?>(null) }

    var kanaDbMap by remember { mutableStateOf<Map<String, KanaDbInfo>>(emptyMap()) }
    var practicedSet by remember { mutableStateOf(KanaProgressStore.getPracticedChars(context)) }
    var scoreRefreshTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        TtsManager.init(context)
        kanaDbMap = runCatching { ContentRepository(context).getKanaInfoMap() }.getOrDefault(emptyMap())
        practicedSet = KanaProgressStore.getPracticedChars(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                practicedSet = KanaProgressStore.getPracticedChars(context)
                scoreRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val accent = if (activeType == KanaType.HIRAGANA) SakuraPink else GoldAccent
    val oppositeType = if (activeType == KanaType.HIRAGANA) KanaType.KATAKANA else KanaType.HIRAGANA

    val displayedRows = when (selectedTab) {
        1 -> dakutenRows
        2 -> youonRows
        else -> basicRows
    }
    val tabTotalChars = remember(displayedRows) { displayedRows.sumOf { it.characters.size } }
    val tabPracticedChars = remember(practicedSet, displayedRows, activeType) {
        KanaProgressStore.countPracticedFromSet(practicedSet, displayedRows, activeType)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InkBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar with inline Script Segmented Switcher
            Surface(color = InkDark, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = TextPrimary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                            .background(InkBlack, RoundedCornerShape(12.dp))
                            .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                            .padding(3.dp)
                    ) {
                        listOf(
                            KanaType.HIRAGANA to "ひらがな",
                            KanaType.KATAKANA to "カタカナ"
                        ).forEach { (type, label) ->
                            val selected = activeType == type
                            val pillColor = if (type == KanaType.HIRAGANA) SakuraPink else GoldAccent
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) pillColor.copy(alpha = 0.22f) else Color.Transparent)
                                    .border(
                                        width = if (selected) 1.dp else 0.dp,
                                        color = if (selected) pillColor else Color.Transparent,
                                        shape = RoundedCornerShape(9.dp)
                                    )
                                    .clickable { activeType = type }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) pillColor else TextSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                            }
                        }
                    }

                    IconButton(onClick = { isGridMode = !isGridMode }) {
                        Icon(
                            imageVector = if (isGridMode) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                            contentDescription = if (isGridMode) "Xem dạng danh sách" else "Xem dạng bảng 5 cột",
                            tint = accent
                        )
                    }
                }
            }

            // 3 Category Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(InkDark)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    0 to "Cơ bản (46)",
                    1 to "Âm đục (25)",
                    2 to "Âm ghép (33)"
                ).forEach { (idx, label) ->
                    val selected = selectedTab == idx
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) accent else InkMedium,
                        border = BorderStroke(1.dp, if (selected) accent else CardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedTab = idx }
                    ) {
                        Text(
                            text = label,
                            color = if (selected) InkBlack else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                        )
                    }
                }
            }

            // Compact progress & counterpart toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(GoldAccent)
                    )
                    Text(
                        text = "Đã luyện $tabPracticedChars / $tabTotalChars chữ",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontFamily = NotoSansJP
                    )
                }

                if (isGridMode) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (showCounterpart) accent.copy(alpha = 0.16f) else InkDark,
                        border = BorderStroke(
                            1.dp,
                            if (showCounterpart) accent.copy(alpha = 0.7f) else CardBorder
                        ),
                        modifier = Modifier.clickable { showCounterpart = !showCounterpart }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                tint = if (showCounterpart) accent else TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Đối chiếu あ↔ア",
                                color = if (showCounterpart) accent else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Column headers for Gojūon chart in Grid Mode
            if (isGridMode) {
                val colHeaders = if (selectedTab == 2) listOf("YA", "YU", "YO") else listOf("A", "I", "U", "E", "O")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    colHeaders.forEach { header ->
                        Text(
                            text = header,
                            color = TextHint,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Main Chart / Row List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(if (isGridMode) 14.dp else 10.dp)
            ) {
                items(displayedRows, key = { it.rowId }) { row ->
                    val bestScore = remember(row.rowId, activeType, scoreRefreshTick) {
                        KanaProgressStore.getRowBestScore(context, row.rowId, activeType)
                    }
                    if (isGridMode) {
                        GojuonRowBlock(
                            row = row,
                            activeType = activeType,
                            oppositeType = oppositeType,
                            isYouon = selectedTab == 2,
                            showCounterpart = showCounterpart,
                            accent = accent,
                            practicedSet = practicedSet,
                            bestScore = bestScore,
                            onCharTap = { ch ->
                                val display = KanaRepository.getCharacterDisplay(ch, activeType)
                                TtsManager.speak(context, display, ch.romaji)
                                inspectedItem = row to ch
                            },
                            onRowPractice = { onRowSelected(row, activeType) }
                        )
                    } else {
                        RowItem(
                            row = row,
                            kanaType = activeType,
                            accent = accent,
                            practicedSet = practicedSet,
                            bestScore = bestScore,
                            onClick = { onRowSelected(it, activeType) }
                        )
                    }
                }
            }
        }
    }

    // Interactive Kana Inspector Bottom Sheet
    val currentInspected = inspectedItem
    if (currentInspected != null) {
        val (row, char) = currentInspected
        val displayChar = KanaRepository.getCharacterDisplay(char, activeType)
        val counterpartChar = KanaRepository.getCharacterDisplay(char, oppositeType)
        val dbInfo = kanaDbMap[displayChar]
        val hintInfo = remember(displayChar, activeType) { KanaLearningHints.getHint(char, activeType) }
        val isPracticed = practicedSet.contains(displayChar)
        val exampleWord = if (activeType == KanaType.KATAKANA && char.exampleWordKatakana.isNotEmpty()) {
            char.exampleWordKatakana
        } else {
            char.exampleWord
        }
        val exampleRomaji = if (activeType == KanaType.KATAKANA && char.exampleWordKatakana.isNotEmpty()) {
            char.exampleWordKatakanaRomaji
        } else {
            char.exampleWordRomaji
        }
        val exampleMeaning = if (activeType == KanaType.KATAKANA && char.exampleWordKatakana.isNotEmpty()) {
            char.exampleWordKatakanaMeaning
        } else {
            char.exampleWordMeaning
        }

        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { inspectedItem = null },
            sheetState = sheetState,
            containerColor = InkDark,
            dragHandle = { BottomSheetDefaults.DragHandle(color = CardBorder) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: Framed calligraphy character + metadata
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .background(InkBlack, RoundedCornerShape(18.dp))
                            .border(1.5.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        KanaCrosshairGrid(modifier = Modifier.fillMaxSize(), color = CardBorder.copy(alpha = 0.55f))
                        Text(
                            text = displayChar,
                            fontSize = if (displayChar.length > 1) 42.sp else 64.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            fontFamily = NotoSansJP
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = char.romaji,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary,
                                fontFamily = NotoSansJP
                            )
                            if (isPracticed) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = GoldAccent.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "Đã luyện",
                                        color = GoldAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = InkMedium,
                                border = BorderStroke(0.8.dp, CardBorder)
                            ) {
                                Text(
                                    text = "$displayChar ↔ $counterpartChar",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            val strokes = dbInfo?.strokeCount
                            if (strokes != null && strokes > 0) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = GoldAccent.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = "$strokes nét",
                                        color = GoldAccent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        val altRomaji = dbInfo?.romajiAlt.orEmpty()
                        if (altRomaji.isNotEmpty()) {
                            Text(
                                text = "Cách viết khác: ${altRomaji.joinToString(" / ")}",
                                color = TextHint,
                                fontSize = 11.sp
                            )
                        } else {
                            Text(
                                text = row.rowNameDisplay,
                                color = TextSecondary,
                                fontSize = 12.sp,
                                fontFamily = NotoSansJP
                            )
                        }
                    }
                }

                // Dual Audio Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { TtsManager.speak(context, displayChar, char.romaji, 1.0f) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = OnAccent)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Nghe chuẩn", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    OutlinedButton(
                        onClick = { TtsManager.speak(context, displayChar, char.romaji, 0.65f) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = accent)
                    ) {
                        Icon(Icons.Default.SlowMotionVideo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Nghe chậm", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                // Mnemonic & Pronunciation Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = InkMedium,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Mẹo ghi nhớ",
                                color = GoldAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = hintInfo.mnemonic,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            fontFamily = NotoSansJP
                        )
                        if (hintInfo.pronunciationTip.isNotBlank()) {
                            Text(
                                text = "Phát âm: ${hintInfo.pronunciationTip}",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }

                // Confusable Characters
                if (hintInfo.confusables.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Chữ dễ nhầm (chạm để xem)",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            hintInfo.confusables.forEach { confGlyph ->
                                val found = KanaLearningHints.findCharacterAndRow(confGlyph)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = InkBlack,
                                    border = BorderStroke(1.dp, WarningOrange.copy(alpha = 0.55f)),
                                    modifier = Modifier.clickable {
                                        if (found != null) {
                                            val (targetRow, targetChar, targetType) = found
                                            activeType = targetType
                                            TtsManager.speak(context, confGlyph, targetChar.romaji)
                                            inspectedItem = targetRow to targetChar
                                        }
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = confGlyph,
                                            color = WarningOrange,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NotoSansJP
                                        )
                                        if (found != null) {
                                            Text(
                                                text = found.second.romaji,
                                                color = TextSecondary,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Example Word Card
                if (exampleWord.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = InkMedium,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Từ ví dụ",
                                    color = TextHint,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = exampleWord,
                                    color = TextPrimary,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                                Text(
                                    text = "$exampleRomaji • $exampleMeaning",
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    fontFamily = NotoSansJP
                                )
                            }
                            IconButton(
                                onClick = { TtsManager.speak(context, exampleWord, exampleRomaji) },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.16f))
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Nghe từ ví dụ",
                                    tint = accent
                                )
                            }
                        }
                    }
                }

                // Bottom Action CTAs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            inspectedItem = null
                            onNavigateToWriting(row, activeType)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GoldAccent),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldAccent)
                    ) {
                        Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Luyện viết", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    Button(
                        onClick = {
                            inspectedItem = null
                            onRowSelected(row, activeType)
                        },
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NihonRedLight, contentColor = OnAccentLight)
                    ) {
                        Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Luyện hàng này", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun GojuonRowBlock(
    row: KanaRow,
    activeType: KanaType,
    oppositeType: KanaType,
    isYouon: Boolean,
    showCounterpart: Boolean,
    accent: Color,
    practicedSet: Set<String>,
    bestScore: Int,
    onCharTap: (KanaCharacter) -> Unit,
    onRowPractice: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = row.rowNameDisplay,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
                if (bestScore > 0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = SuccessGreen.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "Cao nhất $bestScore%",
                            color = SuccessGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = InkDark,
                border = BorderStroke(0.8.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier.clickable { onRowPractice() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Luyện",
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        val slots = if (isYouon) row.characters else KanaLearningHints.alignedFiveColumnSlots(row)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            slots.forEach { ch ->
                if (ch == null) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .background(InkDark.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                            .border(0.8.dp, CardBorder.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    )
                } else {
                    val displayChar = KanaRepository.getCharacterDisplay(ch, activeType)
                    val counterpartChar = KanaRepository.getCharacterDisplay(ch, oppositeType)
                    val isPracticed = practicedSet.contains(displayChar)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InkDark,
                        border = BorderStroke(
                            width = if (isPracticed) 1.2.dp else 0.9.dp,
                            color = if (isPracticed) GoldAccent.copy(alpha = 0.65f) else CardBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .clickable { onCharTap(ch) }
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (isPracticed) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(GoldAccent)
                                )
                            }
                            if (showCounterpart) {
                                Text(
                                    text = counterpartChar,
                                    fontSize = 10.sp,
                                    color = TextHint,
                                    fontFamily = NotoSansJP,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(end = 5.dp, top = 3.dp)
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(top = if (showCounterpart) 4.dp else 0.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = displayChar,
                                    fontSize = if (displayChar.length > 1) 18.sp else 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    fontFamily = NotoSansJP
                                )
                                Text(
                                    text = ch.romaji,
                                    fontSize = 10.sp,
                                    color = TextSecondary,
                                    fontFamily = NotoSansJP
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RowItem(
    row: KanaRow,
    kanaType: KanaType,
    accent: Color = SakuraPink,
    practicedSet: Set<String> = emptySet(),
    bestScore: Int = 0,
    onClick: (KanaRow) -> Unit
) {
    val practicedInRow = row.characters.count { ch ->
        practicedSet.contains(KanaRepository.getCharacterDisplay(ch, kanaType))
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = InkDark,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(row) }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = row.rowNameDisplay,
                        fontSize = 15.sp,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )
                    if (bestScore > 0) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SuccessGreen.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "$bestScore%",
                                color = SuccessGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "$practicedInRow/${row.characters.size} chữ →",
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.characters.take(5).forEach { char ->
                    val displayChar = KanaRepository.getCharacterDisplay(char, kanaType)
                    val practiced = practicedSet.contains(displayChar)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = InkMedium,
                        border = BorderStroke(
                            0.8.dp,
                            if (practiced) GoldAccent.copy(alpha = 0.65f) else CardBorder
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = displayChar,
                                fontSize = if (displayChar.length > 1) 15.sp else 19.sp,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP
                            )
                            Text(
                                text = char.romaji,
                                fontSize = 10.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun KanaCrosshairGrid(
    modifier: Modifier = Modifier,
    color: Color = CardBorder.copy(alpha = 0.55f)
) {
    Canvas(modifier = modifier) {
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
        drawLine(
            color = color,
            start = Offset(size.width / 2f, 0f),
            end = Offset(size.width / 2f, size.height),
            strokeWidth = 1.5f,
            pathEffect = dash
        )
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 1.5f,
            pathEffect = dash
        )
    }
}
