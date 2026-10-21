# ParticleFXLib 0.1.3 release verification — 2026-10-21

- Main download: `files/particlefxlib-0.1.3.jar`, Minecraft 1.21.1, NeoForge
  21.1.256+, Java 21. Sources and examples are separate optional downloads.
- The full parent/library build passed: **182 tests**, zero failures/errors.
  The external binary-JAR consumer compiles, including blur aliases, named pixel
  presets, particle/cloud builders, immutable styles/effects and callable examples.
- Release checks verify version, author, MIT license, icon, bundled examples and
  guides. The main JAR excludes QA/capture classes and reference shaders, and
  remains independent of Witchcraft. The integration dependency check follows
  the selected library version instead of a fixed old release.
- Both version properties use 0.1.3; the consuming project's metadata requires
  `[0.1.3,0.2)`. Installation and developer examples reference the new version.
- One fresh native screenshot, `07-pixelization.png`, uses the previous release's
  observatory, camera, lighting and render settings. Four columns compare
  smooth / fine / Minecraft-like / coarse pixelization (0 / .5 / 1 / 2), with
  flowing/glow/ring/spark/mist rows. Colors, sizes and material seeds match.
- The screenshot contains effects and environment only: no HUD, menu, world
  labels, shader pack, generated scenery or composited effects. The final upload
  image was displayed and inspected with an image viewing tool.
- The upload PNG is **848 x 477**, within the 850-pixel limit. The untouched
  **1280 x 720** original is in `screenshots/originals/`; its SHA-256 matches the
  native capture. The upload copy was only resized.
- The isolated WSL2/Xvfb fixture passed its 20-particle count, reusable-builder
  snapshot, full expiry, unchanged engine appearance, image size and UI checks,
  then exited successfully. Log: parent
  `.minecraft-qa/particlefxlib-release-0.1.3-native.log`.
- The managed client was closed. No Windows game window or host input was used.
- The upload kit features only this one new screenshot. Older gallery photos
  and the existing 840 x 160 looping banner are retained as description-page
  assets; the banner remains below 2 MB. The kit includes only the current
  version's main/source/example artifacts.
- `release-manifest.json` records versions, upload metadata, SHA-256 hashes,
  sizes and image dimensions. These files are prepared locally; this workflow
  has not uploaded or published the release.
