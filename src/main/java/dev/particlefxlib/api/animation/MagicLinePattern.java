package dev.particlefxlib.api.animation;

/** Experimental magic-line presets, named exactly as in the debug menu. All use local style settings. */
public enum MagicLinePattern {
    /** The original seven-strand wavy current. */
    WAVY("magic_lines"),
    /** Five rounded light petals with flowing ribbons leaving the flower. */
    FLOWER_FLOW("flower_flow"),
    /** Three inclined rings with rotating gaps, light pulses and orbiting sparks. */
    SPINNING_RINGS("spinning_rings"),
    /** Flower, trailing current and counter-rotating rings together. */
    BLOOM_CURRENT("bloom_current"),
    /** A rising braid of luminous ribbons with two outer wisps. */
    REFERENCE_VORTEX("reference_vortex");

    private final String key;
    MagicLinePattern(String key) {this.key=key;}
    /** Translation key suffix used by the debug menu, e.g. {@code flower_flow}. */
    public String key() {return key;}
}
