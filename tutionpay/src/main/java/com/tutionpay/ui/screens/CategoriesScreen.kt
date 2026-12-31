package com.tutionpay.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tutionpay.data.db.CategoryEntity
import com.tutionpay.domain.CategoryType
import com.tutionpay.ui.components.GradientPrimaryButton
import com.tutionpay.ui.components.SoftCard
import com.tutionpay.ui.components.TutionDialogShell
import com.tutionpay.ui.components.TutionIcons
import com.tutionpay.ui.components.TutionTextField
import com.tutionpay.ui.theme.TutionTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    categories: List<CategoryEntity>,
    bn: Boolean,
    onBack: () -> Unit,
    onAdd: (name: String, type: String) -> Unit,
    onRename: (CategoryEntity, String) -> Unit,
    onReorder: (CategoryEntity, Boolean) -> Unit,
    onDelete: (Long) -> Unit
) {
    val c = TutionTheme.colors
    val types = CategoryType.entries
    var selectedTab by remember { mutableIntStateOf(0) }
    val currentType = types[selectedTab]
    val filtered = remember(categories, currentType) {
        categories.filter { it.type == currentType.key }.sortedBy { it.sortOrder }
    }
    var newName by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<CategoryEntity?>(null) }
    var editText by remember { mutableStateOf("") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (bn) "ক্যাটাগরি পরিচালনা" else "Manage Categories", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(TutionIcons.ArrowLeft, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 16.dp,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                types.forEachIndexed { idx, t ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(t.label(bn), style = MaterialTheme.typography.labelLarge) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TutionTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = if (bn) "নতুন ${currentType.label(true)} যোগ করুন" else "Add new ${currentType.label(false)}",
                    modifier = Modifier.weight(1f)
                )
                GradientPrimaryButton(
                    text = if (bn) "যোগ" else "Add",
                    leadingIcon = TutionIcons.Plus,
                    height = 52.dp,
                    cornerRadius = 16.dp,
                    onClick = {
                        if (newName.isNotBlank()) {
                            onAdd(newName, currentType.key)
                            newName = ""
                        }
                    }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { cat ->
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(cat.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Row {
                                IconButton(onClick = { onReorder(cat, true) }) { Icon(TutionIcons.ArrowUp, contentDescription = "Move up", modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { onReorder(cat, false) }) { Icon(TutionIcons.ArrowDown, contentDescription = "Move down", modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { editing = cat; editText = cat.name }) { Icon(TutionIcons.Edit, contentDescription = "Rename", modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = { onDelete(cat.id) }) { Icon(TutionIcons.Trash, contentDescription = "Delete", tint = c.due, modifier = Modifier.size(18.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { cat ->
        TutionDialogShell(onDismissRequest = { editing = null }) {
            Text(if (bn) "নাম পরিবর্তন" else "Rename Category", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
            TutionTextField(editText, { editText = it }, label = if (bn) "নাম" else "Name", modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { editing = null }) { Text(if (bn) "বাতিল" else "Cancel", color = c.mutedText) }
                Spacer(Modifier.width(8.dp))
                GradientPrimaryButton(
                    text = if (bn) "সংরক্ষণ" else "Save",
                    height = 46.dp,
                    cornerRadius = 999.dp,
                    onClick = {
                        if (editText.isNotBlank()) onRename(cat, editText)
                        editing = null
                    }
                )
            }
        }
    }
}
