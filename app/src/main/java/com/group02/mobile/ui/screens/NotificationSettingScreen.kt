package com.group02.mobile.ui.screens

import android.app.TimePickerDialog
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.AlarmReceiver
import com.group02.mobile.viewmodel.NotificationViewModel
import java.util.*

private val DAY_LABELS_VI = mapOf(
    "Monday" to ("T2" to "Thứ 2"),
    "Tuesday" to ("T3" to "Thứ 3"),
    "Wednesday" to ("T4" to "Thứ 4"),
    "Thursday" to ("T5" to "Thứ 5"),
    "Friday" to ("T6" to "Thứ 6"),
    "Saturday" to ("T7" to "Thứ 7"),
    "Sunday" to ("CN" to "Chủ nhật")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingScreen(
    onNavigateBack: () -> Unit,
    viewModel: NotificationViewModel = viewModel()
) {
    val context = LocalContext.current
    val daysOfWeek = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    val savedSchedule by viewModel.scheduleState.collectAsState()
    var currentSchedule by remember { mutableStateOf<Map<String, List<String>>>(emptyMap()) }
    var selectedDay by remember { mutableStateOf("Monday") }

    LaunchedEffect(Unit) {
        viewModel.loadSchedules()
    }

    LaunchedEffect(savedSchedule) {
        currentSchedule = savedSchedule
        datLichBaoThucChuan(context, savedSchedule)
    }

    val calendar = Calendar.getInstance()
    val timePickerDialog = TimePickerDialog(
        context,
        { _, selectedHour, selectedMinute ->
            val formattedTime = String.format(Locale.US, "%02d:%02d", selectedHour, selectedMinute)
            val existingTimes = currentSchedule[selectedDay] ?: emptyList()
            if (!existingTimes.contains(formattedTime)) {
                val updatedTimes = (existingTimes + formattedTime).sorted()
                currentSchedule = currentSchedule + (selectedDay to updatedTimes)
            }
        },
        calendar.get(Calendar.HOUR_OF_DAY),
        calendar.get(Calendar.MINUTE),
        true
    )

    val selectedDayFullVi = DAY_LABELS_VI[selectedDay]?.second ?: selectedDay
    val timesForSelectedDay = currentSchedule[selectedDay] ?: emptyList()

    Scaffold(
        containerColor = InkBlack,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Lịch nhắc học tập",
                        fontFamily = NotoSansJP,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 19.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = InkDark)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Day Picker Card
                NihonStyleCard(
                    accentStripeColor = NihonRedLight,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "1. Chọn ngày trong tuần",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontFamily = NotoSansJP
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            daysOfWeek.forEach { day ->
                                val isSelected = day == selectedDay
                                val hasAlarms = !currentSchedule[day].isNullOrEmpty()
                                val shortVi = DAY_LABELS_VI[day]?.first ?: day.take(2)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) NihonRedLight else InkMedium,
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isSelected -> NihonRedLight
                                            hasAlarms -> GoldAccent.copy(alpha = 0.65f)
                                            else -> CardBorder
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clickable { selectedDay = day }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = shortVi,
                                            color = when {
                                                isSelected -> OnAccentLight
                                                hasAlarms -> GoldAccent
                                                else -> TextSecondary
                                            },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Times Card for Selected Day
                NihonStyleCard(
                    accentStripeColor = GoldAccent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "2. Giờ nhắc — $selectedDayFullVi",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontFamily = NotoSansJP
                            )
                            Text(
                                text = "${timesForSelectedDay.size} khung giờ",
                                color = GoldAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (timesForSelectedDay.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = InkMedium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = null,
                                        tint = TextHint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Chưa đặt khung giờ riêng (mặc định nhắc nhẹ lúc 08:00).",
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                timesForSelectedDay.forEach { time ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = InkMedium,
                                        border = BorderStroke(0.8.dp, CardBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = time,
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = TextPrimary,
                                                fontFamily = NotoSansJP
                                            )
                                            IconButton(
                                                onClick = {
                                                    val updatedTimes = timesForSelectedDay - time
                                                    currentSchedule = if (updatedTimes.isEmpty()) {
                                                        currentSchedule - selectedDay
                                                    } else {
                                                        currentSchedule + (selectedDay to updatedTimes)
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Xóa khung giờ",
                                                    tint = ErrorRed
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        NihonStyleOutlinedButton(
                            onClick = { timePickerDialog.show() },
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = GoldAccent,
                            contentColor = GoldAccent
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Thêm khung giờ học", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            NihonStyleButton(
                onClick = {
                    viewModel.saveSchedules(currentSchedule) { success ->
                        if (success) {
                            datLichBaoThucChuan(context, currentSchedule)
                            Toast.makeText(context, "Lưu lịch nhắc thành công!", Toast.LENGTH_SHORT).show()
                            onNavigateBack()
                        } else {
                            Toast.makeText(context, "Có lỗi xảy ra, vui lòng thử lại!", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                containerColor = NihonRedLight,
                contentColor = OnAccentLight
            ) {
                Text("Lưu lịch nhắc học", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

fun datLichBaoThucChuan(context: android.content.Context, schedule: Map<String, List<String>>) {
    val alarmManager = context.getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager
    val now = Calendar.getInstance()
    var targetTimeInMillis: Long = Long.MAX_VALUE
    var selectedAlarmTime = ""

    val fixedDaysOfWeek = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    val daysMapping = mapOf(
        "Sunday" to Calendar.SUNDAY,
        "Monday" to Calendar.MONDAY,
        "Tuesday" to Calendar.TUESDAY,
        "Wednesday" to Calendar.WEDNESDAY,
        "Thursday" to Calendar.THURSDAY,
        "Friday" to Calendar.FRIDAY,
        "Saturday" to Calendar.SATURDAY
    )

    for (dayName in fixedDaysOfWeek) {
        val targetDayOfWeek = daysMapping[dayName] ?: continue
        val timeList = schedule[dayName]

        if (timeList.isNullOrEmpty()) {
            val targetCalendar = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_WEEK, targetDayOfWeek)
                set(Calendar.HOUR_OF_DAY, 8)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            if (targetCalendar.before(now)) {
                targetCalendar.add(Calendar.DAY_OF_YEAR, 7)
            }

            if (targetCalendar.timeInMillis < targetTimeInMillis) {
                targetTimeInMillis = targetCalendar.timeInMillis
                selectedAlarmTime = "$dayName lúc 08:00 (Mặc định)"
            }
        } else {
            for (timeStr in timeList) {
                val parts = timeStr.split(":")
                if (parts.size != 2) continue
                val hour = parts[0].toInt()
                val minute = parts[1].toInt()

                val targetCalendar = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_WEEK, targetDayOfWeek)
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                if (targetCalendar.before(now)) {
                    targetCalendar.add(Calendar.DAY_OF_YEAR, 7)
                }

                if (targetCalendar.timeInMillis < targetTimeInMillis) {
                    targetTimeInMillis = targetCalendar.timeInMillis
                    selectedAlarmTime = "$dayName lúc $timeStr"
                }
            }
        }
    }

    if (targetTimeInMillis != Long.MAX_VALUE) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("title", "Đến giờ học tiếng Nhật! 📚")
            putExtra("body", "Lịch học [$selectedAlarmTime] đã đến giờ, vào Nihonlish học ngay nhé!")
        }

        val pendingIntent = android.app.PendingIntent.getBroadcast(
            context,
            3005,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, targetTimeInMillis, pendingIntent)
            } else {
                val settingsIntent = Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                context.startActivity(settingsIntent)
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, targetTimeInMillis, pendingIntent)
        }
    }
}
