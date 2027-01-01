package com.tutionpay.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tutionpay.data.db.BatchEntity
import com.tutionpay.data.db.CategoryEntity
import com.tutionpay.data.db.StudentEntity
import com.tutionpay.domain.BatchTimeValue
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
import com.tutionpay.ui.components.GradientPrimaryButton
import com.tutionpay.ui.components.PersonAvatar
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.components.SquircleTopButton
import com.tutionpay.ui.components.StatusBadge
import com.tutionpay.ui.components.TutionDatePickerField
import com.tutionpay.ui.components.TutionFilterChip
import com.tutionpay.ui.components.TutionIcons
import com.tutionpay.ui.components.TutionOutlineButton
import com.tutionpay.ui.components.TutionTextField
import com.tutionpay.ui.components.TutionTimePickerField
import com.tutionpay.ui.strings.LocalTutionStrings
import com.tutionpay.ui.theme.TutionTheme

@Composable
fun StudentsDirectoryScreen(
    state: TutionUiState,
    onAddStudent: () -> Unit,
    onOpenStudent: (Long) -> Unit
) {
    val s = LocalTutionStrings.current
    val c = TutionTheme.colors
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
                shape = RoundedCornerShape(18.dp),
                containerColor = c.heroStart,
                contentColor = c.gold,
                modifier = Modifier.padding(bottom = 86.dp).testTag("fab_add_student")
            ) {
                Icon(TutionIcons.Plus, contentDescription = s.addStudent, modifier = Modifier.size(24.dp))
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
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(s.navStudents, style = MaterialTheme.typography.displayMedium.copy(fontSize = 26.sp, lineHeight = if (bn) 36.sp else 32.sp))
                    Text(
                        text = if (bn) "${LedgerDate.toBengaliDigits(filtered.size.toString())} জন শিক্ষার্থী" else "${filtered.size} students shown",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.mutedText
                    )
                }
                Box {
                    SquircleTopButton(
                        icon = TutionIcons.Sort,
                        contentDescription = "Sort",
                        onClick = { showSortMenu = true },
                        testTag = "students_sort_button"
                    )
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        DropdownMenuItem(text = { Text(if (bn) "নাম (ক-হ)" else "Name (A–Z)") }, onClick = { sort = StudentSortOption.NAME_ASC; showSortMenu = false })
                        DropdownMenuItem(text = { Text(if (bn) "নতুন ভর্তি" else "Newest Admission") }, onClick = { sort = StudentSortOption.ADMISSION_NEWEST; showSortMenu = false })
                        DropdownMenuItem(text = { Text(if (bn) "বেশি ফি" else "Highest Monthly Fee") }, onClick = { sort = StudentSortOption.FEE_HIGH; showSortMenu = false })
                        DropdownMenuItem(text = { Text(if (bn) "বকেয়া আগে" else "Highest Due First") }, onClick = { sort = StudentSortOption.STATUS_DUE_FIRST; showSortMenu = false })
                    }
                }
            }

            TutionTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = s.searchHint,
                leadingIcon = TutionIcons.Search,
                trailingContent = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(TutionIcons.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("students_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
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
                    TutionFilterChip(
                        label = label,
                        selected = filter == opt,
                        onClick = { filter = opt }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 124.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = TutionIcons.Students,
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
    val c = TutionTheme.colors
    SoftCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            PersonAvatar(name = st.fullName, photoPath = st.photoPath, size = 56.dp, seed = st.studentCode)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                    Spacer(Modifier.width(8.dp))
                    StatusBadge(snap.status, bn)
                }
                Text(
                    listOf(st.studentCode, st.classLevel, st.primarySubject).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.mutedText,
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
                            Icon(TutionIcons.Phone, contentDescription = null, modifier = Modifier.size(13.dp), tint = c.mutedText)
                            Spacer(Modifier.width(5.dp))
                            Text(PhoneUtils.formatLocalOrDisplay(st.phone), style = MaterialTheme.typography.labelSmall, color = c.mutedText)
                        }
                    }
                    Text(
                        "${formatCurrency(st.monthlyFee, currency, bn)}/${if (bn) "মাস" else "mo"}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary,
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
    val c = TutionTheme.colors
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
    val existingTimeParts = remember(existing?.batchTimeSnapshot) {
        val raw = existing?.batchTimeSnapshot.orEmpty()
        val parts = raw.split(Regex("""\s*[–—-]\s*""")).filter { it.isNotBlank() }
        val s = parts.getOrNull(0)?.let { BatchTimeValue.parse(it)?.formatCanonicalEn() }.orEmpty()
        val e = parts.getOrNull(1)?.let { BatchTimeValue.parse(it)?.formatCanonicalEn() }.orEmpty()
        s to e
    }
    var batchStartTime by remember(existing) { mutableStateOf(existingTimeParts.first) }
    var batchEndTime by remember(existing) { mutableStateOf(existingTimeParts.second) }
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
    var nameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var guardianPhoneError by remember { mutableStateOf<String?>(null) }
    var feeError by remember { mutableStateOf<String?>(null) }
    var dueDayError by remember { mutableStateOf<String?>(null) }
    var timeError by remember { mutableStateOf<String?>(null) }

    val classOptions = categories.filter { it.type == CategoryType.CLASS_LEVEL.key }.map { it.name }
    val groupOptions = categories.filter { it.type == CategoryType.ACADEMIC_GROUP.key }.map { it.name }
    val subjectOptions = categories.filter { it.type == CategoryType.SUBJECT.key }.map { it.name }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickPhoto(uri, "student") { saved -> photoPath = saved }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (existing == null) (if (bn) "নতুন শিক্ষার্থী" else "Add Student")
                        else (if (bn) "শিক্ষার্থী সম্পাদনা" else "Edit Student"),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(TutionIcons.ArrowLeft, contentDescription = "Back") }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Photo Card
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PersonAvatar(name = fullName.ifBlank { "ST" }, photoPath = photoPath, size = 72.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Text(
                            if (bn) "শিক্ষার্থীর ছবি" else "Student Portrait",
                            style = MaterialTheme.typography.titleSmall
                        )
                        TutionOutlineButton(
                            text = if (bn) "ছবি নির্বাচন করুন" else "Choose Photo",
                            leadingIcon = TutionIcons.Camera,
                            height = 46.dp,
                            onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                        )
                    }
                }
            }

            errorMsg?.let {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.dueSoft)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(it, color = c.due, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }
            }

            // Personal Details Group
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FormSectionHeading(if (bn) "ব্যক্তিগত তথ্য" else "Personal Details")
                    TutionTextField(
                        fullName, { fullName = it; nameError = null; errorMsg = null },
                        label = if (bn) "পূর্ণ নাম *" else "Full Name *",
                        leadingIcon = TutionIcons.User,
                        errorText = nameError,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth().testTag("student_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TutionTextField(
                            phone, { phone = it; phoneError = null; errorMsg = null },
                            label = if (bn) "ফোন (+880)" else "Phone (+880)",
                            errorText = phoneError,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                            modifier = Modifier.weight(1f)
                        )
                        TutionTextField(
                            guardianPhone, { guardianPhone = it; guardianPhoneError = null; errorMsg = null },
                            label = if (bn) "অভিভাবক" else "Guardian",
                            errorText = guardianPhoneError,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TutionDatePickerField(
                            label = if (bn) "জন্ম তারিখ" else "Date of Birth",
                            isoDate = dobIso,
                            bn = bn,
                            onDatePicked = { dobIso = it },
                            modifier = Modifier.weight(1f),
                            testTag = "student_dob_picker"
                        )
                        TutionTextField(
                            gender, { gender = it },
                            label = if (bn) "লিঙ্গ" else "Gender",
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    TutionTextField(institution, { institution = it }, label = if (bn) "স্কুল / কলেজ" else "School / College", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next), modifier = Modifier.fillMaxWidth())
                    TutionTextField(address, { address = it }, label = if (bn) "ঠিকানা" else "Address", keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), modifier = Modifier.fillMaxWidth())
                }
            }

            // Academic & Batch Group
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FormSectionHeading(if (bn) "একাডেমিক ও ব্যাচ তথ্য" else "Academic & Batch Details")
                    if (classOptions.isNotEmpty()) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            classOptions.forEach { cName ->
                                TutionFilterChip(cName, classLevel == cName, { classLevel = cName })
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TutionTextField(classLevel, { classLevel = it }, label = if (bn) "শ্রেণি" else "Class", modifier = Modifier.weight(1f))
                        TutionTextField(section, { section = it }, label = if (bn) "সেকশন" else "Section", modifier = Modifier.weight(1f))
                    }
                    if (groupOptions.isNotEmpty()) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            groupOptions.forEach { gName ->
                                TutionFilterChip(gName, group == gName, { group = gName })
                            }
                        }
                    }
                    if (subjectOptions.isNotEmpty()) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            subjectOptions.forEach { subj ->
                                TutionFilterChip(subj, primarySubject == subj, { primarySubject = subj })
                            }
                        }
                    }
                    TutionTextField(primarySubject, { primarySubject = it }, label = if (bn) "প্রধান বিষয়" else "Primary Subject", modifier = Modifier.fillMaxWidth())
                    TutionTextField(extraSubjects, { extraSubjects = it }, label = if (bn) "অতিরিক্ত বিষয়" else "Additional Subjects", modifier = Modifier.fillMaxWidth())

                    if (batches.isNotEmpty()) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            batches.forEach { b ->
                                TutionFilterChip(
                                    label = b.name,
                                    selected = selectedBatchId == b.id,
                                    onClick = {
                                        selectedBatchId = b.id
                                        batchName = b.name
                                        batchStartTime = BatchTimeValue.normalize(b.startTime)
                                        batchEndTime = BatchTimeValue.normalize(b.endTime)
                                        batchSchedule = b.scheduleText
                                        timeError = null
                                    }
                                )
                            }
                        }
                    }
                    TutionTextField(batchName, { batchName = it }, label = if (bn) "ব্যাচ নাম" else "Batch Name", leadingIcon = TutionIcons.GraduationCap, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next), modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TutionTimePickerField(
                            label = if (bn) "শুরুর সময়" else "Start Time",
                            value = batchStartTime,
                            bn = bn,
                            placeholder = if (bn) "যেমন: ৫:০০ PM" else "e.g. 5:00 PM",
                            onTimePicked = { batchStartTime = it.formatCanonicalEn(); timeError = null },
                            modifier = Modifier.weight(1f),
                            testTag = "student_batch_start_time"
                        )
                        TutionTimePickerField(
                            label = if (bn) "শেষের সময়" else "End Time",
                            value = batchEndTime,
                            bn = bn,
                            placeholder = if (bn) "যেমন: ৭:০০ PM" else "e.g. 7:00 PM",
                            onTimePicked = { batchEndTime = it.formatCanonicalEn(); timeError = null },
                            errorText = timeError,
                            modifier = Modifier.weight(1f),
                            testTag = "student_batch_end_time"
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TutionTextField(batchSchedule, { batchSchedule = it }, label = if (bn) "সময়সূচি" else "Schedule Days", keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), modifier = Modifier.weight(1f))
                        TutionTextField(sessionYear, { sessionYear = it.filter(Char::isDigit).take(4) }, label = if (bn) "সেশন" else "Session", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next), modifier = Modifier.weight(1f))
                    }
                }
            }

            // Tuition Fee Group
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FormSectionHeading(if (bn) "ভর্তি ও টিউশন ফি" else "Admission & Tuition Fee")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TutionDatePickerField(
                            label = if (bn) "ভর্তির তারিখ" else "Admit Date",
                            isoDate = admissionDateIso,
                            bn = bn,
                            onDatePicked = { admissionDateIso = it },
                            modifier = Modifier.weight(1f),
                            testTag = "student_admit_date_picker"
                        )
                        TutionTextField(admissionFee, { admissionFee = it.filter(Char::isDigit) }, label = if (bn) "ভর্তি ফি (৳)" else "Admission Fee", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TutionTextField(
                            monthlyFee, { monthlyFee = it.filter(Char::isDigit); feeError = null; errorMsg = null },
                            label = if (bn) "মাসিক ফি (৳) *" else "Monthly Fee *",
                            errorText = feeError,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                            modifier = Modifier.weight(1f).testTag("student_fee_input")
                        )
                        TutionTextField(
                            dueDay, { dueDay = it.filter(Char::isDigit).take(2); dueDayError = null; errorMsg = null },
                            label = if (bn) "বকেয়া দিন (1-28)" else "Due Day (1-28)",
                            errorText = dueDayError,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.entries.forEach { pm ->
                            TutionFilterChip(pm.label(bn), preferredMethod == pm.key, { preferredMethod = pm.key })
                        }
                    }
                    if (existing == null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(if (bn) "প্রথম পেমেন্ট এখনই নিবন্ধন করুন" else "Record initial tuition payment now", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Switch(checked = recordInitialNow, onCheckedChange = { recordInitialNow = it })
                        }
                        if (recordInitialNow) {
                            TutionTextField(initialPaid, { initialPaid = it.filter(Char::isDigit) }, label = if (bn) "জমাকৃত পরিমাণ (৳)" else "Initial Amount Paid", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                        }
                    }
                    TutionTextField(notes, { notes = it }, label = if (bn) "নোট" else "Notes", singleLine = false, maxLines = 3, modifier = Modifier.fillMaxWidth())
                }
            }

            GradientPrimaryButton(
                text = if (bn) "সংরক্ষণ করুন" else "Save Student",
                leadingIcon = TutionIcons.CheckCircle,
                onClick = {
                    var hasError = false
                    if (fullName.trim().isEmpty()) {
                        nameError = if (bn) "শিক্ষার্থীর নাম আবশ্যক।" else "Student full name is required."
                        hasError = true
                    }
                    val phoneDigits = phone.filter(Char::isDigit)
                    if (phoneDigits.length > 3 && !PhoneUtils.isValid(phone)) {
                        phoneError = if (bn) "সঠিক মোবাইল নম্বর দিন।" else "Enter a valid phone number."
                        hasError = true
                    }
                    val guardianDigits = guardianPhone.filter(Char::isDigit)
                    if (guardianDigits.length > 3 && !PhoneUtils.isValid(guardianPhone)) {
                        guardianPhoneError = if (bn) "সঠিক অভিভাবক নম্বর দিন।" else "Enter a valid guardian number."
                        hasError = true
                    }
                    val feeVal = monthlyFee.toLongOrNull() ?: 0L
                    if (monthlyFee.isNotBlank() && feeVal <= 0L) {
                        feeError = if (bn) "০ এর চেয়ে বেশি ফি লিখুন।" else "Enter a fee above 0."
                        hasError = true
                    }
                    val dueDayParsed = dueDay.toIntOrNull()
                    if (dueDay.isNotBlank() && (dueDayParsed == null || dueDayParsed !in 1..28)) {
                        dueDayError = if (bn) "১–২৮ এর মধ্যে দিন লিখুন।" else "Must be between 1 and 28."
                        hasError = true
                    }
                    val sVal = BatchTimeValue.parse(batchStartTime)
                    val eVal = BatchTimeValue.parse(batchEndTime)
                    if (sVal != null && eVal != null && eVal.totalMinutes <= sVal.totalMinutes) {
                        timeError = if (bn) "শেষের সময় শুরুর পরে হতে হবে।" else "End time must be after start time."
                        hasError = true
                    }
                    if (hasError) {
                        errorMsg = if (bn) "অনুগ্রহ করে চিহ্নিত তথ্যগুলো ঠিক করুন।" else "Please fix the highlighted fields above."
                        return@GradientPrimaryButton
                    }
                    val combinedBatchTime = BatchTimeValue.formatRange(batchStartTime, batchEndTime, bengali = false)
                    val entity = StudentEntity(
                        id = existing?.id ?: 0L,
                        studentCode = existing?.studentCode.orEmpty(),
                        fullName = fullName.trim(),
                        photoPath = photoPath,
                        phone = if (phoneDigits.length > 3) PhoneUtils.normalize(phone) else "",
                        guardianPhone = if (guardianDigits.length > 3) PhoneUtils.normalize(guardianPhone) else "",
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
                        batchTimeSnapshot = combinedBatchTime,
                        batchScheduleSnapshot = batchSchedule.trim(),
                        sessionYear = sessionYear.trim(),
                        admissionDateIso = admissionDateIso.trim().ifBlank { today.numericLabel() },
                        lifecycleStatus = existing?.lifecycleStatus ?: StudentLifecycleStatus.ACTIVE.key,
                        admissionFee = admissionFee.toLongOrNull() ?: 0L,
                        initialFeePaid = initialPaid.toLongOrNull() ?: 0L,
                        monthlyFee = feeVal,
                        dueDayOfMonth = (dueDayParsed ?: 5).coerceIn(1, 28),
                        preferredMethod = preferredMethod
                    )
                    onSave(entity, existing == null && recordInitialNow)
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "student_save_button"
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun FormSectionHeading(title: String) {
    val c = TutionTheme.colors
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = if (c.isDark) c.emeraldAccent else MaterialTheme.colorScheme.primary
    )
}
