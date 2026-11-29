# Particle artwork

ParticleFXLib uses one authored Minecraft-style appearance per material.

| Material | Artwork |
| --- | --- |
| Flowing Orb | A turquoise pearl with a broken current curling across its face |
| Glow | A warm lantern light with moving highlights and drifting flecks |
| Ring | A hollow loop with an inlaid highlight that travels around the band |
| Spark | A crooked, forked flash that breaks into smaller flickers |
| Mist | Translucent layers that roll over one another as the puff drifts |
| Quality Mote | A lit seed with a shell that turns edge-on and catches the light |

Heads and casting surfaces read one 16×16 frame per quad from a shared material
sheet. Stable particle seeds offset the animation phase. The spark flashes in
two-tick steps and mist rolls in ten-tick steps. The other materials use
five-tick steps. Orb wakes reuse the head material. Tracked projectile wakes use Sparks, and spell paths use Quality Motes. The artwork tiles by distance over the existing geometry. Effect authors can supply color, opacity, size and motion.

Cinder, Frost Flake, Glowspore and Rune Shard are individual native sprites. Each
uses its own 16×16 frames and motion. Try them in **/particlefx → Sprites**.

Legacy blur, sharpness and pixelization arguments are accepted for compatibility.
The particle renderer uses the authored artwork for every setting.

## Side-by-side preview

Use the parent workspace's isolated wrapper with `-PparticleShowcase=true`
and `-PparticleShowcaseScene=particle-art`. The scene captures
`particle-art-side-by-side.png` with the six materials on the left and the four
native sprites on the right. It also checks preview controls and expiry. Add
`-PparticleLibraryQa=true -PparticleLibraryQaScene=art-shaders` to validate both
native and casting shader formats in the same client.

Run `python3 tools/create-material-sheet.py` from the ParticleFXLib repository
to rebuild the authored sheet from its source frames.
