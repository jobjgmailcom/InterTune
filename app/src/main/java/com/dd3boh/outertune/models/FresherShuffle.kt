/*
 * Copyright (C) 2026 InterTune
 *
 * SPDX-License-Identifier: GPL-3.0
 */

package com.dd3boh.outertune.models

import com.dd3boh.outertune.engine.HeardSet
import kotlin.random.Random

/**
 * The play order of a shuffle under Skip rules' Fresher shuffle, and of the songs the app picks
 * for a radio or a mix: the same songs, ordered so that it does not feel like the same few
 * artists over and over.
 *
 * Two things it can do to a queue, whichever the listener asked for:
 *
 * - **Wait before playing the same artist again.** After a song, the artists of the songs before
 *   it are left for a turn: with 3 songs, an artist may come back at the fifth place, not the
 *   second. When the queue holds too little of other artists to keep that, the wait gives way as
 *   late as it can rather than dropping songs: a short queue still plays whole.
 * - **Leave out songs you heard recently.** A song heard inside the window goes to the back of the
 *   queue, after every song not heard, in a shuffled order of its own. It is not taken out: a
 *   queue of songs all heard lately is the same queue, only shuffled, and nothing the listener put
 *   there disappears. It still waits for its artist as everything else does.
 *
 * The first song stays first when the queue was shuffled around a song playing ([keepFirst]), as
 * the shuffle does when the button is pressed mid-song.
 *
 * The result is [order], the place in play order of each song by its place in the queue, as
 * MultiQueueObject.shufflePlayOrder takes it; a full shuffle of 0 until the size whatever the
 * rules, so a queue is never played twice.
 */
object FresherShuffle {
    /** One song of a queue, as much of it as the order needs. */
    data class Song(
        val id: String,
        val title: String?,
        val artist: String?,
    )

    /**
     * @param songs the queue in its stored order.
     * @param keepFirst the song that must play first, or null for any.
     * @param artistGapSongs how many songs must play between two of one artist, 0 for no wait.
     * @param recent the songs heard lately, empty for none.
     * @param before the songs that play immediately before [songs], in play order: a page added to
     * the end of a queue is ordered against the songs already there, so the first new song cannot
     * bring back an artist the queue has just played.
     */
    fun order(
        songs: List<Song>,
        keepFirst: Int? = null,
        artistGapSongs: Int = 0,
        recent: HeardSet = HeardSet.EMPTY,
        before: List<Song> = emptyList(),
        random: Random = Random.Default,
    ): List<Int> {
        val n = songs.size
        if (n == 0) return emptyList()
        val first = keepFirst?.takeIf { it in songs.indices }
        val gap = artistGapSongs.coerceAtLeast(0)
        val place = IntArray(n) { -1 }
        var position = 0
        val lastArtists = ArrayDeque<String>()
        if (gap > 0) {
            // The last [gap] songs that play before this block are the wait's first turn: a new
            // song by one of their artists waits like one already in the block.
            for (song in before.takeLast(gap)) lastArtists.addLast(artistOf(song))
        }
        if (first != null) {
            place[first] = position++
            // The song kept first is the one before every other, so its artist waits like any other.
            if (gap > 0) {
                lastArtists.addLast(artistOf(songs[first]))
                while (lastArtists.size > gap) lastArtists.removeFirst()
            }
        }

        // What was not heard lately goes first; with nothing else, the heard songs are all there is.
        val fresh = ArrayList<Int>(n)
        val heard = ArrayList<Int>()
        for (i in songs.indices) {
            if (i == first) continue
            if (recent.knows(songs[i].id, songs[i].title, songs[i].artist)) heard += i else fresh += i
        }
        val groups =
            when {
                fresh.isEmpty() -> listOf(heard)
                heard.isEmpty() -> listOf(fresh)
                else -> listOf(fresh, heard)
            }

        for (group in groups) {
            val left = group.toMutableList()
            while (left.isNotEmpty()) {
                // Every artist of the last [gap] songs is out, unless that would leave nothing:
                // then the wait gives way for one song and starts again from there.
                val candidates = if (gap == 0) left else left.filter { song -> artistOf(songs[song]) !in lastArtists }
                val pick = (candidates.ifEmpty { left }).random(random)
                left.remove(pick)
                place[pick] = position++
                if (gap > 0) {
                    lastArtists.addLast(artistOf(songs[pick]))
                    while (lastArtists.size > gap) lastArtists.removeFirst()
                }
            }
        }
        return place.toList()
    }

    /**
     * The artist a song counts as for the wait: its first artist's name, lower case. A song with no
     * artist belongs to nobody, so it never keeps another song of no artist back.
     */
    private fun artistOf(song: Song): String =
        song.artist
            ?.trim()
            ?.lowercase()
            ?.takeIf { it.isNotEmpty() } ?: "\u0000" + song.id
}
