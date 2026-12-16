package com.omnidex.app.data

import android.content.Context
import android.net.Uri
import java.io.File

/**
 * Custom wallpapers are copied into app-private storage so the setting keeps
 * working after the picker's transient URI permission goes away.
 */
object WallpaperStore {
    private const val FILE = "custom_wallpaper"
    private const val MAX_BYTES = 25L * 1024L * 1024L

    fun file(context: Context): File = File(context.filesDir, FILE)

    fun exists(context: Context): Boolean = file(context).let { it.isFile && it.length() > 0 }

    /** Copies the picked image and returns the new revision, or null on failure. */
    fun save(context: Context, uri: Uri): Long? = runCatching {
        val target = file(context)
        val temp = File(target.parentFile, "$FILE.tmp")
        target.parentFile?.mkdirs()
        context.contentResolver.openInputStream(uri)?.use { input ->
            temp.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        if (temp.length() == 0L || temp.length() > MAX_BYTES) {
            temp.delete()
            return null
        }
        if (target.exists()) target.delete()
        if (!temp.renameTo(target)) {
            temp.delete()
            return null
        }
        System.currentTimeMillis()
    }.getOrNull()

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }
}
