package org.cobogos.home.apps

import android.content.pm.ApplicationInfo
import android.graphics.drawable.Drawable
import java.text.Collator
import java.text.Normalizer
import org.cobogos.home.grid.TileId

/** The symbol of an app, in the order the design looks for one (docs/brise/icons.md). */
sealed interface AppSymbol {
    /** One color, drawn in the color of the text around it. */
    data class Monochrome(val drawable: Drawable) : AppSymbol

    /** The app's own icon, in its colors: the last resort. */
    data class Color(val drawable: Drawable) : AppSymbol
}

data class App(val id: TileId, val name: String, val symbol: AppSymbol? = null, val removable: Boolean = false)

/** An app that came with the phone cannot be removed, not even after an update from a store. */
val ApplicationInfo.isRemovable: Boolean get() = flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0

/** A letter of the App List with its apps. */
data class Letter(val letter: Char, val apps: List<App>)

/** Where names that start with no letter of the alphabet go. */
const val OTHER_LETTER = '#'

const val ALPHABET = "abcdefghijklmnopqrstuvwxyz"

fun String.folded(): String = Normalizer.normalize(this, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

fun letterOf(name: String): Char = name.trim().folded().firstOrNull()?.takeIf { it in ALPHABET } ?: OTHER_LETTER

fun byLetter(apps: List<App>): List<Letter> {
    val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
    return apps.sortedWith { a, b -> collator.compare(a.name, b.name) }
        .groupBy { letterOf(it.name) }
        .map { (letter, group) -> Letter(letter, group) }
        .sortedBy { if (it.letter == OTHER_LETTER) Char.MIN_VALUE else it.letter }
}

data class Person(val name: String, val uri: String)

data class SettingEntry(val name: String, val action: String)

/** What a search finds, each kind under its own heading. */
data class SearchResults(val apps: List<App> = emptyList(), val people: List<Person> = emptyList(), val settings: List<SettingEntry> = emptyList()) {
    val isEmpty get() = apps.isEmpty() && people.isEmpty() && settings.isEmpty()
}

/** How well a name answers a query: 0 when it starts with it, 1 when one of its words does, 2 when it holds it. Null when it does not. */
fun matchRank(name: String, query: String): Int? {
    val text = name.folded()
    val wanted = query.trim().folded()
    return when {
        wanted.isEmpty() -> null
        text.startsWith(wanted) -> 0
        text.split(' ', '-', '.').any { it.startsWith(wanted) } -> 1
        wanted in text -> 2
        else -> null
    }
}

fun <T> List<T>.search(query: String, name: (T) -> String): List<T> =
    mapNotNull { item -> matchRank(name(item), query)?.let { it to item } }.sortedWith(compareBy({ it.first }, { name(it.second).folded() })).map { it.second }
