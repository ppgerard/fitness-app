package io.github.ppgerard.mevsme

import android.content.Context
import android.os.LocaleList
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.body.BodyPart
import io.github.ppgerard.mevsme.body.Pain
import io.github.ppgerard.mevsme.body.Side
import io.github.ppgerard.mevsme.body.name
import io.github.ppgerard.mevsme.gym.formatWeight
import io.github.ppgerard.mevsme.gym.parseLibrary
import io.github.ppgerard.mevsme.gym.parseWeight
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LanguageTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val phone = LocaleList.getDefault()

    @After fun english() { LocaleList.setDefault(phone); LanguageChoice(context).chosen = null; language = Language.ENGLISH }

    @Test fun `the language is the one of the phone, until one is chosen`() {
        val choice = LanguageChoice(context)
        fun with(vararg tags: String) = tags.map(Locale::forLanguageTag).toTypedArray().let { LocaleList.setDefault(LocaleList(*it)); choice.use(); language }
        assertEquals(Language.FRENCH, with("fr-BE"))
        assertEquals("Neither spoken here: the next one of the phone", Language.FRENCH, with("de-DE", "fr-FR", "en-GB"))
        assertEquals(Language.ENGLISH, with("de-DE"))
        choice.chosen = Language.FRENCH
        assertEquals("At once", Language.FRENCH, language)
        assertEquals("After a restart too", Language.FRENCH, with("en-US").also { assertEquals(Language.FRENCH, LanguageChoice(context).chosen) })
        choice.chosen = null
        assertEquals(Language.ENGLISH, language)
    }

    @Test fun `numbers, plurals, dates and signs follow the language`() {
        fun told() = listOf(count(0, "set"), count(2, "set"), formatWeight(62.5), LocalDate.of(2026, 12, 1).format(dates("MMMM yyyy")).capital(), tr("Delete?", "L'effacer ?"))
        assertEquals(listOf("0 sets", "2 sets", "62.5", "December 2026", "Delete?"), told())
        language = Language.FRENCH
        assertEquals(listOf("0 set", "2 sets", "62,5", "Décembre 2026", "L’effacer\u00a0?"), told())
        assertEquals("3 séries notées, 2 mois", "${count(3, "série notée")}, ${count(2, "mois")}")
        assertEquals("What a box proposes can be read back", 62.5, parseWeight(formatWeight(62.5)))
        fun pain(part: BodyPart, side: Side?) = Pain(part = part, side = side, start = LocalDate.EPOCH, notedAt = Instant.EPOCH).name
        assertEquals(listOf("Épaule droite", "Genou droit", "Genou, des deux côtés"), listOf(pain(BodyPart.SHOULDER, Side.RIGHT), pain(BodyPart.KNEE, Side.RIGHT), pain(BodyPart.KNEE, Side.BOTH)))
    }

    @Test fun `the exercises of a new app have a name in each language`() {
        fun names() = parseLibrary(context.assets.open("exercises.txt").bufferedReader().use { it.readText() }).map { it.exercise.name }
        val english = names()
        language = Language.FRENCH
        val french = names()
        assertEquals("Flat Barbell Bench Press" to "Développé couché barre", english.first() to french.first())
        assertEquals("No name twice", french.size, french.map { it.lowercase() }.toSet().size)
    }

    /** Reads the code: a text that a person would read must be in both languages. */
    @Test fun `no text is left without its French`() {
        val files = File("src/kotlin").walk().filter { it.extension == "kt" }.toList()
        assertTrue("The code was found", files.size > 50)
        val alone = files.flatMap { file -> texts(file.readText()).filter(::isRead).map { "${file.name}: $it" } }
        assertEquals("Write it with tr(english, french), or add it to SAME if it is the same in both", emptyList<String>(), alone)
        assertEquals("What the check must see", listOf("Hello you", "sets"), texts("""Text("Hello you"); count(2, "sets"); tr("a b", "c d"); go("route/${'$'}id"); check(x) { "Not told" }""").filter(::isRead))
    }

    /** The texts of a code that stand outside of tr, of an error, of a request to the database and of a comment, without what is computed in them. */
    private fun texts(code: String): List<String> {
        val found = mutableListOf<String>()
        var i = 0
        while (i < code.length) {
            if (code.startsWith("import ", i)) { i = code.indexOf('\n', i); continue }
            if (code[i] != '"' || code.startsWith(TRIPLE, i)) { i += step(code, i); continue }
            val (end, text) = text(code, i)
            val before = code.substring(code.lastIndexOf('\n', i) + 1, i)
            when {
                before.endsWith("tr(") -> { i = text(code, code.indexOf('"', end)).first; continue } // both languages
                Regex("(error\\(|(check|require|requireNotNull)\\([^\"]*\\{ |@\\w+\\([^\"]*)$").containsMatchIn(before) -> {}
                Regex("(count|many)\\([^\"]*$").containsMatchIn(before) -> found += text
                else -> if (text.any { it.isUpperCase() } || ' ' in text.trim()) found += text
            }
            i = end
        }
        return found
    }

    /** The text that starts at [start], and where it ends. Of what is computed, only the texts are kept: they are read by themselves. */
    private fun text(code: String, start: Int): Pair<Int, String> {
        val out = StringBuilder()
        var i = start + 1
        while (code[i] != '"') when {
            code[i] == '\\' -> i += 2
            code.startsWith("\${", i) -> {
                var depth = 1
                i += 2
                while (depth > 0) if (code[i] == '"') i = text(code, i).first else { if (code[i] == '{') depth++; if (code[i] == '}') depth--; i += step(code, i) }
            }
            code[i] == '$' -> { i++; while (code[i].isLetterOrDigit()) i++ }
            else -> out.append(code[i++])
        }
        return i + 1 to out.toString()
    }

    /** How far the next sign is: behind a comment, a long text (a request to the database), or a single letter such as '"'. */
    private fun step(code: String, i: Int): Int {
        fun behind(end: String, from: Int) = code.indexOf(end, i + from) + end.length - i
        return when {
            code.startsWith("//", i) -> behind("\n", 2)
            code.startsWith("/*", i) -> behind("*/", 2)
            code.startsWith(TRIPLE, i) -> behind(TRIPLE, 3)
            code[i] == '\'' -> if (code[i + 1] == '\\') 4 else 3
            else -> 1
        }
    }

    private fun isRead(text: String) = Regex("\\p{L}{2}").containsMatchIn(text) && text.trim() !in SAME && TECHNICAL.none { it.containsMatchIn(text) }

    private companion object {
        const val TRIPLE = "\"\"\""
        /** Written the same way in both languages, names and units. */
        val SAME = setOf(
            "Stop", "Distance", "Total", "Auto", "English", "Français", "Notifications", "Licences", "Import", "Trail", "Altitude", "VO2max, ml/kg/min", "Maximum", "Marathon", "No fap", "Superset", "Records", "Muscles",
            "Biceps", "Triceps", "Reps", "rep", "Reps,", "RIR", "RIR,", "h  min", "Apache 2.0", "MapLibre", "Figtree", "Barlow", "OpenFreeMap © OpenMapTiles · Data from OpenStreetMap",
            // Stored in English, told by sessionName().
            "Run", "Swim", "Free workout",
            // Reasons of LoggedSet.problem, that no page shows.
            "set numbers start at 1", "a weight needs a unit", "RIR is negative", "no time", "reps on a timed exercise", "no reps", "time on an exercise with reps", "no weight", "the weight is negative",
        )
        /** Never read by a person: patterns of dates and numbers, requests, addresses, names of channels and headers. */
        val TECHNICAL = listOf(Regex("^(EEEE? )?d MMMM?( yyyy)?$|^MMMM yyyy$|^HH:mm$"), Regex("^(SELECT|PRAGMA) "), Regex("^/|https?://"), Regex("^[A-Z_]+:?$"),
            Regex("^[a-z]+([A-Z][a-z]+)+$"), Regex("^%\\.\\df "), Regex("^(\\.FIT|SHA-256|SQLite format 3|MeVsMe \\.db|1 km|User-Agent|MapLibre Native|Android|Authorization|Basic )$"))
    }
}
