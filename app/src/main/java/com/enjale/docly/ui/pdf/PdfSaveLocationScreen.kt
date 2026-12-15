package com.enjale.docly.ui.pdf

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.LocalBackgroundTextMeasurementExecutor
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.enjale.docly.R
import com.enjale.docly.engine.pdf.PdfExport
import com.enjale.docly.engine.pdf.pdfDocumentBaseName
import com.enjale.docly.storage.PdfSaveFolder
import com.enjale.docly.storage.PdfSaveFolderListing
import com.enjale.docly.storage.PdfSaveLocations
import com.enjale.docly.ui.design.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.withContext

private val folderTextExecutor = Dispatchers.Default.limitedParallelism(1).asExecutor()

@OptIn(ExperimentalFoundationApi::class)
private val folderCacheWindow = LazyLayoutCacheWindow(aheadFraction = 0.8f, behindFraction = 0.5f)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PdfSaveLocationScreen(
    model: PdfToolsViewModel,
    export: PdfExport,
    saving: Boolean,
    saved: Boolean,
    saveFailed: Boolean,
    onFinish: () -> Unit
) {
    var name by rememberSaveable(export.file.absolutePath) { mutableStateOf(export.suggestedName) }
    var folderHistory by rememberSaveable(export.file.absolutePath) { mutableStateOf(arrayListOf<String>()) }
    val folderLists = rememberSaveableStateHolder()
    var reload by remember { mutableIntStateOf(0) }
    var denied by rememberSaveable { mutableStateOf(false) }
    var permissionSettingsUnavailable by remember { mutableStateOf(false) }
    var legacyNeedsSettings by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val locations = model.saveLocations
    var granted by remember(locations) { mutableStateOf(locations.hasAccess()) }
    val path = folderHistory.lastOrNull()
    var listing by remember(path, reload, granted) { mutableStateOf<Result<PdfSaveFolderListing>?>(null) }
    val contents = listing?.getOrNull()
    val root = !granted || folderHistory.isEmpty()
    val baseName = pdfDocumentBaseName(name)

    fun refreshPermission(fromRequest: Boolean = false) {
        val allowed = locations.hasAccess()
        if (!allowed && (granted || fromRequest)) {
            denied = true
            folderHistory = arrayListOf()
        }
        granted = allowed
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refreshPermission() }

    LaunchedEffect(path, reload, granted) {
        if (!granted) return@LaunchedEffect
        listing = try {
            Result.success(withContext(Dispatchers.IO) { locations.list(path) })
        } catch (error: CancellationException) {
            throw error
        } catch (error: SecurityException) {
            refreshPermission()
            Result.failure(error)
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    fun openFolder(folder: PdfSaveFolder) {
        if (folder.path == contents?.current?.path) return
        focus.clearFocus()
        folderHistory = ArrayList(folderHistory + folder.path)
    }

    fun back() {
        if (saving) return
        focus.clearFocus()
        if (granted && folderHistory.isNotEmpty()) {
            folderHistory = ArrayList(folderHistory.dropLast(1))
        } else if (!saved) {
            model.cancelSave()
        }
        if (saved) model.resumeFolderSelection()
    }

    val permissionSettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        refreshPermission(fromRequest = true)
    }
    val legacyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        refreshPermission(fromRequest = true)
        val activity = context.previewActivity()
        if (!granted && activity != null) {
            legacyNeedsSettings = PdfSaveLocations.legacyPermissions.any { permission ->
                ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED &&
                    !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
            }
        }
    }

    fun requestPermission() {
        focus.clearFocus()
        permissionSettingsUnavailable = false
        val packageUri = Uri.fromParts("package", context.packageName, null)
        try {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    try {
                        permissionSettings.launch(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, packageUri))
                    } catch (_: ActivityNotFoundException) {
                        permissionSettings.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                    }
                }
                legacyNeedsSettings -> permissionSettings.launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri))
                else -> legacyPermission.launch(PdfSaveLocations.legacyPermissions)
            }
        } catch (_: ActivityNotFoundException) {
            permissionSettingsUnavailable = true
        } catch (_: SecurityException) {
            permissionSettingsUnavailable = true
        }
    }

    val colors = LocalDocklyColors.current
    val folderTextStyle = LocalTextStyle.current.copy(color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
    PdfWorkspace(onDismiss = ::back) {
        val screenWidth = Modifier.widthIn(max = PdfPreviewLayout.maxChromeWidth).fillMaxWidth().align(Alignment.CenterHorizontally)
        Row(
            screenWidth.padding(horizontal = DocklySpacing.md, vertical = DocklySpacing.xs).pdfPreviewChrome(optical = true),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = ::back, enabled = !saving) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(
                    if (root) R.string.pdf_save_back_to_preview else R.string.pdf_save_previous_folders
                ))
            }
            Text(stringResource(R.string.pdf_tools_save_as), Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        if (granted && listing == null) {
            Box(screenWidth.weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else folderLists.SaveableStateProvider(if (granted) path.orEmpty() else "storage-permission") {
            LazyColumn(
                screenWidth.weight(1f),
                state = rememberLazyListState(cacheWindow = folderCacheWindow),
                contentPadding = PaddingValues(horizontal = DocklySpacing.default, vertical = DocklySpacing.md),
                verticalArrangement = Arrangement.spacedBy(DocklySpacing.sm)
            ) {
                if (!granted) {
                    item {
                        StoragePermissionNotice(denied, permissionSettingsUnavailable, ::requestPermission)
                    }
                    return@LazyColumn
                }
                item {
                    PdfSaveNameField(name, { name = it }, enabled = !saving, isError = baseName == null,
                        onDone = { focus.clearFocus() })
                }
                if (contents != null && contents.volumes.size > 1) item {
                    SaveVolumeMenu(contents.volumes, contents.current?.path, enabled = !saving, onSelect = ::openFolder)
                }
                item {
                    Text(
                        contents?.current?.name ?: stringResource(R.string.pdf_save_device_folders),
                        Modifier.padding(top = DocklySpacing.sm).semantics { heading() },
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold
                    )
                }
                if (saveFailed) item {
                    Text(stringResource(R.string.pdf_tools_save_failed), Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                when {
                    contents == null -> item {
                        Text(stringResource(R.string.pdf_save_folder_unavailable), color = colors.textSecondary)
                        TextButton(onClick = { reload++ }, enabled = !saving) { Text(stringResource(R.string.pdf_preview_retry)) }
                    }
                    contents.folders.isEmpty() -> item {
                        Text(stringResource(if (contents.current == null) R.string.pdf_save_no_locations else R.string.pdf_save_no_subfolders),
                            color = colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                    else -> items(contents.folders, key = { it.path }, contentType = { "folder" }) { folder ->
                        SaveFolderRow(folder.name, folderTextStyle, enabled = !saving) { openFolder(folder) }
                    }
                }
            }
        }
        val current = contents?.current
        if (granted && current != null) {
            val canCreate = contents.canCreate
            Column(screenWidth.padding(horizontal = DocklySpacing.default, vertical = DocklySpacing.sm),
                verticalArrangement = Arrangement.spacedBy(DocklySpacing.xs)) {
                if (!canCreate) {
                    Text(stringResource(R.string.pdf_save_read_only), color = colors.textSecondary,
                        style = MaterialTheme.typography.bodySmall)
                }
                val enabled = !saving && canCreate && baseName != null
                Button(
                    onClick = {
                        focus.clearFocus()
                        model.saveInFolder(current.path, name)
                    },
                    enabled = enabled, shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = PdfEditorLayout.headerControl)
                        .then(if (enabled) Modifier.pdfPreviewPrimary() else Modifier),
                    colors = if (colors.isGlass) ButtonDefaults.buttonColors(containerColor = Color.Transparent,
                        contentColor = colors.textPrimary) else ButtonDefaults.buttonColors()
                ) {
                    Icon(Icons.Outlined.FileDownload, null, Modifier.size(PdfEditorLayout.toolIcon))
                    Spacer(Modifier.width(DocklySpacing.sm))
                    Text(stringResource(R.string.pdf_save_here))
                }
            }
        }
    }
    if (saved) {
        PdfToolMessage(R.string.pdf_tools_saved, R.string.pdf_tools_saved_detail, onDismiss = ::back, onConfirm = onFinish)
    }
}

@Composable
private fun StoragePermissionNotice(denied: Boolean, unavailable: Boolean, onRequest: () -> Unit) {
    val colors = LocalDocklyColors.current
    Column(verticalArrangement = Arrangement.spacedBy(DocklySpacing.sm)) {
        Text(stringResource(R.string.pdf_save_access_title), Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(stringResource(if (denied) R.string.pdf_save_access_denied else R.string.pdf_save_access_needed),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = if (denied) MaterialTheme.colorScheme.error else colors.textSecondary)
        if (unavailable) {
            Text(stringResource(R.string.pdf_save_access_settings_unavailable),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error)
        }
        OutlinedButton(onClick = onRequest, modifier = Modifier.heightIn(min = PdfEditorLayout.headerControl)) {
            Icon(Icons.Outlined.FolderOpen, null, Modifier.size(PdfEditorLayout.toolIcon))
            Spacer(Modifier.width(DocklySpacing.sm))
            Text(stringResource(R.string.pdf_save_allow_access))
        }
    }
}

@Composable
private fun SaveVolumeMenu(
    volumes: List<PdfSaveFolder>,
    currentPath: String?,
    enabled: Boolean,
    onSelect: (PdfSaveFolder) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val activeVolume = volumes.filter { volume ->
        currentPath == volume.path || currentPath?.startsWith("${volume.path}/") == true
    }.maxByOrNull { it.path.length }
    Box {
        OutlinedButton(onClick = { expanded = true }, enabled = enabled) {
            Text(stringResource(R.string.pdf_save_storage_locations))
        }
        PdfPopupMenu(expanded = expanded, onDismiss = { expanded = false }) {
            volumes.forEach { volume ->
                val active = volume == activeVolume
                DropdownMenuItem(
                    text = { Text(volume.name) },
                    onClick = {
                        expanded = false
                        onSelect(volume)
                    },
                    leadingIcon = { Icon(Icons.Outlined.Storage, contentDescription = null) },
                    trailingIcon = if (active) {
                        { Icon(Icons.Outlined.Check, contentDescription = null, tint = LocalDocklyColors.current.primary) }
                    } else null,
                    modifier = Modifier.semantics { selected = active }
                )
            }
        }
    }
}

@Composable
private fun SaveFolderRow(name: String, textStyle: TextStyle, enabled: Boolean, onClick: () -> Unit) {
    val colors = LocalDocklyColors.current
    val shape = RoundedCornerShape(DocklyShapes.fileCard)
    Row(
        Modifier.fillMaxWidth().heightIn(min = DocklyDimensions.fileCardHeight).docklyListSurface(colors, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = DocklySpacing.md, vertical = DocklySpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(DocklySpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DocklyDocumentIcon("folder", raised = false)
        CompositionLocalProvider(LocalBackgroundTextMeasurementExecutor provides folderTextExecutor) {
            BasicText(name, Modifier.weight(1f), style = textStyle, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = colors.iconSecondary)
    }
}
