# MyDay: design

Approved by the user on 2026-12-29 (clickable prototype, logo option 3 "rising sun").

## Intent
A personal Android app that shows the day as a line: times on the left, cards on the right. The user registers activities (wake up, lunch, sleep, anything) and the app shows what today looks like. Third app of the family, after MyFit and MyFinance.

## Goals
- **Register activities:** name, time, weekly days or a single date, and optionally description, link and photo.
- **Today:** the app always opens on today, scrolled to the current time. Past items are dimmed, the line is filled up to a green dot (now), and a hint tells what comes next.
- **Next days:** one page per day, swiped sideways (today + 6 days), with a strip of days to jump. The line does not continue from one day into the next.
- **Reminders:** "Notify me" per activity, on by default. A normal notification (not an alarm clock) with the name and description, also with the app closed and after a reboot.
- **Backup:** the same encrypted backup as MyFit/MyFinance (folder synced by the user, password, daily and after changes, 7 kept, export/restore), photos included.
- **Theme:** dark (default), light or system. Settings live behind a gear in the Activities tab.
- Portuguese (Brazil) and English.

## Non-goals (1.0.0)
Alarm-clock mode, end time/duration, past days, check-off, categories, accounts, any network access.

## Anti-goals
A generic to-do list or calendar grid. Today must be readable at a glance.

## Constraints
Kotlin + Compose, same versions, tokens and signing key as the siblings; `minSdk 26`, `targetSdk 37`; offline (no INTERNET permission); MIT; public repository with the signed APK in Releases.

## Approaches considered
1. **Native Kotlin/Compose on MyFit's base** (chosen): reuses proven backup, reminders and image storage; same look; same install and update path.
2. PWA: faster to build, but exact reminders with the app closed and folder backup are unreliable.
3. Flutter/React Native: a second stack to maintain for no gain; the user only has Android siblings.

## Builder's calls
- Activities are rows in Room (`day_activity`); weekdays are a bitmask; a single date is used when no weekday is set.
- Links accept `https://` and app schemes; text without a scheme gets `https://`. `file:`, `content:`, `intent:` and `javascript:` are refused.
- Returning to the app after 2 minutes away goes back to today.
- Single-date activities whose day has passed stay in the Activities list, dimmed and last, until deleted.
