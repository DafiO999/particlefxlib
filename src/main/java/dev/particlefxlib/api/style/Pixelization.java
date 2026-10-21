package dev.particlefxlib.api.style;

/**
 * Readable values for pixelization(float) and withPixelization(float).
 * Intermediate strengths from 0 to 4 are also supported. Safe on either logical side.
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
