package com.example.systemcleaner.data

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract

data class GrantedFolder(
    val uri: Uri,
    val name: String,
)

data class FolderScanResult(
    val emptyFolderCount: Int,
    val samplePaths: List<String>,
    val failedReads: Int = 0,
)

data class EmptyFolderCleanupResult(
    val removed: Int = 0,
    val failed: Int = 0,
)

private const val MAX_FOLDER_DEPTH = 64
private const val MAX_SAMPLE_PATHS = 5

fun grantedCleanupFolders(context: Context): List<GrantedFolder> {
    val resolver = context.contentResolver
    return resolver.persistedUriPermissions
        .filter { it.isWritePermission }
        .mapNotNull { permission ->
            val uri = permission.uri
            val valid = runCatching { DocumentsContract.getTreeDocumentId(uri) }.isSuccess
            if (!valid) return@mapNotNull null
            GrantedFolder(uri = uri, name = queryFolderName(resolver, uri))
        }
        .distinctBy { it.uri }
}

fun takeCleanupFolderPermission(context: Context, uri: Uri) {
    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    context.contentResolver.takePersistableUriPermission(uri, flags)
}

fun releaseCleanupFolderPermission(context: Context, uri: Uri) {
    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    runCatching { context.contentResolver.releasePersistableUriPermission(uri, flags) }
}

fun releaseOtherCleanupFolders(context: Context, keep: Uri?) {
    grantedCleanupFolders(context)
        .filter { it.uri != keep }
        .forEach { releaseCleanupFolderPermission(context, it.uri) }
}

fun queryFolderName(context: Context, uri: Uri): String = queryFolderName(context.contentResolver, uri)

private fun queryFolderName(resolver: ContentResolver, uri: Uri): String {
    val fallback = uri.lastPathSegment
        ?.substringAfterLast(':')
        ?.substringAfterLast('/')
        ?.takeIf { it.isNotBlank() }
        ?: "Folder"
    return runCatching {
        val docId = DocumentsContract.getTreeDocumentId(uri)
        val docUri = DocumentsContract.buildDocumentUriUsingTree(uri, docId)
        resolver.query(
            docUri,
            arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallback
}

fun scanEmptyFolders(context: Context, treeUri: Uri): FolderScanResult {
    val resolver = context.contentResolver
    val rootId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        ?: return FolderScanResult(0, emptyList(), failedReads = 1)
    val accumulator = ScanAccumulator()
    scanEmptyRecursive(resolver, treeUri, rootId, "", true, 0, accumulator)
    return FolderScanResult(accumulator.count, accumulator.samples, accumulator.failedReads)
}

fun deleteEmptyFolders(context: Context, treeUri: Uri): EmptyFolderCleanupResult {
    val resolver = context.contentResolver
    val rootId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        ?: return EmptyFolderCleanupResult(failed = 1)
    val accumulator = DeleteAccumulator()
    deleteEmptyRecursive(resolver, treeUri, rootId, true, 0, accumulator)
    return EmptyFolderCleanupResult(accumulator.removed, accumulator.failed)
}

fun cleanupAllGrantedEmptyFolders(context: Context): EmptyFolderCleanupResult {
    var removed = 0
    var failed = 0
    grantedCleanupFolders(context).forEach { folder ->
        val result = deleteEmptyFolders(context, folder.uri)
        removed += result.removed
        failed += result.failed
    }
    return EmptyFolderCleanupResult(removed, failed)
}

private data class ChildDocument(
    val documentId: String,
    val name: String,
    val isDirectory: Boolean,
)

private class ScanAccumulator {
    var count: Int = 0
    var failedReads: Int = 0
    val samples = mutableListOf<String>()
}

private class DeleteAccumulator {
    var removed: Int = 0
    var failed: Int = 0
}

private fun queryChildren(
    resolver: ContentResolver,
    treeUri: Uri,
    parentDocumentId: String,
): List<ChildDocument>? {
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocumentId)
    val cursor = runCatching {
        resolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
            ),
            null,
            null,
            null,
        )
    }.getOrNull() ?: return null
    return try {
        val children = mutableListOf<ChildDocument>()
        val idIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val nameIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val mimeIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
        if (idIndex < 0 || mimeIndex < 0) return null
        while (cursor.moveToNext()) {
            val id = cursor.getString(idIndex) ?: continue
            val name = if (nameIndex >= 0) cursor.getString(nameIndex).orEmpty() else ""
            val mime = cursor.getString(mimeIndex)
            children += ChildDocument(
                documentId = id,
                name = name.ifBlank { "(tanpa nama)" },
                isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR,
            )
        }
        children
    } catch (_: Exception) {
        null
    } finally {
        runCatching { cursor.close() }
    }
}

private fun scanEmptyRecursive(
    resolver: ContentResolver,
    treeUri: Uri,
    documentId: String,
    relativePath: String,
    isRoot: Boolean,
    depth: Int,
    accumulator: ScanAccumulator,
): Boolean {
    if (depth > MAX_FOLDER_DEPTH) {
        accumulator.failedReads++
        return false
    }
    val children = queryChildren(resolver, treeUri, documentId)
    if (children == null) {
        accumulator.failedReads++
        return false
    }
    var allEmpty = true
    for (child in children) {
        if (!child.isDirectory) {
            allEmpty = false
        } else {
            val childPath = if (relativePath.isEmpty()) child.name else "$relativePath/${child.name}"
            if (!scanEmptyRecursive(resolver, treeUri, child.documentId, childPath, false, depth + 1, accumulator)) {
                allEmpty = false
            }
        }
    }
    if (!isRoot && allEmpty) {
        accumulator.count++
        if (accumulator.samples.size < MAX_SAMPLE_PATHS) accumulator.samples += relativePath
        return true
    }
    return allEmpty
}

private fun deleteEmptyRecursive(
    resolver: ContentResolver,
    treeUri: Uri,
    documentId: String,
    isRoot: Boolean,
    depth: Int,
    accumulator: DeleteAccumulator,
): Boolean {
    if (depth > MAX_FOLDER_DEPTH) {
        accumulator.failed++
        return false
    }
    val children = queryChildren(resolver, treeUri, documentId)
    if (children == null) {
        accumulator.failed++
        return false
    }
    var allEmpty = true
    for (child in children) {
        if (!child.isDirectory) {
            allEmpty = false
        } else if (!deleteEmptyRecursive(resolver, treeUri, child.documentId, false, depth + 1, accumulator)) {
            allEmpty = false
        }
    }
    if (!isRoot && allEmpty) {
        val documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
        val deleted = runCatching { DocumentsContract.deleteDocument(resolver, documentUri) }.getOrDefault(false)
        if (deleted) {
            accumulator.removed++
            return true
        }
        accumulator.failed++
        return false
    }
    return allEmpty
}
