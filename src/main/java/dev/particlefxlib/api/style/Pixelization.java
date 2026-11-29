package dev.particlefxlib.api.style;

/**
 * Legacy grid-size values retained for source and binary compatibility.
 * Authored particle materials use their fixed 16-texel grid.
 */
public final class Pixelization {
    /** Original smooth rendering; no material grid. */
    public static final float SMOOTH=0;
    /** Fine grid, approximately 32 texels across each particle material. */
    public static final float FINE=.5f;
    /** Minecraft-like grid, approximately 16 texels across each particle material. */
    public static final float MINECRAFT=1;
    /** Coarse grid, approximately 8 texels across each particle material. */
    public static final float COARSE=2;
    /** Largest pixels, approximately 4 texels across each particle material. */
    public static final float VERY_COARSE=4;

    private Pixelization() {}
}
