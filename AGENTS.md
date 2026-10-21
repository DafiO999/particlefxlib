# Library API design

ParticleFXLib is for human mod authors. Apply these rules to future changes:

- Make common effects possible with short, readable calls and useful defaults.
  Prefer named builder methods and immutable `with...` edits over long positional
  argument lists. Keep advanced controls optional.
- Match author-facing names to the debug menu. If two controls are different
  scales for the same setting, provide the conversion in the API and explain
  that the last setter wins; do not make callers calculate it themselves.
- Document units, defaults, valid ranges, return values and client-thread
  requirements where authors encounter them, including IDE Javadocs. Validation
  errors should identify the setting and allowed values.
- Prefer local appearance changes. Clearly identify engine-wide settings because
  they also affect other mods using the library. Keep reusable definitions and
  styles immutable; editing builders must not change existing particles.
- Preserve existing public signatures and default visuals. Add compatible
  overloads or methods rather than forcing users to rewrite working code.
- Include short copyable examples, update the relevant option tables, and verify
  new public calls through the JAR-only consumer check. Rendering internals should
  not be required knowledge for normal use.

The parent project's Minecraft testing and isolation instructions still apply.
