# ParticleFXLib 0.1.2 release verification — 2026-10-21

- Main mod: `files/particlefxlib-0.1.2.jar`, Minecraft 1.21.1, NeoForge, Java 21.
- The parent build and standalone library checks passed: **174 tests** across
  both projects, with zero failures/errors. The binary-JAR consumer compiles,
  and release checks exclude QA classes and frozen reference shaders.
- Both project version properties use 0.1.2. The consuming Witchcraft mod now
  requires `[0.1.2,0.2)` so it cannot load the new APIs against an older JAR.
- Three fresh native captures use the existing observatory, original camera and
  lighting. The scene contains only the effects and environment: no HUD, menus,
  labels, shader pack, generated scenery or composited effects.
- `04-colored-mist.png`: 50 native puffs demonstrate cyan cloud volume, flattened
  violet fog and rising warm fumes, using the public cloud builder.
- `05-sharpness-comparison.png`: 144 native particles show the same orbital
  animation with Soft 0.5, Original 1 and Sharp 3, from left to right.
- `06-sharpness-bloom.png`: 65 native particles mix soft mist, crisp sparks,
  rings and beads with an animated sharpness profile.
- All three final photos were displayed and inspected together once. Upload
  copies are **848 x 477**, below the 850-pixel limit. Untouched **1280 x 720**
  originals are included in `screenshots/originals/`.
- The native capture fixture verified exact particle counts, complete expiry,
  unchanged engine sharpness and UI-free captures, then exited successfully.
  Its log is in the parent's `.minecraft-qa/particlefxlib-release-0.1.2-native.log`.
- The managed capture client was closed. No Windows Minecraft window or host
  input was used. The existing 840 x 160 banner remains below 2 MB.
- The upload kit contains only the 0.1.2 main/source/example artifacts. Earlier
  generated versions are excluded from the kit and current manifest.
- `release-manifest.json` records version, upload metadata, SHA-256 hashes, sizes
  and image dimensions. The update is prepared locally and has not been uploaded
  by this workflow.

## Earlier release verification — 2026-10-19

ParticleFXLib identity: mod ID `particlefxlib`, API namespace `dev.particlefxlib.api`,
artifact `particlefxlib-0.1.0.jar`. After renaming, the clean two-mod build, JAR-only
consumer compile and release checks passed. Witchcraft's isolated particle-flow
QA passed with the renamed library and shaders; its final animation capture was
displayed and inspected. Local evidence: parent `.minecraft-qa/particlefxlib-rename-*.log`
and `.minecraft-qa/screenshots/particlefxlib-rename.png`.

- Windows standalone library build and parent Witchcraft integration build passed.
- All 131 unit tests passed across the two projects.
- Example animations compile with the library; `compileShowcaseJava` compiles the
  separate screenshot fixture. No reverse dependency on Witchcraft is introduced.
- `verifyRelease` checks the built JAR for author BuildWithoutReason, MIT license,
  an exactly two-sentence description and an identical CurseForge/mod PNG icon.
  The JAR contains the license text, callable example classes, their readable Java
  source and usage guide. It excludes screenshot fixture and QA classes.
- `compileJarConsumerJava` compiles a separate consumer using only the main library
  JAR plus the normal NeoForge compile dependencies, without a library sources JAR
  or library class output directories.
- Source and examples downloads preserve Celestial Engine, Aurora Helix,
  Stellar Bloom and the screenshot fixture source.
- Standalone Minecraft ran only on the project's isolated WSL2/Xvfb display.
  The gallery captured 104 native particles in Celestial Engine, 128 in Aurora
  Helix, and 144 in the final Stellar Bloom. Its native rendering and finite
  lifecycle assertions passed. The final three screenshots were displayed and
  inspected with an image viewing tool.
- Stellar Bloom was recaptured once after replacing pearl-white animated release
  particles with a color-preserving builder emitter. Other scenes were not rerun.
- Final screenshots are unedited 1280×720 Minecraft captures without a shader pack,
  HUD, external overlays or generated scenery. The icon was created separately
  with built-in image generation; its exact prompt is in `icon-prompt.txt`.
- The managed client was closed after capture. No Windows Minecraft window or host
  input automation was used.

Local run logs: parent `.minecraft-qa/particle-release-showcase.log`,
`.minecraft-qa/particle-release-bloom.log` and `build/particle-release-integration.log`.
The final `release-manifest.json` records artifact SHA-256 hashes, sizes and image
dimensions. These materials are prepared locally and have not been uploaded.
