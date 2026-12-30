package io.github.luannamorim.myday.ui.feature.today

import android.text.format.DateFormat
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.luannamorim.myday.R
import io.github.luannamorim.myday.core.format.Dates
import io.github.luannamorim.myday.domain.day.DayLine
import io.github.luannamorim.myday.domain.model.DayActivity
import io.github.luannamorim.myday.domain.model.Phrase
import io.github.luannamorim.myday.ui.common.openLink
import io.github.luannamorim.myday.ui.components.ContentMaxWidth
import io.github.luannamorim.myday.ui.components.MyDayCard
import io.github.luannamorim.myday.ui.components.MyDayMark
import io.github.luannamorim.myday.ui.components.QuoteIcon
import io.github.luannamorim.myday.ui.components.SecondaryButton
import io.github.luannamorim.myday.ui.components.TabHeader
import io.github.luannamorim.myday.ui.theme.DarkColors
import io.github.luannamorim.myday.ui.theme.LightColors
import io.github.luannamorim.myday.ui.theme.MyDayShapes
import io.github.luannamorim.myday.ui.theme.MyDayTheme
import io.github.luannamorim.myday.ui.theme.Spacing
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun TodayScreen(
    onAdd: (LocalDate) -> Unit,
    onEdit: (Long) -> Unit,
    onOpenPhrases: () -> Unit,
    onAddPhrase: () -> Unit,
    showToday: Boolean = false,
    onTodayShown: () -> Unit = {},
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val justSkipped by viewModel.justSkipped.collectAsStateWithLifecycle()
    val context = LocalContext.current
    TodayContent(
        state = state,
        actions = TodayActions(
            onAdd = onAdd,
            onEdit = onEdit,
            onSkip = viewModel::skip,
            onUndo = viewModel::undo,
            onUndoGone = viewModel::forget,
            onOpenLink = { openLink(context, it) },
            onNextPhrase = viewModel::nextPhrase,
            onOpenPhrases = onOpenPhrases,
            onAddPhrase = onAddPhrase,
        ),
        justSkipped = justSkipped,
        showToday = showToday,
        onTodayShown = onTodayShown,
    )
}

class TodayActions(
    val onAdd: (LocalDate) -> Unit = {},
    val onEdit: (Long) -> Unit = {},
    /** The activity with only the time that goes, and the day. */
    val onSkip: (DayActivity, LocalDate) -> Unit = { _, _ -> },
    val onUndo: (JustSkipped) -> Unit = {},
    val onUndoGone: (JustSkipped) -> Unit = {},
    val onOpenLink: (String) -> Unit = {},
    val onNextPhrase: () -> Unit = {},
    val onOpenPhrases: () -> Unit = {},
    val onAddPhrase: () -> Unit = {},
)

/** The day's line: header, strip of days, the phrase, and one page per day (swipe sideways). */
@Composable
fun TodayContent(
    state: TodayUiState?,
    actions: TodayActions,
    modifier: Modifier = Modifier,
    justSkipped: JustSkipped? = null,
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
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    val snackbar = remember { SnackbarHostState() }
    SkippedMessage(justSkipped, state.today, snackbar, actions)

    Box(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()) {
                TabHeader(
                    title = dayTitle(date, page),
                    subtitle = if (page < 2) Dates.long(date) else Dates.dayMonth(date),
                    modifier = Modifier.padding(horizontal = Spacing.screen),
                    actionsAlignment = Alignment.Top,
                    actions = {
                        val label = stringResource(if (state.phrase == null) R.string.phrase_add else R.string.phrase_change)
                        // The mark lines up with the cards' edge and the date; the area to tap is larger.
                        IconButton(onClick = if (state.phrase == null) actions.onAddPhrase else actions.onNextPhrase, modifier = Modifier.offset(x = 9.dp, y = (-7).dp)) {
                            MyDayMark(Modifier.clearAndSetSemantics { contentDescription = label }, size = 30.dp, lineColor = c.textSecondary)
                        }
                    },
                )
                DayStrip(state.days.map { it.date }, selected = page, onSelect = { scope.launch { pagerState.animateScrollToPage(it) } })
                // On a phone lying down the line needs the height.
                if (LocalWindowInfo.current.containerDpSize.height >= 480.dp) {
                    PhraseCard(state.phrase, onClick = if (state.phrase == null) actions.onAddPhrase else actions.onOpenPhrases, Modifier.padding(horizontal = Spacing.screen).padding(top = Spacing.m))
                }
            }
            HorizontalDivider(Modifier.padding(top = Spacing.m), color = c.outline)
            HorizontalPager(pagerState, Modifier.weight(1f).fillMaxWidth().testTag("days")) { index ->
                val day = state.days[index]
                val cards = CardActions(
                    onOpen = { openId = it.id },
                    onEdit = { actions.onEdit(it.id) },
                    onSkip = { actions.onSkip(it, day.date) },
                    onOpenLink = actions.onOpenLink,
                )
                DayPage(day, isToday = index == 0, toNow = toNow, onAdd = actions.onAdd, cards = cards)
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter)) {
            // The snackbar has the other theme's background, so its action takes that theme's green.
            Snackbar(it, shape = MyDayShapes.medium, containerColor = c.textPrimary, contentColor = c.background, actionColor = (if (c.isDark) LightColors else DarkColors).accent)
        }
    }

    // Gone from every day (deleted, or the day turned): nothing to show.
    val open = openId?.let { id -> state.days.firstNotNullOfOrNull { day -> day.activities.firstOrNull { it.id == id } } }
    if (open != null) ActivityDetailDialog(open, onOpenLink = actions.onOpenLink, onDismiss = { openId = null })
}

/** "Medicine (14:00) is off today", with "Undo". */
@Composable
private fun SkippedMessage(skipped: JustSkipped?, today: LocalDate, snackbar: SnackbarHostState, actions: TodayActions) {
    if (skipped == null) return
    val time = Dates.time(skipped.activity.minuteOfDay, DateFormat.is24HourFormat(LocalContext.current))
    val message = if (skipped.date == today) {
        stringResource(R.string.line_skipped_today, skipped.activity.name, time)
    } else {
        stringResource(R.string.line_skipped_day, skipped.activity.name, time, Dates.dayMonth(skipped.date))
    }
    val undo = stringResource(R.string.action_undo)
    LaunchedEffect(skipped) {
        try {
            if (snackbar.showSnackbar(message, undo, duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) actions.onUndo(skipped)
        } finally {
            actions.onUndoGone(skipped)
        }
    }
}

/** The phrase of the moment between green quotes; opens the list. */
@Composable
private fun PhraseCard(phrase: Phrase?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = MyDayTheme.colors
    Surface(onClick = onClick, modifier = modifier.fillMaxWidth().testTag("phrase"), shape = MyDayShapes.medium, color = c.surfaceRaised) {
        Row(Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m).animateContentSize(), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            Icon(QuoteIcon, contentDescription = null, tint = c.accent, modifier = Modifier.padding(top = 3.dp))
            Crossfade(phrase?.text, animationSpec = tween(160), label = "phrase") { text ->
                Text(
                    text ?: stringResource(R.string.phrase_add),
                    style = MyDayTheme.type.phrase,
                    color = if (text == null) c.textSecondary else c.textPrimary,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
    cards: CardActions,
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
            DayLineList(day, cards, onNowPlaced = { nowY = it })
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
                DayLineList(day, cards)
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
