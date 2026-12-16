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

    fun file(context: Context): File = File(context.filesDir, FILE)

    fun exists(context: Context): Boolean = file(context).let { it.isFile && it.length() > 0 }

    /** Copies the picked image and returns the new revision, or null on failure. */
    fun save(context: Context, uri: Uri): Long? = runCatching {
        val target = file(context)
        target.parentFile?.mkdirs()
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        if (target.length() == 0L) return null
        System.currentTimeMillis()
    }.getOrNull()

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }
}
