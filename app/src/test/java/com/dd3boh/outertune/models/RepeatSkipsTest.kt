/*
 * Copyright (C) 2026 InterTune
 *
 * SPDX-License-Identifier: GPL-3.0
 */

package com.dd3boh.outertune.models

import com.dd3boh.outertune.engine.KnownSong
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The songs Skip rules' switch passes over: known by their id, and by another upload of the same
 * song, the way a ban is, and nothing at all until one is read.
 */
class RepeatSkipsTest {
    @Test
    fun `a kept song is known by its id and by another upload of it`() {
        val skips = RepeatSkips.of(listOf(KnownSong("a", "Song (Official Video)", "Artist")))
        assertEquals(1, skips.size)
        assertTrue(skips.covers("a", "Anything", null))
        assertTrue(skips.covers("b", "Song", "Artist"))
        assertFalse(skips.covers("b", "Song", "Other Artist"))
        assertFalse(skips.covers("b", "Another Song", "Artist"))
    }

    @Test
    fun `nothing read covers nothing`() {
        assertTrue(RepeatSkips.NONE.isEmpty)
        assertFalse(RepeatSkips.NONE.covers("a", "Song", "Artist"))
    }

    @Test
    fun `a title with nothing to compare matches only itself`() {
        val skips = RepeatSkips.of(listOf(KnownSong("a", "[Official Video]", "Artist")))
        assertTrue(skips.has("a"))
        assertFalse(skips.covers("b", "[Official Video]", "Artist"))
    }
}
