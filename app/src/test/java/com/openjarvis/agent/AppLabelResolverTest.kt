package com.openjarvis.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppLabelResolverTest {

    @Test
    fun exactLabelWinsOverPartialMatches() {
        val apps = listOf(
            "com.example.music" to "Music",
            "com.example.music.player" to "Music Player"
        )

        assertEquals("com.example.music", AppLabelResolver.resolve(" MUSIC ", apps))
    }

    @Test
    fun uniquePartialLabelIsAccepted() {
        val apps = listOf(
            "com.example.calendar" to "Calendar",
            "com.example.camera" to "Camera"
        )

        assertEquals("com.example.calendar", AppLabelResolver.resolve("cal", apps))
    }

    @Test
    fun ambiguousPartialLabelIsRejected() {
        val apps = listOf(
            "com.example.music" to "Music",
            "com.example.music.player" to "Music Player"
        )

        assertNull(AppLabelResolver.resolve("music", apps))
    }

    @Test
    fun blankLabelIsRejected() {
        assertNull(AppLabelResolver.resolve("  ", listOf("com.example.app" to "App")))
    }

    @Test
    fun duplicatePackageEntriesDoNotCreateFalseAmbiguity() {
        val apps = listOf(
            "com.example.app" to "Example",
            "com.example.app" to "Example"
        )

        assertEquals("com.example.app", AppLabelResolver.resolve("example", apps))
    }
}
