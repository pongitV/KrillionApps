package com.krillion.notes.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.krillion.core.common.KrillionImageCache
import androidx.compose.ui.graphics.TransformOrigin
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionSecureScreenEffect
import com.krillion.core.designsystem.components.KrillionLiquidToggleIcon
import com.krillion.core.designsystem.components.KrillionOriginMenu
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.FormatStrikethrough
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionActionInputBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.notes.R
import com.krillion.notes.data.NotePdfExporter
import com.krillion.notes.model.ChecklistItem
import com.krillion.notes.model.DrawingStroke
import com.krillion.notes.model.DrawingTool
import com.krillion.notes.model.NoteFolder
import com.krillion.notes.model.NoteItem
import com.krillion.notes.model.NoteLinkEngine
import com.krillion.notes.model.NoteMarkdownExporter
import com.krillion.notes.model.NotePinHasher
import com.krillion.notes.model.NoteTemplateItem
import com.krillion.notes.model.NoteTint
import com.krillion.notes.model.PageTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class EditorMode {
    TEXT,
    DRAW,
    PREVIEW,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    initialNote: NoteItem,
    initialMode: EditorMode,
    folders: List<NoteFolder>,
    allNotes: List<NoteItem>,
    templates: List<NoteTemplateItem>,
    availableFilters: List<String>,
    onCopyAttachment: suspend (android.net.Uri) -> String?,
    onAutoSave: suspend (NoteItem) -> Unit,
    onDuplicate: (NoteItem) -> Unit,
    onUpsertTemplate: (NoteTemplateItem) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onOpenLinkedNote: (String, NoteItem) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onBack: (NoteItem) -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var draft by remember(initialNote.id) { mutableStateOf(initialNote) }
    var editorMode by rememberSaveable(initialNote.id) { mutableStateOf(initialMode) }
    var bodyField by remember(initialNote.id) {
        mutableStateOf(TextFieldValue(initialNote.content, TextRange(initialNote.content.length)))
    }

    // Undo / Redo stacks for text body and vector strokes
    val textUndoStack = remember(initialNote.id) { mutableStateListOf<String>() }
    val textRedoStack = remember(initialNote.id) { mutableStateListOf<String>() }
    val drawUndoStack = remember(initialNote.id) { mutableStateListOf<List<DrawingStroke>>() }
    val drawRedoStack = remember(initialNote.id) { mutableStateListOf<List<DrawingStroke>>() }

    var selectedDrawTool by remember { mutableStateOf(DrawingTool.PEN) }
    var selectedDrawColor by remember { mutableLongStateOf(DRAWING_PALETTE.first()) }
    var strokeWidthRatio by remember { mutableFloatStateOf(0.008f) }

    var showMoreMenu by remember { mutableStateOf(false) }
    var showPageStyleSheet by remember { mutableStateOf(false) }
    var showTagsDialog by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var showLockDialog by remember { mutableStateOf(false) }
    var showTrashConfirmDialog by remember { mutableStateOf(false) }
    var showTocDialog by remember { mutableStateOf(false) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var viewingImagePath by remember { mutableStateOf<String?>(null) }
    KrillionSecureScreenEffect(enabled = draft.isLocked)

    fun showFeedback(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun updateDraft(mutator: (NoteItem) -> NoteItem) {
        draft = mutator(draft).copy(updatedAt = System.currentTimeMillis())
    }

    fun updateBody(newValue: TextFieldValue, recordUndo: Boolean = true) {
        if (recordUndo && newValue.text != bodyField.text) {
            textUndoStack.add(bodyField.text)
            // Limita o histórico de notas extensas a cerca de 2 MiB de caracteres UTF-16.
            while (textUndoStack.size > 40 || textUndoStack.sumOf { it.length.toLong() } > 1_048_576L) {
                textUndoStack.removeAt(0)
            }
            textRedoStack.clear()
        }
        bodyField = newValue
        if (newValue.text != draft.content) {
            updateDraft { it.copy(content = newValue.text) }
        }
    }

    fun updateStrokes(newStrokes: List<DrawingStroke>, recordUndo: Boolean = true) {
        if (recordUndo) {
            drawUndoStack.add(draft.strokes)
            while (drawUndoStack.size > 40 || drawUndoStack.sumOf { it.size.toLong() } > 50_000L) {
                drawUndoStack.removeAt(0)
            }
            drawRedoStack.clear()
        }
        updateDraft { it.copy(strokes = newStrokes) }
    }

    fun performUndo() {
        if (editorMode == EditorMode.DRAW) {
            val prev = drawUndoStack.removeLastOrNull() ?: return
            drawRedoStack.add(draft.strokes)
            updateDraft { it.copy(strokes = prev) }
        } else {
            val prevText = textUndoStack.removeLastOrNull() ?: return
            textRedoStack.add(bodyField.text)
            val restored = TextFieldValue(prevText, TextRange(prevText.length))
            bodyField = restored
            updateDraft { it.copy(content = prevText) }
        }
    }

    fun performRedo() {
        if (editorMode == EditorMode.DRAW) {
            val next = drawRedoStack.removeLastOrNull() ?: return
            drawUndoStack.add(draft.strokes)
            updateDraft { it.copy(strokes = next) }
        } else {
            val nextText = textRedoStack.removeLastOrNull() ?: return
            textUndoStack.add(bodyField.text)
            val restored = TextFieldValue(nextText, TextRange(nextText.length))
            bodyField = restored
            updateDraft { it.copy(content = nextText) }
        }
    }

    val canUndo = if (editorMode == EditorMode.DRAW) drawUndoStack.isNotEmpty() else textUndoStack.isNotEmpty()
    val canRedo = if (editorMode == EditorMode.DRAW) drawRedoStack.isNotEmpty() else textRedoStack.isNotEmpty()

    // Debounced auto-save
    LaunchedEffect(draft) {
        delay(350L)
        onAutoSave(draft)
    }

    // System Photo Picker (zero storage permission required)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val localPath = onCopyAttachment(uri)
                if (localPath != null) {
                    updateDraft { it.copy(imagePaths = it.imagePaths + localPath) }
                }
            }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val path = onCopyAttachment(uri)
            if (path != null) updateDraft { it.copy(imagePaths = it.imagePaths + path) }
            else showFeedback(appResources.getString(R.string.bad_audio))
        }
    }

    // SAF PDF Exporter
    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            NotePdfExporter.exportToStream(draft, out)
                        } ?: error("Null output stream")
                    }.isSuccess
                }
                showFeedback(
                    appResources.getString(
                        if (ok) R.string.msg_export_success else R.string.msg_export_error,
                    ),
                )
            }
        }
    }

    // SAF Markdown Exporter
    val mdLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(NoteMarkdownExporter.toMarkdown(draft).toByteArray(Charsets.UTF_8))
                        } ?: error("Null output stream")
                    }.isSuccess
                }
                showFeedback(
                    appResources.getString(
                        if (ok) R.string.msg_export_success else R.string.msg_export_error,
                    ),
                )
            }
        }
    }

    BackHandler {
        onBack(draft)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                    ),
                    navigationIcon = {
                        IconButton(onClick = { onBack(draft) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = appString(R.string.cd_back),
                            )
                        }
                    },
                    title = {
                        Text(
                            text = draft.title.ifBlank { appString(R.string.note_untitled) },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    },
                    actions = {
                        if (editorMode != EditorMode.PREVIEW) {
                            IconButton(onClick = ::performUndo, enabled = canUndo) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Undo,
                                    contentDescription = appString(R.string.cd_undo),
                                )
                            }
                            IconButton(onClick = ::performRedo, enabled = canRedo) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Redo,
                                    contentDescription = appString(R.string.cd_redo),
                                )
                            }
                        }
                        KrillionLiquidToggleIcon(
                            checked = draft.isPinned,
                            onCheckedChange = { next -> updateDraft { it.copy(isPinned = next) } },
                            checkedIcon = Icons.Rounded.PushPin,
                            uncheckedIcon = Icons.Outlined.PushPin,
                            contentDescription = appString(
                                if (draft.isPinned) R.string.cd_unpin else R.string.cd_pin,
                            ),
                            checkedTint = MaterialTheme.colorScheme.primary,
                            uncheckedTint = MaterialTheme.colorScheme.onSurface,
                        )
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = appString(R.string.cd_more),
                                )
                            }
                            KrillionOriginMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                                transformOrigin = TransformOrigin(0.92f, 0f),
                            ) {
                                DropdownMenuItem(
                                    text = { Text(appString(R.string.menu_templates)) },
                                    leadingIcon = { Icon(Icons.Outlined.Add, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        showTemplatesDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(appString(R.string.menu_toc)) },
                                    leadingIcon = { Icon(Icons.Outlined.FormatListNumbered, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        showTocDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(appString(R.string.menu_page_style)) },
                                    leadingIcon = { Icon(Icons.Outlined.Palette, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        showPageStyleSheet = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(appString(R.string.menu_tags)) },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Label, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        showTagsDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(appString(R.string.menu_folder)) },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.DriveFileMove, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        showFolderDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            appString(
                                                if (draft.isLocked) R.string.menu_unlock else R.string.menu_lock,
                                            ),
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            if (draft.isLocked) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                                            null,
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        if (draft.isLocked) {
                                            updateDraft { it.copy(lockPinHash = null) }
                                            showFeedback(appResources.getString(R.string.msg_note_unlocked))
                                        } else {
                                            showLockDialog = true
                                        }
                                    },
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(appString(R.string.to_tasks)) },
                                    onClick = {
                                        showMoreMenu = false
                                        val bullets = draft.checklist.filter { it.text.isNotBlank() }.joinToString("\n") {
                                            (if (it.checked) "- [x] " else "- [ ] ") + it.text.replace("\n", " ")
                                        }
                                        val body = listOf(draft.content.trim(), bullets).filter(String::isNotBlank).joinToString("\n")
                                        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            setPackage("com.krillion.tasks")
                                            putExtra(android.content.Intent.EXTRA_SUBJECT, draft.title)
                                            putExtra(android.content.Intent.EXTRA_TEXT, body.ifBlank { draft.title })
                                        }
                                        runCatching { context.startActivity(send) }.onFailure { showFeedback(appResources.getString(R.string.need_tasks)) }
                                    }, enabled = draft.title.isNotBlank() || draft.content.isNotBlank() || draft.checklist.any { it.text.isNotBlank() },
                                )
                                DropdownMenuItem(
                                    text = { Text(appString(R.string.add_audio)) },
                                    onClick = { showMoreMenu = false; audioPicker.launch(arrayOf("audio/*")) },
                                )
                                DropdownMenuItem(
                                    text = { Text(appString(R.string.menu_share_note)) },
                                    leadingIcon = { Icon(Icons.Outlined.Share, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        val md = NoteMarkdownExporter.toMarkdown(draft)
                                        KrillionShareHelper.sharePlainText(
                                            context = context,
                                            title = draft.title.ifBlank { appResources.getString(R.string.app_name) },
                                            body = md,
                                            chooserTitle = appResources.getString(DesignR.string.krillion_cd_share),
                                        )
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(appString(R.string.menu_export_pdf)) },
                                    leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        val fileName = "${draft.title.ifBlank { "note" }.take(32)}.pdf"
                                        pdfLauncher.launch(fileName)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(appString(R.string.menu_export_md)) },
                                    leadingIcon = { Icon(Icons.Outlined.Description, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        val fileName = "${draft.title.ifBlank { "note" }.take(32)}.md"
                                        mdLauncher.launch(fileName)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(appString(R.string.menu_duplicate)) },
                                    leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        onDuplicate(draft)
                                        showFeedback(appResources.getString(R.string.msg_note_duplicated))
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(appString(R.string.menu_move_trash)) },
                                    leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        showTrashConfirmDialog = true
                                    },
                                )
                            }
                        }
                    },
                )

                // Compact Text / Draw / Read mode bar
                val modes = listOf(
                    Triple(EditorMode.TEXT, R.string.mode_text, Icons.Outlined.Description),
                    Triple(EditorMode.DRAW, R.string.mode_draw, Icons.Outlined.Brush),
                    Triple(EditorMode.PREVIEW, R.string.mode_preview, Icons.Outlined.Visibility),
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    modes.forEachIndexed { idx, (mode, labelRes, icon) ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                            selected = editorMode == mode,
                            onClick = { editorMode = mode },
                            icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(appString(labelRes), maxLines = 1) },
                        )
                    }
                }
            }
        },
        bottomBar = {
            when (editorMode) {
                EditorMode.TEXT -> {
                    RichTextFormatDock(
                        onHeading1 = { updateBody(toggleLinePrefix(bodyField, "# ")) },
                        onHeading2 = { updateBody(toggleLinePrefix(bodyField, "## ")) },
                        onBold = { updateBody(wrapSelection(bodyField, "**", "**")) },
                        onItalic = { updateBody(wrapSelection(bodyField, "*", "*")) },
                        onStrike = { updateBody(wrapSelection(bodyField, "~~", "~~")) },
                        onBullet = { updateBody(toggleLinePrefix(bodyField, "- ")) },
                        onNumbered = { updateBody(toggleLinePrefix(bodyField, "1. ")) },
                        onQuote = { updateBody(toggleLinePrefix(bodyField, "> ")) },
                        onCode = { updateBody(wrapSelection(bodyField, "`", "`")) },
                        onDivider = { updateBody(insertSnippet(bodyField, "\n---\n")) },
                        onAddChecklist = {
                            updateDraft {
                                it.copy(checklist = it.checklist + ChecklistItem(text = ""))
                            }
                        },
                        onAttachPhoto = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier.imePadding(),
                    )
                }
                EditorMode.DRAW -> {
                    DrawingToolbar(
                        selectedTool = selectedDrawTool,
                        onSelectTool = { selectedDrawTool = it },
                        selectedColorArgb = selectedDrawColor,
                        onSelectColor = { selectedDrawColor = it },
                        strokeWidthRatio = strokeWidthRatio,
                        onWidthChange = { strokeWidthRatio = it },
                        canUndo = canUndo,
                        canRedo = canRedo,
                        onUndo = ::performUndo,
                        onRedo = ::performRedo,
                        onClear = {
                            if (draft.strokes.isNotEmpty()) {
                                updateStrokes(emptyList())
                            }
                        },
                    )
                }
                EditorMode.PREVIEW -> Unit
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            PageBackgroundCanvas(
                template = draft.pageTemplate,
                tint = draft.tint,
                modifier = Modifier.fillMaxSize(),
            )

            if (editorMode == EditorMode.DRAW) {
                DrawingCanvas(
                    strokes = draft.strokes,
                    selectedTool = selectedDrawTool,
                    selectedColorArgb = selectedDrawColor,
                    strokeWidthRatio = strokeWidthRatio,
                    interactive = true,
                    onStrokesChanged = { updateStrokes(it) },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val activeFolderName = remember(draft.folderId, folders) {
                    folders.find { it.id == draft.folderId }?.name
                }
                val stats = remember(draft.content, draft.checklist.size) {
                    NoteLinkEngine.computeStats(draft.content, draft.checklist.size)
                }
                val headings = remember(draft.content) { NoteLinkEngine.extractHeadings(draft.content) }
                val wikiLinks = remember(draft.content) { NoteLinkEngine.extractWikiLinks(draft.content) }
                val backlinks = remember(draft.title, draft.id, allNotes) {
                    NoteLinkEngine.findBacklinks(draft.title, allNotes, excludeNoteId = draft.id)
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (editorMode == EditorMode.TEXT) {
                        BasicTextField(
                            value = draft.title,
                            onValueChange = { newTitle -> updateDraft { it.copy(title = newTitle) } },
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            decorationBox = { inner ->
                                Box {
                                    if (draft.title.isEmpty()) {
                                        Text(
                                            text = appString(R.string.editor_title_hint),
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                        )
                                    }
                                    inner()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else if (draft.title.isNotBlank()) {
                        Text(
                            text = draft.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    // Metadata & Tags strip
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (activeFolderName != null) {
                            AssistChip(
                                onClick = { showFolderDialog = true },
                                label = { Text(activeFolderName) },
                            )
                        }
                        if (draft.isLocked) {
                            AssistChip(
                                onClick = {},
                                leadingIcon = {
                                    Icon(Icons.Outlined.Lock, null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("PIN") },
                            )
                        }
                        draft.tags.forEach { tag ->
                            AssistChip(
                                onClick = { showTagsDialog = true },
                                label = { Text("#$tag") },
                            )
                        }
                        Text(
                            text = appString(R.string.editor_stats_full, stats.words, stats.chars, stats.readingMinutes),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .clickable { if (headings.isNotEmpty()) showTocDialog = true },
                        )
                    }

                    // Main Text Editor vs Rendered Markdown
                    if (editorMode == EditorMode.TEXT) {
                        BasicTextField(
                            value = bodyField,
                            onValueChange = { updateBody(it) },
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = 16.sp,
                                lineHeight = 24.sp,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            decorationBox = { inner ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (bodyField.text.isEmpty()) {
                                        Text(
                                            text = appString(R.string.editor_body_hint),
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                        )
                                    }
                                    inner()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                        )
                    } else if (draft.content.isNotBlank()) {
                        MarkdownPreviewBlock(markdown = draft.content)
                    }

                    // Interactive Checklist section
                    if (draft.checklist.isNotEmpty()) {
                        ChecklistEditorSection(
                            items = draft.checklist,
                            readOnly = editorMode == EditorMode.PREVIEW,
                            onToggle = { id ->
                                updateDraft { note ->
                                    note.copy(
                                        checklist = note.checklist.map {
                                            if (it.id == id) it.copy(checked = !it.checked) else it
                                        },
                                    )
                                }
                            },
                            onTextChange = { id, newText ->
                                updateDraft { note ->
                                    note.copy(
                                        checklist = note.checklist.map {
                                            if (it.id == id) it.copy(text = newText) else it
                                        },
                                    )
                                }
                            },
                            onRemove = { id ->
                                updateDraft { note ->
                                    note.copy(checklist = note.checklist.filterNot { it.id == id })
                                }
                            },
                            onAddItem = {
                                updateDraft { note ->
                                    note.copy(checklist = note.checklist + ChecklistItem(text = ""))
                                }
                            },
                        )
                    }

                    // Inline Sketch thumbnail (taps into Draw mode)
                    if (draft.strokes.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = appString(R.string.editor_sketch_section),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.45f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { editorMode = EditorMode.DRAW },
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    PageBackgroundCanvas(
                                        template = draft.pageTemplate,
                                        tint = draft.tint,
                                        spacing = 18.dp,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    DrawingCanvas(
                                        strokes = draft.strokes,
                                        selectedTool = selectedDrawTool,
                                        selectedColorArgb = selectedDrawColor,
                                        strokeWidthRatio = strokeWidthRatio,
                                        interactive = false,
                                        onStrokesChanged = {},
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp),
                                    ) {
                                        Text(
                                            text = appString(R.string.editor_tap_to_draw),
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Local photo attachments
                    if (draft.imagePaths.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = appString(R.string.editor_attachments_section),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                draft.imagePaths.forEach { path ->
                                    AttachmentThumbnail(
                                        path = path,
                                        readOnly = editorMode == EditorMode.PREVIEW,
                                        onClick = { viewingImagePath = path },
                                        onDelete = {
                                            updateDraft { note ->
                                                note.copy(imagePaths = note.imagePaths.filterNot { it == path })
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (wikiLinks.isNotEmpty() || backlinks.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = appString(R.string.section_links),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                wikiLinks.forEach { target ->
                                    AssistChip(
                                        onClick = { onOpenLinkedNote(target, draft) },
                                        label = { Text(appString(R.string.links_outgoing, target)) },
                                    )
                                }
                                backlinks.forEach { source ->
                                    val labelTitle = source.title.ifBlank { appString(R.string.note_untitled) }
                                    AssistChip(
                                        onClick = { onOpenLinkedNote(labelTitle, draft) },
                                        label = { Text(appString(R.string.links_backlink, labelTitle)) },
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(64.dp))
                }
            }
        }
    }

    if (showPageStyleSheet) {
        PageStyleBottomSheet(
            selectedTemplate = draft.pageTemplate,
            selectedTint = draft.tint,
            onSelectTemplate = { tpl -> updateDraft { it.copy(pageTemplate = tpl) } },
            onSelectTint = { tint -> updateDraft { it.copy(tint = tint) } },
            onDismiss = { showPageStyleSheet = false },
        )
    }

    if (showTagsDialog) {
        TagsEditorDialog(
            tags = draft.tags,
            availableFilters = availableFilters,
            onAddTag = { tag ->
                val clean = tag.trim().removePrefix("#")
                if (clean.isNotEmpty() && draft.tags.none { it.equals(clean, ignoreCase = true) }) {
                    updateDraft { it.copy(tags = it.tags + clean) }
                }
            },
            onRemoveTag = { tag ->
                updateDraft { note ->
                    note.copy(tags = note.tags.filterNot { it.equals(tag, ignoreCase = true) })
                }
            },
            onDismiss = { showTagsDialog = false },
        )
    }

    if (showFolderDialog) {
        MoveToFolderDialog(
            folders = folders,
            selectedFolderId = draft.folderId,
            onSelectFolder = { fId ->
                updateDraft { it.copy(folderId = fId) }
                showFolderDialog = false
            },
            onDismiss = { showFolderDialog = false },
        )
    }

    if (showLockDialog) {
        SetPinDialog(
            onConfirm = { pin ->
                val hash = NotePinHasher.hashPin(pin, draft.id)
                updateDraft { it.copy(lockPinHash = hash) }
                showLockDialog = false
                showFeedback(appResources.getString(R.string.msg_note_locked))
            },
            onDismiss = { showLockDialog = false },
        )
    }

    viewingImagePath?.let { imgPath ->
        AttachmentViewerDialog(
            path = imgPath,
            onDismiss = { viewingImagePath = null },
        )
    }

    if (showTocDialog) {
        val headings = remember(draft.content) { NoteLinkEngine.extractHeadings(draft.content) }
        AlertDialog(
            onDismissRequest = { showTocDialog = false },
            title = { Text(appString(R.string.dialog_toc_title)) },
            text = {
                if (headings.isEmpty()) {
                    Text(appString(R.string.toc_empty))
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        headings.forEach { (level, text) ->
                            Text(
                                text = "${"  ".repeat((level - 1).coerceAtLeast(0))}• $text",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTocDialog = false }) {
                    Text(appString(DesignR.string.krillion_btn_close))
                }
            },
        )
    }

    if (showTemplatesDialog) {
        TemplatesManagerDialog(
            templates = templates,
            onInsertTemplate = { tpl ->
                val separator = if (bodyField.text.isBlank()) "" else "\n\n"
                val nextText = bodyField.text + separator + tpl.body
                updateBody(TextFieldValue(nextText, TextRange(nextText.length)))
                editorMode = EditorMode.TEXT
                showTemplatesDialog = false
            },
            onSaveTemplate = onUpsertTemplate,
            onDeleteTemplate = onDeleteTemplate,
            onDismiss = { showTemplatesDialog = false },
        )
    }

    if (showTrashConfirmDialog) {
        val displayTitle = draft.title.ifBlank { appString(R.string.note_untitled) }
        KrillionConfirmDialog(
            title = appString(R.string.confirm_trash_note_title),
            message = appString(R.string.confirm_trash_note_msg, displayTitle),
            onConfirm = {
                showTrashConfirmDialog = false
                onMoveToTrash(draft.id)
            },
            onDismiss = { showTrashConfirmDialog = false },
            confirmLabel = appString(R.string.btn_delete),
            cancelLabel = appString(R.string.btn_cancel),
            isDestructive = true,
        )
    }
}

@Composable
private fun ChecklistEditorSection(
    items: List<ChecklistItem>,
    readOnly: Boolean,
    onToggle: (String) -> Unit,
    onTextChange: (String, String) -> Unit,
    onRemove: (String) -> Unit,
    onAddItem: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = appString(R.string.editor_checklist_section),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        items.forEach { item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = item.checked,
                    onCheckedChange = { onToggle(item.id) },
                )
                if (readOnly) {
                    Text(
                        text = item.text,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        color = if (item.checked) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        },
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    BasicTextField(
                        value = item.text,
                        onValueChange = { onTextChange(item.id, it) },
                        textStyle = TextStyle(
                            color = if (item.checked) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onBackground
                            },
                            fontSize = 15.sp,
                            textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        decorationBox = { inner ->
                            Box {
                                if (item.text.isEmpty()) {
                                    Text(
                                        text = appString(R.string.editor_checklist_item_hint),
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onRemove(item.id) }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = appString(R.string.cd_delete),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        if (!readOnly) {
            TextButton(onClick = onAddItem) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(appString(R.string.editor_add_checklist_item))
            }
        }
    }
}

@Composable
private fun AttachmentThumbnail(
    path: String,
    readOnly: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    if (path.endsWith(".audio")) {
        VoiceAttachment(path, readOnly, onDelete)
        return
    }
    val bitmap by produceState<Bitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) {
            KrillionImageCache.getOrLoadFile(path, reqWidth = 360, reqHeight = 360)
        }
    }

    Box(
        modifier = Modifier
            .size(112.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClick = onClick),
    ) {
        bitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (!readOnly) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(24.dp)
                    .clickable(onClick = onDelete),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = appString(R.string.cd_delete),
                    modifier = Modifier.padding(4.dp),
                )
            }
        }
    }
}

@Composable
private fun AttachmentViewerDialog(path: String, onDismiss: () -> Unit) {
    val bitmap by produceState<Bitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) {
            KrillionImageCache.getOrLoadFile(path, reqWidth = 1440, reqHeight = 1440)
        }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                bitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp),
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(appString(R.string.cd_close))
                }
            }
        }
    }
}

@Composable
private fun RichTextFormatDock(
    onHeading1: () -> Unit,
    onHeading2: () -> Unit,
    onBold: () -> Unit,
    onItalic: () -> Unit,
    onStrike: () -> Unit,
    onBullet: () -> Unit,
    onNumbered: () -> Unit,
    onQuote: () -> Unit,
    onCode: () -> Unit,
    onDivider: () -> Unit,
    onAddChecklist: () -> Unit,
    onAttachPhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            TextButton(onClick = onHeading1) { Text("H1", fontWeight = FontWeight.Bold) }
            TextButton(onClick = onHeading2) { Text("H2", fontWeight = FontWeight.Bold) }
            IconButton(onClick = onBold) { Icon(Icons.Outlined.FormatBold, contentDescription = "Bold") }
            IconButton(onClick = onItalic) { Icon(Icons.Outlined.FormatItalic, contentDescription = "Italic") }
            IconButton(onClick = onStrike) { Icon(Icons.Outlined.FormatStrikethrough, contentDescription = "Strikethrough") }
            IconButton(onClick = onBullet) { Icon(Icons.AutoMirrored.Outlined.FormatListBulleted, contentDescription = "Bullet list") }
            IconButton(onClick = onNumbered) { Icon(Icons.Outlined.FormatListNumbered, contentDescription = "Numbered list") }
            IconButton(onClick = onAddChecklist) {
                Icon(Icons.Outlined.CheckBox, contentDescription = appString(R.string.cd_add_checklist))
            }
            IconButton(onClick = onQuote) { Icon(Icons.Outlined.FormatQuote, contentDescription = "Quote") }
            IconButton(onClick = onCode) { Icon(Icons.Outlined.Code, contentDescription = "Code") }
            IconButton(onClick = onDivider) { Icon(Icons.Outlined.HorizontalRule, contentDescription = "Divider") }
            IconButton(onClick = onAttachPhoto) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = appString(R.string.cd_attach_photo))
            }
        }
    }
}

@Composable
private fun MarkdownPreviewBlock(markdown: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val lines = markdown.lines()
        lines.forEach { rawLine ->
            val trimmed = rawLine.trimEnd()
            when {
                trimmed == "---" || trimmed == "***" -> {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                }
                trimmed.startsWith("### ") -> {
                    Text(
                        text = parseInlineMarkdown(trimmed.removePrefix("### ")),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                trimmed.startsWith("## ") -> {
                    Text(
                        text = parseInlineMarkdown(trimmed.removePrefix("## ")),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                trimmed.startsWith("# ") -> {
                    Text(
                        text = parseInlineMarkdown(trimmed.removePrefix("# ")),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                trimmed.startsWith("> ") -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(6.dp))
                            .padding(vertical = 6.dp, horizontal = 10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(20.dp)
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp)),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = parseInlineMarkdown(trimmed.removePrefix("> ")),
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                        )
                    }
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("•", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text(
                            text = parseInlineMarkdown(trimmed.drop(2)),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
                trimmed.isEmpty() -> Spacer(modifier = Modifier.height(4.dp))
                else -> {
                    Text(
                        text = parseInlineMarkdown(trimmed),
                        style = MaterialTheme.typography.bodyLarge,
                        lineHeight = 24.sp,
                    )
                }
            }
        }
    }
}

private fun parseInlineMarkdown(text: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    append(text.substring(i + 2, end))
                    pop()
                    i = end + 2
                } else {
                    append("**")
                    i += 2
                }
            }
            text.startsWith("~~", i) -> {
                val end = text.indexOf("~~", i + 2)
                if (end > i + 2) {
                    pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
                    append(text.substring(i + 2, end))
                    pop()
                    i = end + 2
                } else {
                    append("~~")
                    i += 2
                }
            }
            text[i] == '*' -> {
                val end = text.indexOf('*', i + 1)
                if (end > i + 1) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(text.substring(i + 1, end))
                    pop()
                    i = end + 1
                } else {
                    append('*')
                    i++
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    pushStyle(SpanStyle(fontFamily = FontFamily.Monospace))
                    append(text.substring(i + 1, end))
                    pop()
                    i = end + 1
                } else {
                    append('`')
                    i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PageStyleBottomSheet(
    selectedTemplate: PageTemplate,
    selectedTint: NoteTint,
    onSelectTemplate: (PageTemplate) -> Unit,
    onSelectTint: (NoteTint) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = appString(R.string.sheet_page_template),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PageTemplate.entries.forEach { tpl ->
                    FilterChip(
                        selected = tpl == selectedTemplate,
                        onClick = { onSelectTemplate(tpl) },
                        label = { Text(appString(tpl.labelRes())) },
                    )
                }
            }

            Text(
                text = appString(R.string.sheet_page_tint),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NoteTint.entries.forEach { tint ->
                    val swatchColor = tint.resolvedColor()
                    val selected = tint == selectedTint
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = CircleShape,
                            )
                            .clickable { onSelectTint(tint) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagsEditorDialog(
    tags: List<String>,
    availableFilters: List<String>,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    val allOptions = remember(availableFilters, tags) {
        (availableFilters + tags)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_tags_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                KrillionActionInputBar(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = appString(R.string.dialog_tags_hint),
                    actionContentDescription = appString(R.string.btn_add),
                    onSubmit = {
                        onAddTag(input.trim())
                        input = ""
                    },
                )
                if (allOptions.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        allOptions.forEach { option ->
                            val isAssigned = tags.any { it.equals(option, ignoreCase = true) }
                            FilterChip(
                                selected = isAssigned,
                                onClick = {
                                    if (isAssigned) onRemoveTag(option) else onAddTag(option)
                                },
                                label = { Text("#$option") },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(appString(R.string.cd_close)) }
        },
    )
}

@Composable
private fun MoveToFolderDialog(
    folders: List<NoteFolder>,
    selectedFolderId: String?,
    onSelectFolder: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_move_folder)) },
        text = {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.RadioButton) { onSelectFolder(null) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = selectedFolderId == null, onClick = null)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(appString(R.string.folder_none))
                }
                folders.forEach { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.RadioButton) { onSelectFolder(folder.id) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selectedFolderId == folder.id, onClick = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(folder.name)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(appString(R.string.btn_cancel)) }
        },
    )
}

@Composable
private fun SetPinDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_set_pin_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it
                        showError = false
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    label = { Text(appString(R.string.dialog_pin_label)) },
                    isError = showError,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (showError) {
                    Text(
                        text = appString(R.string.msg_pin_too_short),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pin.trim().length < 4) {
                        showError = true
                    } else {
                        onConfirm(pin.trim())
                    }
                },
            ) {
                Text(appString(R.string.btn_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(appString(R.string.btn_cancel)) }
        },
    )
}

fun PageTemplate.labelRes(): Int = when (this) {
    PageTemplate.BLANK -> R.string.tpl_blank
    PageTemplate.RULED -> R.string.tpl_ruled
    PageTemplate.GRID -> R.string.tpl_grid
    PageTemplate.DOTTED -> R.string.tpl_dotted
    PageTemplate.CORNELL -> R.string.tpl_cornell
}

private fun wrapSelection(field: TextFieldValue, prefix: String, suffix: String): TextFieldValue {
    val start = field.selection.min
    val end = field.selection.max
    val before = field.text.substring(0, start)
    val selected = field.text.substring(start, end)
    val after = field.text.substring(end)
    val updated = "$before$prefix$selected$suffix$after"
    val newCursor = if (selected.isEmpty()) start + prefix.length else end + prefix.length + suffix.length
    return TextFieldValue(updated, TextRange(newCursor))
}

private fun insertSnippet(field: TextFieldValue, snippet: String): TextFieldValue {
    val start = field.selection.min
    val end = field.selection.max
    val updated = field.text.replaceRange(start, end, snippet)
    return TextFieldValue(updated, TextRange(start + snippet.length))
}

private fun toggleLinePrefix(field: TextFieldValue, prefix: String): TextFieldValue {
    val cursor = field.selection.min
    val lineStart = field.text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { idx ->
        if (idx == -1) 0 else idx + 1
    }
    val updated = if (field.text.startsWith(prefix, lineStart)) {
        field.text.removeRange(lineStart, lineStart + prefix.length)
    } else {
        field.text.substring(0, lineStart) + prefix + field.text.substring(lineStart)
    }
    val delta = if (field.text.startsWith(prefix, lineStart)) -prefix.length else prefix.length
    return TextFieldValue(updated, TextRange((cursor + delta).coerceIn(0, updated.length)))
}

@Composable
private fun TemplatesManagerDialog(
    templates: List<NoteTemplateItem>,
    onInsertTemplate: (NoteTemplateItem) -> Unit,
    onSaveTemplate: (NoteTemplateItem) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var editing by remember { mutableStateOf<NoteTemplateItem?>(null) }

    editing?.let { target ->
        var name by remember(target) { mutableStateOf(target.name) }
        var body by remember(target) { mutableStateOf(target.body) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(appString(R.string.dialog_templates_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(appString(R.string.field_template_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text(appString(R.string.field_template_body)) },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveTemplate(target.copy(name = name.trim(), body = body))
                        editing = null
                    },
                    enabled = name.isNotBlank(),
                ) {
                    Text(appString(R.string.btn_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { editing = null }) {
                    Text(appString(R.string.btn_cancel))
                }
            },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_templates_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (templates.isEmpty()) {
                    Text(appString(R.string.templates_empty), style = MaterialTheme.typography.bodySmall)
                } else {
                    templates.forEach { tpl ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onInsertTemplate(tpl) },
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(tpl.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                IconButton(onClick = { editing = tpl }) {
                                    Icon(Icons.Outlined.Description, contentDescription = appString(DesignR.string.krillion_cd_edit))
                                }
                                IconButton(onClick = { onDeleteTemplate(tpl.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.btn_delete), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                TextButton(
                    onClick = { editing = NoteTemplateItem(name = "", body = "## ") },
                ) {
                    Text(appString(R.string.btn_save_template))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_close))
            }
        },
    )
}

@Composable
private fun VoiceAttachment(path: String, readOnly: Boolean, onDelete: () -> Unit) {
    val ctx = LocalContext.current
    val audio = remember(path) { android.media.MediaPlayer() }
    var ready by remember(path) { mutableStateOf(false) }
    var playing by remember(path) { mutableStateOf(false) }
    var failed by remember(path) { mutableStateOf(false) }
    androidx.compose.runtime.DisposableEffect(audio) {
        runCatching {
            val file = java.io.File(path).canonicalFile
            require(file.parentFile == java.io.File(ctx.filesDir, "attachments").canonicalFile)
            audio.setOnPreparedListener { ready = true }
            audio.setOnCompletionListener { playing = false }
            audio.setOnErrorListener { _, _, _ -> failed = true; ready = false; true }
            audio.setDataSource(file.path)
            audio.prepareAsync()
        }.onFailure { failed = true }
        onDispose { audio.release() }
    }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP) {
        if (playing) { runCatching { audio.pause() }; playing = false }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(enabled = ready, onClick = {
            runCatching {
                if (playing) audio.pause() else audio.start()
                playing = !playing
            }.onFailure { failed = true }
        }) { Text(appString(if (failed) R.string.bad_audio else if (playing) R.string.pause_audio else R.string.play_audio)) }
        if (!readOnly) TextButton(onDelete) { Text(appString(R.string.drop_audio)) }
    }
}
