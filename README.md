<div align="center">

# Koiros

### Lee Ostadi’s evolving computational wallpaper

Living mathematics. Slow currents. Color that unfolds.

[Download for Android](https://github.com/lostadi/koiros/releases/latest) · [Website](https://leeostadi.com/koiros/) · [Build it yourself](docs/BUILDING.md)

</div>

Koiros turns an Android background into a small, continuously evolving world.
In its default model every glowing dot obeys the same few equations: it bonds
to nearby dots up to its valence, keeps a rhythm with the dots it is bonded to,
gathers toward dots in step with it, circles, swims, and drifts in the current
of a hidden Game of Life world. Lattice bodies with crystal cores and lacy
rims, spiral arms, synchrony, fusion and division all arise from those rules.
Every line you see is a bond between two dots. The original Artificial Koi
forms remain available as the Classic model.

Created by **Lee Daghlar Ostadi**, building on **Artificial Koi** by
**Studio Coldstream / Mathew Molt** and **GoL Screensaver** by **Harold Martin**.
[Full credits and provenance](docs/CREDITS.md).

The name combines *koi* with *kairos*, the idea of the right or opportune
moment—a name for forms unfolding in their own time.

<p align="center"><img src="docs/images/koiros-lattice.jpg" width="280" alt="A Koiros 3.1 frame: open, lacy lattices of bonded dots in yellow, pink, magenta and violet gradients, spread over a dark screen, with a group entering at the right edge"></p>

*An offscreen Android render of the Emergent lattice at full phone resolution, 150 pond seconds after a random start (run at Drift 0.5 to get there sooner); not a photograph of a phone.*

## Install and make it yours

1. On an Android device, open the [latest release](https://github.com/lostadi/koiros/releases/latest) and download **Koiros-4.10.apk** from Assets, or take [`apk/Koiros-4.10.apk`](apk/Koiros-4.10.apk) straight from this repository. It holds three models under **Model**: the Emergent lattice (the default), the Classic koi forms, and **Life**, the Game of Life alone.
2. Open the APK. If Android asks, allow that browser or file manager to install apps, then install Koiros.
3. Open **Koiros**, adjust the preview, and tap **Set wallpaper**. Confirm in Android’s wallpaper picker.

Requires **Android 8.0 or newer** and live-wallpaper support. No root, account,
network connection, Ostadix installation, or paid service is required to run
the app. Home-screen and lock-screen options depend on the device.
[Compatibility and troubleshooting](docs/COMPATIBILITY.md).

For a calm starting point, keep **Drift** and **Shape evolution** at **0.18×**.
**Color drift** defaults to **0.25×**. Choose **1 Hz** for slower Life generations
or **4 Hz** for more frequent simulation updates; drawing runs independently.
The sliders reach **0.02×** for very gradual motion.

## What evolves

**Emergent lattice** (default):

- **Dots, not drawn shapes:** about 270 dots per lineage, each with a position, rhythm, colour, spin, depth and valence. Bonds form, breathe and snap by the dots' own rules; bodies are just connected groups of bonds. [The equations](docs/DYNAMICS.md).
- **Bodies that make themselves:** open lattices that take on rings, loops, crescents, curled arms and webs. Dots that can hold more bonds sort into crystal cores; dots that hold two or three make nets and lacy rims.
- **No collapse:** a continuous exclusion principle stops any body crushing itself. The pull together fades as packing nears critical, and pushes apart beyond it.
- **Heat:** a vertex crowded per bond it holds glows red, its most repulsive state. Hot vertices push apart and link outward, so clusters unfold into new shapes and cool as they spread.
- **Colour is kind:** a dot's colour sets its bond length, breathing, valence, swimming and mass. Colours flow steadily as gradients, every dot is drawn in its exact colour, every bond is a gradient between its dots, and each lineage keeps its own drifting colour, so fused bodies show patches of their lineages.
- **Fusion and division without a script:** bodies that fall into step attract and knit together. When their rhythms can no longer stay locked they drift apart again, and quorum sensing loosens any body that grows too large.
- **An open frame:** the screen is a window onto a larger pond. Groups of different sizes, shapes, densities, speeds and colours slide in from beyond the edges, and parts of bodies drift out.
- **Unison:** dots move to their own rhythm, so a body in step strokes and swells as one, with waves from its core. A slowly turning projection from two hidden dimensions makes forces come and go.
- **Touch:** drag to move and fling dots; tap and they startle outward in one bright beat.
- **Your apps are solid:** with **Collide with my apps**, dots bounce off the icons, folders, widgets and dock on your home screen, and bodies flow around them. It needs the optional *Koiros app collisions* reader in Accessibility settings, which reads only your launcher and keeps only shapes.
- **Your phone takes its colours:** with **Theme follows the wallpaper**, Android's Material You theme (system bars, keyboard, Settings and Material apps) and Termux follow the pond's strongest colours as they drift. It needs two permissions granted from a computer or root; `O ostadix/theme-setup.O` sets everything up.
- **A keyboard in the lattice's colours:** the built-in **Koiros keyboard** (Simple Keyboard, Apache-2.0) draws each letter in the lattice's live colour for where its key sits, on dark keys. Choose it in Android's keyboard settings; no permission or root needed. It has no suggestions, glide typing or voice input.
- **Spelling correction on the keyboard:** when you finish a word with a space or punctuation, the Koiros keyboard asks Android's spell checker about it and fixes clear slips (teh → the, recieve → receive). One backspace straight after a fix puts your word back, and that word is left alone from then on. It stays out of passwords, addresses, handles, code, acronyms and fields that ask for no corrections. **Spelling correction** in the keyboard's settings turns it off.
- **A suggestion bar in the lattice's colours:** three words above the keys as you type (the best guess in the middle, your own word in quotes on the left), each drawn in the flowing colour of the keys below it. Tap one to use it. Completions come from a bundled English list of about 60,000 words; corrections from Android's spell checker.
- **If the wallpaper is ever replaced** (Android drops a live wallpaper whose app crashed): `o run ostadix/wallpaper.O` puts the pond back on the home and lock screens, with root on any Android version, or opens the Koiros wallpaper preview without root.
- **The whole screen:** bodies spread over all of it, start in a random arrangement every time, and look three-dimensional: near bodies larger and brighter, tilted like galaxies, with home-page parallax.

**Life** (new in 4.8):

- **Only the Game of Life:** the hidden Life world the other models swim in, drawn by itself across the whole screen, with no dots, bonds or forms. Nothing simulates dots, so it is the lightest model to run.
- **Three styles:** **Glow** draws each living cell as a soft halo in the colour flowing through it; **Cells** draws crisp squares in one colour that turns with **Color drift**; **Dots** draws a crisp round dot for each living cell, in its flowing colour. Cells fade briefly in and out, so 4 Hz never flickers.
- **Colour still flows:** a few unseen lineages wander the world (at the **Drift** speed) and paint it as the lattice's bodies do, and Life carries the colour onward.
- **It answers you:** draw life with a finger in colours that keep turning as you go, tap for a burst in a fresh colour (every tap steps the golden angle round the colour circle), hold and the colours come to look; it gathers to meet you when you come home, takes in the colours of the apps you used, and is calmer at night. The grid itself never bends.
- **Retro resolution:** one cell for every dot of Koiros Home's LCD, lined up dot for dot; or Standard, or Fine.
- **Apps become pixels** (optional): the home screen's apps turn into fixed living cells that never evolve except as the screen changes, so the world plays round them.
- **Colours set the rules** (4.9, optional): each cell's colour sets its tempo (every 2, 3, 5, 7, 11 or 13 generations round the colour circle, blending between those primes) and its birth and survival counts, continuously, so what you draw rewrites the dynamics.
- **Never empty:** when the world thins, sparks of life are sown, even with **Renew settled patterns** off. A tap brings a burst of life where you touch; **Theme follows the wallpaper** and the Koiros keyboard take the colours of the cells now lit.

**Classic forms:**

- **Ten forms:** Koi, Jellyfish, Manta, Coral, Helix, Breathe, Bloom, Trance, Koi II, and Nebula, continuously morphing between one another.
- **One shared world:** every form lives in the same Conway Life world. Each senses the cells where it swims, seeds new life in its wake, and is carried by currents measured from the whole world's changing frequencies.
- **Merging and dividing:** forms that meet can fuse. Threads of light reach between them; rhythm, rotation, depth, colour and shape converge until they are one larger body. Later the body divides along a new axis and each form leaves with part of what it shared.
- **Colour in the water:** forms paint their hue into the unseen world and Life carries it onward, so colour travels between forms even when they never touch.
- **A companion:** tap the water and nearby forms drift over to look, more eagerly the more you play. Return after a while and they gather toward your thumb. Calmer at night, sleepy on a low battery, brighter while charging. With *Know my day*, the colours of the apps you spent time in arrive in the water when you come home — read on the phone only; Koiros has no internet permission.
- **One to nine forms:** keep a fixed count or let the population change gradually up to your chosen maximum.
- **Light that adds up:** additive neon blending, soft glow, hue-true auras, and a flash when bodies fuse or divide.
- **Ongoing dynamics:** coupled Lorenz systems keep driving visual evolution when the world settles; merged members share one chaotic rhythm.
- **A quiet background:** calm by default, independent speed controls, adaptive point density, pause while hidden, and 24 fps (20 in Battery Saver or on a low battery) once you stop touching the screen.

This is a simulation rendered on your device, rather than a prerecorded video.
Its chaotic driver and pattern renewal encourage continued variation; it does
not promise mathematically unique frames forever.

## Build and verify

The project is Java with Android framework APIs and Python standard-library
build tools. It has no Gradle, Maven, or third-party runtime dependencies.
Install the documented JDK and Android SDK, then run:

```sh
python3 tools/verify_reproducible.py
```

This runs all eleven simulation test suites and makes two clean builds, comparing
their APK bytes. Unsigned APKs are build artifacts; install the signed release
above or [sign your own build](docs/BUILDING.md).

Reproducibility means the **same source, toolchain, and build settings** produce
the same unsigned APK. Reproducing a signed APK also requires the same signing
key. Release assets include hashes, build metadata, and verification evidence.
The Android/Termux release toolchain and the Linux CI reference toolchain are
documented separately; their APKs are not assumed to match each other.

The Android package remains `org.ostadix.koilife` so Koiros can update the
earlier Koi / Life app with the same signing key and preserve saved controls.
The public version starts at **1.8**, continuing those development versions.

## Credits, privacy, and license

Koiros is released under **GPL-3.0-or-later**. Its corresponding source,
build scripts, and original upstream notices are included. The adapted GoL
component retains its MIT license. [Credits](docs/CREDITS.md) · [License](LICENSE).

The app has no Internet permission, advertisements, accounts, or analytics.
Preferences stay in Android app storage; Android’s own backup settings may
include them in system backup or device transfer. [Privacy details](docs/PRIVACY.md).

Ostadix supported development and numerical/rendering verification. It is an
optional development tool, not an app dependency. [How it works](docs/DYNAMICS.md)
and [releasing an update](docs/RELEASING.md).
