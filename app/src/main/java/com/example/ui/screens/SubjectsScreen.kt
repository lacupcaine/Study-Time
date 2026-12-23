package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.localization.LocalStrings
import com.example.model.SubjectDoc
import com.example.ui.components.FrostedGlassPanel
import com.example.ui.components.FrostedPillButton
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassDialogContainer
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.glassTextFieldColors
import com.example.ui.theme.BotanicalEmerald
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.FrostedSurfaceLight
import com.example.ui.theme.FrostedSurfaceStrong
import com.example.ui.theme.LiquidPurple
import com.example.ui.theme.MutedSlate
import com.example.viewmodel.StudyTimeUiState

fun subjectIconForName(iconName: String): ImageVector = when (iconName) {
    "science" -> Icons.Rounded.Science
    "functions" -> Icons.Rounded.Functions
    "biotech" -> Icons.Rounded.Biotech
    "terminal" -> Icons.Rounded.Terminal
    "public" -> Icons.Rounded.Public
    "auto_stories" -> Icons.Rounded.AutoStories
    else -> Icons.Rounded.MenuBook
}

@Composable
fun SubjectsScreen(
    state: StudyTimeUiState,
    onSelectSubject: (String) -> Unit,
    onSaveSubject: (SubjectDoc) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onCompleteChapter: (SubjectDoc) -> Unit,
    onTestSection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var editorSubject by remember { mutableStateOf<SubjectDoc?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTabletWide = maxWidth >= 700.dp
        val selected = state.selectedSubject

        if (isTabletWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.weight(0.95f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 92.dp)
                ) {
                    items(state.subjects, key = { it.id }) { subject ->
                        SubjectListCard(
                            subject = subject,
                            isSelected = subject.id == selected?.id,
                            onSelect = { onSelectSubject(subject.id) },
                            onEdit = { editorSubject = subject },
                            onDelete = { onDeleteSubject(subject.id) }
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 84.dp)
                ) {
                    if (selected != null) {
                        BookSectionDetailPanel(
                            subject = selected,
                            onSaveSubject = onSaveSubject,
                            onCompleteChapter = { onCompleteChapter(selected) },
                            onTestSection = onTestSection
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 164.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.subjects, key = { it.id }) { subject ->
                    SubjectListCard(
                        subject = subject,
                        isSelected = subject.id == selected?.id,
                        onSelect = { onSelectSubject(subject.id) },
                        onEdit = { editorSubject = subject },
                        onDelete = { onDeleteSubject(subject.id) }
                    )
                }
                if (selected != null) {
                    item {
                        BookSectionDetailPanel(
                            subject = selected,
                            onSaveSubject = onSaveSubject,
                            onCompleteChapter = { onCompleteChapter(selected) },
                            onTestSection = onTestSection
                        )
                    }
                }
            }
        }

        // Discreet floating Add Subject pill (zero top bar)
        LiquidGlassButton(
            onClick = { editorSubject = SubjectDoc(userId = state.currentUserId) },
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = if (isTabletWide) 24.dp else 104.dp)
                .testTag("add_subject_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = strings.addSubject, tint = Color.White, modifier = Modifier.size(20.dp))
            Text(strings.addSubject, color = Color.White, style = MaterialTheme.typography.labelLarge)
        }
    }

    editorSubject?.let { editing ->
        SubjectEditorDialog(
            initial = editing,
            onDismiss = { editorSubject = null },
            onSave = { updated ->
                onSaveSubject(updated)
                editorSubject = null
            }
        )
    }
}

@Composable
private fun SubjectListCard(
    subject: SubjectDoc,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = Color(subject.colorHex)
    val direction = if (subject.languageTag == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr

    FrostedGlassPanel(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("subject_card_${subject.id}"),
        tintColor = if (isSelected) FrostedSurfaceStrong else FrostedSurfaceLight,
        accentBorderColor = if (isSelected) accent.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.65f)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = subjectIconForName(subject.iconName),
                            contentDescription = subject.name,
                            tint = accent
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = subject.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepForestGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${subject.completedChapters}/${subject.totalChapters} · ${subject.languageTag.uppercase()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSlate
                        )
                    }
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_subject_${subject.id}")) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = MutedSlate)
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_subject_${subject.id}")) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CoralAlert)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = {
                    (subject.completedChapters.toFloat() / subject.totalChapters.coerceAtLeast(1L).toFloat())
                        .coerceIn(0f, 1f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = accent,
                trackColor = accent.copy(alpha = 0.16f)
            )
        }
    }
}

@Composable
private fun BookSectionDetailPanel(
    subject: SubjectDoc,
    onSaveSubject: (SubjectDoc) -> Unit,
    onCompleteChapter: () -> Unit,
    onTestSection: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val accent = Color(subject.colorHex)

    var bookTitle by remember(subject.id) { mutableStateOf(subject.bookTitle) }
    var chapterTitle by remember(subject.id) { mutableStateOf(subject.currentChapterTitle) }
    var bookRange by remember(subject.id) { mutableStateOf(subject.bookRangeLabel) }
    var bookContent by remember(subject.id) { mutableStateOf(subject.bookContent) }

    // Zero-permission Storage Access Framework document picker for .txt / .md / .pdf extracts
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        val fileName = runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && idx >= 0) cursor.getString(idx) else null
            }
        }.getOrNull() ?: "Attached Book"

        val extractedText = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = stream.readBytes()
                val raw = bytes.toString(Charsets.UTF_8)
                // Clean printable text from .txt/.md or readable ASCII/UTF-8 PDF streams
                raw.replace(Regex("[^\\p{L}\\p{N}\\p{P}\\p{Zs}\\n]"), " ")
                    .replace(Regex("\\s{3,}"), "\n")
                    .take(20000)
            }
        }.getOrNull().orEmpty()

        bookTitle = fileName
        if (extractedText.length >= 25) {
            bookContent = extractedText
        }
        onSaveSubject(
            subject.copy(
                bookTitle = bookTitle,
                bookRangeLabel = bookRange,
                currentChapterTitle = chapterTitle,
                bookContent = bookContent
            )
        )
    }

    FrostedGlassPanel(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.bookAttachment,
                style = MaterialTheme.typography.titleMedium,
                color = DeepForestGreen
            )
            FrostedPillButton(
                onClick = onCompleteChapter,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("complete_chapter_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = BotanicalEmerald, modifier = Modifier.size(16.dp))
                Text("${subject.completedChapters}/${subject.totalChapters}", color = DeepForestGreen)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = chapterTitle,
            onValueChange = { chapterTitle = it },
            label = { Text(strings.sectionRangeHint) },
            shape = RoundedCornerShape(18.dp),
            colors = glassTextFieldColors(accent),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = bookTitle,
                onValueChange = { bookTitle = it },
                label = { Text("Book Title") },
                shape = RoundedCornerShape(18.dp),
                colors = glassTextFieldColors(accent),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = bookRange,
                onValueChange = { bookRange = it },
                label = { Text("Pages / Section") },
                shape = RoundedCornerShape(18.dp),
                colors = glassTextFieldColors(accent),
                modifier = Modifier.weight(0.9f),
                singleLine = true
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        FrostedPillButton(
            onClick = { filePicker.launch(arrayOf("text/plain", "text/markdown", "application/pdf")) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("import_book_button")
        ) {
            Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = accent)
            Text(strings.uploadBookFile, color = DeepForestGreen)
        }

        Spacer(modifier = Modifier.height(10.dp))

        val isRtlContent = subject.languageTag == "ar"
        CompositionLocalProvider(
            LocalLayoutDirection provides if (isRtlContent) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            OutlinedTextField(
                value = bookContent,
                onValueChange = { bookContent = it },
                label = { Text(strings.pasteOrEditBookText) },
                shape = RoundedCornerShape(18.dp),
                colors = glassTextFieldColors(accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .testTag("book_excerpt_input"),
                maxLines = 8
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FrostedPillButton(
                onClick = {
                    onSaveSubject(
                        subject.copy(
                            bookTitle = bookTitle,
                            bookRangeLabel = bookRange,
                            currentChapterTitle = chapterTitle,
                            bookContent = bookContent
                        )
                    )
                },
                modifier = Modifier.weight(1f).testTag("save_book_section_button")
            ) {
                Text(strings.save, color = DeepForestGreen, fontWeight = FontWeight.SemiBold)
            }

            LiquidGlassButton(
                onClick = {
                    onSaveSubject(
                        subject.copy(
                            bookTitle = bookTitle,
                            bookRangeLabel = bookRange,
                            currentChapterTitle = chapterTitle,
                            bookContent = bookContent
                        )
                    )
                    onTestSection()
                },
                modifier = Modifier.weight(1.2f).testTag("quiz_from_subject_button")
            ) {
                Icon(Icons.Rounded.Quiz, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text(strings.testMeOnSection, color = Color.White, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubjectEditorDialog(
    initial: SubjectDoc,
    onDismiss: () -> Unit,
    onSave: (SubjectDoc) -> Unit
) {
    val strings = LocalStrings.current
    var name by remember { mutableStateOf(initial.name) }
    var iconName by remember { mutableStateOf(initial.iconName) }
    var colorHex by remember { mutableLongStateOf(initial.colorHex) }
    var languageTag by remember { mutableStateOf(initial.languageTag) }
    var totalChaptersText by remember { mutableStateOf(initial.totalChapters.toString()) }
    var currentChapterTitle by remember { mutableStateOf(initial.currentChapterTitle) }

    val colorChoices = listOf(0xFF10B981L, 0xFF3B82F6L, 0xFF8B5CF6L, 0xFFF43F5EL, 0xFFF59E0BL, 0xFF14B8A6L)
    val iconChoices = listOf("menu_book", "science", "functions", "biotech", "terminal", "public")

    GlassDialogContainer(onDismiss = onDismiss) {
        Text(
            text = if (initial.id.isBlank()) strings.addSubject else strings.edit,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = DeepForestGreen
        )
        Spacer(modifier = Modifier.height(12.dp))
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Subject Name") },
                shape = RoundedCornerShape(18.dp),
                colors = glassTextFieldColors(Color(colorHex)),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = totalChaptersText,
                onValueChange = { totalChaptersText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Total Chapters / Parts") },
                shape = RoundedCornerShape(18.dp),
                colors = glassTextFieldColors(Color(colorHex)),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = currentChapterTitle,
                onValueChange = { currentChapterTitle = it },
                label = { Text("Current Chapter / Topic") },
                shape = RoundedCornerShape(18.dp),
                colors = glassTextFieldColors(Color(colorHex)),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Language Tag", style = MaterialTheme.typography.labelMedium, color = DeepForestGreen)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ar" to "العربية", "en" to "English", "fr" to "Français").forEach { (code, label) ->
                    GlassChip(
                        label = label,
                        selected = languageTag == code,
                        accentColor = Color(colorHex),
                        onClick = { languageTag = code }
                    )
                }
            }

            Text("Color Theme", style = MaterialTheme.typography.labelMedium, color = DeepForestGreen)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                colorChoices.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (colorHex == hex) 3.dp else 1.5.dp,
                                color = if (colorHex == hex) DeepForestGreen else Color.White,
                                shape = CircleShape
                            )
                            .clickable { colorHex = hex }
                    )
                }
            }

            Text("Icon", style = MaterialTheme.typography.labelMedium, color = DeepForestGreen)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                iconChoices.forEach { ic ->
                    Surface(
                        onClick = { iconName = ic },
                        shape = RoundedCornerShape(14.dp),
                        color = if (iconName == ic) LiquidPurple.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.42f),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = subjectIconForName(ic),
                                contentDescription = ic,
                                tint = Color(colorHex)
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FrostedPillButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            ) {
                Text(strings.cancel, color = DeepForestGreen, fontWeight = FontWeight.SemiBold)
            }
            LiquidGlassButton(
                onClick = {
                    val total = totalChaptersText.toLongOrNull()?.coerceIn(1L, 200L) ?: 10L
                    onSave(
                        initial.copy(
                            name = name.ifBlank { "Study Subject" },
                            iconName = iconName,
                            colorHex = colorHex,
                            languageTag = languageTag,
                            totalChapters = total,
                            currentChapterTitle = currentChapterTitle
                        )
                    )
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(strings.save, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}
