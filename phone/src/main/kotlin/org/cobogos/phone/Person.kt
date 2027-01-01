package org.cobogos.phone

/** Someone who can be called. [key] is how the contacts of Android find the same person later. */
data class Person(val id: Long, val key: String, val name: String, val numbers: List<String>, val favorite: Boolean)

/** How many digits it takes before a person is offered. */
private const val ENOUGH = 3

/** Whether it is worth offering to save it: it is long enough, and not a code. */
fun String.canBeSaved(): Boolean = count(Char::isDigit) >= ENOUGH && none { it == '*' || it == '#' }

/** The person whose number has these digits, and that number. */
fun List<Person>.matching(dialed: String): Pair<Person, String>? {
    if (dialed.any { it == '*' || it == '#' }) return null
    val digits = dialed.filter(Char::isDigit)
    if (digits.length < ENOUGH) return null
    return firstNotNullOfOrNull { person -> person.numbers.find { digits in it.filter(Char::isDigit) }?.let { person to it } }
}

/** As many digits at the end as tell two numbers apart, whatever the code of the country or area before them. */
private const val TELLING = 8

/** People by their numbers. Made once for each list, so that a line of the recent calls costs one look. */
class Numbers internal constructor(private val people: Map<String, Person>) {
    fun of(number: String): Person? = people[key(number)]
}

fun List<Person>.byNumber() = Numbers(buildMap { this@byNumber.forEach { person -> person.numbers.forEach { number -> key(number).let { if (it.isNotEmpty()) putIfAbsent(it, person) } } } })

private fun key(number: String): String = number.filter(Char::isDigit).takeLast(TELLING)
