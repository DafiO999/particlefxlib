# Pixelization

Pixelization is an optional material grid for a more Minecraft-like particle
look. It works independently of sharpness. **0 keeps the smooth appearance**.

| Named value | Strength | Approximate texels across the material |
| --- | ---: | ---: |
| `Pixelization.SMOOTH` | 0 | No grid; original smooth rendering |
| `Pixelization.FINE` | .5 | 32 |
| `Pixelization.MINECRAFT` | 1 | 16 |
| `Pixelization.COARSE` | 2 | 8 |
| `Pixelization.VERY_COARSE` | 4 | 4 |

Named values are ordinary numeric strengths; values anywhere from 0 to 4 are
accepted. All appearance options are optional. Use local settings for your mod's
particles and clouds, from client-only code on Minecraft's client thread:

Owner profiles are optional and independent of engine-wide overrides. Sync the
authenticated caster UUID and public appearance from your server, then attribute
an effect when creating it. The library does not provide networking or persistence.

| Owner option | Range | Default | Behavior |
| --- | --- | --- | --- |
| `Profile.blur` | 0.25–4 | 1 | Divides authored sharpness; clamps to 0.25–4 |
| `Profile.pixelization` | 0–4 | 0 | Minimum grid strength across that owner's materials |
| `forOwner(UUID)` | UUID or null | null | Scoped attribution for new particles, scenes and drawn meshes |

```java
// Client thread; call again to update existing particles and future effects.
ParticleAppearance.setOwner(casterId, new ParticleAppearance.Profile(1.5f, 1));
try (var owner = ParticleAppearance.forOwner(casterId)) {
    Particles.orb(OrbStyle.GLOW).spawn(position);
    OrbAnimationEngine.play(effect, position); // delayed layers retain this owner
}
// Optional: reattribute an individual particle with particle.owner(casterId).
// On disconnect, clear the owner registry with ParticleAppearance.clearOwners().
```

Scopes restore their caller on close, so different casters can share the same
native render batch while keeping separate styles. A null or unknown owner keeps
the authored appearance. Immutable styles remain unchanged. Draw custom paths and
volumes inside the caster's scope each frame; particles retain attribution and
resolve their owner's current profile when rendered.

```java
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.style.Pixelization;

Particles.cloud().pixelization(Pixelization.MINECRAFT).color(0xA98BDD).spawn(center);
Particles.cloud().pixelization(Pixelization.COARSE).puffSize(.65f).color(0xA98BDD).spawn(center);
Particles.orb().pixelization(Pixelization.FINE).blur(.75f).spawn(center);
```

Reuse immutable styles or recolor/restyle an existing animation:

```java
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.TrailStyle;

var style = OrbStyle.MIST.withPixelization(Pixelization.MINECRAFT).withBlur(1.5f);
var wake = TrailStyle.RIBBON.withPixelization(Pixelization.COARSE);
var effect = originalEffect.withPixelization(Pixelization.MINECRAFT).withBlur(1.5f);
```

Blur uses the debug menu's scale: **.25–4**, default **1**; lower is sharper and
higher is softer. `blur` and `sharpness` are two scales for the same setting
(`sharpness = 1 / blur`); the last call wins. Pixelization is independent of both.
Numeric arguments must be finite and in range; invalid values report the setting
and accepted range rather than silently changing the input.

Styles are immutable. Editing other style settings preserves pixelization.
Existing constructors and overloads default to 0. `SoftOrbParticle.style()`
returns the particle's current immutable style.

For an intentional live engine-wide minimum, including **other mods'** existing
particles and casting surfaces:

```java
import dev.particlefxlib.api.style.ParticleAppearance;

ParticleAppearance.setPixelization(1);
ParticleAppearance.setPixelization(0); // Remove the global override.
```

The stronger of local and global settings wins. A particle's wake also inherits
the stronger of its `OrbStyle` and `TrailStyle` settings. Advanced
`SoftSpellPaths.path` and `trail` overloads accept pixelization after sharpness.
On ribbons, the material cross-section is pixelized; path geometry remains smooth.
World-oriented surfaces retain their authored geometry too.

Grid strength uses 1/64 increments; resolution is bounded to 4–128 texels. A
center-aligned sample keeps small cores and spark axes visible on coarse grids.
No shader or vertex-format knowledge is needed to use these options.

The grid follows each particle's material coordinates. It does not pixelize the
screen, world, or UI. Authored opacity and colors, lifetime fades, mist growth, motion,
collision, native budgets and particle density remain unchanged. No extra
particles, textures, render passes or per-frame Java allocations are introduced.
This changes appearance; it does not reduce fragment count or promise an FPS gain.

## Experiment and verification

Two native candidates compared grid-only sampling with additional opacity bands.
Grid-only was selected to retain the original continuous opacity and faint mist
edges. The center alignment corrected thin sparks disappearing on coarse grids.

Use the parent's isolated wrapper with `-PparticleShowcase=true
-PparticleShowcaseScene=pixelization`. It captures `pixelization-materials.png`
(smooth/.5/1/2 columns; flowing/glow/ring/spark/mist rows) and
`pixelization-clouds.png` (smooth/1/2 clouds). Counts, material seeds, layout and
timing match across columns. It also checks reusable cloud-builder snapshots and
finite expiry, then logs `PIXELIZATION EXPERIMENT PASS` and exits. The photos use
the existing observatory without HUD, menus or world labels.

The `optimization` library QA scene compares pixelization 0 against the original
shaders and checks native/casting local-versus-global output at six strengths.
CPU tests cover defaults, constructors, validation, style/effect edits and UV
encoding. Existing trail-geometry byte comparisons still cover the smooth path.
