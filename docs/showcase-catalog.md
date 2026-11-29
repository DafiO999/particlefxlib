# Animation showcase

Open `/particlefx` and choose **Animations**. **Play** starts the selected
animation in its authored pixel-art appearance. **Play All** tours the twelve
themes, with eight seconds per theme and a one-second gap. **Stop** cancels
the menu's preview. **Done** or Escape returns to the game.

| Animation | What it demonstrates | Particles |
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

The preview center is 13 blocks along the player's view. Each preview uses
at most 48 native particles. Decreased halves the density, Minimal suppresses
playback and shows stop on world changes or when moving beyond 32 blocks.

## Reuse from a mod

Call from client-only code on Minecraft's client thread:

```java
var preview = ShowcasePlayer.play(ShowcaseCatalog.Variant.NEBULA, center);
preview.close();
var tour = ShowcasePlayer.tour(center);
```

`ShowcaseCatalog` contains deterministic server-safe definitions. The player
handles finite playback, native particles, casting surfaces and world changes.
It admits up to two active handles. The menu owns only its own handle.
Classes and readable sources ship in the main JAR. See
[the example guide](../examples/README.md) for the earlier compositions.

## Verification

Use the parent workspace's isolated wrapper with
`-PparticleShowcase=true -PparticleShowcaseScene=gallery`. When the log says
`SHOWCASE MENU QA READY`, use `/particlefx` through virtual input, then click
**Play** at the logged coordinates. The fixture exercises the presets,
expiry, tour transitions and playback limits. Use
`-PparticleShowcaseScene=appearance-menu` to check the fixed preview menu.
