package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.AvatarPaletteHexes
import com.example.domain.DesignationPresets
import com.example.domain.LedgerDate
import com.example.domain.SalaryMethod
import com.example.domain.ScheduleType
import com.example.domain.Teacher
import com.example.ui.components.TeacherAvatar
import com.example.ui.components.parseColorHex
import com.example.ui.theme.LedgerTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TeacherFormScreen(
    existingTeacher: Teacher?,
    defaultRequiredDays: Int,
    currencySymbol: String,
    onPickPhoto: (android.net.Uri, (String?) -> Unit) -> Unit,
    onSave: (Teacher) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember(existingTeacher) { mutableStateOf(existingTeacher?.name ?: "") }
    var designation by remember(existingTeacher) { mutableStateOf(existingTeacher?.designation ?: "Sir") }
    val subjects = remember(existingTeacher) {
        mutableStateListOf<String>().apply {
            addAll(existingTeacher?.subjects ?: emptyList())
        }
    }
    var subjectDraft by remember { mutableStateOf("") }
    var avatarColorHex by remember(existingTeacher) {
        mutableStateOf(existingTeacher?.avatarColorHex ?: AvatarPaletteHexes.first())
    }
    var avatarPath by remember(existingTeacher) { mutableStateOf(existingTeacher?.avatarPath) }
    var phone by remember(existingTeacher) { mutableStateOf(existingTeacher?.phone ?: "") }
    var notes by remember(existingTeacher) { mutableStateOf(existingTeacher?.notes ?: "") }
    var salaryMethod by remember(existingTeacher) {
        mutableStateOf(existingTeacher?.salaryMethod ?: SalaryMethod.CUSTOM_DAYS)
    }
    var requiredDaysText by remember(existingTeacher) {
        mutableStateOf((existingTeacher?.requiredDaysPerCycle ?: defaultRequiredDays).toString())
    }
    var salaryAmountText by remember(existingTeacher) {
        val v = existingTeacher?.salaryPerCycle
        mutableStateOf(
            when {
                v == null || v == 0.0 -> ""
                v % 1.0 == 0.0 -> v.toInt().toString()
                else -> v.toString()
            }
        )
    }
    var scheduleType by remember(existingTeacher) {
        mutableStateOf(existingTeacher?.scheduleType ?: ScheduleType.SPECIFIC_WEEKDAYS)
    }
    var selectedWeekdays by remember(existingTeacher) {
        mutableStateOf(existingTeacher?.scheduleWeekdays ?: setOf(1, 3, 5))
    }
    var preferredTime by remember(existingTeacher) {
        mutableStateOf(existingTeacher?.preferredTime ?: "")
    }
    var openingCarryText by remember(existingTeacher) {
        val v = existingTeacher?.openingCarryForwardDays ?: 0.0
        mutableStateOf(if (v == 0.0) "" else if (v % 1.0 == 0.0) v.toInt().toString() else v.toString())
    }
    var openingDueText by remember(existingTeacher) {
        val v = existingTeacher?.openingBalanceDue ?: 0.0
        mutableStateOf(if (v == 0.0) "" else if (v % 1.0 == 0.0) v.toInt().toString() else v.toString())
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickPhoto(uri) { copiedPath ->
                if (copiedPath != null) avatarPath = copiedPath
            }
        }
    }

    val previewTeacher = Teacher(
        id = existingTeacher?.id ?: 0L,
        name = name.ifBlank { "Tutor" },
        designation = designation,
        avatarColorHex = avatarColorHex,
        avatarPath = avatarPath
    )

    val canSave = name.trim().isNotEmpty() && (salaryAmountText.isEmpty() || (salaryAmountText.toDoubleOrNull() ?: -1.0) >= 0.0)

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text(if (existingTeacher == null) "Add New Tutor" else "Edit Tutor") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Avatar & Identity Card
            item {
                FormCard("Identity & Avatar") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        TeacherAvatar(teacher = previewTeacher, size = 68.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (avatarPath == null) "Upload Photo" else "Change Photo")
                            }
                            if (avatarPath != null) {
                                Text(
                                    text = "Remove photo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.clickable { avatarPath = null }
                                )
                            }
                        }
                    }

                    Text("Avatar Accent Color", style = MaterialTheme.typography.labelMedium, color = LedgerTheme.colors.mutedText)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AvatarPaletteHexes.forEach { hex ->
                            val selected = avatarColorHex == hex
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(parseColorHex(hex))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { avatarColorHex = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Tutor Name *") },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("teacher_name_input")
                    )

                    Text("Designation", style = MaterialTheme.typography.labelMedium, color = LedgerTheme.colors.mutedText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        DesignationPresets.forEach { preset ->
                            FilterChip(
                                selected = designation == preset,
                                onClick = { designation = preset },
                                label = { Text(preset) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = designation,
                        onValueChange = { designation = it },
                        label = { Text("Custom Designation (Sir, Madam, Prof., etc.)") },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Subjects Card
            item {
                FormCard("Subjects Taught") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = subjectDraft,
                            onValueChange = { subjectDraft = it },
                            label = { Text("Add subject (e.g., Physics)") },
                            singleLine = true,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val trimmed = subjectDraft.trim()
                                if (trimmed.isNotEmpty() && subjects.none { it.equals(trimmed, ignoreCase = true) }) {
                                    subjects.add(trimmed)
                                    subjectDraft = ""
                                }
                            },
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.height(54.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add subject")
                        }
                    }
                    if (subjects.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            subjects.forEach { subj ->
                                InputChip(
                                    selected = true,
                                    onClick = { subjects.remove(subj) },
                                    label = { Text(subj) },
                                    trailingIcon = {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove $subj", modifier = Modifier.size(16.dp))
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Salary Rules Card
            item {
                FormCard("Salary Calculation Settings") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SalaryMethod.entries.forEach { method ->
                            FilterChip(
                                selected = salaryMethod == method,
                                onClick = {
                                    salaryMethod = method
                                    when (method) {
                                        SalaryMethod.FIXED_DAYS -> requiredDaysText = "30"
                                        SalaryMethod.CUSTOM_DAYS -> if (requiredDaysText == "1" || requiredDaysText == "30") requiredDaysText = "12"
                                        SalaryMethod.PER_CLASS -> requiredDaysText = "1"
                                    }
                                },
                                label = { Text(method.label) }
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (salaryMethod != SalaryMethod.PER_CLASS) {
                            OutlinedTextField(
                                value = requiredDaysText,
                                onValueChange = { if (it.all { c -> c.isDigit() }) requiredDaysText = it },
                                label = { Text("Days / Cycle") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = salaryAmountText,
                            onValueChange = { raw ->
                                if (raw.isEmpty() || raw.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                    salaryAmountText = raw
                                }
                            },
                            placeholder = { Text("0") },
                            label = {
                                Text(
                                    if (salaryMethod == SalaryMethod.PER_CLASS) "Rate / Day ($currencySymbol)"
                                    else "Salary / Cycle ($currencySymbol)"
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("teacher_salary_input")
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = openingCarryText,
                            onValueChange = { raw ->
                                if (raw.isEmpty() || raw.matches(Regex("^\\d*\\.?\\d{0,1}$"))) {
                                    openingCarryText = raw
                                }
                            },
                            placeholder = { Text("0") },
                            label = { Text("Carry-Forward Days") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = openingDueText,
                            onValueChange = { raw ->
                                if (raw.isEmpty() || raw.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                    openingDueText = raw
                                }
                            },
                            placeholder = { Text("0") },
                            label = { Text("Previous Due ($currencySymbol)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = "Teaching days accumulate continuously across months and years — they never reset on the 1st of a new month.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LedgerTheme.colors.mutedText
                    )
                }
            }

            // Teaching Schedule Card
            item {
                FormCard("Teaching Schedule") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ScheduleType.entries.forEach { st ->
                            FilterChip(
                                selected = scheduleType == st,
                                onClick = { scheduleType = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                    if (scheduleType == ScheduleType.SPECIFIC_WEEKDAYS) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            (1..7).forEach { iso ->
                                val selected = iso in selectedWeekdays
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else LedgerTheme.colors.hairline),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(40.dp)
                                        .clickable {
                                            selectedWeekdays = if (selected) selectedWeekdays - iso else selectedWeekdays + iso
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = LedgerDate.dayOfWeekLetter(iso),
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = preferredTime,
                            onValueChange = { preferredTime = it },
                            placeholder = { Text("e.g., 4:30 PM") },
                            label = { Text("Preferred Time") },
                            singleLine = true,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Phone (Optional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (Syllabus, expectations, etc.)") },
                        maxLines = 3,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        val finalSubjects = subjects.toMutableList()
                        if (subjectDraft.isNotBlank() && finalSubjects.none { it.equals(subjectDraft.trim(), true) }) {
                            finalSubjects.add(subjectDraft.trim())
                        }
                        val reqDays = when (salaryMethod) {
                            SalaryMethod.PER_CLASS -> 1
                            else -> (requiredDaysText.toIntOrNull() ?: defaultRequiredDays).coerceAtLeast(1)
                        }
                        onSave(
                            Teacher(
                                id = existingTeacher?.id ?: 0L,
                                name = name.trim(),
                                designation = designation.trim(),
                                subjects = finalSubjects,
                                avatarColorHex = avatarColorHex,
                                avatarPath = avatarPath,
                                phone = phone.trim(),
                                notes = notes.trim(),
                                salaryMethod = salaryMethod,
                                requiredDaysPerCycle = reqDays,
                                salaryPerCycle = salaryAmountText.toDoubleOrNull() ?: 0.0,
                                scheduleType = scheduleType,
                                scheduleWeekdays = selectedWeekdays,
                                preferredTime = preferredTime.trim(),
                                isActive = existingTeacher?.isActive ?: true,
                                openingCarryForwardDays = openingCarryText.toDoubleOrNull() ?: 0.0,
                                openingBalanceDue = openingDueText.toDoubleOrNull() ?: 0.0,
                                createdAtMillis = existingTeacher?.createdAtMillis ?: System.currentTimeMillis()
                            )
                        )
                    },
                    enabled = canSave,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("save_teacher_button")
                ) {
                    Text(if (existingTeacher == null) "Save Tutor" else "Update Tutor", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun FormCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LedgerTheme.colors.hairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}
