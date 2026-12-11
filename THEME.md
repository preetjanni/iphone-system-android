# iPhone System — THEME / Design System

Decided after PLAN.md, before code (user instruction 2026-12-11 ~23:56 IST).

## UI/UX Pro Max consultation (recorded)
Skill: `~/workspace/custom-skills/ui-ux-pro-max/SKILL.md`, script
`scripts/search.py` (offline).

1. `--design-system` query "mobile launcher glassmorphism minimal":
   returned Minimalism & Swiss Style (clean, spacious, grid-based, sans-serif,
   light+dark, low performance cost) but a web-funnel pattern and a blue/orange
   SaaS palette — off-topic for an iOS-look launcher, so palette/pattern were
   NOT adopted; only the minimalism/grid/low-cost direction was kept.
2. `--domain style` query "glassmorphism dark blur": 1 verified result —
   Glassmorphism: frosted glass, translucent white rgba(255,255,255,0.1–0.3),
   backdrop blur 10–20px, 1px border rgba(255,255,255,0.2), layered depth,
   light+dark supported, performance cost low, accessibility conditional
   (contrast 4.5:1). Adopted for dock, Control Center, folders, widgets,
   lock-screen buttons — this is exactly the iOS material language.
3. `--stack jetpack-compose` query "launcher grid icons": 0 results
   (no database match; recorded honestly, no fabricated guidance).
4. Skill priority rules applied: touch targets ≥44dp, 8px+ spacing, text
   contrast ≥4.5:1, no emoji as icons (drawn vector icons), predictable back,
   bottom navigation ≤5 where used.

## Design tokens (iOS-look, original artwork)
- Font: system sans (Roboto) — closest free match to SF; weights 400/500/600/700.
  Large titles 34sp bold, section headers 20sp semibold, body 16sp, caption 12sp.
- iOS system colors (light): blue #007AFF, green #34C759, red #FF3B30,
  orange #FF9500, yellow #FFCC00, purple #AF52DE, pink #FF2D55, teal #5AC8FA,
  indigo #5856D6, gray #8E8E93, background #F2F2F7, card #FFFFFF,
  label #000000, secondary label rgba(60,60,67,0.6), separator rgba(60,60,67,0.29).
- Dark variants: background #000000, card #1C1C1E, elevated #2C2C2E,
  blue #0A84FF, green #30D158, red #FF453A.
- Glass material: white 18–28% alpha fill over wallpaper, 1px white 20% border,
  corner radius 24dp (dock/Control Center), 16dp (widgets/cards).
  Compose has no true backdrop blur on Android 12 for arbitrary content, so
  glass = translucent fill + border + soft shadow (honest approximation,
  still lightweight for 4GB RAM).
- App icons: 60dp squircle (corner radius 22% ≈ 13.5dp), label 12sp white with
  subtle shadow on wallpaper, 4 columns, dock 4 icons.
- Internal app icon tiles drawn by us in iOS style (gradient + white glyph):
  Phone green, Safari white/blue compass, Messages green bubble, Camera gray,
  Photos white flower, App Store blue, Settings gray gears, Clock black,
  Calendar white/red, Notes white/yellow, Calculator black/orange,
  Weather blue, Reminders white dots, Voice Memos white/red waveform,
  Files white/blue folder. No Apple artwork copied.
- Lists: iOS grouped style — rounded 10dp white cards on #F2F2F7, 44dp+ rows,
  hairline separators inset 16dp, chevron for navigation rows.
- Toggles: iOS green switch; segmented controls gray track, white selected pill.
- Motion: 200–300ms ease transitions, page swipe for home pages, spring-like
  scale on icon press. No heavy animation (4GB RAM).
- Wallpaper: default deep-gradient (drawn), user can pick any photo.
