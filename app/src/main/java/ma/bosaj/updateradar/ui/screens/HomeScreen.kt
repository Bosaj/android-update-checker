package ma.bosaj.updateradar.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ma.bosaj.updateradar.R
import ma.bosaj.updateradar.data.AppChange
import ma.bosaj.updateradar.data.InstalledApp
import ma.bosaj.updateradar.data.Radar
import ma.bosaj.updateradar.data.RadarSettings
import ma.bosaj.updateradar.data.Store
import ma.bosaj.updateradar.helper.StoreHelperService
import ma.bosaj.updateradar.ui.RadarViewModel
import ma.bosaj.updateradar.ui.Screen
import ma.bosaj.updateradar.ui.Tab as RadarTab
import ma.bosaj.updateradar.ui.UiState
import ma.bosaj.updateradar.ui.components.AppIcon
import ma.bosaj.updateradar.ui.components.FreshDot
import ma.bosaj.updateradar.ui.components.HelperDisclosure
import ma.bosaj.updateradar.ui.components.OnlineDisclosure
import ma.bosaj.updateradar.ui.components.RadarScope
import ma.bosaj.updateradar.ui.components.Stat
import ma.bosaj.updateradar.ui.components.StoreChip
import ma.bosaj.updateradar.ui.components.daysAgo
import ma.bosaj.updateradar.ui.components.updatedLabel
import ma.bosaj.updateradar.ui.components.freshColor
import ma.bosaj.updateradar.ui.components.localCount
import ma.bosaj.updateradar.ui.components.storeName
import ma.bosaj.updateradar.ui.theme.LocalRadar
import ma.bosaj.updateradar.util.StoreLinks
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(vm: RadarViewModel, ui: UiState, s: RadarSettings) {
    val listState = rememberLazyListState()
    // When a helper run ends, its result card sits near the top: scroll there so it is seen.
    val helperFinishedAt = StoreHelperService.progress.collectAsStateWithLifecycle().value.finishedAt
    LaunchedEffect(helperFinishedAt) {
        if (helperFinishedAt != 0L) {
            // Scan again at once: the run may have woken apps or updated some.
            vm.refresh()
            listState.animateScrollToItem(0)
        }
    }
    val now = remember(ui.apps) { System.currentTimeMillis() }
    val summary = remember(ui.apps, s) { Radar.summary(ui.apps, now, s.agingAfterDays, s.staleAfterDays, s.ignored) }
    val list = remember(ui.apps, ui.filter, ui.sort, s) {
        Radar.apply(ui.apps, ui.filter, ui.sort, now, s.agingAfterDays, s.staleAfterDays, s.ignored)
    }
    val radar = LocalRadar.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.app_name), fontWeight = FontWeight.Black)
                        if (s.lastScanAt > 0) {
                            Text(
                                stringResource(R.string.last_scan, DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(s.lastScanAt))),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { vm.refresh() }) { Icon(Icons.Rounded.Refresh, stringResource(R.string.refresh)) }
                    IconButton(onClick = { vm.go(Screen.SETTINGS) }) { Icon(Icons.Rounded.Settings, stringResource(R.string.settings)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            if (summary.stale > 0 && ui.tab == RadarTab.APPS) {
                ExtendedFloatingActionButton(
                    onClick = { vm.startReview() },
                    icon = { Icon(Icons.Rounded.Update, null) },
                    text = { Text(pluralStringResource(R.plurals.review_stale, summary.stale, summary.stale)) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        LazyColumn(
            // Centred and capped on tablets and in landscape, full width on phones.
            Modifier.fillMaxSize().padding(pad).wrapContentWidth().widthIn(max = 720.dp),
            state = listState,
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            item {
                if (ui.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                Box(Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                    // In landscape the radar is capped to about half the screen height, so the actions stay in view.
                    val radarMax = minOf(320, LocalConfiguration.current.screenHeightDp * 55 / 100).dp
                    RadarScope(ui.apps.filter { it.packageName !in s.ignored }, now, s.agingAfterDays, s.staleAfterDays, Modifier.widthIn(max = radarMax).fillMaxWidth()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                localCount(summary.stale),
                                // No negative tracking: Android skips it for Arabic-Indic digits, so the text would be measured too narrow.
                                style = MaterialTheme.typography.displaySmall.copy(letterSpacing = 0.sp),
                                maxLines = 1,
                                color = if (summary.stale > 0) radar.stale else radar.fresh,
                            )
                            Text(
                                pluralStringResource(R.plurals.stale_caption, summary.stale, s.staleAfterDays),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                // Blips start at 46% of the radius, so the caption stays inside that circle.
                                modifier = Modifier.width(radarMax * 0.44f),
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Stat(summary.fresh, stringResource(R.string.fresh), radar.fresh, Modifier.clickable { vm.onlyStale(false); vm.sort(Radar.Sort.RECENT) })
                    Stat(summary.aging, stringResource(R.string.aging), radar.aging)
                    Stat(summary.stale, stringResource(R.string.stale), radar.stale, Modifier.clickable { vm.onlyStale(!ui.filter.onlyStale) })
                    Stat(summary.total, stringResource(R.string.total), MaterialTheme.colorScheme.onSurface)
                }
                HelperResult(vm)
                OnlineCard(vm, ui, s, summary.updates)
                if (summary.asleep > 0) AsleepCard(vm, ui, summary.asleep)
                HonestyCard(vm, ui, summary.stale)
                TabRow(selectedTabIndex = ui.tab.ordinal, containerColor = MaterialTheme.colorScheme.background) {
                    Tab(ui.tab == RadarTab.APPS, onClick = { vm.tab(RadarTab.APPS) }, text = { Text(stringResource(R.string.tab_apps)) })
                    Tab(ui.tab == RadarTab.UPDATES, onClick = { vm.tab(RadarTab.UPDATES) }, text = {
                        Text(if (ui.feed.isEmpty()) stringResource(R.string.tab_updates) else stringResource(R.string.tab_updates_count, ui.feed.size))
                    })
                }
            }

            if (ui.tab == RadarTab.APPS) {
                item { Filters(vm, ui, summary) }
                if (list.any { it.launchable }) item { OpenOneByOne(vm, ui, list) }
                if (list.isEmpty() && !ui.loading) item {
                    if (ui.apps.isEmpty() && !s.includeSystem) {
                        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.empty_none), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = { vm.setIncludeSystem(true) }) { Text(stringResource(R.string.include_system)) }
                        }
                    } else {
                        Empty(stringResource(R.string.empty_filter))
                    }
                }
                items(list, key = { it.packageName }) { app ->
                    AppRow(app, now, s, vm, Modifier.animateItem())
                }
            } else {
                if (ui.feed.isEmpty()) item { Empty(stringResource(R.string.empty_feed)) }
                else item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { vm.clearFeed() }) { Text(stringResource(R.string.clear_feed)) }
                    }
                }
                items(ui.feed, key = { it.packageName + it.toVersion }) { c -> ChangeRow(c, vm, ui) }
            }
        }
    }
}

/** Explains why the app cannot update others, and offers each store's "Update all" page instead of 200 single taps. */
@Composable
private fun HonestyCard(vm: RadarViewModel, ui: UiState, stale: Int) {
    val context = LocalContext.current
    val galaxyInstalled = ui.galaxyInstalled
    var disclose by remember { mutableStateOf(false) }
    if (disclose) HelperDisclosure { disclose = false }
    val onCheckAll = { if (!(ui.helperEnabled && vm.checkAllWithHelper())) vm.startReview(auto = true) }
    Card(
        Modifier.fillMaxWidth().padding(16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.honesty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(14.dp))
            if (ui.helperEnabled) {
                // One tap for everything: the helper presses the stores' own Update buttons.
                Button(onClick = { if (!vm.updateEverything()) disclose = true }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Icon(Icons.Rounded.TouchApp, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.update_everything), fontWeight = FontWeight.Bold)
                }
                Text(stringResource(R.string.update_everything_hint), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, bottom = 4.dp))
                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = { StoreLinks.openUpdatesPage(context, Store.PLAY) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Icon(Icons.Rounded.Update, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.update_all_play))
                }
            } else {
                Button(onClick = { StoreLinks.openUpdatesPage(context, Store.PLAY) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Icon(Icons.Rounded.Update, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.update_all_play), fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(onClick = { disclose = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Icon(Icons.Rounded.TouchApp, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.helper_turn_on))
                }
                Text(stringResource(R.string.helper_desc_off), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            }
            if (galaxyInstalled && !ui.helperEnabled) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { StoreLinks.openUpdatesPage(context, Store.GALAXY) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text(stringResource(R.string.update_all_galaxy))
                }
            }
            if (stale > 0) {
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(onClick = onCheckAll, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(pluralStringResource(R.plurals.check_all, stale, stale))
                }
            }
            Text(
                stringResource(if (galaxyInstalled) R.string.update_all_hint_galaxy else R.string.update_all_hint),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
            Text(
                stringResource(R.string.update_all_note),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

/** Live progress of a one-tap run, then its summary until dismissed. */
@Composable
private fun HelperResult(vm: RadarViewModel) {
    val p by StoreHelperService.progress.collectAsStateWithLifecycle()
    if (!p.running && p.finishedAt == 0L) return
    Card(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            if (p.running) {
                val n = (p.done + 1).coerceAtMost(p.total)
                Text(
                    stringResource(
                        when {
                            p.wakeRun -> R.string.helper_overlay_wake
                            p.launchRun -> R.string.helper_overlay_open
                            else -> R.string.helper_running
                        },
                        n,
                        p.total,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (p.current.isNotEmpty()) Text(p.current, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                LinearProgressIndicator(progress = { if (p.total == 0) 0f else p.done.toFloat() / p.total }, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp))
                OutlinedButton(onClick = vm::stopHelper) { Text(stringResource(R.string.stop)) }
            } else {
                Text(stringResource(R.string.helper_done_title), style = MaterialTheme.typography.titleMedium)
                if (p.playUpdateAll) Text(stringResource(R.string.helper_done_play), modifier = Modifier.padding(top = 4.dp))
                when {
                    p.wakeRun -> Text(stringResource(R.string.helper_done_wake, p.woken, p.unknown), modifier = Modifier.padding(top = 4.dp))
                    p.launchRun -> Text(stringResource(R.string.helper_done_open, p.opened, p.unknown), modifier = Modifier.padding(top = 4.dp))
                    else -> Text(stringResource(R.string.helper_done, p.updated, p.upToDate, p.unknown), modifier = Modifier.padding(top = 4.dp))
                }
                if (!p.wakeRun && p.woken > 0) Text(stringResource(R.string.helper_done_woken, p.woken), modifier = Modifier.padding(top = 4.dp))
                if (p.missing > 0) Text(stringResource(R.string.helper_done_missing, p.missing), modifier = Modifier.padding(top = 4.dp))
                TextButton(onClick = vm::acknowledgeHelper, modifier = Modifier.padding(top = 4.dp)) { Text(stringResource(R.string.close)) }
            }
        }
    }
}

/** The opt-in online check: an invitation while off, then its progress, its answer and "Update N apps". */
@Composable
private fun OnlineCard(vm: RadarViewModel, ui: UiState, s: RadarSettings, updates: Int) {
    var askOnline by remember { mutableStateOf(false) }
    var disclose by remember { mutableStateOf(false) }
    if (askOnline) OnlineDisclosure(onConfirm = { vm.setOnlineCheck(true) }, onDismiss = { askOnline = false })
    if (disclose) HelperDisclosure { disclose = false }
    Card(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CloudSync, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    when {
                        !s.onlineCheck -> stringResource(R.string.online_title)
                        updates > 0 -> pluralStringResource(R.plurals.updates_found, updates, updates)
                        else -> stringResource(R.string.online_setting)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
            }
            when {
                !s.onlineCheck -> {
                    Text(stringResource(R.string.online_desc), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                    FilledTonalButton(onClick = { askOnline = true }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(48.dp)) {
                        Text(stringResource(R.string.online_turn_on))
                    }
                }
                ui.onlineChecking -> {
                    Text(
                        stringResource(R.string.online_checking, ui.onlineDone, ui.onlineTotal),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    LinearProgressIndicator(
                        progress = { if (ui.onlineTotal == 0) 0f else ui.onlineDone.toFloat() / ui.onlineTotal },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                }
                else -> {
                    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (s.lastOnlineAt > 0) {
                            Text(
                                stringResource(R.string.online_last, DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(s.lastOnlineAt))),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        TextButton(onClick = vm::checkOnline) { Text(stringResource(R.string.online_check_now)) }
                    }
                    if (updates > 0) {
                        Button(
                            onClick = { if (!(ui.helperEnabled && vm.updateFound())) { if (ui.helperEnabled) vm.special(Radar.Special.UPDATES) else disclose = true } },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                        ) {
                            Icon(Icons.Rounded.TouchApp, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(pluralStringResource(R.plurals.update_found_button, updates, updates), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Apps the system put to sleep (Samsung's deep sleep): they get no store updates and cannot be opened, so
 * the helper wakes them on their App info pages. Also says how to stop the system doing it again.
 */
@Composable
private fun AsleepCard(vm: RadarViewModel, ui: UiState, asleep: Int) {
    var disclose by remember { mutableStateOf(false) }
    if (disclose) HelperDisclosure { disclose = false }
    Card(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bedtime, null, tint = LocalRadar.current.aging, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text(pluralStringResource(R.plurals.asleep_title, asleep, asleep), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                stringResource(R.string.asleep_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { if (!(ui.helperEnabled && vm.wakeAsleep())) disclose = true },
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Rounded.WbSunny, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(pluralStringResource(R.plurals.wake_button, asleep, asleep), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (ui.filter.special != Radar.Special.ASLEEP) {
                    OutlinedButton(onClick = { vm.special(Radar.Special.ASLEEP) }, modifier = Modifier.height(48.dp)) {
                        Text(stringResource(R.string.filter_asleep), maxLines = 1)
                    }
                }
            }
            Text(
                stringResource(R.string.asleep_keep),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

/** Opens each app in the list for a few seconds, so each one's own update check runs, as done by hand. */
@Composable
private fun OpenOneByOne(vm: RadarViewModel, ui: UiState, list: List<InstalledApp>) {
    var disclose by remember { mutableStateOf(false) }
    if (disclose) HelperDisclosure { disclose = false }
    val count = list.count { it.launchable }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        OutlinedButton(
            onClick = { if (!(ui.helperEnabled && vm.openAppsOneByOne(list))) disclose = true },
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Icon(Icons.Rounded.Apps, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(pluralStringResource(R.plurals.open_one_by_one, count, count), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            stringResource(R.string.open_one_by_one_hint),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp, bottom = 8.dp),
        )
    }
}

@Composable
private fun Filters(vm: RadarViewModel, ui: UiState, summary: Radar.Summary) {
    val byStore = summary.byStore
    var sortOpen by remember { mutableStateOf(false) }
    Column(Modifier.padding(top = 8.dp)) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = ui.filter.query,
                onValueChange = vm::query,
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                placeholder = { Text(stringResource(R.string.search_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f),
            )
            Box {
                IconButton(onClick = { sortOpen = true }) { Icon(Icons.AutoMirrored.Rounded.Sort, stringResource(R.string.sort)) }
                DropdownMenu(sortOpen, onDismissRequest = { sortOpen = false }) {
                    val sorts = listOf(Radar.Sort.STALEST to R.string.sort_stalest, Radar.Sort.RECENT to R.string.sort_recent, Radar.Sort.NAME to R.string.sort_name) +
                        if (ui.usageAccess) listOf(Radar.Sort.USED to R.string.sort_used) else emptyList()
                    sorts.forEach { (sort, label) ->
                        DropdownMenuItem(
                            text = { Text(stringResource(label), fontWeight = if (ui.sort == sort) FontWeight.Bold else null) },
                            onClick = { vm.sort(sort); sortOpen = false },
                        )
                    }
                }
            }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    ui.filter.store == null && !ui.filter.onlyStale && ui.filter.special == null,
                    onClick = { vm.store(null); vm.onlyStale(false); vm.special(null) },
                    label = { Text(stringResource(R.string.all)) },
                )
            }
            if (summary.updates > 0 || ui.filter.special == Radar.Special.UPDATES) item {
                FilterChip(
                    ui.filter.special == Radar.Special.UPDATES,
                    onClick = { vm.special(if (ui.filter.special == Radar.Special.UPDATES) null else Radar.Special.UPDATES) },
                    label = { Text(stringResource(R.string.store_count, stringResource(R.string.filter_updates), summary.updates)) },
                )
            }
            if (summary.notInStore > 0 || ui.filter.special == Radar.Special.NOT_IN_STORE) item {
                FilterChip(
                    ui.filter.special == Radar.Special.NOT_IN_STORE,
                    onClick = { vm.special(if (ui.filter.special == Radar.Special.NOT_IN_STORE) null else Radar.Special.NOT_IN_STORE) },
                    label = { Text(stringResource(R.string.store_count, stringResource(R.string.filter_not_in_store), summary.notInStore)) },
                )
            }
            if (summary.asleep > 0 || ui.filter.special == Radar.Special.ASLEEP) item {
                FilterChip(
                    ui.filter.special == Radar.Special.ASLEEP,
                    onClick = { vm.special(if (ui.filter.special == Radar.Special.ASLEEP) null else Radar.Special.ASLEEP) },
                    label = { Text(stringResource(R.string.store_count, stringResource(R.string.filter_asleep), summary.asleep)) },
                )
            }
            item {
                FilterChip(ui.filter.onlyStale, onClick = { vm.onlyStale(!ui.filter.onlyStale) }, label = { Text(stringResource(R.string.only_stale)) })
            }
            items(byStore.entries.sortedByDescending { it.value }.map { it.key }) { st ->
                FilterChip(
                    ui.filter.store == st,
                    onClick = { vm.store(if (ui.filter.store == st) null else st) },
                    label = { Text(stringResource(R.string.store_count, storeName(st), byStore[st] ?: 0)) },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppRow(app: InstalledApp, now: Long, s: RadarSettings, vm: RadarViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val f = Radar.freshness(app, now, s.agingAfterDays, s.staleAfterDays)
    Row(
        modifier
            .fillMaxWidth()
            .clickable { vm.select(app) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app.packageName, loader = vm.repo.scanner::icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(app.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                FreshDot(f)
                Spacer(Modifier.width(6.dp))
                Text(
                    updatedLabel(app, now),
                    style = MaterialTheme.typography.bodyMedium,
                    color = freshColor(f),
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                StoreChip(app.store)
                Spacer(Modifier.width(8.dp))
                val used = if (app.lastUsed > 0) "  ·  " + stringResource(R.string.used_ago, daysAgo(Radar.daysSince(app.lastUsed, now))) else ""
                Text("v${app.versionName}$used", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            // What the stores said online: a newer version, or no longer there.
            app.latestVersion?.let {
                Text(
                    stringResource(R.string.filter_updates) + "  ·  v$it",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = LocalRadar.current.stale,
                    modifier = Modifier.padding(top = 2.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (app.asleep) {
                Text(
                    stringResource(R.string.asleep_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = LocalRadar.current.aging,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            if (app.notInStore) {
                Text(
                    // For an app installed outside the stores, "not found" means Play Store never had it.
                    stringResource(if (app.outsideStores) R.string.not_on_play_label else R.string.not_in_store_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        IconButton(onClick = { StoreLinks.openStorePage(context, app.packageName, app.store, vm.ui.value.galaxyInstalled) }) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, stringResource(R.string.open_store_for, app.label), tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ChangeRow(c: AppChange, vm: RadarViewModel, ui: UiState) {
    val app = ui.apps.firstOrNull { it.packageName == c.packageName }
    Row(
        Modifier.fillMaxWidth().clickable(enabled = app != null) { app?.let(vm::select) }.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(c.packageName, loader = vm.repo.scanner::icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(c.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${c.fromVersion}  →  ${c.toVersion}", style = MaterialTheme.typography.bodyMedium, color = LocalRadar.current.fresh, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(c.at)), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Empty(text: String) {
    Text(text, Modifier.fillMaxWidth().padding(32.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
