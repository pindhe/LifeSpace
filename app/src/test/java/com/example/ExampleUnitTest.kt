package com.example

import com.example.data.preferences.AppLanguage
import com.example.data.preferences.hashPassword
import com.example.localization.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun english_and_somali_localizations_are_distinct_and_non_empty() {
        val en = stringsFor(AppLanguage.EN)
        val so = stringsFor(AppLanguage.SO)
        assertEquals("LifeSpace", en.appName)
        assertEquals("LifeSpace", so.appName)
        assertTrue(en.tagline.isNotBlank())
        assertTrue(so.tagline.isNotBlank())
        assertNotEquals(en.navTasks, so.navTasks)
        assertNotEquals(en.navNotes, so.navNotes)
        assertNotEquals(en.emptyTasksTitle, so.emptyTasksTitle)
    }

    @Test
    fun password_hashing_is_deterministic_and_unique() {
        val h1 = hashPassword("LifeSpace2026!")
        val h2 = hashPassword("LifeSpace2026!")
        val h3 = hashPassword("DifferentPass")
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
        assertEquals(64, h1.length)
    }
}
