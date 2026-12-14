/*
 * Copyright (C) 2026 InterTune
 *
 * SPDX-License-Identifier: GPL-3.0
 */

package com.dd3boh.outertune.models

import androidx.datastore.preferences.core.Preferences
import com.dd3boh.outertune.constants.ShuffleArtistGapKey
import com.dd3boh.outertune.constants.ShuffleHeardDaysKey
import com.dd3boh.outertune.constants.SkipThemForMeKey
import com.dd3boh.outertune.engine.HeardSet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Skip rules: what the player does about songs the listener keeps skipping, and how a shuffle is
 * ordered so that it does not feel like the same few artists over and over.
 *
 * The page is Settings > Recommendations > Skip rules. [skipThemForMe] is the switch under Songs
 * you keep skipping (the songs themselves come from [RepeatSkips]); [artistGapSongs] and
 * [heardDays] are the two choices under Fresher shuffle, 0 meaning off.
 *
 * The rules apply to what the player does by itself: [skipThemForMe] to any song the player comes
 * to on its own, and [artistGapSongs]/[heardDays] to a shuffle and to the mixes the app picks for
 * the listener (a radio's songs, ordered by FresherShuffle). A song the listener chose to play is
 * never passed over, whatever these say.
 *
 * Read by the player and by a queue's shuffle, which have no settings screen of their own to
 * follow, so [current] is set by App at start and at every change, the way ContentFilter is.
 */
data class SkipRules(
    /** Skip a song the listener has skipped early several times, when the player comes to it. */
    val skipThemForMe: Boolean = false,
    /** How many other songs must play before the same artist may again: 0, 3, 5, 10 or 15. */
    val artistGapSongs: Int = 0,
    /** Songs heard in this many days go to the back of a shuffle: 0, 1, 3, 7 or 14. */
    val heardDays: Int = 0,
) {
    /** Whether a shuffle is ordered any differently from a plain one. */
    val freshensShuffle: Boolean get() = artistGapSongs > 0 || heardDays > 0

    companion object {
        /** The choices under "Wait before playing the same artist again", in the order the chips show them. */
        val GAPS = listOf(0, 3, 5, 10, 15)

        /** The choices under "Leave out songs you heard recently", in the order the chips show them. */
        val DAYS = listOf(0, 1, 3, 7, 14)

        /** One day in milliseconds, for [heardDays]. */
        const val DAY_MS = 24L * 60 * 60 * 1000

        fun of(preferences: Preferences) =
            SkipRules(
                skipThemForMe = preferences[SkipThemForMeKey] ?: false,
                artistGapSongs = (preferences[ShuffleArtistGapKey] ?: 0).takeIf { it in GAPS } ?: 0,
                heardDays = (preferences[ShuffleHeardDaysKey] ?: 0).takeIf { it in DAYS } ?: 0,
            )

        private val state = MutableStateFlow(SkipRules())

        /** The rules as they stand, followed by App from the settings. */
        val changes: StateFlow<SkipRules> = state

        /** Read by the player and the queue, which have no settings of their own to follow. */
        var current: SkipRules
            get() = state.value
            set(value) {
                state.value = value
            }
    }
}

/**
 * What the skip rules remember right now, away from the settings:
 *
 * - [recent], the songs heard inside [SkipRules.heardDays], as a shuffle leaves them for later.
 * - [repeatSkips], the songs skipped early enough times to be skipped by the player itself.
 *
 * Both are read from the database by App, so the player and a shuffle never wait on a query, and
 * both are empty until the database answers: a build that fails to read them then behaves as if
 * the rules were off, which is the app as it was.
 */
object SkipMemory {
    /** Songs heard lately, empty when Leave out songs you heard recently is off. */
    @Volatile
    var recent: HeardSet = HeardSet.EMPTY

    /** The songs the listener keeps skipping, empty until read. */
    @Volatile
    var repeatSkips: RepeatSkips = RepeatSkips.NONE
}
