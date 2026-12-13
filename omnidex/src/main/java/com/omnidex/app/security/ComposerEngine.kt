package com.omnidex.app.security

import com.omnidex.app.domain.VaultEntry

/**
 * Renders a composite template from other vault entries.
 *
 * Supported placeholders:
 *   {{entry:42:secret}}   – decrypted value of entry 42
 *   {{entry:42:title}}    – any non-secret field on that entry
 *   {{server.secret}}     – where "server" is a binding name
 *   {{server.title}}
 *
 * [resolve] is supplied by the view model. Keeping decryption outside this
 * object means the engine can never persist plaintext: it only returns the
 * generated text to the caller, which copies it straight to the clipboard.
 */
object ComposerEngine {

    data class Result(val output: String, val missing: List<String>)

    private val entryRef = Regex("\\{\\{entry:(\\d+):([A-Za-z0-9_]+)\\}\\}")
    private val bindingRef = Regex("\\{\\{([A-Za-z0-9_]+)\\.([A-Za-z0-9_]+)\\}\\}")

    fun render(
        template: String,
        bindings: Map<String, String>,
        resolve: (entryId: Long, field: String) -> String?
    ): Result {
        if (template.isBlank()) return Result("", emptyList())
        val missing = mutableListOf<String>()

        var output = entryRef.replace(template) { match ->
            val id = match.groupValues[1].toLongOrNull()
            val field = match.groupValues[2]
            val value = id?.let { resolve(it, field) }
            if (value == null) {
                missing.add(match.value)
                match.value
            } else value
        }

        output = bindingRef.replace(output) { match ->
            val name = match.groupValues[1]
            val field = match.groupValues[2]
            val id = bindings[name]?.toLongOrNull()
            val value = id?.let { resolve(it, field) }
            if (value == null) {
                missing.add(match.value)
                match.value
            } else value
        }

        return Result(output, missing.distinct())
    }

    /** True when every placeholder points at an existing binding/entry. */
    fun validate(entry: VaultEntry, knownIds: Set<Long>): String? {
        if (entry.compositeTemplate.isBlank()) return "Add a template with at least one placeholder"
        val referenced = entryRef.findAll(entry.compositeTemplate)
            .mapNotNull { it.groupValues[1].toLongOrNull() }
            .toSet()
        val missingEntry = referenced.firstOrNull { it !in knownIds }
        if (missingEntry != null) return "Template references missing entry #$missingEntry"
        val missingBinding = bindingRef.findAll(entry.compositeTemplate)
            .map { it.groupValues[1] }
            .firstOrNull { entry.compositeBindings[it]?.toLongOrNull()?.let { id -> id in knownIds } != true }
        if (missingBinding != null) return "Binding \"$missingBinding\" is not connected"
        return null
    }
}
