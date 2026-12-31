package com.tutionpay.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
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
import com.tutionpay.ui.components.SoftCard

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
        topBar = {
            TopAppBar(
                title = { Text(if (bn) "ক্যাটাগরি পরিচালনা" else "Manage Categories") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 16.dp, containerColor = MaterialTheme.colorScheme.background) {
                types.forEachIndexed { idx, t ->
                    Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(t.label(bn)) })
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text(if (bn) "নতুন ${currentType.label(true)} যোগ করুন" else "Add new ${currentType.label(false)}") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    if (newName.isNotBlank()) {
                        onAdd(newName, currentType.key)
                        newName = ""
                    }
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add")
                    Spacer(Modifier.width(4.dp))
                    Text(if (bn) "যোগ" else "Add")
                }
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
                                IconButton(onClick = { onReorder(cat, true) }) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up") }
                                IconButton(onClick = { onReorder(cat, false) }) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down") }
                                IconButton(onClick = { editing = cat; editText = cat.name }) { Icon(Icons.Rounded.Edit, contentDescription = "Rename") }
                                IconButton(onClick = { onDelete(cat.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { cat ->
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (bn) "নাম পরিবর্তন" else "Rename Category") },
            text = {
                OutlinedTextField(editText, { editText = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = {
                    if (editText.isNotBlank()) onRename(cat, editText)
                    editing = null
                }) { Text(if (bn) "সংরক্ষণ" else "Save") }
            },
            dismissButton = {
                OutlinedButton(onClick = { editing = null }) { Text(if (bn) "বাতিল" else "Cancel") }
            }
        )
    }
}
