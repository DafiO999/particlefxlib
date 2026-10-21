# CurseForge release files

The **0.1.2** update is prepared locally. This workflow has not uploaded it.

| Field | Value / file |
| --- | --- |
| Project name | ParticleFXLib |
| Author | BuildWithoutReason |
| Summary | Copy the single sentence in `summary.txt` |
| Full description | Copy `description.md` into the Markdown editor |
| Logo | `icon.png` (the same PNG embedded in the mod) |
| License | MIT; full text in `../LICENSE` |
| Suggested category | API and Library |
| Game version | Minecraft 1.21.1 |
| Mod loader | NeoForge |
| Java | 21 |
| Main download | `../build/libs/particlefxlib-0.1.2.jar` |
| Sources download | `../build/libs/particlefxlib-0.1.2-sources.jar` |
| Examples download | `../build/distributions/particlefxlib-examples-0.1.2.zip` |
| Changelog | `release-notes.md` |

## Gallery

For this update, upload `04-colored-mist.png`, `05-sharpness-comparison.png` and
`06-sharpness-bloom.png` from `screenshots/`. These are 848 x 477 copies, within
the 850-pixel limit; the untouched 1280 x 720 captures are in
`screenshots/originals/`. All three use the same observatory, camera, lighting and
render settings. They contain effects only, with no menus, HUD or labels.
The earlier three images remain available as an optional gallery.

| File | Suggested image title | Caption |
| --- | --- | --- |
| `01-celestial-engine.png` | Celestial Engine | Three tilted orbital bands and spring-driven satellites, rendered above a Minecraft observatory. |
| `02-aurora-helix.png` | Aurora Helix | A triple helix of gradient lights with continuous ribbon trails. |
| `03-stellar-bloom.png` | Stellar Bloom | A timed core releases multicolor sparks and an expanding ring. |
| `04-colored-mist.png` | Colored mist, fog and fumes | Cyan clouds, flattened violet fog and rising warm mist, configured with the cloud builder. |
| `05-sharpness-comparison.png` | Same animation, three sharpness profiles | Left to right: Soft 0.5, Original 1, Sharp 3. Particle count, color, motion, size and seeds are identical. |
| `06-sharpness-bloom.png` | Soft mist and crisp sparks together | A single composition combines soft violet mist, teal beads, rings and sharp gold/pink sparks. |

The captions refer to genuine Minecraft captures. Only the upload copies are
resized; no shader pack, image compositing or generated background is used for
the screenshots. The icon is original artwork
created with the built-in image generation tool; the generation prompt is saved
in `icon-prompt.txt`.

The mod is a library. It has no dependency on Witchcraft and adds no items, world
generation or automatic spells by itself. Its required mod dependencies are
Minecraft and NeoForge. Declare it as a dependency on the pages of consuming mods,
not the other way around.

Do not upload the sources/example ZIP as the main mod file. No source/issue URL
has been invented; add those fields after choosing where to host the project.

## Build and reproduce

From `particlefxlib/`, use `./gradlew.bat curseForgeReleaseZip`. The `check`
task compiles the reusable examples and verifies the release metadata, icon and
license in the actual JAR. The main JAR includes callable examples and their Java
source; only the screenshot fixture and QA classes are excluded. A separate
consumer compilation checks that the main JAR is enough for API and example use.

For the new screenshots, launch through the parent's isolated WSL2/Xvfb wrapper
with `-PparticleShowcase=true -PparticleShowcaseScene=release`. This captures all
three photos and checks complete particle expiry. `release-manifest.json` records the final artifact hashes and
image dimensions after verification. The final upload kit is
`../build/distributions/particlefxlib-curseforge-0.1.2.zip`; its `files/`
folder contains the main JAR, sources JAR and examples ZIP. Original build outputs
also remain in the paths listed above.

The square original PNG and functional page copy follow CurseForge's
[submission guidance](https://support.curseforge.com/support/solutions/articles/9000199552-project-submission-guide-and-tips).

## Upload sequence

1. Open the ParticleFXLib project, or create it with the supplied summary, logo, description and MIT license if needed.
2. Add the three new effects-only screenshots and their captions.
3. Upload the main JAR, tag Minecraft 1.21.1 / NeoForge / Java 21, and use the release notes.
4. Optionally attach sources and examples as additional files.
5. Review the resulting page and file metadata before submitting it for moderation.
