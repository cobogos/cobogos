package org.cobogos.settings

import org.cobogos.brise.PIVOT_LIMIT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IndexTest {
    private val index get() = Index(RuntimeEnvironment.getApplication()::getString)
    private fun names(text: String) = index.find(text).map { it.name }

    @Test
    fun `nothing written shows the categories, in order`() {
        assertEquals(Category.entries.toList(), index.find("  ").map { it.category })
    }

    @Test
    fun `a setting is found by its name, and says where it is`() {
        assertEquals(listOf(Found(Category.Display, 2, "Night light", "Display, Night")), index.find("NIGHT li"))
    }

    @Test
    fun `a category comes before what is in it`() = assertEquals(listOf("Battery", "Battery saver", "What used the battery"), names("bat"))

    @Test
    fun `words are found in any order`() = assertEquals(listOf("Text size and bold text"), names("bold size"))

    @Test
    fun `what is not there finds nothing`() = assertEquals(emptyList<String>(), names("zebra"))

    @Test
    @Config(qualifiers = "pt-rBR")
    fun `accents need not be written`() = assertTrue("Acessibilidade" in names("audicao"))

    @Test
    fun `every category fits a Pivot, and every section has something`() = Category.entries.forEach { category ->
        assertTrue(category.name, category.sections.size in 1..PIVOT_LIMIT)
        category.sections.forEach { assertTrue(category.name, it.entries.isNotEmpty()) }
    }
}
