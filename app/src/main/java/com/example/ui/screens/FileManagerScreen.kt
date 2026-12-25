package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ManagedDoc(
    val uri: Uri,
    val documentId: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val lastModified: Long,
    val isDirectory: Boolean
)

enum class FileSortOrder(val label: String) { NAME("Name"), DATE("Date"), SIZE("Size") }

@Composable
fun FileManagerScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var treeUri by remember { mutableStateOf<Uri?>(null) }
    var currentDocId by remember { mutableStateOf<String?>(null) }
    var parentStack by remember { mutableStateOf(listOf<String>()) }
    var items by remember { mutableStateOf<List<ManagedDoc>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var sortOrder by remember { mutableStateOf(FileSortOrder.NAME) }
    var gridView by remember { mutableStateOf(false) }
    var infoTarget by remember { mutableStateOf<ManagedDoc?>(null) }
    var deleteTarget by remember { mutableStateOf<ManagedDoc?>(null) }
    var renameTarget by remember { mutableStateOf<ManagedDoc?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    fun reload() {
        val tUri = treeUri ?: return
        val docId = currentDocId ?: DocumentsContract.getTreeDocumentId(tUri)
        items = listChildren(context, tUri, docId)
    }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            treeUri = uri
            val rootId = DocumentsContract.getTreeDocumentId(uri)
            currentDocId = rootId
            parentStack = emptyList()
            items = listChildren(context, uri, rootId)
        }
    }

    val copyDestPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { dest ->
        val src = infoTarget
        if (dest != null && src != null) {
            val ok = runCatching {
                context.contentResolver.openInputStream(src.uri)?.use { inp ->
                    context.contentResolver.openOutputStream(dest)?.use { out -> inp.copyTo(out) }
                }
                true
            }.getOrDefault(false)
            statusMsg = if (ok) "Copied ${src.name}" else "Copy failed"
        }
    }

    val displayed = remember(items, query, sortOrder) {
        val f = if (query.isBlank()) items else items.filter { it.name.contains(query, ignoreCase = true) }
        val sorted = when (sortOrder) {
            FileSortOrder.NAME -> f.sortedBy { it.name.lowercase() }
            FileSortOrder.DATE -> f.sortedByDescending { it.lastModified }
            FileSortOrder.SIZE -> f.sortedByDescending { it.sizeBytes }
        }
        sorted.sortedByDescending { it.isDirectory }
    }

    infoTarget?.let { doc ->
        AlertDialog(
            onDismissRequest = { infoTarget = null },
            title = { Text(doc.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Type: ${if (doc.isDirectory) "Folder" else doc.mimeType}")
                    if (!doc.isDirectory) Text("Size: ${formatFileSize(doc.sizeBytes)}")
                    Text("Modified: ${SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault()).format(Date(doc.lastModified))}")
                }
            },
            confirmButton = {
                if (!doc.isDirectory) {
                    TextButton({ copyDestPicker.launch(doc.name) }) { Text("Copy To...") }
                }
            },
            dismissButton = { TextButton({ infoTarget = null }) { Text("Close") } }
        )
    }

    deleteTarget?.let { doc ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete ${doc.name}?") },
            text = { Text("This permanently deletes the selected item from the folder.") },
            confirmButton = {
                TextButton({
                    val ok = runCatching { DocumentsContract.deleteDocument(context.contentResolver, doc.uri) }.getOrDefault(false)
                    statusMsg = if (ok) "Deleted ${doc.name}" else "Could not delete file"
                    deleteTarget = null
                    reload()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ deleteTarget = null }) { Text("Cancel") } }
        )
    }

    renameTarget?.let { doc ->
        var newName by remember { mutableStateOf(doc.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename") },
            text = { OutlinedTextField(newName, { newName = it }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                TextButton({
                    val ok = runCatching {
                        DocumentsContract.renameDocument(context.contentResolver, doc.uri, newName.trim()) != null
                    }.getOrDefault(false)
                    statusMsg = if (ok) "Renamed to $newName" else "Rename not supported by provider"
                    renameTarget = null
                    reload()
                }) { Text("Rename") }
            },
            dismissButton = { TextButton({ renameTarget = null }) { Text("Cancel") } }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    if (parentStack.isNotEmpty() && treeUri != null) {
                        val prev = parentStack.last()
                        parentStack = parentStack.dropLast(1)
                        currentDocId = prev
                        items = listChildren(context, treeUri!!, prev)
                    } else onBack()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("File Manager", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Row {
                IconButton(onClick = { gridView = !gridView }) {
                    Icon(if (gridView) Icons.Rounded.ViewList else Icons.Rounded.GridView, contentDescription = "Toggle view")
                }
                IconButton(onClick = { folderPicker.launch(null) }) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Choose folder")
                }
            }
        }

        if (treeUri == null) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.FolderSpecial, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(10.dp))
                    Text("Privacy-First File Browser", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "MR Calculator uses Android's Storage Access Framework (SAF) instead of scanning your whole device. Pick Downloads or any folder you want to browse, rename, copy, share, or delete.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = { folderPicker.launch(null) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(Icons.Rounded.FolderOpen, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Open Folder / Downloads")
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search in folder...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FileSortOrder.entries.forEach { order ->
                    FilterChip(sortOrder == order, { sortOrder = order }, { Text(order.label) }, Modifier.heightIn(min = 48.dp))
                }
            }
            statusMsg?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }

            if (displayed.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No matching files in this folder", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else if (gridView) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(130.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(displayed, key = { it.documentId }) { doc ->
                        GlassCard(
                            onClick = {
                                if (doc.isDirectory) {
                                    currentDocId?.let { parentStack = parentStack + it }
                                    currentDocId = doc.documentId
                                    items = listChildren(context, treeUri!!, doc.documentId)
                                } else {
                                    openExternal(context, doc)
                                }
                            },
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Icon(
                                if (doc.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
                                null,
                                Modifier.size(36.dp),
                                tint = if (doc.isDirectory) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(doc.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (!doc.isDirectory) Text(formatFileSize(doc.sizeBytes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(displayed, key = { it.documentId }) { doc ->
                        GlassCard(
                            onClick = {
                                if (doc.isDirectory) {
                                    currentDocId?.let { parentStack = parentStack + it }
                                    currentDocId = doc.documentId
                                    items = listChildren(context, treeUri!!, doc.documentId)
                                } else {
                                    openExternal(context, doc)
                                }
                            },
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background((if (doc.isDirectory) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary).copy(alpha = 0.14f))
                                ) {
                                    Icon(
                                        if (doc.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
                                        null,
                                        tint = if (doc.isDirectory) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(doc.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        if (doc.isDirectory) "Folder" else formatFileSize(doc.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { infoTarget = doc }) { Icon(Icons.Rounded.Info, "Info") }
                                if (!doc.isDirectory) {
                                    IconButton(onClick = { shareDoc(context, doc) }) { Icon(Icons.Rounded.Share, "Share") }
                                }
                                IconButton(onClick = { renameTarget = doc }) { Icon(Icons.Rounded.Edit, "Rename") }
                                IconButton(onClick = { deleteTarget = doc }) { Icon(Icons.Rounded.Delete, "Delete", tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun listChildren(context: Context, treeUri: Uri, parentDocId: String): List<ManagedDoc> {
    val result = mutableListOf<ManagedDoc>()
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
    val projection = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE,
        DocumentsContract.Document.COLUMN_LAST_MODIFIED
    )
    runCatching {
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                val name = c.getString(1) ?: "Unnamed"
                val mime = c.getString(2) ?: "application/octet-stream"
                val size = if (c.isNull(3)) 0L else c.getLong(3)
                val mod = if (c.isNull(4)) 0L else c.getLong(4)
                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                result.add(ManagedDoc(docUri, id, name, mime, size, mod, mime == DocumentsContract.Document.MIME_TYPE_DIR))
            }
        }
    }
    return result
}

private fun openExternal(context: Context, doc: ManagedDoc) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(doc.uri, doc.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }
}

private fun shareDoc(context: Context, doc: ManagedDoc) {
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = doc.mimeType
            putExtra(Intent.EXTRA_STREAM, doc.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${doc.name}"))
    }
}
