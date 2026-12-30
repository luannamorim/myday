package io.github.luannamorim.myday.ui.feature.today

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.luannamorim.myday.R
import io.github.luannamorim.myday.core.format.Dates
import io.github.luannamorim.myday.domain.day.DayLine
import io.github.luannamorim.myday.ui.common.openLink
import io.github.luannamorim.myday.ui.components.ContentMaxWidth
import io.github.luannamorim.myday.ui.components.MyDayCard
import io.github.luannamorim.myday.ui.components.SecondaryButton
import io.github.luannamorim.myday.ui.components.TabHeader
import io.github.luannamorim.myday.ui.theme.MyDayTheme
import io.github.luannamorim.myday.ui.theme.Spacing
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun TodayScreen(
    onAdd: (LocalDate) -> Unit,
    onOpen: (Long) -> Unit,
    showToday: Boolean = false,
    onTodayShown: () -> Unit = {},
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    TodayContent(state, onAdd, onOpen, onOpenLink = { openLink(context, it) }, showToday = showToday, onTodayShown = onTodayShown)
}

/** The day's line: header, strip of days, and one page per day (swipe sideways). */
@Composable
fun TodayContent(
    state: TodayUiState?,
    onAdd: (LocalDate) -> Unit,
    onOpen: (Long) -> Unit,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
    showToday: Boolean = false,
    onTodayShown: () -> Unit = {},
    pagerState: PagerState = rememberPagerState { TodayViewModel.DAYS },
) {
    val c = MyDayTheme.colors
    if (state == null) {
        Box(modifier.fillMaxSize())
        return
    }
    val scope = rememberCoroutineScope()
    // Bumped to move today's page to the current time again.
    var toNow by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(showToday) {
        if (showToday) {
            pagerState.scrollToPage(0)
            toNow++
            onTodayShown()
        }
    }
    // Midnight passed (or the date was changed): the pages moved one day, so go back to the first one.
    var shownToday by rememberSaveable { mutableLongStateOf(state.today.toEpochDay()) }
    LaunchedEffect(state.today) {
        if (shownToday != state.today.toEpochDay()) {
            shownToday = state.today.toEpochDay()
            pagerState.scrollToPage(0)
            toNow++
        }
    }
    val page = pagerState.currentPage.coerceIn(state.days.indices)
    val date = state.days[page].date
    Column(
        modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()) {
            TabHeader(
                title = dayTitle(date, page),
                subtitle = if (page < 2) Dates.long(date) else Dates.dayMonth(date),
                modifier = Modifier.padding(horizontal = Spacing.screen),
                actions = {
                    IconButton(onClick = { onAdd(date) }) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.activity_new), tint = c.textPrimary)
                    }
                },
            )
            DayStrip(state.days.map { it.date }, selected = page, onSelect = { scope.launch { pagerState.animateScrollToPage(it) } })
        }
        HorizontalDivider(Modifier.padding(top = Spacing.m), color = c.outline)
        HorizontalPager(pagerState, Modifier.weight(1f).fillMaxWidth().testTag("days")) { index ->
            DayPage(state.days[index], isToday = index == 0, toNow = toNow, onAdd = onAdd, onOpen = onOpen, onOpenLink = onOpenLink)
        }
    }
}

@Composable
private fun dayTitle(date: LocalDate, page: Int): String = when (page) {
    0 -> stringResource(R.string.today)
    1 -> stringResource(R.string.tomorrow)
    else -> Dates.weekday(date.dayOfWeek)
}

@Composable
private fun DayStrip(dates: List<LocalDate>, selected: Int, onSelect: (Int) -> Unit) {
    val c = MyDayTheme.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.m)) {
        dates.forEachIndexed { index, date ->
            val isSelected = index == selected
            val spoken = "${dayTitle(date, index)}, ${Dates.dayMonth(date)}"
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 1.dp)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(index) })
                    .semantics(mergeDescendants = true) { contentDescription = spoken },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                color = if (isSelected) c.textPrimary else c.background,
                contentColor = if (isSelected) c.background else c.textSecondary,
            ) {
                Column(Modifier.padding(vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (index == 0) stringResource(R.string.today) else Dates.weekdayShort(date.dayOfWeek),
                        style = MyDayTheme.type.caption,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(date.dayOfMonth.toString(), style = MyDayTheme.type.title, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun DayPage(
    day: DayLine,
    isToday: Boolean,
    toNow: Int,
    onAdd: (LocalDate) -> Unit,
    onOpen: (Long) -> Unit,
    onOpenLink: (String) -> Unit,
) {
    val scroll = rememberScrollState()
    if (isToday && day.activities.isNotEmpty()) {
        // Opens at the current time, once per request: coming back from the editor keeps the position.
        var nowY by remember { mutableIntStateOf(-1) }
        var handled by rememberSaveable { mutableIntStateOf(-1) }
        LaunchedEffect(toNow) {
            if (handled == toNow) return@LaunchedEffect
            val y = snapshotFlow { nowY }.first { it >= 0 }
            scroll.scrollTo((y - scroll.viewportSize / 3).coerceAtLeast(0))
            handled = toNow
        }
        DayColumn(scroll) {
            DayLineList(day, onOpen = onOpen, onOpenLink = onOpenLink, onNowPlaced = { nowY = it })
        }
    } else {
        DayColumn(scroll) {
            if (day.activities.isEmpty()) {
                MyDayCard(Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(if (isToday) R.string.today_empty else R.string.day_empty),
                        style = MyDayTheme.type.body,
                        color = MyDayTheme.colors.textSecondary,
                    )
                    Spacer(Modifier.height(Spacing.l))
                    SecondaryButton(stringResource(R.string.activity_new), onClick = { onAdd(day.date) }, icon = Icons.Rounded.Add)
                }
            } else {
                DayLineList(day, onOpen = onOpen, onOpenLink = onOpenLink)
            }
        }
    }
}

@Composable
private fun DayColumn(scroll: androidx.compose.foundation.ScrollState, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(scroll), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(horizontal = Spacing.screen).padding(top = Spacing.l, bottom = Spacing.xxl)) {
            content()
        }
    }
}
