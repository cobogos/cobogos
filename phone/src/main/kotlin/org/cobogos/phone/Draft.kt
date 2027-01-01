package org.cobogos.phone

/** What is written about someone before it is kept. */
data class Draft(val name: String, val numbers: List<String>) {
    /** A person here is someone to call: without a name or a number there is nothing to keep. */
    val canBeKept: Boolean get() = name.isNotBlank() && numbers.any(String::isNotBlank)
}

fun Person.draft() = Draft(name, numbers)

/** What changed in the numbers of someone. */
data class Changes(val removed: List<String> = emptyList(), val changed: List<Pair<String, String>> = emptyList(), val added: List<String> = emptyList())

/** Each number keeps its place in the editor. One that was emptied is removed, and those after the last are new. */
fun changes(before: List<String>, after: List<String>) = Changes(
    removed = before.filterIndexed { index, _ -> after.getOrNull(index).isNullOrBlank() },
    changed = before.mapIndexedNotNull { index, old -> after.getOrNull(index)?.trim()?.takeIf { it.isNotEmpty() && it != old }?.let { old to it } },
    added = after.drop(before.size).map(String::trim).filter(String::isNotEmpty),
)

/** Whether two writings are of one number, such as the same one from two accounts. */
fun sameNumber(one: String, other: String): Boolean = digits(one) == digits(other)

private fun digits(number: String) = number.filter { it.isDigit() || it == '+' }
