/*
 * Copyright (C) 2026 InterTune
 *
 * SPDX-License-Identifier: GPL-3.0
 */

package com.dd3boh.outertune.ui.screens.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.dd3boh.outertune.R
import com.dd3boh.outertune.constants.ShuffleArtistGapKey
import com.dd3boh.outertune.constants.ShuffleHeardDaysKey
import com.dd3boh.outertune.constants.SkipThemForMeKey
import com.dd3boh.outertune.models.SkipRules
import com.dd3boh.outertune.ui.component.ChipsRow
import com.dd3boh.outertune.ui.component.ColumnWithContentPadding
import com.dd3boh.outertune.ui.component.ExplainedPreference
import com.dd3boh.outertune.ui.component.ExplainedSwitchPreference
import com.dd3boh.outertune.ui.component.FloatingTopBar
import com.dd3boh.outertune.ui.component.PreferenceEntry
import com.dd3boh.outertune.ui.component.PreferenceGroupTitle
import com.dd3boh.outertune.ui.menu.rememberArtistBlock
import com.dd3boh.outertune.utils.rememberPreference
import com.dd3boh.outertune.viewmodels.RecommendationsViewModel

/**
 * Hear less of what you skip: the songs and artists never to play, the songs the listener keeps
 * skipping, and how a shuffle is ordered so that it does not feel like the same few artists over
 * and over.
 *
 * The songs never to play are kept on Exclusions, one step further in, where each can be lifted:
 * the row here opens that page and says how many are in force. The switch and the two shuffle
 * choices are SkipRules, read by the player and by a queue's shuffle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkipRulesSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: RecommendationsViewModel = hiltViewModel(),
) {
    val (skipThemForMe, onSkipThemForMeChange) = rememberPreference(SkipThemForMeKey, defaultValue = false)
    val (artistGap, onArtistGapChange) = rememberPreference(ShuffleArtistGapKey, defaultValue = 0)
    val (heardDays, onHeardDaysChange) = rememberPreference(ShuffleHeardDaysKey, defaultValue = 0)
    val activeExclusions by viewModel.activeExclusions.collectAsState(initial = 0)
    val blocked = rememberArtistBlock()

    ColumnWithContentPadding(
        modifier = Modifier.fillMaxHeight(),
        columnModifier = Modifier.padding(horizontal = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.skip_rules_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )

        PreferenceGroupTitle(title = stringResource(R.string.skip_rules_never_play))
        ExplainedPreference(
            modifier = Modifier.settingRow(R.string.skip_rules_never_play_list),
            title = stringResource(R.string.skip_rules_never_play_list),
            explanation = stringResource(R.string.skip_rules_never_play_info),
            description =
                if (activeExclusions == 0) {
                    stringResource(R.string.skip_rules_never_play_empty)
                } else {
                    pluralStringResource(R.plurals.skip_rules_blocked_count, activeExclusions, activeExclusions)
                },
            onClick = { navController.toSettings("settings/recommendations/exclusions") },
        )
        ExplainedPreference(
            modifier = Modifier.settingRow(R.string.skip_rules_blocked_artists),
            title = stringResource(R.string.skip_rules_blocked_artists),
            explanation = stringResource(R.string.skip_rules_blocked_artists_info),
            description =
                if (blocked.isEmpty) {
                    stringResource(R.string.skip_rules_blocked_artists_none)
                } else {
                    pluralStringResource(R.plurals.skip_rules_blocked_count, blocked.artists.size, blocked.artists.size)
                },
            onClick = { navController.toSettings("settings/library/blocked_artists") },
        )
        Spacer(Modifier.height(16.dp))

        PreferenceGroupTitle(title = stringResource(R.string.skip_rules_skipping))
        ExplainedSwitchPreference(
            modifier = Modifier.settingRow(R.string.skip_rules_skip_for_me),
            title = stringResource(R.string.skip_rules_skip_for_me),
            explanation = stringResource(R.string.skip_rules_skip_for_me_info),
            description = stringResource(R.string.skip_rules_skip_for_me_description),
            checked = skipThemForMe,
            onCheckedChange = onSkipThemForMeChange,
        )
        Spacer(Modifier.height(16.dp))

        PreferenceGroupTitle(title = stringResource(R.string.skip_rules_fresher))
        PreferenceEntry(
            modifier = Modifier.settingRow(R.string.skip_rules_artist_gap),
            title = { Text(stringResource(R.string.skip_rules_artist_gap)) },
            description = stringResource(R.string.skip_rules_artist_gap_description),
            onClick = null,
        )
        ChipsRow(
            chips =
                SkipRules.GAPS.map { gap ->
                    gap to (
                        if (gap == 0) {
                            stringResource(R.string.skip_rules_off)
                        } else {
                            pluralStringResource(R.plurals.skip_rules_gap_songs, gap, gap)
                        }
                    )
                },
            currentValue = artistGap,
            onValueUpdate = onArtistGapChange,
        )
        Spacer(Modifier.height(8.dp))
        PreferenceEntry(
            modifier = Modifier.settingRow(R.string.skip_rules_heard),
            title = { Text(stringResource(R.string.skip_rules_heard)) },
            description = stringResource(R.string.skip_rules_heard_description),
            onClick = null,
        )
        ChipsRow(
            chips =
                SkipRules.DAYS.map { days ->
                    days to (
                        if (days == 0) {
                            stringResource(R.string.skip_rules_off)
                        } else {
                            pluralStringResource(R.plurals.skip_rules_heard_days, days, days)
                        }
                    )
                },
            currentValue = heardDays,
            onValueUpdate = onHeardDaysChange,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.skip_rules_footnote),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        Spacer(Modifier.height(16.dp))
    }

    FloatingTopBar(title = stringResource(R.string.skip_rules), navController = navController)
}
