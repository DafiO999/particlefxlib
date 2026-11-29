# ParticleFXLib release files

The **0.1.5** release has two NeoForge runtime JARs. Use the file that matches
the Minecraft version.

| Minecraft | Java | File |
| --- | --- | --- |
| 1.21.1 | 21 | `particlefxlib-0.1.5.jar` |
| 26.1, 26.1.1, 26.1.2, 26.2, 26.3 | 25 | `particlefxlib-neoforge-26.x-0.1.5.jar` |

Use [release-notes.md](release-notes.md) as the changelog and
[description.md](description.md) for project copy. The mod ID is
`particlefxlib`. Both builds use the same MIT license. The 1.21.1 sources JAR
and examples ZIP are optional developer downloads.

## Local build

From the ParticleFXLib checkout, run `./gradlew -p ports/neoforge-26 bundle26`
with Java 25 first. Then run `./gradlew curseForgeReleaseZip` with Java 21.
The second command builds and verifies the 1.21.1 JAR, runs the JAR-only
consumer check, and stages both runtime JARs and the optional downloads in
`curseforge/files/`. The upload kit is
`build/distributions/particlefxlib-curseforge-0.1.5.zip` and includes
`release-manifest.json` with SHA-256 checksums.
See the [NeoForge version pins](../ports/neoforge-26/README.md) for the 26.x bundle.

The [sprite motion clip](../docs/media/particle-sprite-motion.gif) and
[attack reel](../docs/media/particle-sprite-attacks.gif) use the new artwork
and are separate media assets.
