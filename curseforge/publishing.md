# CurseForge release files

Everything here is prepared locally; the project has not been submitted or published.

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
| Main download | `../build/libs/particlefxlib-0.1.0.jar` |
| Sources download | `../build/libs/particlefxlib-0.1.0-sources.jar` |
| Examples download | `../build/distributions/particlefxlib-examples-0.1.0.zip` |
| Changelog | `release-notes.md` |

## Gallery

Upload the original PNGs in `screenshots/`; the page copy describes these example
animations as demonstrations rather than automatic survival content.

| File | Suggested image title | Caption |
| --- | --- | --- |
| `01-celestial-engine.png` | Celestial Engine | Three tilted orbital bands and spring-driven satellites, rendered above a Minecraft observatory. |
| `02-aurora-helix.png` | Aurora Helix | A triple helix of gradient lights with continuous ribbon trails. |
| `03-stellar-bloom.png` | Stellar Bloom | A timed core releases multicolor sparks and an expanding ring. |

The captions refer to genuine Minecraft captures. No shader pack, image compositing,
or generated background is used for the screenshots. The icon is original artwork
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

For screenshots, follow `../examples/README.md` through the parent's isolated
WSL2/Xvfb wrapper. `release-manifest.json` records the final artifact hashes and
image dimensions after verification. The final upload kit is
`../build/distributions/particlefxlib-curseforge-0.1.0.zip`; its `files/`
folder contains the main JAR, sources JAR and examples ZIP. Original build outputs
also remain in the paths listed above.

The square original PNG and functional page copy follow CurseForge's
[submission guidance](https://support.curseforge.com/support/solutions/articles/9000199552-project-submission-guide-and-tips).

## Upload sequence

1. Create the project with the summary, logo, page description and MIT license.
2. Add the three native screenshots and their captions.
3. Upload the main JAR, tag Minecraft 1.21.1 / NeoForge / Java 21, and use the release notes.
4. Optionally attach sources and examples as additional files.
5. Review the resulting page and file metadata before submitting it for moderation.
