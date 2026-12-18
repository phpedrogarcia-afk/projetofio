package com.projetofio.app.domain

/**
 * Privacy-safe, non-destructive ingress for plain text shared from other Android apps
 * via ACTION_SEND (text/plain).
 *
 * Guarantees:
 * - Preserves user words verbatim (Invariant I-01); never summarizes or rewrites.
 * - Strips NUL bytes defensively and caps length at [MAX_SHARED_CHARS] to prevent OOM.
 * - Never overwrites an existing unsaved draft: appends cleanly with a blank-line separator.
 * - Never auto-saves into Archive; the user always reviews and explicitly keeps in Guardar.
 */
object SharedTextIngress {
    const val MAX_SHARED_CHARS: Int = 256 * 1024

    fun sanitize(raw: String?, maxChars: Int = MAX_SHARED_CHARS): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.replace("\u0000", "").trim()
        if (cleaned.isEmpty()) return null
        return if (cleaned.length > maxChars) cleaned.substring(0, maxChars) else cleaned
    }

    fun formatIncomingPayload(
        sharedText: String?,
        sharedSubject: String? = null,
        maxChars: Int = MAX_SHARED_CHARS,
    ): String? {
        val text = sanitize(sharedText, maxChars)
        val subject = sanitize(sharedSubject, maxChars)
        val combined = when {
            text == null && subject == null -> return null
            text == null -> subject!!
            subject == null -> text
            text.startsWith(subject, ignoreCase = true) -> text
            else -> "$subject\n$text"
        }
        return if (combined.length > maxChars) combined.substring(0, maxChars) else combined
    }

    fun mergeSharedTextIntoDraft(
        existingDraft: String,
        sharedText: String?,
        sharedSubject: String? = null,
        maxChars: Int = MAX_SHARED_CHARS,
    ): String? {
        val incoming = formatIncomingPayload(sharedText, sharedSubject, maxChars) ?: return null
        if (existingDraft.isBlank()) return incoming
        val trimmedExisting = existingDraft.trimEnd()
        return "$trimmedExisting\n\n$incoming"
    }
}
