# CurseForge release files

Version **0.1.3** is prepared locally. It has not been uploaded by this workflow.

| Field | Value / file |
| --- | --- |
| Project | ParticleFXLib |
| Author / license | BuildWithoutReason / MIT |
| Category | API and Library |
| Game / loader | Minecraft 1.21.1 / NeoForge 21.1.256+ |
| Java | 21 |
| Main download | `files/particlefxlib-0.1.3.jar` |
| Optional sources | `files/particlefxlib-0.1.3-sources.jar` |
| Optional examples | `files/particlefxlib-examples-0.1.3.zip` |
| Changelog | `release-notes.md` |
| New screenshot | `screenshots/07-pixelization.png` |
| Complete upload kit | `../build/distributions/particlefxlib-curseforge-0.1.3.zip` |

## Screenshot

Upload **07-pixelization.png**, an **848 x 477** PNG within the 850-pixel limit.
The untouched **1280 x 720** original is in `screenshots/originals/`.

Suggested title: **Pixelization: smooth to coarse**.

Caption: **Left to right: smooth, fine, Minecraft-like and coarse pixelization.
Rows show flowing orbs, glows, rings, sparks and mist, with matching colors,
sizes and material seeds.**

This is one native Minecraft photograph in the same observatory, camera and
lighting as the previous release. It contains effects and the environment only:
no HUD, menus, labels, shader pack or composited effects. The upload copy is only
resized. Earlier gallery photos and the existing animated banner are retained
for the description page; this update features just the one new screenshot.

## Upload

1. Use the existing ParticleFXLib project. Page copy is in `description.md`,
   summary in `summary.txt`, and the shared mod/page icon in `icon.png`.
2. Add the new screenshot and caption.
3. Upload the **main JAR** as a Release for Minecraft 1.21.1 / NeoForge, using
   `release-notes.md` as the changelog.
4. Optionally attach the sources JAR and examples ZIP as additional files.

The library has no Witchcraft dependency and adds no automatic gameplay.
Minecraft and NeoForge are its required mod dependencies. Consuming mods should
declare `particlefxlib` as their dependency. Keep sources/examples separate from
the main mod download.

## Reproduce

From `particlefxlib/`, run `./gradlew.bat curseForgeReleaseZip`. This builds and
checks the binary/source artifacts, compiles a consumer against only the binary
JAR, and records hashes and image dimensions in `release-manifest.json`.
The kit contains only this version's main/source/example artifacts.

Capture the new photo through the parent's isolated WSL2/Xvfb wrapper using
`-PparticleShowcase=true -PparticleShowcaseScene=release-pixelization`. The fixture
captures `07-pixelization.png`, checks particle counts, complete expiry, unchanged
global appearance and the absence of UI, then logs `PIXELIZATION RELEASE PASS`.
