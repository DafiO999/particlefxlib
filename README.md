# ParticleFXLib

ParticleFXLib is a NeoForge library for building animated particle effects in
Minecraft. Spawn pixel-art sprites and orbs, give projectiles continuous wakes,
attach emitters to moving entities, or compose timed effects with reusable
motion and styles. Mods can also trigger registered effects from the server.

ParticleFXLib is an unofficial community project independent of Mojang and Microsoft.

![Four animated pixel-art particles in Minecraft: Cinder, Frost Flake, Glowspore, and Rune Shard](docs/media/particle-sprite-motion.gif)

## Install

| Minecraft | Java | NeoForge runtime JAR for 0.1.5 |
| --- | --- | --- |
| 1.21.1 | 21 | `particlefxlib-0.1.5.jar` |
| 26.1, 26.1.1, 26.1.2, 26.2, 26.3 | 25 | `particlefxlib-neoforge-26.x-0.1.5.jar` |

The 1.21.1 build requires NeoForge 21.1.256 or later in the 21.1 series. See the
[26.x guide](ports/neoforge-26/README.md) for the NeoForge versions used to build
that JAR.

Put the matching runtime JAR in `mods/` on the client and server, following
the instructions for the mod that requires it. ParticleFXLib works on its own
for previews. Its mod ID is `particlefxlib`.

## Try the effects

Open a world and run `/particlefx` to preview animated sprites, orbs, mist,
timed compositions, and experimental magic lines. In **Sprites → Attack Demos**,
choose Cinder Fan, Frost Volley, Spore Bloom, or Rune Break and press **Play**.
**Play All** tours the category and **Stop** ends the active preview.
You can also assign a key under **Options → Controls → Key Binds → ParticleFXLib**.

[Watch the attack demos](docs/media/particle-sprite-attacks.gif) or browse the
[showcase catalog](docs/showcase-catalog.md).

## Use the library in a mod

Copy the matching runtime JAR into your mod project's `libs/` directory. For
Minecraft 1.21.1, add this to the Groovy Gradle `dependencies` block.

```groovy
implementation files('libs/particlefxlib-0.1.5.jar')
```

If you publish the 1.21.1 build to Maven Local, you can use
`implementation 'dev.particlefxlib:particlefxlib:0.1.5'` with `mavenLocal()`
in your repositories. For 26.x, use the matching file dependency and see the
[rendering API migration notes](ports/neoforge-26/README.md#developing-against-the-jar).

Declare the runtime dependency in `META-INF/neoforge.mods.toml`, replacing
`your_mod_id` with your mod ID.

```toml
[[dependencies.your_mod_id]]
modId = "particlefxlib"
type = "required"
versionRange = "[0.1.5,0.2)"
ordering = "AFTER"
side = "BOTH"
```

### Spawn a glowing orb

Call the spawning API from client-only code on Minecraft's client thread. The
example spawns a cyan orb with a wisp trail. Sizes are half-widths in blocks,
and lifetimes are measured in ticks.

```java
import dev.particlefxlib.api.client.Particles;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.TrailStyle;
import net.minecraft.world.phys.Vec3;

Particles.orb(OrbStyle.GLOW)
    .color(0x85FFE6)
    .size(0.12f)
    .life(30)
    .velocity(new Vec3(0, 0.03, 0))
    .trail(TrailStyle.WISP)
    .spawn(new Vec3(0, 65, 0));
```

- Spawn [orbs and animated sprites](docs/simple-particles.md) or
  [build a mist cloud](docs/mist-clouds.md).
- Attach a [persistent emitter](docs/emitters.md) or animate color, size, and
  opacity with [lifetime curves](docs/lifetime-curves.md).
- Play [timed compositions](examples/README.md), draw
  [magic lines](docs/magic-lines.md), or trigger
  [registered effects from a server](docs/networking.md).

The main JAR includes callable examples in `dev.particlefxlib.examples` and
their Java sources under `examples/`.

## Build from source

The Gradle wrapper builds ParticleFXLib as a standalone project.

| Target | Requirements | Command | JAR location |
| --- | --- | --- | --- |
| 1.21.1 | JDK 21 | `./gradlew build` | `build/libs/` |
| 26.x | JDK 25 and Python 3 | `./gradlew -p ports/neoforge-26 bundle26` | `ports/neoforge-26/build/libs/` |

On Windows, use `gradlew.bat` in place of `./gradlew`. To publish the 1.21.1
build locally, run `./gradlew publishToMavenLocal` with JDK 21.

See the [development guide](docs/development.md) for project layout and checks,
and the [0.1.5 changelog](curseforge/release-notes.md) for release details.

## License

Created by BuildWithoutReason. The project's original code and examples use the
[MIT License](LICENSE).
