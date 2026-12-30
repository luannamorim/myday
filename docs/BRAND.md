# MyDay: visual identity

## Concept

MyDay is the third app of the family, after [MyFit](https://github.com/luannamorim/myfit) and [MyFinance](https://github.com/luannamorim/myfinance). Their symbols are a line that ends in a green dot, the latest data point. MyDay keeps the grammar and changes the subject: a **sun rising over the horizon**, the day beginning. One of its rays is the **green dot: now**, the same dot that marks the current time on the day's line.

The interface follows the family's principle: graphite neutrals, firm typography and a single accent colour, used only where it means something. In MyDay it means "now", the main action and links.

## Symbol and wordmark

- 24-unit grid, 2.6 stroke with round caps, dot radius 2.3.
- Half disc of radius 4.9 and four rays (from 8.1 to 9.6) around the centre (12, 16.4), at 198°, 234°, 270° and 342°. The dot takes the place of the fifth ray, at 306°, distance 8.95. The horizon runs from x = 4 to x = 20 at y = 19.9. Everything is shifted 1.35 up, so the ink is centred.
- Single source of the geometry: `ui/components/MyDayMark.kt` (`MarkGeometry`). The launcher foreground, the monochrome and the notification vectors use the same numbers.
- Wordmark: `myday` in lowercase, Geist SemiBold, −0.04 em, to the right of the symbol.
- App icon: `#0B0B0C` background, `#F5F5F4` sun, `#47F55E` dot, with a monochrome version for themed icons (Android 13+). The splash uses the same foreground.
- Minimum symbol size: 16 dp.

## Colours

Identical to MyFit and MyFinance; tokens in `ui/theme/Color.kt`, contrast enforced by `ColorContrastTest`.

| Token | Dark | Light | Usage |
|---|---|---|---|
| `background` | `#0B0B0C` | `#FAFAF9` | screen |
| `surface` | `#141416` | `#FFFFFF` | cards |
| `surfaceRaised` | `#1C1C1F` | `#F2F2F0` | dialogs, navigation indicator |
| `outline` / `outlineStrong` | `#2A2A2E` / `#3A3A40` | `#E2E2DF` / `#CBCBC7` | borders / the line still ahead |
| `textPrimary` | `#F5F5F4` | `#0B0B0C` | text, the line already gone |
| `textSecondary` / `textTertiary` | `#A1A1A8` / `#6B6B73` | `#5A5A62` / `#8E8E95` | details / what has passed |
| `accent` | `#47F55E` | `#15803D` | now, main action, links |
| `danger` / `warning` | `#F2555A` / `#F5A524` | `#CD2B31` / `#B45309` | delete, errors / attention |

## Typography

Geist (SIL OFL 1.1, `docs/licenses/GEIST_OFL.txt`). Times use tabular figures, so the column stays straight.
