/*
 * Copyright (C) 2026 InterTune
 *
 * SPDX-License-Identifier: GPL-3.0
 */

package com.dd3boh.outertune.models

import com.dd3boh.outertune.engine.HeardSet
import com.dd3boh.outertune.engine.KnownSong
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * The play order Skip rules' Fresher shuffle gives a queue: every song once, an artist kept apart
 * as far as the queue allows, and the songs heard lately at the back unless there is nothing else.
 */
class FresherShuffleTest {
    private fun song(
        id: Int,
        artist: String,
    ) = FresherShuffle.Song("id$id", "Song $id", artist)

    /** Where each song stands in play order, by its place in the queue. */
    private fun order(
        songs: List<FresherShuffle.Song>,
        gap: Int = 0,
        recent: HeardSet = HeardSet.EMPTY,
        keepFirst: Int? = null,
        before: List<FresherShuffle.Song> = emptyList(),
    ) = FresherShuffle.order(
        songs,
        keepFirst = keepFirst,
        artistGapSongs = gap,
        recent = recent,
        before = before,
        random = Random(7),
    )

    /** The songs that stay, in play order, with the excess of an artist left out. */
    private fun trimmed(
        songs: List<FresherShuffle.Song>,
        gap: Int,
        before: List<FresherShuffle.Song> = emptyList(),
        keepFirst: Int? = null,
        keepAtLeast: Int = FresherShuffle.KEEP_AT_LEAST,
    ) = FresherShuffle.trimmedOrder(
        songs,
        keepFirst = keepFirst,
        artistGapSongs = gap,
        before = before,
        keepAtLeast = keepAtLeast,
        random = Random(7),
    )

    /** No artist of [kept] comes back inside [gap] songs of itself, the queue before it included. */
    private fun assertWaits(
        songs: List<FresherShuffle.Song>,
        kept: List<Int>,
        gap: Int,
        before: List<FresherShuffle.Song> = emptyList(),
    ) {
        val play = before + kept.map { songs[it] }
        for (i in play.indices) {
            for (j in i + 1 until minOf(play.size, i + gap + 1)) {
                assertTrue(
                    "${play[i].artist} at $i then ${play[j].artist} at $j",
                    play[i].artist == null || play[j].artist == null || play[i].artist != play[j].artist,
                )
            }
        }
    }

    @Test
    fun `every song plays once, whatever the rules`() {
        val songs = (0 until 12).map { song(it, "Artist ${it % 3}") }
        assertEquals((0 until 12).toSet(), order(songs).toSet())
        assertEquals((0 until 12).toSet(), order(songs, gap = 5).toSet())
        assertEquals(
            (0 until 12).toSet(),
            order(songs, gap = 2, recent = HeardSet.of(listOf(KnownSong("id1", "Song 1", "Artist 1")))).toSet(),
        )
    }

    @Test
    fun `an artist waits as many songs as asked`() {
        val songs = (0 until 9).map { song(it, "Artist ${it % 3}") }
        val place = order(songs, gap = 2)
        for (artist in listOf("Artist 0", "Artist 1", "Artist 2")) {
            val heardAt =
                place
                    .withIndex()
                    .filter { songs[it.value].artist == artist }
                    .map { it.index }
                    .sorted()
            for ((before, after) in heardAt.zipWithNext()) {
                assertTrue("$artist at $before then $after", after - before >= 3)
            }
        }
    }

    @Test
    fun `a new block waits for the songs just before it`() {
        val before = listOf(song(0, "A"))
        val songs = listOf(song(1, "A"), song(2, "B"), song(3, "C"), song(4, "D"))

        // A is the artist of the song that plays last before the block, so it waits three songs.
        assertEquals(3, order(songs, gap = 3, before = before)[0])
    }

    @Test
    fun `the wait holds across the join of an added page`() {
        val before = listOf(song(0, "A"), song(1, "B"), song(2, "C"))
        val songs = listOf(song(3, "A"), song(4, "D"), song(5, "E"), song(6, "B"), song(7, "F"))
        val place = order(songs, gap = 2, before = before)
        val at = HashMap<String, MutableList<Int>>()
        before.forEachIndexed { i, song -> at.getOrPut(song.artist!!) { mutableListOf() }.add(i) }
        songs.forEachIndexed { i, song -> at.getOrPut(song.artist!!) { mutableListOf() }.add(before.size + place[i]) }
        for ((artist, places) in at) {
            for ((first, second) in places.sorted().zipWithNext()) {
                assertTrue("$artist at $first then $second", second - first >= 3)
            }
        }
    }

    @Test
    fun `a queue too short for the wait still plays whole`() {
        // Two artists only: waiting two songs between them leaves nothing, so the wait gives way.
        val songs = (0 until 6).map { song(it, if (it % 2 == 0) "A" else "B") }
        assertEquals((0 until 6).toSet(), order(songs, gap = 5).toSet())
        // Nor does the mix's trimming take any of them: under the floor the wait gives way.
        assertEquals(6, trimmed(songs, gap = 5).size)
    }

    @Test
    fun `a mix leaves out the excess of an artist and keeps the wait`() {
        // Three artists ten times each, thirty more artists once: the wait of ten has no room for
        // the excess, so it stays out and the rest keep it.
        val dominant =
            (0 until 3).flatMap { artist -> (0 until 10).map { song(artist * 100 + it, "Artist $artist") } }
        val varied = (0 until 30).map { song(1000 + it, "Other $it") }
        val songs = (dominant + varied).shuffled(Random(3))

        val kept = trimmed(songs, gap = 10)

        assertWaits(songs, kept, 10)
        assertTrue("kept ${kept.size} of ${songs.size}", kept.size in FresherShuffle.KEEP_AT_LEAST until songs.size)
    }

    @Test
    fun `the song kept first is never left out`() {
        val songs = (0 until 40).map { song(it, if (it % 2 == 0) "A" else "B") }
        val kept = trimmed(songs, gap = 3, keepFirst = 7)
        assertEquals(7, kept.first())
    }

    @Test
    fun `a page keeps the wait from the queue before it, its excess left out`() {
        val before = (0 until 6).map { song(500 + it, "Before $it") }
        val songs = List(40) { song(it, if (it % 2 == 0) "A" else "B") }
        val kept = trimmed(songs, gap = 5, before = before, keepAtLeast = 1)

        assertWaits(songs, kept, 5, before)
        assertTrue("kept ${kept.size}", kept.size in 2 until 40)
    }

    @Test
    fun `songs heard lately go after the rest`() {
        val songs = (0 until 5).map { song(it, "Artist $it") }
        val recent = HeardSet.of(listOf(KnownSong("id1", "Song 1", "Artist 1")))
        assertEquals(4, order(songs, recent = recent)[1])
    }

    @Test
    fun `a queue of songs all heard lately is shuffled as it is`() {
        val songs = (0 until 4).map { song(it, "Artist $it") }
        val recent = HeardSet.of(songs.map { KnownSong(it.id, it.title, it.artist) })
        assertEquals((0 until 4).toSet(), order(songs, recent = recent).toSet())
    }

    @Test
    fun `the song playing stays first when it must`() {
        val songs = (0 until 6).map { song(it, "Artist ${it % 2}") }
        assertEquals(0, order(songs, gap = 1, keepFirst = 3)[3])
    }

    @Test
    fun `an empty queue is an empty order`() {
        assertEquals(emptyList<Int>(), order(emptyList()))
    }
}
