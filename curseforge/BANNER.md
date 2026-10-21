# Animated description banner

`media/showcase-banner.gif` is an 840 x 160, eight-second, endlessly looping GIF
at 20 fps. Three landscape panels animate the original gallery screenshots:
Celestial Engine, Aurora Helix and Stellar Bloom. Their original observatory
camera keeps the arch, pillars, floor and pool in view. Complete native scenes
are sampled onto the shared eight-second timeline with staggered restarts.
There are no captions.
Its width stays below CurseForge's 850-pixel limit.
Lossless GIF frame optimization keeps it below 2,000,000 bytes without changing
its resolution, colors, frame rate or eight-second loop. The encoder and release
packaging both enforce this size limit.

The banner slot is directly below the title in `description.md`. When posting
that description, replace its relative image path with the hosted GIF URL.
The asset is also included in the CurseForge release package and checksum manifest.

To reproduce, launch the `banner` scene through the parent's isolated wrapper:

```powershell
..\tools\minecraft-qa.ps1 start
..\tools\minecraft-qa.ps1 launch -ArgumentList @('runClient','-p','particlefxlib','-PparticleShowcase=true','-PparticleShowcaseScene=banner')
```

After `CURSEFORGE BANNER CAPTURE PASS`, use the bundled Python/Pillow runtime:

```text
python tools/create-curseforge-banner.py <mirror>/particlefxlib/run/screenshots curseforge/media/showcase-banner.gif --qa-directory build/previews/banner
```

The encoder checks frame motion, all decoded GIF frames, duration, infinite
repeat and the loop boundary. Its report and four-frame review sheet are written
under `build/previews/banner`. The screenshots are cropped, resized and arranged;
the actual particle effects and observatory come from the game renderer.
