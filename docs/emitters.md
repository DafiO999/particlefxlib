# Reusable emitters

Run emitter creation and controls from client-only code on Minecraft's client
thread. Individual particles and whole clouds can both repeat on ticks:

```java
var smoke = Particles.mist().color(0xA8A0BA).size(.35f).life(50)
    .velocity(0, .02, 0)
    .emitter().follow(entity).offset(0, 1, 0)
    .particlesPerSecond(6).start();
```

Control the saved handle later from your mod's lifecycle callbacks:

```java
smoke.pause();
smoke.resume();
smoke.stop(); // Also available as close(), for an owned cleanup handle.
```

`life(50)` controls each puff's lifetime. Emitter `duration(200)` ends emission
after 200 active ticks. Without a duration, emission lasts until stopped or its
target/world disappears. Stop is final; pause/resume preserve the remaining
duration. Existing particles continue moving and fading during a pause or after
stop. Neither operation affects other emitters or effects.

Particle options are copied when `emitter()` is called. Emitter options are
copied when `start()` is called. Reusing/editing either builder never changes an
existing handle or previously emitted particles. `start()` returns a stopped
handle when a client world/provider is unavailable or admission is full.

## Position and attachment

| Method | Meaning |
| --- | --- |
| `at(Vec3)` | Fixed world position |
| `at(BlockPos)` | Fixed block-center position |
| `follow(entity)` | Entity or projectile position; stops on death/removal/world change |
| `follow(blockEntity)` | Block-entity center; stops on replacement/removal/chunk unload |
| `follow(BlockPos)` | Block center; stops when the block type changes, becomes air, or its chunk unloads |
| `follow(Supplier<Vec3>)` | Position evaluated each tick; return null to stop |
| `offset(x, y, z)` | Offset in world-axis blocks, added to any source |

The source follows its target. Particles already emitted keep their own motion;
this produces a trailing plume instead of teleporting old particles.

## Options and limits

| Option | Default / range |
| --- | --- |
| `particlesPerSecond(rate)` | Individual-particle builder: 10 / 0–640 |
| `emissionsPerSecond(rate)` | Cloud builder: 1 / 0–640; one emission is one configured cloud |
| `duration(ticks)` | Until stopped / positive ticks; 20 ticks = one second |
| `forever()` | Restore the default unlimited emitting duration |
| `spread(radius)` | Starting-position jitter radius in blocks: 0 / 0–4 |
| `range(blocks)` | Source culling range: 32 / positive, at most 32 |
| `distanceScaling(enabled)` | True: full rate within half the range, falling to zero at the range |
| `owner(uuid)` | Current owner scope at start; null explicitly chooses unowned effects |

Use `isRunning()`, `isPaused()`, `isStopped()`, `ageTicks()` and
`emittedParticles()` to inspect a handle. Running describes its active state;
distance, settings or budgets can temporarily suppress actual emission.
`emittedParticles()` counts native submissions, not a guarantee of visible quads.

Cloud example:

```java
var fog = Particles.cloud().color(0x83CFC6).size(3).puffSize(.45f)
    .count(6).life(60).stretch(1, .2, 1).gravity(0)
    .emitter().at(position).emissionsPerSecond(2).duration(200).start();
```

All emitters share at most 64 handles, 32 new native submissions per tick, and
128 estimated live-particle reservations. The native 256-orb group remains the
final shared cap alongside other effects. Dense sources cannot permanently
starve later ones: the first recipient rotates each tick. Decreased halves the
emission rate; Minimal suppresses emission. Clouds are scaled once, rather than
halving both their rate and puff count.

Emission uses a bounded fractional clock. Pausing, culling or exhausting a
budget never accumulates a later catch-up burst. Game pause freezes emission;
distance/settings suppression still consumes a finite emitter's duration.

For verification, run the isolated showcase scene `emitters`. It checks handles,
attachments, budgets, curves and real multiplayer payload delivery, captures
`emitter-update.png`, then logs `EMITTER UPDATE QA PASS`.

The dedicated-server load check is
`./gradlew.bat runServerLoadQa -PparticleLibraryQa=true`. It uses a disposable
world, verifies common effect/curve registration and both payload codecs, and
stops itself after `DEDICATED NETWORK QA PASS`.
