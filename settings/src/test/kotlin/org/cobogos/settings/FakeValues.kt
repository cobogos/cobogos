package org.cobogos.settings

import androidx.compose.runtime.mutableStateMapOf

/** Values that no phone keeps. */
class FakeValues(vararg first: Pair<Key, String>) : Values {
    private val kept = mutableStateMapOf(*first)
    val missing = mutableSetOf<Key>()

    override fun get(key: Key) = kept[key] ?: key.factory
    override fun set(key: Key, value: String) { kept[key] = value }
    override fun has(key: Key) = key !in missing
}
