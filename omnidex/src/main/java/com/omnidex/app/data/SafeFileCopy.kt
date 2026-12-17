package com.omnidex.app.data

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream

/** Bounded file helpers for user-picked images and import files. */
object SafeFileCopy {
    private const val BUFFER = 8 * 1024

    /** Copies at most [maxBytes]; deletes the partial target and returns false if exceeded. */
    fun copy(input: InputStream, target: File, maxBytes: Long): Boolean {
        target.parentFile?.mkdirs()
        var total = 0L
        input.use { source ->
            target.outputStream().use { output ->
                val buffer = ByteArray(BUFFER)
                while (true) {
                    val read = source.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > maxBytes) {
                        output.close()
                        target.delete()
                        return false
                    }
                    output.write(buffer, 0, read)
                }
            }
        }
        if (target.length() == 0L) {
            target.delete()
            return false
        }
        return true
    }

    /** Reads UTF-8 text up to [maxBytes], or null when the file is larger. */
    fun readText(input: InputStream, maxBytes: Long): String? {
        val output = ByteArrayOutputStream()
        var total = 0L
        input.use { source ->
            val buffer = ByteArray(BUFFER)
            while (true) {
                val read = source.read(buffer)
                if (read < 0) break
                total += read
                if (total > maxBytes) return null
                output.write(buffer, 0, read)
            }
        }
        return output.toString(Charsets.UTF_8.name())
    }
}
