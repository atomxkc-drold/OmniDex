package com.omnidex.app.domain

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.UUID

/**
 * User-supplied provider logos: copied into app-private storage and referenced
 * by a "custom:<file>" brand id, so backups and entries stay self-contained.
 */
object CustomLogos {

    private const val PREFIX = "custom:"
    private const val DIR = "custom_logos"
    private const val MAX_BYTES = 8L * 1024L * 1024L

    fun isCustom(brandId: String): Boolean = brandId.startsWith(PREFIX)

    fun dir(context: Context): File =
        File(context.filesDir, DIR).apply { mkdirs() }

    /** Copies the picked image into private storage; returns the new brand id. */
    fun save(context: Context, uri: Uri): String? = runCatching {
        val name = UUID.randomUUID().toString() + ".img"
        val target = File(dir(context), name)
        val input = context.contentResolver.openInputStream(uri) ?: return null
        if (!com.omnidex.app.data.SafeFileCopy.copy(input, target, MAX_BYTES)) return null
        PREFIX + name
    }.getOrNull()

    fun fileFor(context: Context, brandId: String): File? {
        if (!isCustom(brandId)) return null
        val name = brandId.removePrefix(PREFIX)
        // Imported entries can carry an arbitrary brandId. Never let that
        // escape the custom_logos directory.
        if (name.isBlank() || name.contains('/') || name.contains('\\') || name.contains("..")) {
            return null
        }
        val base = dir(context).canonicalFile
        val file = File(base, name).canonicalFile
        if (file.parentFile != base) return null
        return if (file.exists() && file.isFile) file else null
    }

    fun delete(context: Context, brandId: String) {
        runCatching { fileFor(context, brandId)?.delete() }
    }

    fun clear(context: Context) {
        runCatching { dir(context).deleteRecursively() }
    }
}
