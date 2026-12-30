# Single days, more times a day, phrases and a bar that follows the clock: design

Asked for and approved by the user on 2026-12-30, screen by screen, on mocks. Released as 1.2.0.

## Intent
The day rarely goes exactly as planned, and some things happen more than once a day. The line should follow without the user having to edit the routine, show honestly how far along something is, and say something nice at the top.

## What changes
- **Take off only today:** holding a card opens a menu with "Only today off" and "Edit". The first removes that time from that day only; its reminder doesn't fire. "Undo" shows for a moment, and the editor lists what is off from today on, to put it back later.
- **Tapping a card shows it:** large photo, name, whole description and link, over the line. No times, no fields. Setting up is in Activities, or "Edit" in the menu.
- **More times a day:** in the editor, "Add time" gives the activity another start, with its own optional end and its own reminder. Each time is a card on the line. The X removes a time; "Remove the end" sits next to the duration.
- **The bar follows the clock:** while something is going on, the green dot moves along the bar beside its card, from the start to the end, in proportion to the time. With something else in between, it goes to that first. Before, it sat below the card, so 17 minutes into four and a half hours looked like the end. What is left ("Ends in 4 h 13 min") moves into the card, and "In 3 h 20 min" into the card of what comes next. When nothing is going on, "now" keeps its own row.
- **Phrases:** the user writes them; one shows below the days, on grey with green quotes. It changes every time the app is opened and when the logo is tapped, and only repeats after all the others. Tapping the phrase opens the list. With none, the place says "Add a phrase".
- **Logo instead of +** in the corner of Today, small and grey with the green dot. Adding is in Activities, and on an empty day.

## Non-goals
Repeating something on a single day only (proposed and turned down: "Only once" covers it), moving a single day's time, notes per day, history of what was done, phrases from the internet.

## Approaches considered
1. **Exceptions by day** (chosen): the routine stays as it is; a small table says what is off on a date.
2. Copying the activity into a one-off for the day: loses the link to the routine and leaves junk in Activities.
3. More times as separate activities: works with no new code, but the user would edit the same thing twice.

## Data (Room schema 3, by auto-migration)
- `day_activity.moreTimes`: the times after the first, as text (`1110-1155;1200`), null when there is only one. `minuteOfDay`/`endMinute` stay the earliest time.
- `skipped_time (activityId, dateEpochDay, minuteOfDay)`: a time that is off on a date. Deleted with the activity, and once the day has passed.
- `phrase (id, text, shownOrder)`: the one with the highest order is on screen; the next is one with the lowest.
- Backup stays format 1 with new optional fields. The manifest's counts stay activities only: both sides compare them, so a new key would make 1.0.0 and 1.1.0 files look corrupted.

## Rules
- `DaySchedule` splits an activity into one item per time of the day, so the line, the reminders and "next" work as they did with one time.
- One alarm per activity still: for the earliest of its next times, without those that are off. The receiver arms the following one.
- "Now" belongs to the last row that started while the bar goes on below it: its share is the time since that row over the time until the next row (or the end). It keeps one label's distance from the times above and below.
- The phrase moves on when the app goes to the background, so the new one is already there when it opens.
