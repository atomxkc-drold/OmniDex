package com.omnidex.app.security

data class AuditEvent(
    val time: String,
    val action: String,
    val detail: String
)

/** Pure parsing/filtering for the sealed audit log, kept testable off-device. */
object AuditLogParser {
    fun parse(lines: List<String>): List<AuditEvent> = lines.mapNotNull { line ->
        val parts = line.split(" | ", limit = 3)
        if (parts.size < 2) return@mapNotNull null
        AuditEvent(
            time = parts[0].removeSuffix("Z").replace("T", " · ").takeLast(17),
            action = parts[1],
            detail = parts.getOrElse(2) { "" }
        )
    }

    fun matches(event: AuditEvent, filter: String): Boolean = when (filter) {
        "Security" -> event.action.startsWith("unlock") ||
            event.action.contains("canary") ||
            event.action.contains("policy") ||
            event.action.contains("session") ||
            event.action.contains("root") ||
            event.action.contains("verification_override")
        "Verification" -> event.action.startsWith("verification")
        "Changes" -> event.action.contains("entry_") ||
            event.action.contains("import") ||
            event.action.contains("export") ||
            event.action.contains("history") ||
            event.action.contains("token_") ||
            event.action.contains("lint")
        else -> true
    }
}
