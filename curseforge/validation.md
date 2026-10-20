# Release verification — 2026-10-19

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
