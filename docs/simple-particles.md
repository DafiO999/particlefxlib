# Simple particle comparisons

Open `/particlefx`, choose **Simple Particles**, choose a preset, and press **Play**.
The debug menu key is unassigned by default; assign one in
**Options > Controls > Key Binds > ParticleFXLib** to use a shortcut.
The menu uses the same vanilla widgets and controls as the animation examples.
The **Animations** category contains the existing twelve compositions.

Nine simple presets isolate the basic materials and small motion examples:

| Preset | Example |
| --- | --- |
| Flowing Orb | Original flowing material without a wake |
| Soft Glow | Stationary feathered glow |
| Hollow Ring | Hollow ring material |
| Spark | Cross-shaped spark material |
| Mist Puff | A single colored billow with fixed authored size |
| Wisp Trail | Gentle motion with a short native wisp |
| Ribbon Trail | The same motion with a broader ribbon |
| Drifting Mote | Gentle drifting motion without a wake |
| Pulsing Glow | A small, synchronized size pulse |

**Compare** shows a 3 x 3 grid. Columns change only sharpness, while rows change
the authored size and color:

| Row | Size (half-width in blocks) | Color | Left | Center | Right |
| --- | ---: | --- | --- | --- | --- |
| Top | .22 | Cyan `0x75E9E3` | Soft .5 | Original 1 | Sharp 3 |
| Middle | .40 | Violet `0xC09AFF` | Soft .5 | Original 1 | Sharp 3 |
| Bottom | .65 | Gold `0xFFD28A` | Soft .5 | Original 1 | Sharp 3 |

Each row shares the same motion, timing, size and color across columns. Shader
material seeds also match. Only sharpness differs across a row. The pulse preset
scales all authored sizes together; the mist preset disables automatic puff
growth so its sizes stay directly comparable.

**Soft 0.5**, **Original 1**, and **Sharp 3** show the three size/color rows in a
single column. **Play All** tours the nine presets using the selected view.
Every preset plays for eight seconds, with a one-second gap in the tour.
Reopening the menu remembers the category and selection. **Stop** removes only
the menu's own preview. There are no labels over the particles.

Comparisons need just nine native particles; a single-mode view needs three.
Decreased retains one particle per cell to keep the comparison complete.
Minimal suppresses playback. The existing range, native particle cap, two-handle
limit and shared animation budget still apply. No new textures or render passes
are needed, and no particles are continuously emitted.

## Reuse from a mod

Call the bundled examples from client-only code on Minecraft's client thread:

```java
var grid = ShowcasePlayer.compareSimple(SimpleParticleCatalog.Variant.FLOWING, center);
var column = ShowcasePlayer.playSimple(SimpleParticleCatalog.Variant.MIST,
    ShowcaseCatalog.Mode.SHARP, center);
grid.close();
column.close();
var tour = ShowcasePlayer.simpleTour(center);
```

`SimpleParticleCatalog` contains deterministic, server-safe sample data and
material profiles. Both its compiled class and readable source ship in the main
JAR. For a simple preview, `handle.simpleVariant()` identifies its preset;
`handle.variant()` identifies an animation preset and is null for simple previews.

## Verification

Through the parent's isolated wrapper, launch with
`-PparticleShowcase=true -PparticleShowcaseScene=simple`. At `SIMPLE PARTICLE QA READY`,
open `/particlefx` through virtual input, then use the logged coordinates to click
**Simple Particles** and **Play**. The fixture captures both menu categories and
all nine grids, then checks all single modes, tour transitions, owned Stop,
particle settings, range and shared handle budgets. It logs
`SIMPLE PARTICLE QA PASS` and exits.
