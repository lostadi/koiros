# Life Model Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A third Koiros model, **Life**, that draws only the Game of Life world (no dots, no dot simulation), in two styles: **Glow** and **Cells**.

**Architecture:** A pure-Java `LifeWorld` (unit-tested on the JVM like `LifeField`) owns the Life field, its colour layer and a few invisible drifting lineage hues. A thin Android `LifeRenderer implements Pond` turns it into quads using drawing helpers extracted from `LatticeRenderer` into `QuadPainter`. `Settings` gains a three-way model and a `life_style` pref; `MainActivity` gains the radio button and Style choice.

**Tech Stack:** Java 8 source, Android SDK Canvas (`drawVertices`), no dependencies. Tests: `python3 tools/test.py` (plain `main` + `check` suites). Build/install on the phone: `sh ~/work/koiros-install.sh`.

**Spec:** `docs/superpowers/specs/2026-12-24-life-model-design.md`

## Global Constraints

- Java source/bytecode release 8; no new libraries; Android 8.0 / API 26 floor.
- No allocation inside per-frame paths (`advance`, `ease`, geometry fill), matching `LifeField`'s rule.
- Model pref key `model`: values `"lattice"` (default), `"classic"`, `"life"`. Style pref key `life_style`: `"glow"` (default) | `"cells"`.
- Life rules stay B3/S23 on the existing `LifeField`; grid `54 × 120` as in `LatticeRenderer`.
- Emergent lattice and Classic behaviour must not change.
- Commits authored `lostadi <ostadi.lee@gmail.com>`, no Claude trailer; push to `origin main` after each verified step, newest APK under `apk/`.
- Version becomes **4.8** (`versionCode` 37).

## Review Focus

1. **World dies or freezes with "Renew settled patterns" off** — Life-only must never sit black: sparks keep sowing below a density floor. Test in Task 1 (`staysAliveWithoutAutoReseed`).
2. **Switching model while the wallpaper runs** (lattice → life → classic) must swap renderers, not keep a stale one; `modelChanged` used `instanceof LatticeRenderer` and is two-way only. Test in Task 4 (`ModelChoiceTest`).
3. **Huge frame gaps** (phone wakes after hours, `dt` = 3600 s) must not loop or jump colour wildly: `advance` clamps to 1 s. Test in Task 1 (`clampsLongGaps`).
4. **Slowest Color drift (0.02×)** must still move the Cells hue, and fastest (2×) must not flicker: hue rate proportional and continuous. Test in Task 1 (`cellHueFollowsColourSpeed`).
5. **Theme follow / keyboard with an empty world** must not add NaN or zero-weight garbage to `ThemeFollower`. Test in Task 1 (`colorsAreFiniteWhenEmpty`).

---

### Task 1: `LifeWorld` — the simulation

**Files:**
- Create: `app/src/org/ostadix/koilife/LifeWorld.java`
- Create: `tests/org/ostadix/koilife/LifeWorldTest.java`
- Modify: `tools/test.py` (add `"LifeWorld"` to `MODELS`)

**Interfaces:**
- Consumes: `LifeField(int,int,long)`, `seedDisc`, `copyCells`, `getPopulation`, `setRate`, `setAutoReseed`, `reseed`; `WorldTint(int,int)`, `paint`, `spread`, `hue(int)`, `strength(int)`; `KeyColours.diverse(double[])`; `ThemeFollower.add(double,double)`.
- Produces (package-private, all hues in **display degrees** [0,360), no 214 offset):
  - `static final int COLUMNS = 54, ROWS = 120, CELLS = COLUMNS * ROWS, LINEAGES = 4;`
  - `LifeWorld(long seed)`
  - `void configure(int rate, boolean autoReseed)`
  - `void setSpeeds(double drift, double colour)` — each clamped to [0.02, 2]
  - `void advance(double seconds)` — clamps to [0, 1]; per generation: `tint.spread(field, genSeconds, 26)`, lineages paint, sparks sow below density 0.14
  - `void ease(double seconds)` — moves `glow[i]` toward alive (time constant 0.35 s)
  - `float glow(int i)`, `double hue(int i)`, `double strength(int i)`
  - `double cellHue()` — the single Cells-style hue
  - `void tap(double u, double v)` — `seedDisc(u, v, 4, .6)` and paints the lineage hue farthest from the tint there, radius 5.5, twice at radius 2.4
  - `void addColors(ThemeFollower f, boolean cells)` — each cell with `glow > .03` adds (`cells ? cellHue() : hue(i)`, `glow * (cells ? 1 : strength)`)
  - `void reseed(long seed)`, `long generation()`, `int population()`

- [ ] **Step 1: Write the failing tests** in `LifeWorldTest` (style of `LifeFieldTest`):
  - `advancesAtChosenRate`: `configure(4,true)`, `advance(1.0)` → `generation() == 4`; `configure(1,true)`, `advance(1.0)` → +1.
  - `clampsLongGaps`: `advance(3600)` at rate 4 → generation increased by exactly 4.
  - `lineagesPaintTheWorld`: fresh world, 20 × `advance(.25)` → at least 200 cells with `strength(i) > .05`.
  - `tapSeedsLifeAndColour`: after `tap(.5,.5)`, at least 10 live cells within 4 cells of (27,60), and `strength` at index `60*54+27` > .5.
  - `staysAliveWithoutAutoReseed`: `configure(4,false)`, clear the field (`setCells(new boolean[CELLS])` via package access), `advance(1.0)` ×5 → `population() > 0`.
  - `glowEasesTowardLife`: a live cell's `glow` after `ease(.35)` is in (0.55, 0.7); after `ease(3)` > .99; a dead cell's glow decays below .03 within 2 s.
  - `cellHueFollowsColourSpeed`: over 10 s, hue change at colour 2.0 is ≈100× that at 0.02 (ratio in [80,120]); and > 0 at 0.02.
  - `colorsAreFiniteWhenEmpty`: on an empty world, `addColors` into a `ThemeFollower` then `peaks(out)` returns 0 and no NaN in `out`.
  - `reproducibleFromSeed`: two worlds with seed 7, same calls → identical `copyCells`.
- [ ] **Step 2:** Run `python3 tools/test.py` → FAIL (LifeWorld not found).
- [ ] **Step 3: Implement `LifeWorld`.** Lineages: positions `(u,v)` that wander (smooth random heading, speed `0.02 * drift` screen/s, wrapped) with hues spaced 90° apart drifting at `colour * 6°/s`; each generation each lineage `seedDisc(u, v, 1.8, .35)` and `tint.paint(u, v, 3, hue, .22)`. Sparks copy `LatticeRenderer.sowSparks` (count `1 + min(5, (0.14 − density) × 40)`, disc 2.2, `.5`, paint radius 3 `.7` with a lineage or `KeyColours.diverse` hue). `cellHue` = lineage 0's hue. Expose a package-private `setCells(boolean[])` passthrough to `LifeField.setCells` for tests. Own `java.util.Random(seed)`; no allocation after construction.
- [ ] **Step 4:** Run `python3 tools/test.py` → `Passed 19 simulation test suites.`
- [ ] **Step 5: Commit** `LifeWorld.java`, `LifeWorldTest.java`, `tools/test.py`: "Life model 1/4: LifeWorld, the Life world with drifting lineage hues".

### Task 2: `QuadPainter` — shared drawing helpers

**Files:**
- Create: `app/src/org/ostadix/koilife/QuadPainter.java`
- Modify: `app/src/org/ostadix/koilife/LatticeRenderer.java` (delete the moved private methods, call `QuadPainter.*`)

**Interfaces:**
- Produces (static, package-private), moved verbatim from `LatticeRenderer`:
  - `static final int QUADS_PER_DRAW` (same value), `static final short[] QUAD_INDICES`
  - `static void drawQuads(Canvas, int quads, float[] verts, float[] texs, int[] colors, Paint paint)`
  - `static Bitmap sprite(int size, boolean soft)`
  - `static int[] kindPalette(int steps)` — the loop at `LatticeRenderer` lines 173–177 with `kindSaturation`
  - `static int withAlpha(int color, int alpha)`

- [ ] **Step 1:** Move the members; `LatticeRenderer` keeps identical behaviour (`kindPalette = QuadPainter.kindPalette(KIND_STEPS)`).
- [ ] **Step 2:** Run `python3 tools/test.py` → all suites pass (unchanged count).
- [ ] **Step 3:** Run `sh ~/work/koiros-install.sh` → ends `Installed dist/Koiros-4.7.2.apk`. Open Koiros preview: lattice looks as before with Life glow on and off. (Tell Lee before installing: the wallpaper restarts.)
- [ ] **Step 4: Commit** "Life model 2/4: QuadPainter, drawing helpers shared by the models". Push.

### Task 3: `LifeRenderer` — drawing Glow and Cells

**Files:**
- Create: `app/src/org/ostadix/koilife/LifeRenderer.java`
- Modify: `app/src/org/ostadix/koilife/Pond.java` — add `default void setLifeStyle(boolean cells) { }`

**Interfaces:**
- Consumes: `LifeWorld` (Task 1), `QuadPainter` (Task 2).
- Produces: `public final class LifeRenderer implements Pond`, `public LifeRenderer(long seed)`.

- [ ] **Step 1: Implement.** `render`: `world.advance(dt); world.ease(dt)`; clear canvas black; fill quads:
  - Glow: as `LatticeRenderer.lifeGeometry` — halo sprite, half-size `1.25 × max(cellW, cellH)`, colour `kindPalette[hue(i)]`, alpha `255 × glow × (.07 + .23 × min(1, strength×1.6))`, additive paint.
  - Cells: solid rect `cellW × cellH` inset 1 px, colour `kindPalette[cellHue()]`, alpha `255 × glow × .85`, `SRC_OVER` paint with no shader (texs may be null → use a plain `Paint` and `drawVertices` without texture).
  - Mapping of the rest of `Pond`: `configure` → `world.configure(rate, autoReseed)`; `setAnimationSpeeds(m, f, c)` → `world.setSpeeds(m, c)`; `spreadColour`/`touch(u,v)` → `world.tap(u,v)`; `showColors` → `world.addColors(f, cells)`; `reseed` → `world.reseed`; `getGeneration` → `world.generation()`; `getPointCount`/`getLastPointCount` → lit-cell count; costs timed like `LatticeRenderer`; population, merge, link counts → 0; companion/mood/affection/day methods keep stored values without effect.
- [ ] **Step 2:** Run `python3 tools/test.py` → all pass (renderer is Android-only; this checks nothing else broke).
- [ ] **Step 3: Commit** "Life model 3/4: LifeRenderer draws Glow and Cells" (not installed yet: nothing selects it).

### Task 4: Settings, switching, and the settings screen

**Files:**
- Modify: `app/src/org/ostadix/koilife/Settings.java`, `MainActivity.java`, `PondWallpaperService.java` (log line only)
- Create: `tests/org/ostadix/koilife/ModelChoiceTest.java`
- Create: `app/src/org/ostadix/koilife/ModelChoice.java` (pure; added to `MODELS`)

**Interfaces:**
- Produces:
  - `final class ModelChoice { static final String LATTICE="lattice", CLASSIC="classic", LIFE="life"; static String of(String pref); static String ofClassName(String simpleName); }` — unknown/null pref → `LATTICE`; `ofClassName` maps `LifeRenderer`→LIFE, `KoiRenderer`→CLASSIC, anything else → LATTICE. `Settings` calls it with `pond.getClass().getSimpleName()`, so the test needs no Android.
  - `Settings`: `String model()`, `boolean life()`, `boolean lifeCells()`; `lattice()` = `LATTICE.equals(model())`; `createPond` three-way; `modelChanged(p)` = `!ModelChoice.ofClassName(p.getClass().getSimpleName()).equals(model())`; `configure` also calls `renderer.setLifeStyle(lifeCells())`.

- [ ] **Step 1: Write failing `ModelChoiceTest`**: `of(null)`, `of("")`, `of("bogus")` → `"lattice"`; `of("classic")`, `of("life")` round-trip; `ofClassName("LifeRenderer")`→`"life"`, `ofClassName("KoiRenderer")`→`"classic"`, `ofClassName("LatticeRenderer")`→`"lattice"`.
- [ ] **Step 2:** Run `python3 tools/test.py` → FAIL.
- [ ] **Step 3: Implement `ModelChoice` and the `Settings` changes.**
- [ ] **Step 4: `MainActivity`:** third radio button id 203, text `"Life · only the Game of Life, no lattice"`; listener writes `"life"`. Under Life, add heading `"STYLE"` and a horizontal RadioGroup: `"Glow · soft colour"` (id 301) / `"Cells · crisp squares"` (id 302) writing `life_style`. Under Life hide: Shape evolution, character, population, companion controls, Pattern influence, frequency field, afterburn, Life glow switch. Keep: Drift (label stays), Color drift, Life evolution speed, Taps spread colour, Performance, Tap ripples, Renew settled patterns. The `field` switch's condition becomes `CLASSIC.equals(settings.model())`. Header/about text at line 47 gets a Life branch: `"Life · the Game of Life alone, carrying drifting colour."`
- [ ] **Step 5:** `PondWallpaperService` log line prints `settings.model()`.
- [ ] **Step 6:** Run `python3 tools/test.py` → `Passed 20 simulation test suites.`
- [ ] **Step 7:** Tell Lee the wallpaper will restart; run `sh ~/work/koiros-install.sh`. On the phone, verify by eye and with `logcat -d | grep KoiLife`: choose Life → log `Model=life`, preview shows glows, no dots; switch Style to Cells → crisp squares in one drifting colour; tap → burst of life; switch back to Emergent lattice → dots return, log `Model=lattice`; Classic still works.
- [ ] **Step 8: Commit** "Life model 4/4: choose Life and its style in settings". Push.

### Task 5: Release 4.8

**Files:** `app/AndroidManifest.xml` (versionCode 37, versionName 4.8), `CHANGELOG.md`, `README.md` (Model list, a **Life** section of 3–4 bullets, APK name), `MainActivity.java` About text (one paragraph on Life), `apk/Koiros-4.8.apk`.

- [ ] **Step 1:** Edit the files; README APK links → `Koiros-4.8.apk`.
- [ ] **Step 2:** `python3 tools/test.py` passes; `sh ~/work/koiros-install.sh` ends `Installed dist/Koiros-4.8.apk`.
- [ ] **Step 3:** Copy `dist/Koiros-4.8.apk` to `apk/`, commit "4.8: Life model, the Game of Life alone (Glow and Cells)", push.
