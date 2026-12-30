package io.github.ppgerard.mevsme

import android.content.Context
import android.os.LocaleList
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import java.text.Normalizer
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

enum class Language(val locale: Locale) { ENGLISH(Locale.ENGLISH), FRENCH(Locale.FRANCE) }

/** The language of the moment, for every text, date and number. The screens write themselves again when it changes. */
var language by mutableStateOf(Language.ENGLISH)

/** Every text a person reads is written like this, in both languages, where it is used (decision 0009). */
fun tr(english: String, french: String): String = if (language == Language.FRENCH) typeset(french) else english

/** The space that French puts before some signs must not end a line, and its apostrophe is curved. In the code, both are typed simply. */
private fun typeset(french: String) = french.replace(SPACED, "\u00a0$1").replace('\'', '’')
private val SPACED = Regex(" ([?!:;%])")

/** Several of [one]: "sets", "logged sets"; in French each word takes the s, "séries notées". */
fun many(one: String): String = if (language == Language.FRENCH) one.split(" ").joinToString(" ") { if (it.endsWith("s")) it else it + "s" } else one + "s"
/** "1 set", "3 sets". In French, 0 is not several. */
fun count(n: Int, one: String): String = "$n " + if (n == 1 || n == 0 && language == Language.FRENCH) one else many(one)

private val formats = ConcurrentHashMap<Pair<String, Language>, DateTimeFormatter>()
fun dates(pattern: String): DateTimeFormatter = language.let { now -> formats.getOrPut(pattern to now) { DateTimeFormatter.ofPattern(pattern, now.locale) } }
/** "Décembre 2026" as a title: French writes its days and months without a capital. */
fun String.capital(): String = replaceFirstChar { it.titlecase(language.locale) }

/** A name as it is searched and put in order: "Écarté" is found by "ecarte", and comes before "Face pull". The database puts it after Z. */
fun String.plain(): String = Normalizer.normalize(this, Normalizer.Form.NFD).replace(ACCENTS, "").lowercase()
private val ACCENTS = Regex("\\p{M}+")

/**
 * What the user chose, null to follow the phone. It is not with the other settings, in the database: a notification can need it before
 * the database is read, and a backup restored on another phone must not change its language.
 */
class LanguageChoice(context: Context) {
    private val stored = context.getSharedPreferences("language", Context.MODE_PRIVATE)
    var chosen: Language?
        get() = Language.entries.find { it.name == stored.getString("language", null) }
        set(new) { stored.edit { putString("language", new?.name) }; use() }

    /** To call when the app starts, and when the phone changes its own language. */
    fun use() { language = chosen ?: if (LocaleList.getDefault().getFirstMatch(arrayOf("en", "fr"))?.language == "fr") Language.FRENCH else Language.ENGLISH }
}
