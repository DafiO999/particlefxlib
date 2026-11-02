package dev.particlefxlib.api.animation;

/** Experimental magic-line presets, named exactly as in the debug menu. All use local style settings. */
public enum MagicLinePattern {
    /** The original seven-strand wavy current. */
    WAVY("magic_lines"),
    /** Five rounded light petals with flowing ribbons leaving the flower. */
    FLOWER_FLOW("flower_flow"),
    /** Three inclined rings with rotating gaps, light pulses and orbiting sparks. */
    SPINNING_RINGS("spinning_rings"),
    /** Reference-inspired flower, trailing current and counter-rotating rings together. */
    BLOOM_CURRENT("bloom_current"),
    /** A broad, fluid cyan vortex matching the reference's left loop and rising magical current. */
    REFERENCE_VORTEX("reference_vortex");

    private final String key;
    MagicLinePattern(String key) {this.key=key;}
    /** Translation key suffix used by the debug menu, e.g. {@code flower_flow}. */
    public String key() {return key;}
}
