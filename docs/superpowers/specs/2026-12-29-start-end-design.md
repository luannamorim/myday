# Start and end times: design

Approved by the user on 2026-12-29 (mock of the line and of the editor). Released as 1.1.0.

## Intent
The line should show until when an activity takes up the day, not only when it starts. It also fixes a flaw of 1.0.0: at 10:00, "Work" (from 9:00) already looked gone.

## What changes
- **End is optional.** "Wake up" stays a moment; "Work" goes from 9:00 to 18:00. Existing activities have no end until the user sets one.
- **On the line:** busy time is a thick rail, free time a thin one. The green dot moves inside the block while the activity is going on.
- **Past means ended.** An activity with an end stays lit until it is over; one without an end is past from its minute on, as before.
- **Where the end is written:** at the foot of the card's time column when nothing else happens in between. When something does (another activity, or now), the card says "Until 18:00" and a small row "18:00 End: Work" marks the end further down.
- **The hint next to "now"** tells the next thing: the next start or the end of what is going on, whichever comes first (the start wins a tie).
- **Past midnight:** an end earlier than the start is on the next day. The activity shows only on the day it starts ("Until 06:30 tomorrow"); the line still doesn't continue into the next day.
- **Editor:** Start and End (optional) side by side, a button to remove the end and the duration below. An end equal to the start is refused.
- **Reminders** stay at the start only.

## Non-goals
Cards proportional to the duration (nine hours of work would fill the screen), notice at the end, conflicts between activities.

## Approaches considered
1. **Optional end time** (chosen): what the user asked for, moments stay simple.
2. Duration instead of an end: shorter to store, but people think "until 18:00".
3. Proportional calendar grid: an anti-goal of the app.

## Data
- `DayActivity.endMinute`, 0..1439 or null; Room schema 2 adds the nullable column by auto-migration.
- Backup format stays version 1 with a new optional field: 1.0.0 files restore, and 1.0.0 ignores the field.

## Rules (pure, in `domain/day/DaySchedule.kt`)
The day becomes a list of rows from top to bottom: starts, ends that need their own row, and now. Going down the rows, the rail is thick while any activity is open. An end needs its own row when a start, another end or now falls between its start and its end; an end on the next day never has one.
