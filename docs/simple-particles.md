# Simple particles

Open `/particlefx`, choose **Simple Particles**, choose a preset, and press **Play**.
The debug menu key is unassigned by default; assign one in
**Options > Controls > Key Binds > ParticleFXLib** to use a shortcut.
The menu uses the same vanilla widgets and controls as the animation examples.
The **Animations** category contains the existing twelve compositions.

Nine simple presets isolate the basic materials and small motion examples:

| Preset | Example |
| --- | --- |
| Flowing Orb | A pearl core with a turning current and an orbiting fleck |
| Soft Glow | A pale diamond with a translucent skirt |
| Hollow Ring | A beveled hollow loop with dark joints and a traveling highlight |
| Spark | A cross that alternates its longest axis, with diagonal flecks |
| Mist Puff | Layered, slowly breathing billows at a fixed authored size |
| Wisp Trail | A moving, faceted seed with a short, thin wake |
| Ribbon Trail | A moving pearl with a broad, banded wake |
| Drifting Mote | A drifting faceted seed with an orbiting chip |
| Pulsing Glow | A diamond glow with a synchronized size pulse |

Each preset shows three authored size and color samples.

| Row | Size (half-width in blocks) | Color |
| --- | ---: | --- |
| Top | .22 | Cyan `0x75E9E3` |
| Middle | .40 | Violet `0xC09AFF` |
| Bottom | .65 | Gold `0xFFD28A` |

The pulse preset scales all three samples together. The mist preset uses a fixed
puff size so its samples stay comparable.

**Play All** tours the nine presets. Each plays for eight seconds, with a
one-second gap in the tour. Reopening the menu remembers the category and
selection. **Stop** removes the menu's own preview.

Menu and API previews use three native particles. Decreased keeps all three
samples and Minimal suppresses playback. The two-handle limit and shared
native particle budget also apply.

## Reuse from a mod

Call the bundled examples from client-only code on Minecraft's client thread:

```java
var preview = ShowcasePlayer.playSimple(SimpleParticleCatalog.Variant.FLOWING, center);
preview.close();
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
all nine presets, then checks legacy entry points, tour transitions, owned Stop,
particle settings, range and shared handle budgets. It logs
`SIMPLE PARTICLE QA PASS` and exits.

## Animated pixel sprites

Open `/particlefx` and choose **Sprites**. **Play** previews one preset, and
**Play All** shows the four side by side. Each preview sends three short waves.
Decreased shows one particle per preset in each wave. Minimal suppresses the
preview. The authored pixel frames have their own silhouettes and palettes.

| Preset | Particle ID | Motion | Default half-width | Default lifetime |
| --- | --- | --- | ---: | ---: |
| Cinder | `particlefxlib:cinder` | Curls upward and cools from gold to red | 0.09 blocks | 34 ticks |
| Frost Flake | `particlefxlib:frost_flake` | Sways and tumbles down, lit by the world | 0.13 blocks | 42 ticks |
| Glowspore | `particlefxlib:glowspore` | Floats upward and pulses through green and gold | 0.10 blocks | 46 ticks |
| Rune Shard | `particlefxlib:rune_shard` | Hops, spins and breaks into violet flecks | 0.12 blocks | 24 ticks |

Each particle renders one quad from four 16×16 frames in Minecraft's particle
atlas. The flecks are part of the frames. All four presets share a 256-particle
native limit and use Minecraft's existing translucent particle renderer.

Try a native command in a world with commands enabled:

```mcfunction
/particle particlefxlib:cinder ~ ~1 ~ 0.25 0.15 0.25 0.025 12
```

On the client thread, use the preset as-is or reuse a configured builder:

```java
import dev.particlefxlib.api.PixelParticle;
import dev.particlefxlib.api.client.Particles;
import net.minecraft.world.phys.Vec3;

var shard = Particles.pixel(PixelParticle.RUNE_SHARD)
    .size(.14f).life(30).velocity(new Vec3(.02, .04, 0));
var particle = shard.spawn(center);
```

The builder accepts a half-width up to 1.5 blocks, a lifetime up to 1200 ticks,
an initial velocity in blocks per tick and an optional `0xRRGGBB` tint. Zero size
or lifetime restores that preset's default. `spawn` returns a native particle
handle, or null on Minimal, outside 32 blocks or when the world or provider is
unavailable. Server code can pass `PixelParticle.RUNE_SHARD.type()` to vanilla
`ServerLevel.sendParticles` after registration.

## Sprite attacks

Choose **Sprites → Attack Demos** in `/particlefx`. The four attacks are visual
examples that can play in open space. Select one and press **Play**, or press
**Play All** to tour the four. **Stop** clears the menu's active example.

| Demo | Sprite | Movement |
| --- | --- | --- |
| Cinder Fan | Cinder | Three warm arcs converge in an ember burst |
| Frost Volley | Frost Flake | Three staggered lanes break into falling crystals |
| Spore Bloom | Glowspore | A low bolt blooms into an expanding spiral |
| Rune Break | Rune Shard | A descending slash shatters and ricochets |

Call the bundled example on Minecraft's client thread. Both coordinates are
world positions in blocks. Each attack lasts 42 ticks.

```java
import dev.particlefxlib.examples.SpriteAttacks;

var attack = SpriteAttacks.play(SpriteAttacks.Attack.RUNE_BREAK, origin, impact);
// Close this handle to cancel its remaining particles early.
attack.close();
```

`SpriteAttacks.tour(origin, impact)` plays the four in order. Decreased lowers
emission density, Minimal suppresses playback, and each handle owns its own
particles. Spells, hit detection and damage can be implemented by the calling mod.
