# Desh Bujhi design version 2: build spec

Chosen by the user on 2026-12-24. Figma: https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=79-23 (first nine screens) and page 18 (all other screens).
Figma pixels are dp for layout and sp for text. Frames are 412 x 915. Content stretches on wider phones, side margin stays 24.

## 1. Rules that always hold
- Vector art only. The 20 landmarks are 29 KB of XML together. No bitmaps in the APK.
- Never show how many levels or rounds exist in total. A coming level is only a teaser.
- Party neutral. No boat, paddy sheaf, plough, scales, water-lily bud, hand fan, lantern or rickshaw in new art, and no political persons. Flag green and red only on national days. The old Boishakh doyel holds a hand fan: use another pose.
- 21 February and other solemn days: calm palette, no confetti, no cheering doyel, no sound.
- Every surface that looks like a card opens something (section 6).
- Touch targets are at least 48 x 48.

## 2. Colours
| Token | Light | Dark | Use |
|---|---|---|---|
| canvas | #FFFFFF | #0E0A2B | sheets, screen background |
| surface | #F1EFFA | #1D1748 | tiles, nav bar, answers |
| surface-strong | #E2DDF6 | #30276B | soft button, pressed tile |
| brand | #4326E8 | #5638FF | main button |
| brand-text | #4326E8 | #AFA2FF | coloured text and icons on canvas |
| on-brand | #FFFFFF | #FFFFFF | text on brand and on the sky |
| on-brand-muted | #D3CCFF | #DCD6FF | second line on brand |
| line-on-brand | #7E6BF7 | #8D7BFF | route line not yet walked |
| line-track | #D3CBF4 | #3C3284 | progress track on canvas |
| ink | #14103A | #F5F3FF | main text |
| ink-muted | #5A5580 | #B8B2DC | second text |
| gold | #FFC21F | #FFC21F | route line, daily card, your own row |
| on-gold | #14103A | #14103A | text on gold |
| gold-line | #E09F00 | #E09F00 | gold icon on canvas |
| success / success-soft | #08744A / #D9F5E7 | #3BD592 / #123F2E | right answer |
| coral / coral-soft | #C42F1D / #FFE5E0 | #FF8372 / #4B211C | wrong answer, danger |
| flag green / red | #006A4E / #F42A41 | same | national days only |

Contrast was measured. White on brand 7.8, white on the purple ring #7D49F2 5.1, ink on gold 11.1, muted ink on surface 6.1. White on the coral ring is only 2.8 and on the peach ring 1.7, so keep text off those rings or use #14103A there. In dark mode use the gold button where light mode uses the ink button.

## 3. Type
Font: Anek Bangla only (SIL OFL). Ship the variable font, or Medium 500, SemiBold 600, Bold 700, ExtraBold 800, subset to Bengali, Latin and the symbols in use. It replaces Baloo Da 2, Hind Siliguri and Nunito. No letter spacing. Never clip Bangla vowel signs: line height is 108 to 120 % for headings and 130 % for the rest.

| Style | Size | Weight | Used for |
|---|---|---|---|
| brand | 92 | 800 | name on start and splash |
| score | 112 | 800 | round result |
| timer | 60 | 800 | round timer |
| display | 54 | 800 | home level title |
| title-l | 42 | 800 | level, rank, page headers over a scene |
| title-m | 31 | 700 | question, sheet titles |
| title-s | 24 | 800 | card titles, pop-ups |
| body-l | 19 | 700 | list names, answers |
| body | 17 | 500 | paragraphs |
| label | 15 | 600 | captions, tile labels |
| button | 20 | 700 | buttons |

If a title does not fit on two lines, step down 54, 46, 40. Support font scale to 1.3: sheets scroll, headers keep height and shrink the title.

## 4. Shapes and spacing
- Side margin 24. List rows start at 16 and are 380 wide. Gaps: 4, 8, 10, 12, 16, 24.
- Sheet: top corners 36. It starts at y 546 home, 280 question, 616 result, 522 rank, 400 profile.
- Buttons 364 x 60, radius 30. Answers 364 x 68, radius 22, gap 10. Tiles radius 20 to 26. Icon tile 63 x 50, radius 18, icon 25. List row 54 high, radius 20, avatar 40.
- Nav bar 380 x 72 at x 16, radius 28, 16 above the gesture area. No shadows anywhere: separation comes from colour.
- Route line 16 thick on home, 14 on result, 9 in a question. Stops: done r 11 ground colour with 6 gold stroke, current r 15 white with 6 gold stroke, coming r 7 solid.

States: pressed = scale 0.97 in 90 ms plus surface-strong; disabled = 40 % opacity; focus = 3 px brand-text outline with 3 px gap; answer selected = brand fill with white text, right = success-soft with success icon, wrong = coral-soft with coral icon.

## 5. Scenes
Files in this folder:
- `scenes.json`: every landmark as role paths, plus palettes. Best source: parse once with `PathParser` and fill by role, so one path set works for all palettes and dark mode.
- `landmarks/android/landmark_01..20.xml`: ready VectorDrawables in dusk colours, 320 x 200, ground line at y 184.
- `landmarks/svg/`, `scenes/`: the same as SVG, and full scenes for reference.

A scene is drawn back to front:
1. Sky: fill `sky[0]`, then circles on the sun centre with radii 3.7r, 2.55r, 1.65r, 1r in `sky[1..4]`.
2. Tree line in `ground.far`: circles every 30 dp, radius 14, 18, 22, 26 or 30, then a rectangle below.
3. Landmark, base on the hill.
4. Hill in `ground.mid`, palm and front hill in `ground.near`.
5. Route line, stops, doyel.

| Place | Sun centre | Sun r | Landmark scale and base |
|---|---|---|---|
| Home (header 600 high) | 292, 356 | 104 | 0.95 at 118, 424 |
| Level | 212, 300 | 72 | 0.62 at 212, 358 |
| Question (header 300) | moves, see 7 | moves | 0.5 at 80, 236 |
| Result (header 640) | 206, 330 | 148 | 0.95 at 92, 536 |
| Postcard 348 x 404 | 174, 290 | 94 | 1.12 at 174, 372 |

Palette: `dusk` by default, `day` in a question, `dawn` on a passed result and for solemn days, `late` in the last minute, `night` in dark mode. On night draw 7 stars r 2.2 in #FFF0C4. Levels after 20 reuse the landmarks in order until new art is added; an admin picture for a level wins when it exists.

## 6. Home: what every touch target opens
| Element | Opens |
|---|---|
| Avatar | Profile |
| Flame and number | Streak |
| Coin and number | Shop |
| Bolt and number | Rank |
| Shield and number | Shop, shield section |
| Bell | Messages |
| Scene, title, landmark, current stop, doyel | Current level |
| Gold and coming stops | Current level |
| Main button | Starts the next round (round confirm sheet) |
| Daily challenge card | Daily challenge, or today's result when played |
| Shop, duel, mistakes, class, office tiles | That screen |
| Special-day card, when one runs | Special-day page |
| Save-progress card (guests) | Google sign-in |
| Nav bar | Home, rank, collection, profile |
Each has a pressed state and a TalkBack label. Nothing on home is decoration except the trees and sky, and tapping those opens the level too.

## 7. Motion
Default easing: cubic-bezier(0.2, 0, 0, 1). Springs: damping 0.7, stiffness 380. With "remove animations" on, jump to the end state and keep only 120 ms fades.
| Moment | Motion |
|---|---|
| Sun as the timer | p = time left / total. Centre x = 262 + 49p, y = 235 - 159p, radius 52.7 - 8.7p. Update once a second with a linear 1 s tween. |
| Sky while the timer runs | `day` while p > 0.5, blend to `dusk` between 0.5 and 0.1, blend to `late` in 600 ms when 60 s are left. |
| Last minute | One haptic tick, doyel changes to the shocked pose, timer pulses 1 to 1.04 once every 10 s. No flashing. |
| Next question | Gold line grows to the next stop in 260 ms, doyel hops: 28 dp arc, 320 ms, squash 0.92 on landing. Question slides 24 dp and fades, 200 ms. |
| Pick an answer | Fill changes in 120 ms, scale 0.98 to 1 with the spring, light haptic. |
| Pass | Sun rises 90 dp behind the score in 700 ms, score counts up in 500 ms, stars pop 90 ms apart, 24 confetti pieces for 1.2 s. |
| Not passed | Sun stays low, no confetti, doyel tilts its head once. |
| Home opens | Rings grow from 0.9 to 1, 80 ms apart; doyel hops in from the last stop. Once per app start. |
| Rank | Kites sway 3 degrees over 4 s, each with its own phase. A kite moves to a new height in 600 ms. Your height: y = 398 minus 114 x (your XP / third place XP), limited to 284 to 398. |
| Postcard | Stamp drops from 1.6 to 1 in 220 ms with haptic, postmark fades in 80 ms later. |
| Screen change | Shared-axis X 300 ms. Sheets slide 320 ms. |
| Loading | Sun pulses 0.94 to 1 over 900 ms. No grey shimmer over the scene. |
