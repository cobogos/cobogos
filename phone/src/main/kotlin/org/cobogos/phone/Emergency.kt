package org.cobogos.phone

/** Who comes when a number is called. */
enum class Help { Police, Ambulance, Fire }

/** A number that Android knows as one for emergencies, and who it says comes. */
data class EmergencyNumber(val number: String, val help: Set<Help>)

/**
 * One number for each kind of help, in the order Android gives them. A number that calls more than one is there once.
 * Where no number says who comes, the first that Android knows is offered for everything.
 */
fun List<EmergencyNumber>.offered(): List<EmergencyNumber> {
    val chosen = LinkedHashMap<String, MutableSet<Help>>()
    for (help in Help.entries) find { help in it.help }?.let { chosen.getOrPut(it.number, ::mutableSetOf) += help }
    return chosen.map { (number, help) -> EmergencyNumber(number, help) }.ifEmpty { take(1) }
}
