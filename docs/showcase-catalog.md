# Capability showcases

Use `/particlefx` in a world to open **ParticleFXLib Debug**, a standard Minecraft
screen with vanilla buttons, tooltips and keyboard navigation. Its key is
**unassigned by default**; assign one under
**Options > Controls > Key Binds > ParticleFXLib**. Animation selection and playback use the menu.
No operator permission is required; everything is local to your client and ships
in the regular mod JAR.

![Vanilla-style particle debug menu](media/particle-debug-menu.png)

Choose **Animations**, select one of the twelve animation buttons, select a view,
then press **Play**. The separate **Simple Particles** category offers nine
basic material/motion presets, each with a nine-cell sharpness/size/color grid;
see the [simple-particle guide](simple-particles.md).
**Play All** tours every theme with that same view: eight seconds per theme and a
one-second gap, ending after the twelfth. **Stop** cancels only your debug preview.
**Done**, Escape or the menu key returns to the game. Play closes the menu so
only the animations remain visible. Reopening it remembers your selection.

![Twelve Minecraft showcase comparisons](media/showcase-catalog.png)

Every animation uses the same comparison standard:

| View | Appearance |
| --- | --- |
| **Compare** (default) | Soft / Original / Sharp, left to right |
| **Soft 0.5** | One soft version at the center |
| **Original 1** | One version with the original particle profile |
| **Sharp 3** | One sharp version at the center |

All three copies share particle count, colors, sizes, positions, timing, trails
and material seeds. Only profile sharpness differs, including wakes and casting
surfaces. All themes use 160 ticks, fixed 6.4-block comparison spacing, and the
same deterministic seed. Spacing accommodates every theme's particle footprint.
Play restarts the selected scene from its beginning. There are no world-space
labels. The global engine appearance remains untouched; keep its multiplier at
`1` for the stated profile values.

| Animation | What it demonstrates | Particles per mode |
| --- | --- | ---: |
| Orbital Rings | Three tilted orbits with flowing pearls, glow, sparks and different wakes | 48 |
| Aurora Weave | Counter-rotating colored ribbons in a double helix | 40 |
| Arcane Vortex | A narrowing three-dimensional funnel of flowing light | 40 |
| Casting Comets | Casting-orb surfaces with curved native wakes | 24 |
| Resonance | Expanding ring materials and orbiting glints | 20 |
| Prismatic Release | Deterministic spherical spark release with colored trails | 40 |
| Starlight Fountain | Staggered parabolic arcs and falling wakes | 36 |
| Firefly Garden | Independent drifting glows and staggered twinkles | 28 |
| Nebula Bloom | Billowing colored mist with scattered glints | 24 |
| Wraith Fumes | Rising, widening smoke and fume motion | 24 |
| Alchemical Splash | Fanning mist droplets and spark accents | 32 |
| Astral Convergence | Twin particle spirals, a pulsing orb core and orbiting sparks | 48 |

Look into open space before pressing Play: the center is 13 blocks along your
view, and comparisons span about 19 blocks. The maximum comparison uses 144 native
particles. No particles are continuously added; the native 256-particle cap
remains in force. Decreased halves each column equally; Minimal suppresses/clears
playback. Shows stop on world changes or when moving beyond 32 blocks.

## Reuse from a mod

Call from client-only code on Minecraft's client thread:

```java
var single = ShowcasePlayer.play(ShowcaseCatalog.Variant.NEBULA,
    ShowcaseCatalog.Mode.SHARP, center);
var comparison = ShowcasePlayer.compare(ShowcaseCatalog.Variant.SIGIL, center);
comparison.close(); // Optional early cancellation.
var comparisons = ShowcasePlayer.tour(center);
var sharpTour = ShowcasePlayer.tour(ShowcaseCatalog.Mode.SHARP, center);
```

`ShowcaseCatalog` contains server-safe deterministic definitions and material
profiles. `ShowcasePlayer` handles finite playback, native particles, casting
surfaces and world changes. Two simultaneous handles are allowed only when their
worst-case total is at most 192 particles. The menu owns only its own handle.
Classes and readable sources ship in the main JAR. The original, earlier example
APIs also remain available in the [example guide](../examples/README.md).

## Rendered verification

Use the parent's isolated WSL2/Xvfb wrapper:

```powershell
..\tools\minecraft-qa.ps1 start
..\tools\minecraft-qa.ps1 launch -ArgumentList @('runClient','-p','particlefxlib','-PparticleShowcase=true','-PparticleShowcaseScene=gallery')
```

When the log says `SHOWCASE MENU QA READY`, use `/particlefx` through the wrapper's
virtual input. After `SHOWCASE MENU QA CAPTURE`, click Play at the logged pixel coordinates.
The fixture records `particle-debug-menu.png`, checks the real input, then
exercises all 36 menu variants and captures all twelve standard comparisons as
`showcase-<theme>-comparison.png` in the mirror's `particlefxlib/run/screenshots/`.
It also verifies the menu opener without OP, actual poses/colors/sizes, natural
expiry, Play All transitions and gaps, owned Stop, Reduced/Minimal and range.
Success logs `SHOWCASE GALLERY QA PASS` and exits. Inspect the menu capture and
relevant animation captures to verify appearance.

`-PparticleShowcaseScene=gallery-captures` skips the lifecycle tail for a targeted
capture refresh. `tools/create-showcase-preview.py <screenshots> docs/media/showcase-catalog.png`
assembles an overview of the twelve real comparisons. Add
`--qa-directory build/previews/showcases` for larger review sheets.
