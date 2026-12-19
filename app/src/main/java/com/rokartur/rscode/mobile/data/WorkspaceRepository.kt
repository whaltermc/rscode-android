package com.rokartur.rscode.mobile.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.File

/**
 * Stores internal projects in the app's private folder and can also read and
 * write folders that the user picked through Android's Storage Access Framework.
 * Paths are always relative to the project root and use forward slashes.
 */
class WorkspaceRepository(private val context: Context) {

    private val projectsRoot = File(context.filesDir, "projects")

    fun createInternalProject(projectId: String, files: Map<String, String>): Boolean {
        return runCatching {
            val root = File(projectsRoot, projectId)
            if (root.exists()) root.deleteRecursively()
            if (!root.mkdirs()) return false
            files.forEach { (path, content) ->
                val parts = validateSegments(path)
                val target = File(root, parts.joinToString(File.separator))
                target.parentFile?.mkdirs()
                target.writeText(content, Charsets.UTF_8)
            }
            true
        }.getOrDefault(false)
    }

    fun deleteInternalProject(projectId: String): Boolean {
        val root = File(projectsRoot, projectId)
        return !root.exists() || root.deleteRecursively()
    }

    fun listTree(project: ProjectSummary): List<FileNode> {
        return if (project.isExternal) listExternal(project) else listInternal(File(projectsRoot, project.location))
    }

    fun readText(project: ProjectSummary, path: String): String {
        val parts = validateSegments(path)
        return if (project.isExternal) {
            val doc = findExternal(project, parts) ?: error("File not found")
            require(!doc.isDirectory) { "This is a folder" }
            context.contentResolver.openInputStream(doc.uri)?.bufferedReader(Charsets.UTF_8).use { reader ->
                reader?.readText() ?: error("Cannot open file")
            }
        } else {
            val file = File(projectsRoot, project.location).resolveInside(parts)
            require(file.isFile) { "File not found" }
            file.readText(Charsets.UTF_8)
        }
    }

    fun writeText(project: ProjectSummary, path: String, content: String): Boolean {
        val parts = validateSegments(path)
        return runCatching {
            if (project.isExternal) {
                val doc = findExternal(project, parts) ?: return false
                if (doc.isDirectory) return false
                context.contentResolver.openOutputStream(doc.uri, "wt")?.use { stream ->
                    stream.write(content.toByteArray(Charsets.UTF_8))
                } ?: return false
                true
            } else {
                val file = File(projectsRoot, project.location).resolveInside(parts)
                if (!file.isFile) return false
                file.writeText(content, Charsets.UTF_8)
                true
            }
        }.getOrDefault(false)
    }

    fun createFile(project: ProjectSummary, path: String): Boolean {
        val parts = validateSegments(path)
        return runCatching {
            if (project.isExternal) {
                val root = externalRoot(project) ?: return false
                val name = parts.last()
                val parent = ensureExternalDirectory(root, parts.dropLast(1)) ?: return false
                if (parent.findFile(name) != null) return false
                val created = parent.createFile(mimeFor(name), name) ?: return false
                context.contentResolver.openOutputStream(created.uri, "wt")?.use { it.write(ByteArray(0)) }
                true
            } else {
                val file = File(projectsRoot, project.location).resolveInside(parts)
                if (file.exists()) return false
                file.parentFile?.mkdirs()
                file.createNewFile()
            }
        }.getOrDefault(false)
    }

    fun createFolder(project: ProjectSummary, path: String): Boolean {
        val parts = validateSegments(path)
        return runCatching {
            if (project.isExternal) {
                val root = externalRoot(project) ?: return false
                val name = parts.last()
                val parent = ensureExternalDirectory(root, parts.dropLast(1)) ?: return false
                if (parent.findFile(name) != null) return false
                parent.createDirectory(name) != null
            } else {
                val dir = File(projectsRoot, project.location).resolveInside(parts)
                if (dir.exists()) return false
                dir.mkdirs()
            }
        }.getOrDefault(false)
    }

    /** Returns the new relative path, or null when the rename failed. */
    fun rename(project: ProjectSummary, path: String, newName: String): String? {
        val parts = validateSegments(path)
        val cleanName = newName.trim()
        if (!isValidName(cleanName)) return null
        val newParts = parts.dropLast(1) + cleanName
        val newPath = newParts.joinToString("/")
        if (newPath == path) return path
        return runCatching {
            if (project.isExternal) {
                val source = findExternal(project, parts) ?: return null
                if (source.renameTo(cleanName)) newPath else null
            } else {
                val root = File(projectsRoot, project.location)
                val source = root.resolveInside(parts)
                val target = root.resolveInside(newParts)
                if (!source.exists() || target.exists()) return null
                if (source.renameTo(target)) newPath else null
            }
        }.getOrNull()
    }

    fun delete(project: ProjectSummary, path: String): Boolean {
        val parts = validateSegments(path)
        return runCatching {
            if (project.isExternal) {
                val doc = findExternal(project, parts) ?: return true
                deleteExternalDocument(doc)
            } else {
                val target = File(projectsRoot, project.location).resolveInside(parts)
                !target.exists() || target.deleteRecursively()
            }
        }.getOrDefault(false)
    }

    fun leaves(nodes: List<FileNode>): List<FileNode> = buildList {
        fun visit(children: List<FileNode>) {
            children.forEach { node ->
                if (node.isDirectory) visit(node.children) else add(node)
            }
        }
        visit(nodes)
    }

    fun countFiles(nodes: List<FileNode>): Int = leaves(nodes).size

    private fun listInternal(root: File): List<FileNode> {
        if (!root.isDirectory) return emptyList()

        fun visit(dir: File, prefix: String, depth: Int): List<FileNode> {
            if (depth > MAX_DEPTH) return emptyList()
            val children = dir.listFiles()?.filter { file ->
                if (file.isDirectory) !isSkippedDirectory(file.name) else file.name != ".DS_Store"
            }?.sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
                ?: return emptyList()

            return children.map { file ->
                val path = if (prefix.isEmpty()) file.name else "$prefix/${file.name}"
                if (file.isDirectory) {
                    FileNode(
                        name = file.name,
                        path = path,
                        isDirectory = true,
                        children = visit(file, path, depth + 1),
                        modified = file.lastModified()
                    )
                } else {
                    FileNode(
                        name = file.name,
                        path = path,
                        isDirectory = false,
                        size = file.length(),
                        modified = file.lastModified()
                    )
                }
            }
        }

        return visit(root, "", 0)
    }

    private fun listExternal(project: ProjectSummary): List<FileNode> {
        val root = externalRoot(project) ?: return emptyList()
        val counter = intArrayOf(0)

        fun visit(dir: DocumentFile, prefix: String, depth: Int): List<FileNode> {
            if (depth > MAX_DEPTH || counter[0] >= MAX_EXTERNAL_NODES) return emptyList()
            val children = runCatching { dir.listFiles() }.getOrNull()
                ?.filter { doc ->
                    val name = doc.name ?: return@filter false
                    if (doc.isDirectory) !isSkippedDirectory(name) else name != ".DS_Store"
                }
                ?.sortedWith(compareByDescending<DocumentFile> { it.isDirectory }.thenBy { it.name?.lowercase() ?: "" })
                ?: return emptyList()

            return children.mapNotNull { doc ->
                if (counter[0] >= MAX_EXTERNAL_NODES) return@mapNotNull null
                val name = doc.name ?: return@mapNotNull null
                counter[0]++
                val path = if (prefix.isEmpty()) name else "$prefix/$name"
                if (doc.isDirectory) {
                    FileNode(
                        name = name,
                        path = path,
                        isDirectory = true,
                        children = visit(doc, path, depth + 1),
                        modified = doc.lastModified()
                    )
                } else {
                    FileNode(
                        name = name,
                        path = path,
                        isDirectory = false,
                        size = doc.length(),
                        modified = doc.lastModified()
                    )
                }
            }
        }

        return visit(root, "", 0)
    }

    private fun externalRoot(project: ProjectSummary): DocumentFile? =
        runCatching { DocumentFile.fromTreeUri(context, Uri.parse(project.location)) }.getOrNull()

    private fun findExternal(project: ProjectSummary, parts: List<String>): DocumentFile? {
        if (parts.isEmpty()) return externalRoot(project)
        var current = externalRoot(project) ?: return null
        for (part in parts) {
            current = current.findFile(part) ?: return null
        }
        return current
    }

    private fun ensureExternalDirectory(root: DocumentFile, segments: List<String>): DocumentFile? {
        var current = root
        for (segment in segments) {
            current = current.findFile(segment) ?: current.createDirectory(segment) ?: return null
            if (!current.isDirectory) return null
        }
        return current
    }

    private fun deleteExternalDocument(document: DocumentFile): Boolean {
        if (document.isDirectory) {
            runCatching { document.listFiles() }.getOrNull()?.forEach { child ->
                deleteExternalDocument(child)
            }
        }
        return runCatching { document.delete() }.getOrDefault(false)
    }

    private fun File.resolveInside(parts: List<String>): File {
        val rootPath = canonicalFile
        val target = File(this, parts.joinToString(File.separator)).canonicalFile
        require(target.path == rootPath.path || target.path.startsWith(rootPath.path + File.separator)) {
            "Path leaves the project folder"
        }
        return target
    }

    private fun validateSegments(path: String): List<String> {
        val clean = path.replace('\\', '/').trim().trim('/')
        require(clean.isNotEmpty()) { "Path is empty" }
        val parts = clean.split('/')
        require(parts.all { it.isNotBlank() && it != "." && it != ".." && '\u0000' !in it }) { "Invalid path" }
        return parts
    }

    private fun isValidName(name: String): Boolean =
        name.isNotBlank() && name != "." && name != ".." && '/' !in name && '\\' !in name && '\u0000' !in name

    private fun isSkippedDirectory(name: String): Boolean = name in SKIPPED_DIRECTORIES

    private fun mimeFor(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "html", "htm" -> "text/html"
        "css" -> "text/css"
        "js", "mjs" -> "application/javascript"
        "json" -> "application/json"
        "md" -> "text/markdown"
        "xml" -> "text/xml"
        else -> "text/plain"
    }

    companion object {
        private const val MAX_DEPTH = 10
        private const val MAX_EXTERNAL_NODES = 1500
        val SKIPPED_DIRECTORIES = setOf(
            ".git", ".gradle", ".idea", "node_modules", "build", "target", "dist",
            "__pycache__", ".dart_tool", ".next"
        )
    }
}
