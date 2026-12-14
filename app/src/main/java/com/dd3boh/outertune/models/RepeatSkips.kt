/*
 * Copyright (C) 2026 InterTune
 *
 * SPDX-License-Identifier: GPL-3.0
 */

package com.dd3boh.outertune.models

import com.dd3boh.outertune.engine.KnownSong
import com.dd3boh.outertune.engine.versionKey

/**
 * The songs the listener keeps skipping, as Skip rules uses them: skipped before half of them was
 * heard (or before half a minute, its length unknown) several times inside the window, and not
 * played to the end since.
 *
 * Skipping them for the listener is Skip rules' switch. A song is known by its id, and its other
 * uploads by its title and first artist ([versionKey]), the way a song not to play is known
 * (DontPlay): a radio brings the video of a song as readily as the song. A song the library has no
 * artist for is known by its id alone.
 */
class RepeatSkips private constructor(
    private val ids: Set<String>,
    private val keys: Set<String>,
) {
    val isEmpty: Boolean get() = ids.isEmpty() && keys.isEmpty()

    /** How many songs were read, each once. */
    val size: Int get() = ids.size

    /** Whether the listener keeps skipping this song, by this upload or another of the same song. */
    fun covers(
        id: String,
        title: String?,
        artist: String?,
    ): Boolean = !isEmpty && (id in ids || (keys.isNotEmpty() && title != null && key(title, artist) in keys))

    /** Whether this very upload is one the listener keeps skipping. */
    fun has(id: String): Boolean = id in ids

    companion object {
        /** How many early skips make a song one to skip for the listener. */
        const val TIMES = 3

        /** How far back those skips are counted. */
        const val WINDOW_MS = 30L * 24 * 60 * 60 * 1000

        val NONE = RepeatSkips(emptySet(), emptySet())

        fun of(songs: Iterable<KnownSong>): RepeatSkips {
            val ids = HashSet<String>()
            val keys = HashSet<String>()
            for (song in songs) {
                ids += song.id
                key(song.title.orEmpty(), song.artistName)?.let { keys += it }
            }
            return if (ids.isEmpty()) NONE else RepeatSkips(ids, keys)
        }

        private fun key(
            title: String,
            artist: String?,
        ): String? {
            if (title.isBlank() || artist.isNullOrBlank()) return null
            return versionKey(title, artist).takeUnless { it.startsWith("|") }
        }
    }
}
