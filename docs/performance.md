# Performance and appearance preservation

The optimization pass keeps particle counts, puff geometry, colors, growth,
fading, lifetimes, cubic interpolation, trails, blending and compositor layers.
It adds no quality reduction, replacement textures or new render passes.

Changes:

- Motion history uses a bounded primitive ring buffer instead of shifting vector
  references. Native particles and entity wakes record coordinates directly.
- Mist skips disabled wake preparation and the unused non-mist fade calculation.
- Cloud layout and drift avoid five temporary vectors per emitted puff, with
  exactly the same floating-point operations and results.
- Trail meshes stage coordinates in local primitive arrays and calculate each
  endpoint's alpha once. Calls remain independent and reentrant.
- Mist rotation and breathing run in the vertex shader, with flat parameters for
  the fragment shader. Transparent corners skip four density exponentials only
  where the original feather is exactly zero. Visible density math is unchanged.

## Measurements

Windows Java 21, median of seven warmed runs on 2026-10-21:

| Work | Original | Optimized |
| --- | ---: | ---: |
| History update plus interpolated head, CPU per particle tick | 56.9 ns | 28.3 ns |
| History update plus interpolated head, allocation per particle tick | 120 B | 40 B |
| Trail mesh construction, CPU per 60-vertex wake | 7,480 ns | 1,081 ns |
| Trail mesh construction, allocation per 60-vertex wake | 8,131 B | 1,520 B |

This is a focused microbenchmark, not a whole-game FPS measurement. Run
`.\gradlew.bat benchmarkMotion` to repeat it. Timings are diagnostic rather than
test assertions.

The trail measurement uses a vertex consumer that consumes every position,
color, UV and light value. It excludes driver draw time. It reduces measured
mesh-construction CPU by about 85% and allocation by about 81% in this workload.

On the isolated D3D12 AMD Radeon 780M test renderer, the mist GPU benchmark was
effectively unchanged: 0.55872 ms original versus 0.55892 ms optimized for 16
identical draws. The shader changes remove repeated arithmetic, but this result
does not establish a GPU frame-time improvement on that device.

The 0.1.4 emission pass shares direction, trigonometry and cube-root calculations
between each mist puff's position and drift. Per-emission scratch storage stays
local, so nested cloud calls cannot affect each other. Emitter reservations use
two fixed-size primitive arrays, compacting expired entries and summing live
submissions in one pass. Their 128-particle budget, expiry boundaries and rotating
emitter order are unchanged.

Windows Java 21, median of seven warmed runs on 2026-10-24:

| Work | Original | Optimized |
| --- | ---: | ---: |
| Cloud layout plus drift, CPU per puff (12-puff cloud) | 47.7 ns | 33.2 ns |
| Cloud layout plus drift, allocation per puff after JIT warmup | 0 B | 0 B |
| Reservation bookkeeping, CPU per busy emitter tick | 400.7 ns | 163.5 ns |
| Reservation bookkeeping, allocation per busy emitter tick | 874.3 B | 0 B |

Run `.\gradlew.bat benchmarkEmission` to repeat this comparison. It excludes
native particle creation and GPU rendering; the CPU savings do not establish a
whole-game FPS improvement. The cloud benchmark's temporary vectors are already
eliminated by the JIT in both paths, so its measured gain is arithmetic work.

## Verification

The motion tests compare the original and optimized implementations exactly
across five history capacities, ring wraps, stops, reversals, tick gaps and
teleports. Cloud tests compare layout and drift exactly across sizes, counts,
phases and motion profiles.

Emission regression tests compare all six placement/drift components bit for bit
for 76,032 puff samples, including zero radius, signed zero, flattened/stretched
clouds, all puff counts and extreme finite phases. A 20,000-tick reference trace
checks mixed reservation lifetimes, partially emitted clouds, budget exhaustion,
clock changes and world resets. The isolated `emitters` showcase exercises native
clouds, lifetime curves, attachments, pause/resume, distance/settings suppression,
shared limits, world cleanup and actual multiplayer playback/cancellation.

Use the parent's isolated WSL2/Xvfb wrapper for native checks:

```powershell
..\tools\minecraft-qa.ps1 close
..\tools\minecraft-qa.ps1 launch -ArgumentList @('runClient','-p','particlefxlib','-PparticleLibraryQa=true','-PparticleLibraryQaScene=optimization')
```

This checks configured cloud behavior and compares frozen reference shaders
against production shaders in the same GPU/framebuffer. The 24 image pairs cover
native and casting surfaces, all five materials, three local sharpness values,
three engine sharpness values and four shader times. The test renderer produced
pixel-identical results (maximum channel difference zero). Inspect
`particle-optimization-comparison.png` and `particle-mist-options.png` in the
Linux mirror's screenshots directory.

The packed trail comparison can run headlessly, without creating Minecraft or a
GL context:

```powershell
.\gradlew.bat test -PparticleLibraryQa=true --tests dev.particlefxlib.qa.TrailGeometryHeadlessTest
```

It compares 1,620 meshes against frozen original code, using Minecraft's actual
vertex format and native buffers. Positions, UVs, colors and light metadata were
byte-identical across curves, vertical/eye-aligned paths, stationary history,
reversals, three lengths/tapers/sharpness modes and four partial ticks.

Alternatively, use `-PparticleLibraryQaScene=trail-optimization` in the isolated
wrapper for those comparisons alongside the material gallery and lifecycle
checks. Inspect `particle-library-gallery.png`. Frozen reference code, reference
shaders and capture classes are excluded from normal mod JARs. Build releases
without `-PparticleLibraryQa=true`.
