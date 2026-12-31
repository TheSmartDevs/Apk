package com.tutionpay.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tutionpay.data.db.AttendanceEntity
import com.tutionpay.data.db.BatchEntity
import com.tutionpay.data.db.StudentEntity
import com.tutionpay.domain.AttendanceStatus
import com.tutionpay.domain.LedgerDate
import com.tutionpay.ui.components.EmptyStatePanel
import com.tutionpay.ui.components.PersonAvatar
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.components.TutionFilterChip
import com.tutionpay.ui.components.TutionIcons
import com.tutionpay.ui.theme.TutionTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    students: List<StudentEntity>,
    batches: List<BatchEntity> = emptyList(),
    initialBatchId: Long? = null,
    attendance: List<AttendanceEntity>,
    bn: Boolean,
    onBack: () -> Unit,
    onMark: (studentId: Long, batchId: Long?, subject: String, dateIso: String, status: AttendanceStatus) -> Unit
) {
    val c = TutionTheme.colors
    var selectedDate by remember { mutableStateOf(LedgerDate.today()) }
    var selectedBatchId by remember(initialBatchId) { mutableStateOf(initialBatchId) }
    val activeStudents = remember(students, selectedBatchId) {
        students.filter {
            it.lifecycleStatus == "active" && (selectedBatchId == null || it.batchId == selectedBatchId)
        }
    }
    val dateIso = selectedDate.numericLabel()
    val todayMap = remember(attendance, dateIso) {
        attendance.filter { it.dateIso == dateIso }.associateBy { it.studentId }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (bn) "উপস্থিতি ও ক্লাস ইতিহাস" else "Attendance & History", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(TutionIcons.ArrowLeft, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            SoftCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { selectedDate = selectedDate.minusDays(1) }) { Icon(TutionIcons.ChevronLeft, "Previous day") }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(TutionIcons.CalendarCheck, contentDescription = null, tint = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(selectedDate.localizedFullLabel(bn), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }
                    IconButton(onClick = { selectedDate = selectedDate.plusDays(1) }) { Icon(TutionIcons.ChevronRight, "Next day") }
                }
            }
            if (batches.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TutionFilterChip(if (bn) "সব ব্যাচ" else "All Batches", selectedBatchId == null, { selectedBatchId = null })
                    batches.forEach { b ->
                        TutionFilterChip(b.name, selectedBatchId == b.id, { selectedBatchId = b.id })
                    }
                }
            }
            Text(
                text = if (bn) "উপস্থিতি পেমেন্ট থেকে সম্পূর্ণ আলাদা রাখা হয়।" else "Attendance is tracked independently and never alters tuition fees.",
                style = MaterialTheme.typography.labelSmall,
                color = c.mutedText,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (activeStudents.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            TutionIcons.CalendarCheck,
                            if (bn) "কোনো সক্রিয় শিক্ষার্থী নেই" else "No active students",
                            if (bn) "উপস্থিতি নিতে প্রথমে শিক্ষার্থী যোগ করুন।" else "Add active students to log attendance."
                        )
                    }
                } else {
                    items(activeStudents, key = { it.id }) { st ->
                        val currentStatus = todayMap[st.id]?.let { AttendanceStatus.fromKey(it.status) }
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    PersonAvatar(st.fullName, st.photoPath, size = 44.dp, seed = st.studentCode)
                                    Column {
                                        Text(st.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            listOf(st.classLevel, st.primarySubject).filter { it.isNotBlank() }.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.mutedText
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AttendanceStatus.entries.forEach { status ->
                                        val accent = when (status) {
                                            AttendanceStatus.PRESENT -> c.paid
                                            AttendanceStatus.ABSENT -> c.due
                                            AttendanceStatus.RESCHEDULED -> c.partial
                                            AttendanceStatus.CANCELLED -> c.upcoming
                                        }
                                        TutionFilterChip(
                                            label = status.label(bn),
                                            selected = currentStatus == status,
                                            accent = accent,
                                            onClick = { onMark(st.id, st.batchId, st.primarySubject.ifBlank { "General" }, dateIso, status) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}
