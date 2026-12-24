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

## 8. Special days: nothing fixed
Figma page 18, rows "Special days" and "Admin panel". The app must not know any day by name. Everything comes from the server, and the old theme keys, fixed badge drawings and fixed doyel outfits go away. Existing events move over as ordinary rows.

Fields of one special day:
| Field | Notes |
|---|---|
| title, greeting, intro, share_line | Bangla required, English optional (falls back to Bangla) |
| starts_at, ends_at | any length, Dhaka time. Drop the rule of one event per date; if two overlap, `sort_order` decides |
| mood | `festive` or `calm`. Calm: no confetti, no sound, no doyel unless a front picture is uploaded |
| background_image, focus_x, focus_y | optional, any size or shape. Focus 0 to 1 marks the point that must stay visible |
| front_image | optional see-through PNG standing on the scene, bottom right, 136 dp high |
| badge_image, badge_title | optional; without a picture the badge uses the background |
| share_image | optional; without it the background is used |
| main_color, shade_color, accent_color | suggested from the picture, editable |
| text_on_image | `light` or `dark`, worked out by the server from the top 45 % of the cropped picture, editable |
| questions | any number from 1 to 50, plus minutes and right answers needed for the badge |
| show_home_look, show_home_card, show_splash, send_reminder | switches |
| status | draft, scheduled, live, finished |

Server work on upload: check type and size (JPG, PNG, WebP, up to 8 MB), strip metadata, save WebP at widths 720 and 1080 (target under 200 KB), return the address with a content hash so the phone can cache it for good. Refuse SVG.

How the app draws it:
- The picture fills the header, cropped around the focus point. Home header 0 to 560, page 0 to 470, question 0 to 320, result 0 to 620.
- Text shade: a vertical gradient of `shade_color`, 75 % at the top to 0 at y 300. For dark text use the light shade colour at 60 %. The question header uses 72 % because small text sits there.
- Home: sheet at y 462, special-day card 364 x 76 in `main_color` at y 484, then the round button in the ink tone, which goes with any colour. The rest of home stays where it is.
- Buttons on special-day screens use `main_color`. If white on it is under 4.5 to 1, use #14103A text.
- No picture, or it has not loaded: draw the normal sky with rings mixed from `shade_color`, `main_color`, `accent_color` and gold. Never an empty box or a spinner.
- The badge is a stamp: picture inside a white perforated edge, 8 holes across and 10 down.

## 9. Splash from the server
Figma page 18, row "Splash".
1. The Android 12 splash API can only show an icon on a plain colour. Keep it: #4326E8 with the doyel. It cannot change without an update.
2. The first Compose frame shows the splash saved on the phone: picture, name colour, greeting, shade. It never waits for the network.
3. After start-up the app asks the server for splashes in the next 14 days and saves the pictures ahead of time (Wi-Fi or mobile, under 200 KB each).
4. Shown for 1.5 s by default (0.8 to 3 s allowed), or shorter if home is ready and the person taps.
5. No valid splash, expired, or broken file: the normal scene.

Fields: greeting (Bangla, English), background_image, focus_x, focus_y, name_color, greeting_color, shade_color, starts_at, ends_at, duration_ms, status. Text sizes: name 60 at y 84, greeting 34 at y 170, small line 15 at y 846. Shade 92 % at the top to 0 at y 360, and 90 % at the bottom from y 770, so any picture stays readable.

## 10. Other shared parts on page 18
- Profile: the avatar is the sun. Rings on the avatar centre (206, 196), avatar 120, ring 140. A bought frame changes the colour of the inner ring. The skyline shows the landmarks of the last four passed levels at scale 0.36 to 0.42 and grows as levels are passed.
- Badges are stamps, levels are postcards, office cards have a ringed picture on top and text below. Locked: surface colour with a lock.
- League result: the kite's height tells the story. Up y 170, stayed y 250, down y 330.
- Pop-ups are sheets with radius 36 over a #0E0A2B shade at 62 %.

## 11. Rounds, daily, duel, class and states
- Fill the gap uses the multiple-choice layout, with the blank as an underlined space in the question.
- Put in order: drag handle on the right, and up and down actions for screen readers. Match the pairs: tap one side, then the other.
- Answers can change until the player submits. The timer keeps running when the player leaves; nothing on screen promises a pause.
- Text over the sun or its rings is ink, never white. The large result number is ink.
- The daily challenge uses the gold sky with ink text, so it never looks like a normal round.
- Duel: the screen splits on a slanted gold line, player in brand, opponent in #DB4A3A. A title that crosses the line sits on an ink pill.
- Class: the teacher sees where students go wrong first, then the students.
- Full-screen states: scene 0 to 560, sheet at y 520, title 32, text 19, buttons at y 736 and 806. Empty states: picture card 364 x 270 at y 196, title at y 492, text at y 540.
- Loading: the normal scene, no spinner. The sun's rings breathe between 100 % and 104 % over 1.6 s. With reduced motion they stay still. Show it only after 300 ms.
- A failed load never clears what is already on the phone. Show the saved content first, and the offline screen only when there is nothing to show.
- Google button: use Google's official mark and sign-in button rules. The Figma button shows only its place and size.
- Names, points, dates, percentages and sample questions in Figma are placeholders. Question text always comes from the server.
- The sources screen says a reviewer has checked every question. Show that sentence only once it is true on the live server.

## 12. Screen index
Main home, level, question, result, weekly rank and postcard are on page 17 (`79:23`). Everything else is on page 18:

### Profile and collection
- [My profile](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=87-23)
- [Profile, dark](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=87-360)
- [Profile, guest](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=88-336)
- [Another player's profile](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=88-461)
- [Edit profile](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=88-649)
- [Badges](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=88-787)
- [Badge detail](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=88-923)
- [Postcards](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=89-679)
- [Office cards](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=89-855)
- [Office card detail](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=89-958)
- [Office directory](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=89-1030)
- [Shop](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=89-1094)

### Rank and friends
- Rank, this week, page 17
- [Rank, all time](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=89-1252)
- [Rank, my district](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=89-1424)
- [League, moved up](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=89-1569)
- [League, stayed](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=89-1673)
- [League, moved down](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=89-1774)
- [Friends](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=89-1880)
- [Add a friend](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=89-2035)

### Special days and splash
- [Home, Victory Day](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=91-1378)
- [Home, light picture](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=91-1517)
- [Home, calm day](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=91-1657)
- [Home, no picture](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=91-1766)
- [Special-day page](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=91-1926)
- [Special-day question](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=91-2010)
- [Special-day result](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=91-2095)
- [Special-day share card](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=91-2150)
- [Splash, normal](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=93-1805)
- [Splash, uploaded](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=93-1889)
- [Splash, calm](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=93-1921)
- [First frame](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=93-1937)
- [Admin, special-day editor](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=93-1989)
- [Admin, special-day list](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=93-2464)
- [Admin, splash editor](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=93-2599)

### Start
- [Onboarding 1](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=94-2238)
- [Onboarding 2](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=94-2331)
- [Onboarding 3](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=94-2416)
- [Save progress with Google](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=94-2536)
- [Profile setup](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=94-2628)
- [Daily reminder](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=94-2776)

### Playing a round
- [Start a round](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=95-2556)
- [Home, today's round done](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=95-2703)
- [Home, waiting for the next level](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=95-2911)
- [Picture question](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=95-3029)
- [Put in order](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=95-3163)
- [Match pairs](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=95-3291)
- [True or false](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=95-3414)
- [Submit?](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=96-2992)
- [Time is up](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=96-3132)
- [Leave the round?](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=96-3247)

### After a round
- [Not passed yet](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=96-3360)
- [Answer review](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=96-3466)
- [Answer explained](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=96-3535)
- [Report a question](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=96-3621)
- [Play again or reset](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=96-3685)
- [Reset the level?](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=96-3812)
- [My mistakes](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=96-3964)

### Rewards and daily
- [Level passed](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=97-3610)
- [Share a postcard](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=97-3753)
- [New office card](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=97-3857)
- [Daily challenge](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=97-4004)
- [Daily question](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=97-4129)
- [Daily result](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=97-4224)
- [Streak](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=97-4327)

### Duel and class
- [Duel, invite](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=98-3998)
- [Duel, waiting](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=98-4151)
- [Duel, question](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=98-4209)
- [Duel, result](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=98-4277)
- [Class, create](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=98-4378)
- [Class, code](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=98-4552)
- [Class, join](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=98-4617)
- [Class, teacher](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=98-4683)
- [Class, student](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=98-4819)

### Messages and settings
- [Messages](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=99-4487)
- [Message, open](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=99-4540)
- [Message as a pop-up](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=99-4563)
- [Settings](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=99-4744)
- [Help](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=99-4858)
- [Sources and disclaimer](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=99-4925)
- [Delete account](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=99-4966)

### States
- [Offline](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=100-4750)
- [Loading](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=100-4829)
- [Error](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=100-4887)
- [Update required](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=100-4966)
- [Maintenance](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=100-5043)
- [No messages](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=100-5125)
- [No friends](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=100-5197)
- [No mistakes](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=100-5263)
- [Class with no students](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=100-5334)
- [No search results](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=100-5409)

### Night samples
- [Settings](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=100-5495)
- [Friends](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=100-5609)
- [Messages](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=100-5764)
- [Answer explained](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=100-5817)
- [Error](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=100-5901)
- [Class, teacher](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=100-5980)
- [Delete account](https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=100-6116)

## 13. Living sky
Figma page 19, rows 1 to 3: https://www.figma.com/design/7zd8fabovfiMcSn49wLYRB?node-id=104-23
Files: `sky/sky.json` (all numbers and colours), `sky/season/`, `sky/doyel/`, `sky/homes/` (seven finished scenes), `sky/previews/` (all 56 skies and all seasons), `sky/reference_composer.js` (the script that drew them, for exact order and shapes; not app code).

**It is drawn, not stored.** 4 times x 14 weathers x 6 seasons come from shared layers in Compose. Do not ship the preview pictures. Back to front:
1. Sky fill and rings, colours from `sky_colours[time][weather]`.
2. Stars at night, sun or moon. The moon shows the real phase, worked out on the phone.
3. Back clouds. 4. Trees, season back layer, landmark. 5. Front clouds. 6. Hill, puddles, season front layer.
7. Fog, dust, lightning, rain, hail, wind. 8. Route line, stops, doyel and its extra.

**Where it shows:** home, level, profile and the loading screen. Nowhere else.
**Never in a round.** In a question the sun is the timer, so the round keeps its own fixed sky from section 7: no weather, season, moon or real sun. Going in: clouds close over home in 350 ms, "round and 10 minutes" stays for 700 ms, clouds part in 350 ms onto the round sky with the sun high. Results, postcards, daily, duel and rank keep their own skies.
**Order of importance:** special day with its own picture, then the real sky. On a special day without a picture, the special-day colours win.

**Time of day**, from sunrise and sunset worked out on the phone for the district (no network needed):
| Time | From | To |
|---|---|---|
| morning | 40 min before sunrise | halfway between sunrise and solar noon |
| noon | then | 100 min before sunset |
| evening | then | 40 min after sunset |
| night | then | 40 min before sunrise |
Blend colours and sun position over 20 minutes at each change, so afternoon has its own look.

**Season** from the Bangla calendar on the phone: dates are in `sky.json`. On 14 January (Poush Sankranti) add `kites.svg`, unless it is raining or storming. Night uses the `_night` files.

**Weather to layer**
| Key | When |
|---|---|
| clear, partly_cloudy, cloudy, fog, drizzle, rain, heavy_rain, thunderstorm | straight from the weather code (light rain is drizzle) |
| storm_wind | wind 14 m/s or more with rain or thunder |
| windy | wind 10 m/s or more, dry |
| heat | 36 °C or more, dry, not night |
| cold_wave | 10 °C or less, dry |
| haze, hail | only when the source reports them |
| snow, sleet (players abroad) | cloudy |
The more severe one wins. Limits are design choices and should be settings on the server.

**Doyel extras:** taro leaf in rain, scarf at 18 °C or less, sunglasses in heat, shocked pose in thunder. Drawn over the doyel in home coordinates (doyel 156 wide at 214, 326). The leaf is a leaf on purpose: an umbrella is a party symbol.

**Data and privacy**
- Ask for approximate location only, once, on the screen in Figma, never in the background. The phone turns it into a district and sends only the district. Do not store or log coordinates.
- Our server fetches weather for the 64 district centres and keeps it for up to an hour, respecting the source's expiry time. The phone asks our server at most every 30 minutes while the app is open.
- Source: MET Norway allows commercial use with credit and asks apps to go through a server ([terms](https://docs.api.met.no/doc/TermsOfService), [licence](https://docs.api.met.no/doc/License)). Its rules require an identifying User-Agent with a contact; use the app's public contact. Open-Meteo's free service is for non-commercial use only ([terms](https://open-meteo.com/en/terms)), so do not use it with a shop in the app.
- Not confirmed: whether MET Norway reports thunder for Bangladesh. Check on real data. It is not known to report haze or hail.
- Show the credit line and time in the sky sheet, and in the sources screen.
- This is decoration, not a warning service. Never word it as a safety alert.

**When something is missing**
| Missing | Shown |
|---|---|
| Location refused | the district chosen by hand or in the profile |
| No district at all | Dhaka times, no temperature, chip shows only the time of day |
| No internet, weather under 3 hours old | the saved weather |
| No internet or older weather | clear sky for the right time, moon and season; chip has the no-signal icon |
| Phone set to a wrong time | server time from the last contact |
| Switched off in the sheet | the evening sky, always |
Never a blank sky or a spinner.

**Chip:** at the right edge, y 108, at most 108 wide, so use the short words in Figma. Touch area 48 dp. It opens the sky sheet. The rest of the sky still opens the level.
**Title:** soft shadow #14103A at 35 %, blur 12, because the outer ring near the sun is light in the morning and evening.
**Motion:** rain loops in 900 ms, clouds drift 12 dp in 20 s, fog 16 dp in 14 s, petals and leaves fall in 5 s. Lightning fades in and out over 400 ms, at most once in 20 s, and never flashes the whole screen. Run at 30 frames, only while home is visible. Stop on battery saver and with "remove animations", and show the still picture.
**Accessibility:** TalkBack reads one line for the sky: "ঢাকা, সকাল, কুয়াশা, ১৬ ডিগ্রি".

## 14. Map of light
Figma page 19, row 4. File: `map/districts.json`: 64 paths on a 364 x 517 canvas, `id` equals `districts.id` in our database.

**Rules from the user (2026-12-24):** the map is for life and never resets. A player can change district at any time, and their whole score moves with them.

**Total of a district** = lifetime correct answers of the players who are in it now. So:
- When a player moves, their full total leaves the old district and joins the new one. The old district gets dimmer. Deleting an account also takes its answers out.
- Keep one total per player and add them up by current district. Do not store answers per district, or the move will go wrong. Move and recount in one transaction.
- What counts: correct answers from rounds and the daily challenge, checked on the server, once per question per player per day.
- A player gives light to one district at a time. Players abroad choose one too. This is separate from the location used for the sky.

**Goals** (design proposal, all server settings)
- First light: `g = 5,000 x population in millions`, at least 5,000. Take the population from the BBS 2022 census. A small district with 10 regular players needs about three months, a very large one with 100 needs about four, if a regular player gives about 180 correct answers a month. That rate is a guess; check it on real data in the first weeks.
- Lights go on without end, each four times harder: a district has its 1st light at a total of g, the 2nd at 4g, the 3rd at 16g, and so on.
- Progress inside a light = (total - previous step) / (next step - previous step). The first light starts from 0.
- Do not use active players in the goal: the district would get dimmer when new people join. Once live, do not raise a goal. Lowering is fine.

**What it looks like**
- First light: the fill blends smoothly between the stops in the file (0, 0.1, 0.4, 0.75, 1), so small steps can be seen.
- Second light: the district stays #FFD24A and a white line, 4 wide, grows along its border from 0 to 100 %. When it closes, the district gets a small number badge with 2.
- Third and later: the line starts again and the number goes up.
- If players leave, colour, line and number go back quietly. No message, no red, no down arrow.
- The "fully lit" screen opens once per district and light, for its players. Do not show it again if a district falls and comes back.

**Moving:** the change screen shows the player's own total and both districts before and after, then one button. No waiting time. Profile and settings both lead there.
**After a round:** the map opens with the added light, 2 rings grow from the district in 600 ms, then the colour blends. Only after the first round of the day; later rounds show one line on the result.
**National days:** the map keeps its lifetime colours. A white edge marks each district whose players gave light that day, and a counter shows how many of the 64 have. Switched on with the special day in the admin panel. A district marked today stays marked until midnight, also if players move.
**First days:** most districts are dark. The panel explains how light works and asks for the first round.

- Never green against red, and never colours that look like an election map.
- Tap a district: name tag and panel with lights completed, correct answers and players. Small districts need a touch area of at least 32 dp around the label point. Pinch to zoom up to 3x. TalkBack gets a list of districts sorted by name.
- Show no player names on the map. With fewer than 5 players, show neither the player count nor the exact total, because one person's move would show their score.
- Words: say আলোকিত. Never জ্বলছে or জ্বালিয়েছি, which can read as burning.
- Home: the daily challenge and the map are two cards of 177 x 62 side by side at y 642. The map card opens the map.
- No internet: the last saved map with its time. Changing district needs a connection.
- Credit in the sources screen: "District borders: geoBoundaries, CC BY 4.0". The source file had some upazilas in the wrong district; they are corrected here. It is a simplified picture, not a legal map.
- All numbers in Figma are samples.

## 15. Round timer outside the app
Figma page 19, row 5.
- Shows only while a round runs and the app is not on screen. Remove it when the player returns, submits or the time ends.
- Android 16 and later: a Live Update with `ProgressStyle`: ongoing, promoted, permission `POST_PROMOTED_NOTIFICATIONS`, a title, no custom layout, not colourised ([rules](https://developer.android.com/develop/ui/views/notifications/live-update)).
- The clock counts down by itself: `setWhen(end)`, `setUsesChronometer(true)`, `setChronometerCountDown(true)`. This also gives the time in the status bar chip. Android draws the digits in the phone's language.
- The bar shows questions, not time: 10 segments, gold for answered, with the doyel as the tracker icon. Android may freeze the app in the background, so a bar that followed time could stop and mislead. The clock cannot.
- Android 15 and older: a normal ongoing notification with the same clock and text, no bar.
- End: `setTimeoutAfter(time left)` removes it. Then one normal notification, "সূর্য ডুবে গেছে". Use an inexact alarm; do not ask for the exact alarm permission.
- Never show a question or an answer on the lock screen. Silent channel, no sound or vibration.
- Ask for notification permission only when the player first leaves a round, with the switch on that sheet. If refused, or Live Updates are off, the round works as before. If the player swipes it away, do not post it again in that round.
- Google lists navigation, calls and deliveries as good uses and does not mention quizzes. A timed round the player started fits the written rules, but that is our reading, so the older notification must work well on its own.
- Colours, corners and font on the lock screen belong to the phone. Figma shows a close guess.
