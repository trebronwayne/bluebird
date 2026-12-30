package io.github.norbertweb.bluebird.i18n

import android.content.Context
import android.util.LruCache

/**
 * Turns English text written in the code into the selected language. Text that is not in the table
 * (file names, what the user typed, web titles) is returned unchanged.
 */
object AutoText {
    private class Match(val id: Int, val values: List<String>)

    private val none = Match(0, emptyList())
    private val cache = LruCache<String, Match>(1500)

    private val patterns: List<Pair<Regex, Int>> by lazy {
        AutoTextTable.templates.map { (english, id) ->
            // "{0} File" is only for a file extension ("PDF File"), not for a file the user named "Tax File".
            val value = if (english == "{0} File") "([A-Z0-9]{1,10})" else "(.+?)"
            val regex = english.split(Regex("\\{\\d\\}")).joinToString(value) { if (it.isEmpty()) "" else Regex.escape(it) }
            Regex(regex, RegexOption.DOT_MATCHES_ALL) to id
        }
    }

    private fun find(english: String): Match {
        cache.get(english)?.let { return it }
        val exact = UiText.resId(english) ?: AutoTextTable.exact[english]
        val match = if (exact != null) Match(exact, emptyList()) else {
            patterns.firstNotNullOfOrNull { (regex, id) ->
                regex.matchEntire(english)?.let { Match(id, it.groupValues.drop(1)) }
            } ?: none
        }
        cache.put(english, match)
        return match
    }

    /** [context] must already carry the selected language, as an Activity or Compose context does. */
    fun translate(context: Context, english: String): String {
        if (english.length < 2 || context.resources.configuration.locales[0].language == "en") return english
        val match = find(english)
        if (match === none) return english
        var out = context.getString(match.id)
        match.values.forEachIndexed { i, value ->
            // A value can be a word of ours too ("Uninstall Calculator?").
            val inner = find(value)
            val shown = if (inner !== none && inner.values.isEmpty()) context.getString(inner.id) else value
            out = out.replace("{$i}", shown)
        }
        return out
    }
}
