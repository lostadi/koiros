# Changelog

## 4.10 — Retro resolution, apps as pixels, colours from every corner

- **Resolution** (Life): **Standard** (54 × 120 cells), **Fine** (twice as fine), or **Retro screen**: one cell for every dot of Koiros Home's LCD, lined up with it dot for dot (8 px dots on a Pixel 10 Pro, 160 × 357 cells). In **Cells** style each cell fills its LCD dot exactly.
- **Apps become pixels** (Life, off by default): the cells under the home screen's apps are held alive and never evolve; they change only when the screen does, as you swipe pages or move apps, so the rest of the world plays round living walls. Off, the apps' cells stay dark.
- **Every colour is yours to make.** Taps and strokes no longer borrow the colour already under the finger: each takes the next step of the golden angle round the colour circle (turned away from what is there), and a stroke's colour keeps turning as it travels.
- **The grid holds still.** Touch no longer drags, swells, ripples or slides the cells: a person changes the world, never its shape. Holding and tapping brighten cells in place, and the colours still come to look.

## 4.9 — Life answers you; colours can set the rules

- **Life is as interactive as the lattice.** Drag a finger and the dots near it move with it, drifting back over a second, while it draws a trail of new life in the colour you started on. Hold still and the colours turn and hurry to look, and the dots near your finger swell. A tap sends a pulse of swelling dots outward and a burst of life; **Tap ripples** push the dots as a wave. The more you play, the more eagerly the colours come.
- **It knows your day.** Coming home after a while gathers a ring of life to meet you; with **Know my day**, the colours of the apps you used arrive at the edges. Generations slow at night and on a low battery, and quicken while you play.
- **It keeps out of your home screen.** Dots stay out of the apps and words on the home screen and drift with its pages.
- **Colours set the rules** (Life, off by default, experimental). Each cell's colour sets its tempo, once every 2, 3, 5, 7, 11 or 13 generations round the colour circle, blending smoothly between those primes, and its rule: births at 3 widening to 3 or 4, survival at 2 or 3 widening down to 1 or up to 4, each threshold moving continuously with hue and with how strong the colour is. Faint colour plays plain Conway. Because taps, strokes and the day's colours repaint the world, they repaint the rules too.
- The **Companion** controls (Respond to me, Know my day) now show under Life.

## 4.8 — Life: the Game of Life alone

- **A third model, Life.** Under **Model**, **Life** draws only the Game of Life world, with no lattice: no dots, bonds or forms, and no dot simulation running unseen.
- **Glow, Cells or Dots.** **Style** chooses soft halos in the colour flowing through each living cell (as the lattice's Life glow, alone), crisp squares in one colour that turns with **Color drift**, or **Dots**: a crisp round dot for each living cell, in the colour flowing through it, that grows as the cell is born and shrinks as it dies.
- **Colour without bodies.** Four unseen lineages wander at the **Drift** speed and paint the world; sparks keep a thinning world alive; taps seed a burst of life. Theme following and the Koiros keyboard read the colours of the lit cells.
- Under Life the settings screen hides what only the lattice or the forms use (shape evolution, character, lineages, companion, pattern influence, afterburn, Life glow).
- Drawing helpers shared by the lattice and Life moved into `QuadPainter`; the lattice draws exactly as before.

## 4.7.2 — No work while Koiros is not the wallpaper

- **Idle when hidden.** The home layout reader (accessibility service) no longer receives launcher changes while another wallpaper is set on the home or lock screen; it drops the layout and listens again when Koiros comes back. With a static wallpaper the Koiros process went from about 45 to 1 CPU tick per minute.

## 4.7.1 — A cheaper pair scan, identical output

- Bond partners are marked once per dot, positions are read in cell order, and the near field is read once per dot. Same state hash after a fixed run on the JVM and on the phone; about 3% faster per step on the phone.

## 4.7 — Emergent structure: docking, domains, filaments, waves

- **Domains.** Each dot reads the orientation of its bonds (chains, honeycomb, square, crystal); bodies turn toward the orientation of the bodies they touch, and seams between them dim.
- **Docking.** Rims of different bodies join more readily where their lattices line up, and those bonds hold three times longer, so bodies build into frameworks.
- **Filaments.** A chain's free tip grows outward and bridges to other bodies.
- **Waves.** An excitable signal travels along bonds, fired by hot dots, arriving groups and new docks, and is drawn as travelling light.

## 4.6 — Rules follow behaviour, not chance; Character

- **Arrivals answer what the pond lacks**: the edge beside the emptiest water, the recipe that best fills the mix, the colour shown least. Lineage rhythm follows heat instead of a random walk, and the koi count follows encounters instead of a timer.
- **Character** (Settings, default 25% organic) runs from crystalline to organic, scaling breathing, strokes, wander, swirl and the drawn beat. At 100% everything is as before.
- The Koiros keyboard's glow is seen through an old LCD screen's matrix of square dots.

## 4.5 — Talks to Koiros Home

- **Dots flow around Koiros Home's words.** Koiros Home, a retro text launcher (org.ostadix.home), tells the wallpaper where its clock, apps and command bar sit, and the Emergent lattice's dots keep out of them, without the accessibility service. While it does, the accessibility reader leaves the shapes alone; it reads again once the wallpaper has been hidden. The Classic model is unchanged.
- **Its text takes the lattice's colours.** Once Koiros Home says hello, the wallpaper sends it the three live colours, at most every five seconds and only when they change, to that one app. Nothing is sent when no such launcher is installed, and the phone's theme is not touched by this.

## 4.4 — A suggestion bar in the lattice's colours

- **Words above the keys.** As you type, a bar above the keyboard offers three words: the best guess in the middle, the next on the right, and on the left what you typed, in quotes, to keep it as is. Tap one to put it in with a space. Completions come from an English word list of about 60,000 words ranked by how common they are; corrections for misspellings come from Android's spell checker. A correction that your next space will make is shown in bold.
- **The words flow with the keys.** Each word is drawn in the lattice's colour for where it sits across the keyboard, the same colour as the letters below it, and flows with them.
- **Your words join the list.** A word you keep (tap it in quotes, or undo a correction with backspace) is never corrected again and is offered as you type it.
- **Fewer checks.** A word in the list is no longer sent to the spell checker when you finish it.
- The bar shows only where corrections are allowed (not in passwords, addresses, or terminals such as Termux). **Suggestion bar** in the keyboard's settings turns it off; **Spelling correction** stays its own switch.
- The word list is derived from the Android Open Source Project's LatinIME English word list (Apache License 2.0); see [Credits](docs/CREDITS.md). `tools/make_wordlist.py` rebuilds it.

## 4.3 — Spelling correction on the keyboard

- **The keyboard fixes misspelled words.** When a space or punctuation finishes a word, the Koiros keyboard asks Android's spell checker (the one chosen under Settings › System › Languages › Spell checker) and swaps in its suggestion when the slip is clear: the checker is confident, or the word is one edit away from a single best match. Capitals are kept (Teh → The), and names get their capital (monday → Monday).
- **One backspace undoes a fix.** Straight after a correction, backspace puts back exactly what you typed, and the keyboard remembers not to correct that word again.
- **It leaves alone** passwords, email and web addresses, fields that ask for no corrections, words with digits, @handles, #tags, paths, hyphenated or dotted parts, ACRONYMS and camelCase.
- **Spelling correction** in the keyboard's settings turns it off. No dictionary ships in the app: words go only to the spell checker chosen in Android's settings.

## 4.2 — Lighter on battery; smoke on the keyboard

- **The phone's theme changes less often.** Every theme change restyles every open app and System UI, which costs the whole phone battery, not only Koiros. The theme now follows the lattice at most every five minutes (was 30 seconds), and only once a colour has moved 20 degrees (was 8). The keyboard is unchanged: it still takes the wallpaper's colours at once.
- **A resting home screen draws less often.** After a minute untouched the lattices draw at 15 frames a second (24 after eight seconds, 60 while touched, as before); they keep their speed, as motion follows elapsed time.
- **Performance mode.** A new switch in the app: the wallpaper always draws at the display's full rate, never slowing when idle or in Battery Saver. Off by default.
- **The keyboard draws half as often while only the colours drift** (15 frames a second; a 12-second loop moves about a degree a frame either way) and at the full 30 while a press's wave spreads; a press shows at once.
- **Smoke on the keyboard.** The dark keys and background carry a faint smoke of the lattice's other colours, drifting and curling slowly, worked out on the GPU (Android 13 and newer). Letters keep their flowing colours.

## 4.1.1 — Back to the lattices alone

- **Colour afterburn is off by default.** The wallpaper is the lattices alone again on a black background, as in 4.0.1, with the finer, fuller lattice kept. **Colour afterburn** in the app still turns it on.
- **Up to twelve lattices.** Three new lineages (each with its own lattice recipe and depth) join the nine, so the screen can hold twelve bodies, about 5,400 dots (the cap is 5,600). The population slider goes to 12 in the lattice model; the classic forms stay at nine.
- **The keyboard is part of the APK.** The Koiros keyboard (Simple Keyboard, with its colours from the lattice) is built into the same APK as the wallpaper; choose **Koiros keyboard** in Android's keyboard settings.

## 4.1 — Colour afterburn

- **The lattices leave their colours behind.** As the bodies move, each dot leaves its own colour on a fine grid over the screen, which fades with a 2.2-second time constant and is drawn as soft glows behind the lattices: moving bodies trail their colours, and the space they pass through fills with light the lattices themselves made (no Game of Life drawn). On the test phone, with about 4,050 dots, it runs at a steady 60 fps, 5.1 ms a frame, every frame on the GPU. **Colour afterburn** in the app turns it off.

## 4.0.1 — Lattices only

- **The Life glow is off by default.** The screen shows the lattices alone again, with no Game-of-Life cells drawn behind them and no sparks sown for them. The finer, fuller lattice from 4.0 stays. **Life glows across the whole screen** in the app still turns the glow on for anyone who wants it.

## 4.0 — The whole screen alive: a finer lattice over glowing life

- **Life across the whole screen.** The lattice's Game-of-Life world, which until now showed only through the dots passing over it, is drawn everywhere as faint, soft glows in the colour spreading through it. Cells fade in as they are born and out as they die, so gliders and blinkers move smoothly. When the world thins below 14% alive, small sparks of life are sown at random places in the pond's colours (its bodies' and the diverse palette's), so no part of the screen stays empty. It sits behind the dots and draws on the GPU in the same batch as their glows. **Life glows across the whole screen** in the app turns it off.
- **Smaller dots, and more of them.** The lattice spacing and every dot are about a quarter smaller (spacing 0.019 of the screen's short side, was 0.025), and a body starts with 450 dots instead of 270 (the cap is 4,200, was 2,700): bodies are about as large as before but finer and fuller. With nine bodies the test phone draws about 4,070 dots at a steady 60 fps, 6.5 ms a frame (4.1 ms of it the simulation), every frame on the GPU. Dots, glows and bonds draw in batches small enough for 16-bit indices.
- **Taps spread colour on their own switch.** The tap colour waves from 3.9 sat behind **Tap ripples**, so with ripples off they never ran. They now have their own switch, **Taps spread colour**, on by default.

## 3.9 — The whole theme in diverse colours; taps spread through the pond

- **A diverse system theme.** Android's theme (quick settings, notifications, Settings, Material apps) and Termux now get the keyboard's diverse palette: the pond's main colour, with the second and third at least 90 degrees from the others on the colour circle, moved round when the lattice is all one family. Toggles, sliders, notification accents and the terminal's tints no longer share one hue. On the test phone the system's three accents went from two reds 12 degrees apart to green, blue and magenta 96 to 135 degrees apart. The theme still changes at most every 30 seconds: every change restyles each open app, so it cannot flow per frame as the keyboard does.
- **Taps spread colour through the wallpaper's life.** With **Touch ripples** on, a tap on the lattice seeds a burst of life where the finger lifts, painted in whichever of the pond's diverse colours is farthest from the colour already there, and flashes. The Life world carries the colour outward, since colour spreads along living cells, and the dots take it on as it passes: presses on the keyboard and taps on the home screen now behave alike.

## 3.8 — Presses spread like life, on the GPU

- **Pressing changes the colours, and it spreads.** The keys are cells of a small life world. A press lights its key in whichever of the lattice's colours is farthest from its own, and the light spreads a generation every 90 ms in the manner of the Game of Life: a resting key comes alive when one or two of its neighbours are lit, not three or more, so crowded keys stay dark and waves leave gaps. A lit key rests two generations (an excitable medium, as in Greenberg and Hastings), so the light travels outward; where waves meet they cancel or blend their colours. Each wave lights a key at most once, so every wave dies away. Keys keep a stain of the wave's colour, fading over about a second and a half, and flash brighter while lit.
- **Always a diverse palette.** The keyboard's three colours stand at least 90 degrees apart on the colour circle: when the lattice is all one family, the second and third are moved round the circle (the main colour stays). The whole loop now spans the keyboard, so all three colours always show.
- **On the GPU.** On Android 13 and newer the letters are drawn once, in white, and a shader colours them on the GPU each frame, per pixel, so colour runs smoothly even across one letter. Only a few numbers go to the GPU each frame instead of every letter being drawn again; on the test phone the keyboard's CPU use fell from about 16% to 12% of one core. Older Android versions, and any phone where the shader cannot load, colour the letters on the CPU as before.

## 3.7.2 — The keyboard's colours flow

- **Letters change colour in real time.** While the Koiros keyboard is on screen, the lattice's three colours loop across the keys (main, second, third and back), once round every 12 seconds, with about 60% of the loop across the keyboard at once. It draws about 30 frames a second (15 in Battery Saver), only while the keyboard is showing; on the test phone that is 5 ms a frame and about 16% of one CPU core. With Android's animations turned off, the letters hold still.
- **New colours glide in.** When the wallpaper's colours move, the keys ease toward them over a second or two instead of stepping.

## 3.7.1 — The keyboard opens, and the wallpaper comes back

- **Fix: the Koiros keyboard crashed as it opened.** Simple Keyboard looked up its own package through the app's label resource, which Koiros does not have. It now asks one of its own layouts instead. Because the keyboard and the wallpaper are one app, the crash also took down the wallpaper, and Android then put its plain default in its place.
- **Getting the wallpaper back, on any phone.** `o run ostadix/wallpaper.O` makes the pond the wallpaper again, home and lock screens. With root it runs a small helper carried inside the APK (`org.ostadix.koilife.SetWallpaper`) as the system user, which asks Android's wallpaper service directly and works with the service's call as it differs across Android versions. Without root it opens Android's live-wallpaper preview for Koiros, where one tap on **Set wallpaper** finishes it.
- **Smoother home screen.** Every overlay change makes each open app, the home screen included, restyle itself. The notification surfaces were laid on as a second overlay after each theme step, so the launcher rebuilt three times per step instead of two. They now ride inside Koiros's theme overlay (`koiros-colors.sh`), one change per step; the old separate overlay is turned off on the first run. The wallpaper itself was never the lag: it draws on the GPU in about 5 ms a frame.

## 3.7 — A keyboard in the lattice's colours

- **The Koiros keyboard.** Koiros now carries its own keyboard: [Simple Keyboard](https://github.com/rkkr/simple-keyboard) 6.8 (Apache-2.0), unchanged except for how it paints. Each letter, hint and icon is drawn in the lattice's colour for where its key sits: the pond's main colour at the left, its second in the middle, its third at the right, flowing between them the short way round the colour circle, as the lattice's own gradients do. The keys are dark with borders, on near black tinted by the main colour. Blues and violets are lifted toward white just enough to read (every hue keeps a contrast of at least 4.5:1).
- **Live, with no permission.** The wallpaper and the keyboard are one app, so the wallpaper hands the keyboard its three dominant colours directly, every five seconds while it draws, and the keys redraw once a colour has moved four degrees. No root, no restart. The last colours are kept for when the wallpaper is not drawing. This works whether or not **Theme follows the wallpaper** is on.
- **Choose it** in Android's keyboard settings as **Koiros keyboard**, or with root run `o run ostadix/keyboard.O` (undo: `KOIROS_KEYBOARD=undo o run ostadix/keyboard.O`, which puts back the keyboard you had before). The previous keyboard stays enabled, so the globe key switches back at any time.
- **What it does not do:** Simple Keyboard has no word suggestions, autocorrect, glide typing or voice input. It stores nothing you type, and Koiros still has no internet permission. See [Privacy](docs/PRIVACY.md).
- **Gboard, if you keep it:** with root, its theme is now near black, glowing faintly with the pond's three colours, instead of a bright gradient of one. Gboard reads only the picture from a custom theme, so its letters stay white. Koiros restyles Gboard only while Gboard is the keyboard.
- **iPhone-like notifications.** `ostadix/notifications.O` (root) gives the system's surface and text roles neutral greys in the manner of iOS, so notification cards stand clearly off the shade with white titles and light-grey text, while accents still follow the pond. Before, the Vibrant theme tinted cards and shade almost the same dark colour and turned secondary text orange. Android has no notification-only colour, so other Material You surfaces turn grey too. `koiros-colors.sh` lays the overlay on again after each theme change, because SystemUI rebuilds its own above it. Undo with `KOIROS_NOTIFICATIONS=undo o run ostadix/notifications.O`.

## 3.6 — The keyboard comes up on a double tap only

- **Keyboard on double tap.** An optional accessibility service, **Koiros keyboard taps** (off until you turn it on in Settings → Accessibility), uses Android's own switch for hiding the on-screen keyboard. A single tap on a text box moves the cursor without bringing it up, and apps cannot open it by themselves. Two taps on the same box within 0.35 s, or a long press, let it up; if the app does not ask again, Koiros repeats the tap once. When the keyboard goes away or another app comes to the front, it stays down again. Works with Termux's terminal too. It learns only that a tap landed on a text box and where; it never reads text. Turning the service off returns the keyboard to normal.

## 3.5 — The theme is the pond's dominant colours now

- **Dominant colours, this moment.** The theme follows whichever colours cover the most of the screen right now. Each dot counts by the area of its disc and how brightly it is drawn, in the exact colour it is drawn (heat red included), and each body's glow counts by its area. The first theme colour follows the most dominant colour, the second the next, the third the next after.
- **Follows within moments.** The colours are read every five seconds and eased with a 20-second time constant, so a flicker does not move the theme but a new dominant colour does. A hue now follows its colour however far away it is (before, a colour more than 90 degrees from every theme hue was never followed).
- **Still gradual and light.** At most one theme change every 30 seconds, in steps of up to 40 degrees, only while the wallpaper is showing, and none in Battery Saver or on a low, unplugged battery. The keyboard gradient keeps its five-minute limit.

## 3.4.1 — One gradient on the keyboard

- **The keyboard is one shifting gradient.** With root, Gboard wears an image theme Koiros draws: the pond's main colour flowing into its neighbours across the keys (70 degrees of hue), dimmer toward the bottom so labels stay clear. As the pond's colour glides, the gradient is redrawn around the new hue. Gboard reads its theme when it starts, so it is restarted for a new gradient only while the keyboard is hidden, at most once a minute. Turning **Theme follows the wallpaper** off returns Gboard to its own theme. (`tools/termux/koiros-keyboard.py`; the style sheet in `tools/termux/gboard/` is the one Gboard writes for an image theme.)
- **Easy on the battery.** Every theme change makes each open app restyle itself, which costs far more than the wallpaper's own work, so changes are rarer: at most one a minute, only while the wallpaper is showing, and none in Battery Saver or on a low, unplugged battery. Each change is a step of 8 to 14 degrees, and colours glide with a three-minute time constant, so it stays gradual. The keyboard gradient is redrawn at most every five minutes, and only after the colour has moved 20 degrees. One update costs about 1.5 s of CPU in Koiros's scripts.

## 3.4 — Many colours, gliding

- **Never one hue.** Material You grows a whole theme from one seed, so on its own every colour is a shade of it. The theme now carries the pond's three strongest colours: the first seeds Material You, and, with root, the second and third become the system's secondary and tertiary colours. Each gets a full tonal palette (the same hue at every lightness, as vivid as the screen allows), written as Koiros's own overlay (`tools/termux/koiros-palette.py`). A pond showing fewer colours lends the rest from a triad.
- **Gradual.** Each of the three hues glides toward the colour it follows with a two-minute time constant, and the theme moves in steps of at most 9 degrees, at most every 20 seconds, so colours shift through every hue between instead of jumping.
- Termux's greys take the second and third colours too.

## 3.3 — Your phone takes the pond's colours

- **Theme follows the wallpaper.** Koiros reads which colours the pond is showing (each dot weighted by how brightly it is drawn; for the classic model, each creature by its size) and sets Android's Material You seed to the strongest one, in the lattice's own neon with the Vibrant style. The system bars, Settings, the keyboard and every app that uses Material You colours follow. The theme moves only when the main colour has shifted at least 14 degrees, and at most every 45 seconds, because each change restyles every open app. Previews never touch it.
- **Termux follows too.** Koiros asks Termux to run `~/.termux/koiros-colors.sh` with the pond's three strongest colours: the main one tints the background, text and cursor, and the sixteen terminal colours keep their meanings in the lattice's neon.
- **Your own theme comes back.** Turning off **Theme follows the wallpaper** restores the theme and Termux colours you had before.
- Both need permissions Android grants only from a computer or with root: `WRITE_SECURE_SETTINGS` for the system theme, and Termux's `RUN_COMMAND` (with `allow-external-apps = true`). `ostadix/theme-setup.O` installs the APK, grants both, installs the Termux script and checks the theme engine. Without them Koiros changes nothing.

## 3.2 — Dots meet your apps

- **Collisions with the home screen.** With **Collide with my apps** on, the dots treat the icons, folders, widgets, dock and search bar on your home screen as solid. A dot that reaches one is moved back to its surface and rebounds, and a swimmer heading into it turns away, so bodies flow and break around your apps. Icons are round, their names are pills below them, and widgets keep their rounded shapes; shapes follow the home pages as you scroll, and collisions pause on the lock screen.
- Android does not tell a wallpaper where the launcher draws its apps, so this needs an optional reader, **Koiros app collisions**, turned on in Accessibility settings. It reads the launcher's window only, at most four times a second and only after a change, keeps nothing but shapes and positions, and Koiros still has no internet permission. See [Privacy](docs/PRIVACY.md).
- **Install from the repository.** The signed APK is now also committed under `apk/`, alongside the GitHub release.

## 3.1 — Shapes, heat and an open frame

- **Open shapes, no collapse.** In long runs during this release's development, bodies crushed themselves into a few tight balls: gathering added up through a body into a pressure no spacing force could hold. The continuous exclusion principle now senses crowding at each dot's own scale: the pull together fades as packing nears 1.4 times a relaxed lattice and pushes apart beyond it. Bodies stay open lattices (rings, loops, crescents, curled arms and webs) and light about a third of the screen at any moment, against 7% for the collapsed state.
- **Colour is kind.** A dot's colour sets its bond length, breathing, valence, swimming and mass, replacing 3.0's genes. Each lineage keeps its own colour, which drifts at its own rate, so fused bodies show colour patches and gradients instead of averaging to one hue.
- **Heat.** A vertex crowded per bond it holds heats and glows red. Hot vertices repel each other, gather less, fray their bonds to each other and bond outward to cool vertices, so crowded clusters unfold.
- **Mass** varies with colour, bonds and heat, and divides every force.
- **Hidden dimensions.** Each dot has two hidden coordinates; the screen shows a slowly turning projection, so forces come and go.
- **Strokes.** Dots move to their own rhythm: in and out, around, and in small circles. Bodies in step move as one, with waves travelling from their cores.
- **An open frame.** The screen is a window onto a larger pond. Groups of varying size, shape, density, speed and colour slide in from beyond the edges, parts of bodies drift out, and the pond keeps within a few percent of its size.
- **Smooth colour.** Every dot is drawn in its exact colour, and every bond is a gradient between its two dots. 3.0 shifted each dot's hue with its rhythm and snapped it to 48 steps, so colours flipped on every beat; colour now changes steadily. The beat is a smooth swell instead of a jump between size classes.
- **Touch.** Dragging moves nearby dots with your finger and can fling them; a tap startles them outward and snaps their rhythms into one bright beat.
- **More vibrant.** Brighter bonds, dots, glows and auras; the kinds' reds stay vivid.
- **Lighter drawing.** Dots, glows and bonds take three draw calls instead of a few hundred. Below Android 10, where hardware canvases cannot draw vertex batches, the wallpaper draws on a software canvas.

## 3.0 — The emergent lattice

- New default model, **Emergent lattice**: the pond reduced to the equations each dot obeys. Dots bond up to their valence, more readily when in step and alike in colour; bonds are springs that breathe with the rhythm and snap when stretched or out of step; rhythm, colour, spin, depth and heading spread along bonds; each dot gathers toward dots in step with it (swarmalator coupling), circles the density it feels, swims, drifts in the hidden Life current, and senses crowding (quorum). Bodies, crystal cores and lacy rims, spiral arms, synchrony, fusion and division emerge; nothing above the dot is scripted. See [How Koiros evolves](docs/DYNAMICS.md).
- Every line is a bond between two dots: hairlines a third of a dot's width. No free-floating threads; fusion and division flashes are soft glows without rings.
- Uses the whole screen: bodies spread over it, including the top and bottom.
- Colour runs as a gradient across each body and flows smoothly as the palette drifts.
- A three-dimensional look: near bodies larger and brighter (as with the Koi forms), bodies drawn as tilted domes, home-page parallax.
- A random, irregular starting arrangement on every start; **New pond** gives a fresh one.
- The lattice runs 1.5x faster than the classic forms at the same Drift.
- Rules that evolve: each dot's bond length, breathing and swimming are genes that spread along bonds, are remembered and inherited through fusion and division, drift with each lineage, and lean toward what the hidden world favours.
- Shed fragments seek the nearest crowd and dots with unused valence gather harder; fragments far from bodies are drawn small and dim.
- The three-dimensional projection is a smooth field over the screen, so bonded neighbours never tear apart into long lines; fading bonds are not drawn.
- Physics advances in fixed pond-time steps and drawing interpolates between them, so work follows Drift rather than the display rate.
- **Classic forms** remains available under **Model**. With the lattice, **Merging** off makes dots bond only within their own lineage, **Collisions** off lets lineages pass through each other, and **Vary** lets crowding rise and fall with the chaotic drive.

## 2.0 — One shared world

- All forms now live in one shared Game of Life world instead of nine private boards. They sense it locally, seed life in their wake, and swim in one measured current.
- Forms can merge: contact grows a bond that pulls them into one larger body with a single rhythm, rotation, depth, colour, chaotic drive, and form. Merged bodies divide again along a new axis, keeping part of what they shared. Up to four forms per body; a new **Merging** switch (on by default).
- Colour now lives in the water: forms paint their hue into the (unseen) world, Life carries it, and forms drift toward the colour around them.
- A companion that reacts only to events: forms come to look when you tap, welcome you back to the home screen, follow the time of day and the battery, and — with **Know my day** and usage access — take on the colours of the apps you spent time in. No internet permission; nothing leaves the phone.
- More vibrant light: additive blending, soft glow sparks, auras that match each body's actual hue, threads of light between fusing or dividing bodies, and flashes at fusion and division.
- Depth layers and home-page drift from the device build are now part of Koiros.
- Lower power when idle: 24 fps after eight seconds without touch (20 fps in Battery Saver or on a low battery, with fewer points), a matching display-rate request, and no wake-ups between drawn frames.
- Saved controls are preserved; new settings default on.

## 1.8 — Koiros public release

- Named and credited Koiros as Lee Ostadi’s evolving computational wallpaper.
- Preserved the current simulation, ten forms, slow controls, population changes, collisions, gradual hues, and tap ripples.
- Added portable SDK build scripts, clean-build byte comparisons, GitHub CI, installation instructions, privacy notes, and complete upstream credits.
- Kept package identity and release signing continuity for upgrades from Koi / Life 1.7.

## Earlier development versions

1.7 added touch ripples and encounter color exchange. 1.6 refined slow-motion
controls and bounded rendering cost. Earlier versions integrated Artificial
Koi forms with Game of Life, frequency projections, and coupled chaos.
