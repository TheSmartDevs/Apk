package com.tutionpay.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tutionpay.data.db.BatchEntity
import com.tutionpay.data.db.CategoryEntity
import com.tutionpay.data.db.StudentEntity
import com.tutionpay.domain.CategoryType
import com.tutionpay.domain.LedgerDate
import com.tutionpay.domain.PaymentMethod
import com.tutionpay.domain.PaymentStatus
import com.tutionpay.domain.PhoneUtils
import com.tutionpay.domain.StudentFilterOption
import com.tutionpay.domain.StudentLifecycleStatus
import com.tutionpay.domain.StudentMonthlySnapshot
import com.tutionpay.domain.StudentSortOption
import com.tutionpay.domain.formatCurrency
import com.tutionpay.ui.TutionUiState
import com.tutionpay.ui.components.EmptyStatePanel
import com.tutionpay.ui.components.PersonAvatar
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.components.StatusBadge
import com.tutionpay.ui.strings.LocalTutionStrings
import com.tutionpay.ui.theme.TutionTheme

@Composable
fun StudentsDirectoryScreen(
    state: TutionUiState,
    onAddStudent: () -> Unit,
    onOpenStudent: (Long) -> Unit
) {
    val s = LocalTutionStrings.current
    val bn = s.isBengali
    val cur = state.preferences.currencySymbol
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(StudentFilterOption.ALL) }
    var sort by remember { mutableStateOf(StudentSortOption.NAME_ASC) }
    var showSortMenu by remember { mutableStateOf(false) }

    val filtered = remember(state.snapshots, query, filter, sort) {
        state.snapshots.filter { snap ->
            val st = snap.student
            val lifecycle = StudentLifecycleStatus.fromKey(st.lifecycleStatus)
            val matchesFilter = when (filter) {
                StudentFilterOption.ALL -> lifecycle != StudentLifecycleStatus.ARCHIVED
                StudentFilterOption.ACTIVE -> lifecycle == StudentLifecycleStatus.ACTIVE
                StudentFilterOption.PAID -> snap.status.isPaidGroup
                StudentFilterOption.PARTIAL -> snap.status == PaymentStatus.PARTIAL
                StudentFilterOption.DUE -> snap.status == PaymentStatus.UNPAID
                StudentFilterOption.OVERDUE -> snap.status == PaymentStatus.OVERDUE
                StudentFilterOption.UPCOMING -> snap.status == PaymentStatus.UPCOMING
                StudentFilterOption.INACTIVE -> lifecycle == StudentLifecycleStatus.INACTIVE
                StudentFilterOption.ARCHIVED -> lifecycle == StudentLifecycleStatus.ARCHIVED
            }
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                st.fullName.lowercase().contains(q) ||
                st.studentCode.lowercase().contains(q) ||
                st.phone.lowercase().contains(q) ||
                st.classLevel.lowercase().contains(q) ||
                st.primarySubject.lowercase().contains(q) ||
                st.batchNameSnapshot.lowercase().contains(q)
            matchesFilter && matchesQuery
        }.let { list ->
            when (sort) {
                StudentSortOption.NAME_ASC -> list.sortedBy { it.student.fullName.lowercase() }
                StudentSortOption.ADMISSION_NEWEST -> list.sortedByDescending { it.student.admissionDateIso }
                StudentSortOption.FEE_HIGH -> list.sortedByDescending { it.student.monthlyFee }
                StudentSortOption.STATUS_DUE_FIRST -> list.sortedByDescending { it.balanceDue }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddStudent,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(bottom = 84.dp).testTag("fab_add_student")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = s.addStudent)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(s.navStudents, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = if (bn) "${LedgerDate.toBengaliDigits(filtered.size.toString())} জন শিক্ষার্থী" else "${filtered.size} students shown",
                        style = MaterialTheme.typography.labelSmall,
                        color = TutionTheme.colors.subtleText
                    )
                }
                Row {
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(Icons.Rounded.Sort, contentDescription = "Sort")
                    }
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        DropdownMenuItem(text = { Text(if (bn) "নাম (ক-হ)" else "Name (A–Z)") }, onClick = { sort = StudentSortOption.NAME_ASC; showSortMenu = false })
                        DropdownMenuItem(text = { Text(if (bn) "নতুন ভর্তি" else "Newest Admission") }, onClick = { sort = StudentSortOption.ADMISSION_NEWEST; showSortMenu = false })
                        DropdownMenuItem(text = { Text(if (bn) "বেশি ফি" else "Highest Monthly Fee") }, onClick = { sort = StudentSortOption.FEE_HIGH; showSortMenu = false })
                        DropdownMenuItem(text = { Text(if (bn) "বকেয়া আগে" else "Highest Due First") }, onClick = { sort = StudentSortOption.STATUS_DUE_FIRST; showSortMenu = false })
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(s.searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, contentDescription = "Clear") }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("students_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val options = listOf(
                    StudentFilterOption.ALL to (if (bn) "সব" else "All"),
                    StudentFilterOption.PAID to s.paid,
                    StudentFilterOption.PARTIAL to s.partial,
                    StudentFilterOption.DUE to s.due,
                    StudentFilterOption.OVERDUE to s.overdue,
                    StudentFilterOption.ACTIVE to s.active,
                    StudentFilterOption.INACTIVE to s.inactive,
                    StudentFilterOption.ARCHIVED to (if (bn) "আর্কাইভ" else "Archived")
                )
                options.forEach { (opt, label) ->
                    FilterChip(
                        selected = filter == opt,
                        onClick = { filter = opt },
                        label = { Text(label) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Group,
                            title = if (state.students.isEmpty()) s.noStudentsYet else if (bn) "কোনো ফলাফল নেই" else "No matching students",
                            subtitle = if (bn) "নতুন শিক্ষার্থী যোগ করতে নিচের বোতামে ট্যাপ করুন।" else "Tap Add Student to create a full academic and fee profile.",
                            actionLabel = s.addStudent,
                            onAction = onAddStudent
                        )
                    }
                } else {
                    items(filtered, key = { it.student.id }) { snap ->
                        StudentDirectoryCard(snap, cur, bn) { onOpenStudent(snap.student.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentDirectoryCard(
    snap: StudentMonthlySnapshot,
    currency: String,
    bn: Boolean,
    onClick: () -> Unit
) {
    val st = snap.student
    SoftCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PersonAvatar(name = st.fullName, photoPath = st.photoPath, size = 54.dp, seed = st.studentCode)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        st.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    StatusBadge(snap.status, bn)
                }
                Text(
                    listOf(st.studentCode, st.classLevel, st.primarySubject).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = TutionTheme.colors.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (st.phone.isNotBlank()) {
                            Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(13.dp), tint = TutionTheme.colors.subtleText)
                            Spacer(Modifier.width(4.dp))
                            Text(PhoneUtils.formatLocalOrDisplay(st.phone), style = MaterialTheme.typography.labelSmall, color = TutionTheme.colors.subtleText)
                        }
                    }
                    Text(
                        "${formatCurrency(st.monthlyFee, currency, bn)}/${if (bn) "মাস" else "mo"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentFormScreen(
    existing: StudentEntity?,
    categories: List<CategoryEntity>,
    batches: List<BatchEntity>,
    bn: Boolean,
    onPickPhoto: (android.net.Uri, String, (String) -> Unit) -> Unit,
    onBack: () -> Unit,
    onSave: (StudentEntity, Boolean) -> Unit
) {
    val today = LedgerDate.today()
    var fullName by remember(existing) { mutableStateOf(existing?.fullName.orEmpty()) }
    var photoPath by remember(existing) { mutableStateOf(existing?.photoPath.orEmpty()) }
    var phone by remember(existing) { mutableStateOf(existing?.phone ?: "+880 ") }
    var guardianPhone by remember(existing) { mutableStateOf(existing?.guardianPhone.orEmpty()) }
    var dobIso by remember(existing) { mutableStateOf(existing?.dateOfBirthIso.orEmpty()) }
    var gender by remember(existing) { mutableStateOf(existing?.gender.orEmpty()) }
    var institution by remember(existing) { mutableStateOf(existing?.institution.orEmpty()) }
    var address by remember(existing) { mutableStateOf(existing?.address.orEmpty()) }
    var classLevel by remember(existing) { mutableStateOf(existing?.classLevel.orEmpty()) }
    var section by remember(existing) { mutableStateOf(existing?.section.orEmpty()) }
    var group by remember(existing) { mutableStateOf(existing?.academicGroup.orEmpty()) }
    var primarySubject by remember(existing) { mutableStateOf(existing?.primarySubject.orEmpty()) }
    var extraSubjects by remember(existing) { mutableStateOf(existing?.additionalSubjects.orEmpty()) }
    var selectedBatchId by remember(existing) { mutableStateOf(existing?.batchId) }
    var batchName by remember(existing) { mutableStateOf(existing?.batchNameSnapshot.orEmpty()) }
    var batchTime by remember(existing) { mutableStateOf(existing?.batchTimeSnapshot.orEmpty()) }
    var batchSchedule by remember(existing) { mutableStateOf(existing?.batchScheduleSnapshot.orEmpty()) }
    var sessionYear by remember(existing) { mutableStateOf(existing?.sessionYear ?: today.year.toString()) }
    var admissionDateIso by remember(existing) { mutableStateOf(existing?.admissionDateIso ?: today.numericLabel()) }
    var admissionFee by remember(existing) { mutableStateOf(existing?.admissionFee?.takeIf { it > 0 }?.toString().orEmpty()) }
    var monthlyFee by remember(existing) { mutableStateOf(existing?.monthlyFee?.takeIf { it > 0 }?.toString().orEmpty()) }
    var initialPaid by remember(existing) { mutableStateOf("") }
    var recordInitialNow by remember { mutableStateOf(false) }
    var dueDay by remember(existing) { mutableStateOf((existing?.dueDayOfMonth ?: 5).toString()) }
    var preferredMethod by remember(existing) { mutableStateOf(existing?.preferredMethod ?: PaymentMethod.CASH.key) }
    var notes by remember(existing) { mutableStateOf(existing?.personalNotes.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val classOptions = categories.filter { it.type == CategoryType.CLASS_LEVEL.key }.map { it.name }
    val groupOptions = categories.filter { it.type == CategoryType.ACADEMIC_GROUP.key }.map { it.name }
    val subjectOptions = categories.filter { it.type == CategoryType.SUBJECT.key }.map { it.name }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickPhoto(uri, "student") { saved -> photoPath = saved }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) (if (bn) "নতুন শিক্ষার্থী" else "Add Student") else (if (bn) "শিক্ষার্থী সম্পাদনা" else "Edit Student")) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                PersonAvatar(name = fullName.ifBlank { "ST" }, photoPath = photoPath, size = 68.dp)
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (bn) "শিক্ষার্থীর ছবি" else "Student Photo")
                }
            }

            errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold) }

            Text(if (bn) "ব্যক্তিগত তথ্য" else "Personal Details", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(fullName, { fullName = it; errorMsg = null }, label = { Text(if (bn) "পূর্ণ নাম *" else "Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("student_name_input"))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(phone, { phone = it }, label = { Text(if (bn) "ফোন (+880)" else "Phone (+880)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(guardianPhone, { guardianPhone = it }, label = { Text(if (bn) "অভিভাবকের ফোন" else "Guardian Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(dobIso, { dobIso = it }, label = { Text(if (bn) "জন্ম তারিখ (YYYY-MM-DD)" else "DOB (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(gender, { gender = it }, label = { Text(if (bn) "লিঙ্গ" else "Gender") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(institution, { institution = it }, label = { Text(if (bn) "স্কুল / কলেজ" else "School / College") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(address, { address = it }, label = { Text(if (bn) "ঠিকানা" else "Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Text(if (bn) "একাডেমিক ও ব্যাচ তথ্য" else "Academic & Batch Details", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            if (classOptions.isNotEmpty()) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    classOptions.forEach { cName ->
                        FilterChip(selected = classLevel == cName, onClick = { classLevel = cName }, label = { Text(cName) })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(classLevel, { classLevel = it }, label = { Text(if (bn) "শ্রেণি" else "Class") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(section, { section = it }, label = { Text(if (bn) "সেকশন" else "Section") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            if (groupOptions.isNotEmpty()) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    groupOptions.forEach { gName ->
                        FilterChip(selected = group == gName, onClick = { group = gName }, label = { Text(gName) })
                    }
                }
            }
            if (subjectOptions.isNotEmpty()) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjectOptions.forEach { subj ->
                        FilterChip(selected = primarySubject == subj, onClick = { primarySubject = subj }, label = { Text(subj) })
                    }
                }
            }
            OutlinedTextField(primarySubject, { primarySubject = it }, label = { Text(if (bn) "প্রধান বিষয়" else "Primary Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(extraSubjects, { extraSubjects = it }, label = { Text(if (bn) "অতিরিক্ত বিষয়" else "Additional Subjects") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            if (batches.isNotEmpty()) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    batches.forEach { b ->
                        FilterChip(
                            selected = selectedBatchId == b.id,
                            onClick = {
                                selectedBatchId = b.id
                                batchName = b.name
                                batchTime = listOf(b.startTime, b.endTime).filter { it.isNotBlank() }.joinToString(" – ")
                                batchSchedule = b.scheduleText
                            },
                            label = { Text(b.name) }
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(batchName, { batchName = it }, label = { Text(if (bn) "ব্যাচ নাম" else "Batch Name") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(batchTime, { batchTime = it }, label = { Text(if (bn) "ব্যাচ সময়" else "Batch Time") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(batchSchedule, { batchSchedule = it }, label = { Text(if (bn) "সময়সূচি" else "Schedule Days") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(sessionYear, { sessionYear = it }, label = { Text(if (bn) "সেশন" else "Session") }, singleLine = true, modifier = Modifier.weight(1f))
            }

            Text(if (bn) "ভর্তি ও টিউশন ফি" else "Admission & Tuition Fee", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(admissionDateIso, { admissionDateIso = it }, label = { Text(if (bn) "ভর্তির তারিখ" else "Admit Date (ISO)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(admissionFee, { admissionFee = it.filter(Char::isDigit) }, label = { Text(if (bn) "ভর্তি ফি (৳)" else "Admission Fee") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(monthlyFee, { monthlyFee = it.filter(Char::isDigit) }, label = { Text(if (bn) "মাসিক ফি (৳) *" else "Monthly Fee *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f).testTag("student_fee_input"))
                OutlinedTextField(dueDay, { dueDay = it.filter(Char::isDigit) }, label = { Text(if (bn) "বকেয়া দিন (1-28)" else "Due Day (1-28)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
            }

            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PaymentMethod.entries.forEach { pm ->
                    FilterChip(selected = preferredMethod == pm.key, onClick = { preferredMethod = pm.key }, label = { Text(pm.label(bn)) })
                }
            }

            if (existing == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (bn) "প্রথম পেমেন্ট এখনই নিবন্ধন করুন" else "Record initial tuition payment now", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = recordInitialNow, onCheckedChange = { recordInitialNow = it })
                }
                if (recordInitialNow) {
                    OutlinedTextField(initialPaid, { initialPaid = it.filter(Char::isDigit) }, label = { Text(if (bn) "জমাকৃত পরিমাণ (৳)" else "Initial Amount Paid") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }

            OutlinedTextField(notes, { notes = it }, label = { Text(if (bn) "নোট" else "Notes") }, maxLines = 3, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    if (fullName.trim().isEmpty()) {
                        errorMsg = if (bn) "শিক্ষার্থীর নাম আবশ্যক।" else "Student full name is required."
                        return@Button
                    }
                    val feeVal = monthlyFee.toLongOrNull() ?: 0L
                    val entity = StudentEntity(
                        id = existing?.id ?: 0L,
                        studentCode = existing?.studentCode.orEmpty(),
                        fullName = fullName.trim(),
                        photoPath = photoPath,
                        phone = if (phone.filter { it.isDigit() }.length > 3) PhoneUtils.normalize(phone) else "",
                        guardianPhone = if (guardianPhone.filter { it.isDigit() }.length > 3) PhoneUtils.normalize(guardianPhone) else "",
                        dateOfBirthIso = dobIso.trim(),
                        gender = gender.trim(),
                        institution = institution.trim(),
                        address = address.trim(),
                        personalNotes = notes.trim(),
                        classLevel = classLevel.trim(),
                        section = section.trim(),
                        academicGroup = group.trim(),
                        primarySubject = primarySubject.trim(),
                        additionalSubjects = extraSubjects.trim(),
                        batchId = selectedBatchId,
                        batchNameSnapshot = batchName.trim(),
                        batchTimeSnapshot = batchTime.trim(),
                        batchScheduleSnapshot = batchSchedule.trim(),
                        sessionYear = sessionYear.trim(),
                        admissionDateIso = admissionDateIso.trim().ifBlank { today.numericLabel() },
                        lifecycleStatus = existing?.lifecycleStatus ?: StudentLifecycleStatus.ACTIVE.key,
                        admissionFee = admissionFee.toLongOrNull() ?: 0L,
                        initialFeePaid = initialPaid.toLongOrNull() ?: 0L,
                        monthlyFee = feeVal,
                        dueDayOfMonth = (dueDay.toIntOrNull() ?: 5).coerceIn(1, 28),
                        preferredMethod = preferredMethod
                    )
                    onSave(entity, existing == null && recordInitialNow)
                },
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("student_save_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(if (bn) "সংরক্ষণ করুন" else "Save Student", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}
