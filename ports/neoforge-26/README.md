# ParticleFXLib for Minecraft 26.x

Use the same JAR on the client and server. The build targets these NeoForge releases with Java 25.

| Minecraft | NeoForge |
| --- | --- |
| 26.1 | 26.1.0.19-beta |
| 26.1.1 | 26.1.1.15-beta |
| 26.1.2 | 26.1.2.126 |
| 26.2 | 26.2.0.93 |
| 26.3 | 26.3.0.102 |

From the ParticleFXLib repository root, with JDK 25 and Python 3 available:

```sh
./gradlew -p ports/neoforge-26 bundle26
```

Copy `ports/neoforge-26/build/libs/particlefxlib-neoforge-26.x-0.1.5.jar`
to `mods/`. The build compiles the shared Java API and implementation against
all five releases, checks that their shared class files match, and bundles
three rendering adapters. Minecraft 26.4 snapshots are outside the declared
version range.

## Developing against the JAR

Add the release JAR to your mod project's `libs/` directory and declare it as
a compile and runtime dependency with Gradle.

```groovy
implementation files('libs/particlefxlib-neoforge-26.x-0.1.5.jar')
```

Declare `particlefxlib` as a required dependency in your NeoForge metadata.
The particle, motion, emitter, and style builders keep their names and options.
Networking uses Minecraft's `Identifier` in place of `ResourceLocation`.

Minecraft's 26.x rendering API submits translucent geometry to the world
renderer. Use `ParticleRenderEvent.submit` for camera-relative quads built
with `SoftSpellPaths` or `SoftOrbVolumes`. The callback runs during geometry
preparation. Read camera and effect inputs before queuing if they can change.

```java
@SubscribeEvent
public static void render(ParticleRenderEvent event) {
    Vec3 eye = event.camera().position();
    List<Vec3> points = trailPoints();
    event.submit(vertices ->
        SoftSpellPaths.surface(vertices, eye, points, 0.12f, 0x9CE5FF, 0.75f));
}
```

`CastingOrbMaterial.draw` takes a `SubmitNodeCollector` as its second argument.
Use your entity renderer's collector or `event.collector()` from a
`ParticleRenderEvent` handler. The new rendering path uses Minecraft's world
depth and translucent geometry ordering, including order-independent
transparency on 26.3.

The debug menu still opens with `/particlefx` or the optional key binding.
