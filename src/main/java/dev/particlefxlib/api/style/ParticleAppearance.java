package dev.particlefxlib.api.style;

/**
 * Client-thread appearance controls. Engine-wide setters affect other mods using this library;
 * prefer local builder/style options or opt-in owner scopes for attributed multiplayer effects.
 */
public final class ParticleAppearance {
    public static final float MIN_SHARPNESS=.25f, MAX_SHARPNESS=4;
    public static final float MIN_BLUR=1/MAX_SHARPNESS, MAX_BLUR=1/MIN_SHARPNESS;
    public static final float MIN_PIXELIZATION=0, MAX_PIXELIZATION=4;
    private static volatile float sharpness = 1;
    private static volatile float pixelization;
    private static final java.util.Map<java.util.UUID, Profile> OWNERS = new java.util.HashMap<>();
    private static java.util.UUID owner;

    /** Immutable owner appearance: blur 0.25–4 (default 1), pixelization 0–4 (default 0). */
    public record Profile(float blur, float pixelization) {
        public Profile { checkedBlur(blur); checkedPixelization(pixelization); }
    }
    private static final Profile DEFAULT_PROFILE=new Profile(1,0);
    /** Client thread only. Updates existing and future effects explicitly attributed to this owner. */
    public static void setOwner(java.util.UUID owner, Profile profile) { OWNERS.put(java.util.Objects.requireNonNull(owner),java.util.Objects.requireNonNull(profile)); }
    /** Current profile for an attributed owner, or the default (1, 0). Client thread only. */
    public static Profile profile(java.util.UUID owner) { return OWNERS.getOrDefault(owner,DEFAULT_PROFILE); }
    /** Client thread only. Clear this registry when disconnecting from a server. */
    public static void clearOwners() { OWNERS.clear(); owner=null; }
    /** Current attribution, or null for unowned world effects. Client thread only. */
    public static java.util.UUID owner() { return owner; }
    /**
     * Attribute particles created and meshes drawn within this scope. Nested scopes restore their
     * caller on close. Use try-with-resources on the client thread; null selects unowned effects.
     * Other mods and effects outside the scope keep their original appearance.
     */
    public static Scope forOwner(java.util.UUID id) { var scope=new Scope(owner); owner=id; return scope; }
    public static final class Scope implements AutoCloseable {
        private final java.util.UUID previous;
        private Scope(java.util.UUID previous){this.previous=previous;}
        @Override public void close(){owner=previous;}
    }
    /** Resolved local sharpness, including the current owner. Engine-wide adjustment is separate. */
    public static float localSharpness(float value){var p=OWNERS.get(owner);return p==null?value:Math.clamp(value/p.blur(),MIN_SHARPNESS,MAX_SHARPNESS);}
    /** Resolved local pixelization; the owner's minimum applies across all their materials. */
    public static float localPixelization(float value){var p=OWNERS.get(owner);return p==null?value:Math.max(value,p.pixelization());}

    /** 0 is smooth, .5 is fine, 1 is a 16-texel grid, 2 is coarse; maximum 4. */
    public static float pixelization() {return pixelization;}
    /**
     * Live minimum for all materials, from 0 to 4. The stronger local/global value wins.
     * Use {@link Pixelization} for named values; 0 removes the global override.
     */
    public static void setPixelization(float value) {pixelization=checkedPixelization(value);}
    public static float checkedPixelization(float value) {
        if(!Float.isFinite(value) || value<MIN_PIXELIZATION || value>MAX_PIXELIZATION)
            throw new IllegalArgumentException("Pixelization must be between 0 and 4 (0 keeps the smooth look)");
        return value;
    }

    /** 1 preserves the original profiles, below 1 softens, above 1 sharpens. */
    public static float sharpness() { return sharpness; }

    /** 1 is original, below 1 is sharper, above 1 is softer. Reciprocal of sharpness. */
    public static float blur() {return 1/sharpness;}

    /**
     * Sets the same engine control as setSharpness, using the menu's blur scale (0.25 to 4).
     * This is an alternative name/scale, not a second filter; the last setter wins.
     */
    public static void setBlur(float blur) {setSharpness(1/checkedBlur(blur));}

    /** Shared blur validation. Rejects out-of-range and non-finite values with the allowed range. */
    public static float checkedBlur(float blur) {
        if(!Float.isFinite(blur) || blur<MIN_BLUR || blur>MAX_BLUR)
            throw new IllegalArgumentException("Blur must be between 0.25 and 4 (1 keeps the original look)");
        return blur;
    }

    /** Multiplies all local style sharpness values, including existing particles and spell paths. */
    public static void setSharpness(float value) { sharpness = checkedSharpness(value); }

    /** Shared validation for engine, particle, effect and trail settings. */
    public static float checkedSharpness(float value) {
        if (!Float.isFinite(value) || value < MIN_SHARPNESS || value > MAX_SHARPNESS) {
            throw new IllegalArgumentException("Sharpness must be between 0.25 and 4 (1 keeps the original look)");
        }
        return value;
    }

    private ParticleAppearance() {}
}
