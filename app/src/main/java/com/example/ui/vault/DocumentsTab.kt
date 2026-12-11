package com.example.ui.vault

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.VaultItemEntity
import com.example.data.local.VaultMediaType
import com.example.ui.theme.AppColors
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBrandPalette
import java.io.File

@Composable
fun DocumentsTab(
    viewModel: VaultViewModel,
    onRequestCreateFolder: () -> Unit
) {
    val docs by viewModel.documentItems.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val selectedFolderId by viewModel.selectedFolderId.collectAsStateWithLifecycle()
    val brand = LocalBrandPalette.current

    var previewDoc by remember { mutableStateOf<VaultItemEntity?>(null) }
    var docToExport by remember { mutableStateOf<VaultItemEntity?>(null) }
    var docToMove by remember { mutableStateOf<VaultItemEntity?>(null) }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importUris(uris, forcedType = VaultMediaType.DOCUMENT)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val item = docToExport
        if (uri != null && item != null) {
            viewModel.exportItem(item, uri)
        }
        docToExport = null
    }

    val filteredDocs = remember(docs, selectedFolderId) {
        if (selectedFolderId == null) docs else docs.filter { it.folderId == selectedFolderId }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            FolderFilterBar(
                folders = folders,
                selectedFolderId = selectedFolderId,
                onSelectFolder = { viewModel.selectFolder(it) },
                onCreateFolder = onRequestCreateFolder
            )

            if (filteredDocs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            color = brand.operatorBg,
                            shape = CircleShape,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    tint = brand.primary,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Administrador de documentos", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Importa PDFs, contratos, recibos o archivos de texto. Todos se cifran localmente y puedes abrirlos sin salir de la app.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { docPicker.launch(arrayOf("*/*")) }) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Importar documento")
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredDocs, key = { it.id }) { doc ->
                        val isPdf = doc.mimeType.contains("pdf", ignoreCase = true) ||
                            doc.displayName.endsWith(".pdf", ignoreCase = true)
                        val isText = isTextDocument(doc)

                        Surface(
                            onClick = { previewDoc = doc },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = if (isPdf) AppColors.DangerRed.copy(alpha = 0.16f) else brand.operatorBg,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = when {
                                                isPdf -> Icons.Default.PictureAsPdf
                                                isText -> Icons.Default.Description
                                                else -> Icons.AutoMirrored.Filled.InsertDriveFile
                                            },
                                            contentDescription = null,
                                            tint = if (isPdf) AppColors.DangerRed else brand.primary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${formatFileSize(doc.sizeBytes)} • ${doc.mimeType.substringAfter('/')}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { docToMove = doc }) {
                                    Icon(Icons.Default.DriveFileMove, contentDescription = "Mover a carpeta")
                                }
                                IconButton(onClick = {
                                    docToExport = doc
                                    exportLauncher.launch(doc.displayName)
                                }) {
                                    Icon(Icons.Default.FileDownload, contentDescription = "Exportar documento")
                                }
                                IconButton(onClick = { viewModel.deleteItem(doc) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = AppColors.DangerRed)
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { docPicker.launch(arrayOf("*/*")) },
            containerColor = brand.primary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("docs_fab_import")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Importar documento")
        }
    }

    previewDoc?.let { doc ->
        DocumentPreviewDialog(
            item = doc,
            viewModel = viewModel,
            onExport = {
                docToExport = doc
                exportLauncher.launch(doc.displayName)
            },
            onDismiss = { previewDoc = null }
        )
    }

    docToMove?.let { doc ->
        MoveToFolderDialog(
            folders = folders,
            currentFolderId = doc.folderId,
            onSelect = { folderId ->
                viewModel.moveItemToFolder(doc.id, folderId)
                docToMove = null
            },
            onDismiss = { docToMove = null }
        )
    }
}

@Composable
private fun DocumentPreviewDialog(
    item: VaultItemEntity,
    viewModel: VaultViewModel,
    onExport: () -> Unit,
    onDismiss: () -> Unit
) {
    val isPdf = item.mimeType.contains("pdf", ignoreCase = true) ||
        item.displayName.endsWith(".pdf", ignoreCase = true)
    val isText = isTextDocument(item)

    var isLoading by remember { mutableStateOf(true) }
    var textContent by remember { mutableStateOf<String?>(null) }
    var tempPdfFile by remember { mutableStateOf<File?>(null) }
    var pdfPageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var currentPage by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(item.id) {
        isLoading = true
        if (isPdf) {
            tempPdfFile = viewModel.createTempDecryptedFile(item)
        } else if (isText) {
            textContent = viewModel.getTextPreview(item)
        }
        isLoading = false
    }

    LaunchedEffect(tempPdfFile, currentPage) {
        val file = tempPdfFile ?: return@LaunchedEffect
        runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    pageCount = renderer.pageCount
                    if (pageCount > 0) {
                        val safeIdx = currentPage.coerceIn(0, pageCount - 1)
                        renderer.openPage(safeIdx).use { page ->
                            val scale = 2
                            val bmp = Bitmap.createBitmap(
                                page.width * scale,
                                page.height * scale,
                                Bitmap.Config.ARGB_8888
                            )
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            pdfPageBitmap = bmp
                        }
                    }
                }
            }
        }
    }

    DisposableEffect(item.id) {
        onDispose {
            tempPdfFile?.let { if (it.exists()) it.delete() }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar")
                    }
                    Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onExport) {
                        Icon(Icons.Default.FileDownload, contentDescription = "Exportar")
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoading -> CircularProgressIndicator()
                        isPdf && pdfPageBitmap != null -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    bitmap = pdfPageBitmap!!.asImageBitmap(),
                                    contentDescription = "Página PDF ${currentPage + 1}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .padding(12.dp)
                                )
                                if (pageCount > 1) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surface)
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        IconButton(
                                            enabled = currentPage > 0,
                                            onClick = { currentPage-- }
                                        ) {
                                            Icon(Icons.Default.ChevronLeft, contentDescription = "Página anterior")
                                        }
                                        Text(
                                            text = "Página ${currentPage + 1} de $pageCount",
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        )
                                        IconButton(
                                            enabled = currentPage < pageCount - 1,
                                            onClick = { currentPage++ }
                                        ) {
                                            Icon(Icons.Default.ChevronRight, contentDescription = "Página siguiente")
                                        }
                                    }
                                }
                            }
                        }
                        isText && textContent != null -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = textContent!!,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        else -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.InsertDriveFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(56.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = item.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Tamaño: ${formatFileSize(item.sizeBytes)}\nEste formato no tiene vista previa directa, pero está cifrado de forma segura.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(onClick = onExport) {
                                    Icon(Icons.Default.FileDownload, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Exportar copia descifrada")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun isTextDocument(item: VaultItemEntity): Boolean {
    val mime = item.mimeType.lowercase()
    val name = item.displayName.lowercase()
    return mime.startsWith("text/") ||
        mime.contains("json") ||
        mime.contains("xml") ||
        name.endsWith(".txt") ||
        name.endsWith(".md") ||
        name.endsWith(".json") ||
        name.endsWith(".csv") ||
        name.endsWith(".log") ||
        name.endsWith(".xml")
}
