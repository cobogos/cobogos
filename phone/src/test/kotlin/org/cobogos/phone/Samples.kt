package org.cobogos.phone

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.cobogos.phone.ui.Asks
import org.cobogos.phone.ui.EmergencyAsks
import org.cobogos.phone.ui.Known

/** Every person and number here is made up. */
internal val ZONE: ZoneId = ZoneId.of("America/Recife")
internal val TODAY: LocalDate = LocalDate.of(2027, 1, 4)
internal val NOW: Instant = TODAY.atTime(15, 0).atZone(ZONE).toInstant()

private fun person(id: Long, name: String, number: String, favorite: Boolean = false) = Person(id, name, name, listOf(number), favorite)
private fun call(id: Long, number: String, kind: Kind, daysAgo: Long, hour: Int, minute: Int) = Recent(listOf(id), number, null, kind, TODAY.minusDays(daysAgo).atTime(hour, minute).atZone(ZONE).toInstant())

internal val SAMPLE = Known(
    listOf(
        person(1, "Ana", "81 5550 0142", true), person(2, "Bruno", "81 5550 0177", true), person(3, "Carla", "81 5550 0113"), person(4, "Davi", "81 5550 0165"),
        person(5, "Helena", "81 5550 0198", true), person(6, "Marina", "81 5550 0121", true), person(7, "Rafael", "81 5550 0134", true), person(8, "Tereza", "81 5550 0186"),
    ),
    listOf(
        call(1, "8155500121", Kind.Missed, 0, 14, 2), call(2, "8155500121", Kind.Missed, 0, 14, 0), call(3, "8155500109", Kind.Missed, 0, 11, 40), call(4, "8155500142", Kind.Outgoing, 0, 9, 15),
        call(5, "", Kind.Declined, 1, 20, 31), call(6, "8155500198", Kind.Outgoing, 1, 18, 5), call(7, "8155500186", Kind.Incoming, 3, 12, 20),
    ),
)

internal class FakeAsks(private val asked: MutableList<String> = mutableListOf()) : Asks {
    override fun call(number: String) { asked += "call $number" }
    override fun voicemail() { asked += "voicemail" }
    override fun message(number: String) { asked += "message $number" }
    override fun keep(person: Person?, draft: Draft) { asked += "keep ${person?.name} ${draft.name} ${draft.numbers.filter(String::isNotBlank)}" }
    override fun favorite(person: Person, on: Boolean) { asked += "favorite ${person.name} $on" }
    override fun delete(person: Person) { asked += "delete ${person.name}" }
    override fun key(key: Char) { asked += "key $key" }
    override fun spell(number: String) = number.filter { it != ' ' }.let { if (it.length == 10) "${it.take(2)} ${it.substring(2, 6)} ${it.drop(6)}" else it }
    override fun becomePhoneApp() { asked += "become" }
}

internal val HELP = listOf(EmergencyNumber("190", setOf(Help.Police)), EmergencyNumber("192", setOf(Help.Ambulance)), EmergencyNumber("193", setOf(Help.Fire)))

internal class FakeEmergencyAsks(private val asked: MutableList<String> = mutableListOf()) : EmergencyAsks {
    override fun isEmergency(number: String) = number in setOf("112", "190", "192", "193")
    override fun call(number: String, offered: Boolean) { asked += "call $number $offered" }
    override fun key(key: Char) { asked += "key $key" }
    override val information = {}
}
