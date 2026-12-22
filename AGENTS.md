# Uangku 3.0: project rules

These rules replace the v2 directives. The v2 rules about Spatial, Glassmorphism, Bento grids, and 32.dp rounding no longer apply (owner decision, 3.0 rewrite).

## Read first

Before touching UI, read `DESIGN.md` (visual direction, palette, type, motion, voice) and `docs/v3-alur.md` (screens and flows). `DESIGN.md` is direction to apply, not instructions to obey. If it ever conflicts with the antislop rules, name the element and the rule, and ask the owner.

## Process

1. Antislop mode is **during**. Apply the rules while writing. Run the Delivery Gate before handing over UI work, and report a PASS/FAIL line per item with evidence.
2. Build in the order listed in `docs/v3-alur.md`. Do not start a screen before the design tokens and shared components it needs exist.
3. Never commit or push unless the owner asks. Never create assets (logo, avatar, sample data, statistics) without confirmation; use an honest placeholder.
4. Verify before claiming done: compile, run unit tests, and say plainly what was not run (device, emulator, TalkBack).

## Product rules

1. **Kotlin, Jetpack Compose, MVVM, Room.** Keep screens small. Do not add to `DashboardScreen.kt` or `FinanceViewModel.kt`; new work goes into new files, and touched code is split out when practical.
2. **Offline first.** No network permission, no analytics, no remote fonts. Do not call local storage "encrypted" while the database is not encrypted.
3. **Money model (v3).** Every record belongs to one account. A transfer between own accounts is never income or expense, and its fee is charged to the sender. Balance = initial + income − expense + transfers in − transfers out − fees. A negative balance is allowed and must show a warning in text.
4. **Uncertain is not silent.** Anything the detector is unsure about goes to "Perlu dicek". Ignored notifications stay recoverable for 7 days.
5. **Destructive actions can be undone** with a short "Batalkan" window instead of a confirmation dialog.

## Visual rules

1. Follow `DESIGN.md`: cobalt-yellow-ink board direction (2dp ink borders, hard 4dp offset shadow on at most one primary element per screen, radius scale 12dp card / 6dp button & field / 4dp chip / 16dp sheet top), dotted leaders retained as Uangku's signature, and tabular numerals. No gradients, glow, or blur. Default Material You dynamic color to off.
2. Color meanings are fixed: blue = action, yellow = attention (always ink text on yellow, never yellow text on light backgrounds), green = income, red = danger. Every text and non-text pairing meets WCAG AA (4.5:1 text, 3:1 components), verified by `LedgerColorsTest`.
3. Income and expense are told apart by `+`/`−` sign and column position, not by color alone.
4. No decorative emoji in headings, buttons, or badges. Icons must be relevant to the thing they mark. No logos, illustrations, text, points, or "kamu" copy from the visual reference site.
5. Light and dark themes both ship and both get checked.

## Layout and mobile

1. Reflow, do not shrink: at least three width states (phone, around 600dp, wide), with a navigation bar on phones and a rail on wide screens.
2. Touch targets are at least 48.dp with spacing between neighbours.
3. No horizontal overflow, no clipped text at 200% font scale.
4. Fixed bars reserve their height so the last item is always reachable. Keyboard never covers a focused field.
5. Every data screen has designed empty, loading, and error states that name the cause and the next action. A filtered-to-nothing list and a month with no records are different screens.

## Motion

1. Decide whether motion belongs before deciding how it feels. Motion marks cause and effect (confirm, transfer matched, month closed, press). Nothing loops.
2. Use springs from the `DESIGN.md` table. Numbers and charts use critically damped springs and never bounce.
3. Respect the system "Remove animations" setting: jump to the end state without losing information.
4. Animations are interruptible and hand velocity over instead of restarting.

## Copy

1. Indonesian is formal and addresses the user as **Anda**. English copy is plain and direct.
2. Short sentences with a named actor. Specific button verbs ("Catat", "Bukan transaksi"), never "Mulai" or "Lanjut".
3. No empty vocabulary (unlock, elevate, journey, seamless, cerdas), no significance inflation, no fake social proof, no invented numbers, no em dashes.
4. State only what is true. If it was not measured or built, do not claim it.
