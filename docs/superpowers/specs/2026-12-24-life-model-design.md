# Life model: the Game of Life alone, no lattice

Date: 2026-12-24 · Status: proposed

## Intent

Lee asked for a Koiros setting that shows only the Game of Life, with no
lattice. The Emergent lattice already runs a hidden 54×120 Life world and can
draw it (the **Life glow** switch, 4.0), but always under the dots. This adds a
mode where the Life world is the whole wallpaper. (Reading, not stated: a
quieter, purely mathematical wallpaper in the spirit of the GoL Screensaver
Koiros credits.)

## Goals

- A third choice under **Model**: Emergent lattice / Classic forms / **Life**.
- Within Life, a **Style** choice, both offered (Lee: "both options"):
  - **Glow**: soft glowing cells, as Life glow draws today, coloured by a few
    invisible lineage hues that drift and paint the world as the bodies do now,
    so colour still flows through it.
  - **Cells**: crisp square cells on a grid in one colour, taken from the
    colour-drift palette; reads as plain Conway.
- No dots, bonds or dot simulation run in this model.

## Non-goals

- No change to the Emergent lattice or Classic models' behaviour.
- No new Life rules (still B3/S23 on the existing toroidal `LifeField`).

## Anti-goals

- The Life model must not secretly keep simulating dots (a battery cost with
  nothing on screen).
- Switching models must not lose the person's other settings.

## Approaches

- **A. A third model, `LifeRenderer` (chosen by Lee).** Its own small `Pond`
  holding `LifeField`, `WorldTint` and a few drifting lineage hues. Cheapest
  to run; leaves the lattice code alone. Costs a new file (~300–400 lines)
  plus moving shared glow/palette drawing into a helper.
- **B. A "hide the dots" flag in `LatticeRenderer`.** Less new code, but the
  colour flow, life seeding and theme colours all run through the bodies, so
  either dots simulate unseen or that coupling is unpicked across 1,183 lines.
  Rejected.

## Design

- `Settings`: `model` gains the value `"life"`; `lattice()` keeps meaning
  "not classic and not life" (helper `life()` added). `createPond` and
  `modelChanged` handle three models. New pref `life_style` =
  `"glow"` (default) | `"cells"`.
- `MainActivity`: a third radio button **Life** under Model; a **Style**
  Glow / Cells choice shown only when Life is chosen. Lattice-only controls
  (count, character, merging, collisions, afterburn, Life glow) are hidden
  or ignored under Life *(builder's call which, matching how the screen
  already hides Classic-only controls)*.
- `LifeRenderer implements Pond`:
  - Advances `LifeField` at the chosen **Generation rate** (1 or 4 Hz);
    keeps auto-reseed so the world never stays dead or looping.
  - Glow: 3–4 invisible lineage hues wander the screen and paint
    `WorldTint` each generation (stand-in for the bodies); draws with the
    existing `lifeGeometry` look (moved to a shared helper).
  - Cells: draws each living cell as a crisp square, one colour from the
    colour-drift palette at the **Color drift** speed, with a short fade on
    birth and death *(my call: avoids hard flicker at 4 Hz; can be dropped)*.
  - Taps: `spreadColour` seeds a burst of life at the tap, as the lattice
    does now; under Cells it seeds without hue.
  - `showColors` reports the colours actually lit, so **Theme follows the
    wallpaper** and the Koiros keyboard keep working.
  - Methods meaningless here (population, merge counts, character) return
    zero or do nothing.
- README, changelog and in-app About get a short paragraph on the Life model.

## Left to the builder

- Exact lineage-hue count and wander speed for Glow.
- Whether grid size stays 54×120 or scales to the screen for Cells.
- Tests in `tests/` for `Settings` model parsing and `LifeRenderer`
  advancing without allocation, matching existing test style.
