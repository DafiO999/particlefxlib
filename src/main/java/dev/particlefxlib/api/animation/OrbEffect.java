package dev.particlefxlib.api.animation;

import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.ParticleAppearance;
import dev.particlefxlib.api.style.LifetimeCurves;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Immutable timed layers, physical tuning, trail emitters and sound cues. */
public record OrbEffect(OrbTimeline timeline, List<Layer> layers, Trail trail, List<Sound> sounds) {
    private static final List<String> PHASES = List.of("gather", "orbit", "flight", "collapse", "burst");

    public enum Role { CORE, HALO, RING, SATELLITE, CHARGE, SPARK, SHOCKWAVE }

    public record Layer(String phase, Role role, int count, int color, float size, double radius, double tilt,
                        double spin, double spinAcceleration, double stiffness, double damping, double drag,
                        double outwardAcceleration, int life, OrbStyle style, LifetimeCurves curves) {
        public Layer {
            Objects.requireNonNull(curves,"curves");
            if (phase == null || role == null || style == null || count < 1 || count > 128 || size <= 0
                    || radius < 0 || stiffness < 0 || damping < 0 || drag < 0 || outwardAcceleration < 0
                    || life < 1 || life > 1200
                    || !Double.isFinite(size + radius + tilt + spin + spinAcceleration + stiffness
                        + damping + drag + outwardAcceleration)) {
                throw new IllegalArgumentException("Invalid orb layer");
            }
        }

        /** Previous style-aware constructor retains the original lifetime appearance. */
        public Layer(String phase,Role role,int count,int color,float size,double radius,double tilt,double spin,
                     double spinAcceleration,double stiffness,double damping,double drag,double outwardAcceleration,int life,OrbStyle style) {
            this(phase,role,count,color,size,radius,tilt,spin,spinAcceleration,stiffness,damping,drag,outwardAcceleration,life,style,LifetimeCurves.DEFAULT);
        }

        /** Original constructor retained for existing consumers. */
        public Layer(String phase, Role role, int count, int color, float size, double radius, double tilt,
                     double spin, double spinAcceleration, double stiffness, double damping, double drag,
                     double outwardAcceleration, int life) {
            this(phase, role, count, color, size, radius, tilt, spin, spinAcceleration, stiffness, damping,
                drag, outwardAcceleration, life, OrbStyle.DEFAULT);
        }

        public static LayerBuilder of(Role role, int count) { return new LayerBuilder(role, count); }

        public LayerBuilder toBuilder() {
            return of(role, count).at(phase).color(color).size(size).radius(radius).tilt(tilt)
                .spin(spin, spinAcceleration).spring(stiffness, damping).burst(outwardAcceleration, drag)
                .life(life).style(style).curves(curves);
        }
    }

    public static final class LayerBuilder {
        private final Role role;
        private final int count;
        private String phase = "gather";
        private int color = 0xFFF0DE, life = 1200;
        private float size = .1f;
        private double radius = 1, tilt = .5, spin = .06, spinAcceleration = .001;
        private double stiffness = .13, damping = .5, drag = .026, outwardAcceleration = .017;
        private OrbStyle style = OrbStyle.DEFAULT;
        private LifetimeCurves curves=LifetimeCurves.DEFAULT;

        private LayerBuilder(Role role, int count) { this.role = role; this.count = count; }
        public LayerBuilder at(String phase) { this.phase = phase; return this; }
        public LayerBuilder color(int rgb) { color = rgb; return this; }
        public LayerBuilder size(float value) { size = value; return this; }
        public LayerBuilder radius(double value) { radius = value; return this; }
        public LayerBuilder tilt(double value) { tilt = value; return this; }
        public LayerBuilder spin(double speed, double acceleration) { spin = speed; spinAcceleration = acceleration; return this; }
        public LayerBuilder spring(double stiffness, double damping) { this.stiffness = stiffness; this.damping = damping; return this; }
        public LayerBuilder burst(double acceleration, double drag) { outwardAcceleration = acceleration; this.drag = drag; return this; }
        public LayerBuilder life(int ticks) { life = ticks; return this; }
        public LayerBuilder style(OrbStyle style) { this.style = Objects.requireNonNull(style); return this; }
        public LayerBuilder curves(LifetimeCurves curves) {this.curves=Objects.requireNonNull(curves);return this;}

        public Layer build() {
            return new Layer(phase, role, count, color, size, radius, tilt, spin, spinAcceleration,
                stiffness, damping, drag, outwardAcceleration, life, style, curves);
        }
    }

    /** Optional emitted particles, separate from each orb's continuous ribbon. */
    public record Trail(Role source, int cadence, int count, int life, float size, int color, OrbStyle style, LifetimeCurves curves) {
        public Trail {
            Objects.requireNonNull(curves,"curves");
            if (source == null || style == null || cadence < 1 || count < 1 || count > 8
                    || life < 1 || size <= 0 || !Float.isFinite(size)) {
                throw new IllegalArgumentException("Invalid trail");
            }
        }

        public Trail(Role source,int cadence,int count,int life,float size,int color,OrbStyle style) {
            this(source,cadence,count,life,size,color,style,LifetimeCurves.DEFAULT);
        }

        public Trail(Role source, int cadence, int count, int life, float size, int color) {
            this(source, cadence, count, life, size, color, OrbStyle.DEFAULT);
        }
    }

    public record Sound(String phase, int offset, String id, float volume, float pitch) {
        public Sound {
            if (phase == null || id == null || offset < 0 || volume < 0 || pitch <= 0
                    || !Float.isFinite(volume + pitch)) {
                throw new IllegalArgumentException("Invalid sound cue");
            }
        }
    }

    public OrbEffect {
        Objects.requireNonNull(timeline, "timeline");
        layers = List.copyOf(layers);
        sounds = List.copyOf(sounds);
        int cursor = 0;
        for (String name : PHASES) {
            var phase = timeline.phase(name);
            if (phase.start() < cursor || name.equals("gather") && phase.start() != 0) {
                throw new IllegalArgumentException("Orb phases must progress from gather to burst");
            }
            cursor = phase.end();
        }
        if (layers.isEmpty() || layers.size() > 16) throw new IllegalArgumentException("Invalid layer count");
        for (var layer : layers) timeline.phase(layer.phase());
        for (var sound : sounds) {
            if (timeline.phase(sound.phase()).start() + sound.offset() >= timeline.duration()) {
                throw new IllegalArgumentException("Sound outside timeline");
            }
        }
    }

    public int initialParticles(int stride) {
        if (stride < 1) throw new IllegalArgumentException("Invalid density");
        return layers.stream().filter(layer -> timeline.phase(layer.phase()).start() == 0)
            .mapToInt(layer -> (layer.count() + stride - 1) / stride).sum();
    }

    public static Builder builder() { return builder(OrbTimeline.standard()); }
    public static Builder builder(OrbTimeline timeline) { return new Builder(timeline); }

    public Builder toBuilder() {
        var builder = builder(timeline).trail(trail);
        layers.forEach(builder::layer);
        sounds.forEach(builder::sound);
        return builder;
    }

    public OrbEffect withColor(int rgb) {
        var recolored = layers.stream().map(layer -> layer.toBuilder().color(rgb).build()).toList();
        var tail = trail == null ? null : new Trail(trail.source(), trail.cadence(), trail.count(),
            trail.life(), trail.size(), rgb, trail.style(), trail.curves());
        return new OrbEffect(timeline, recolored, tail, sounds);
    }

    /** Copies appearance at sharpness 0.25 to 4 (1 is original); preserves motion, lifetime and sounds. */
    public OrbEffect withSharpness(float sharpness) {
        var restyled = layers.stream()
            .map(layer -> layer.toBuilder().style(layer.style().withSharpness(sharpness)).build()).toList();
        var tail = trail == null ? null : new Trail(trail.source(), trail.cadence(), trail.count(),
            trail.life(), trail.size(), trail.color(), trail.style().withSharpness(sharpness), trail.curves());
        return new OrbEffect(timeline, restyled, tail, sounds);
    }

    /** Copies appearance at blur 0.25 to 4; 1 is original, larger is softer. Same scale as the menu. */
    public OrbEffect withBlur(float blur) {return withSharpness(1/ParticleAppearance.checkedBlur(blur));}

    /** Copies only the material grid (0 to 4, or named Pixelization values); preserves motion, timing and sounds. */
    public OrbEffect withPixelization(float value) {
        var restyled=layers.stream().map(layer -> layer.toBuilder().style(layer.style().withPixelization(value)).build()).toList();
        var tail=trail==null ? null : new Trail(trail.source(),trail.cadence(),trail.count(),trail.life(),trail.size(),trail.color(),trail.style().withPixelization(value),trail.curves());
        return new OrbEffect(timeline,restyled,tail,sounds);
    }

    /** Copies lifetime curves to all layers and emitted tail particles; timing and motion are unchanged. */
    public OrbEffect withCurves(LifetimeCurves curves) {
        Objects.requireNonNull(curves,"curves");
        var restyled=layers.stream().map(layer->layer.toBuilder().curves(curves).build()).toList();
        var tail=trail==null ? null : new Trail(trail.source(),trail.cadence(),trail.count(),trail.life(),trail.size(),trail.color(),trail.style(),curves);
        return new OrbEffect(timeline,restyled,tail,sounds);
    }

    public static final class Builder {
        private final OrbTimeline timeline;
        private final List<Layer> layers = new ArrayList<>();
        private final List<Sound> sounds = new ArrayList<>();
        private Trail trail;

        private Builder(OrbTimeline timeline) { this.timeline = Objects.requireNonNull(timeline); }
        public Builder layer(Layer layer) { layers.add(Objects.requireNonNull(layer)); return this; }
        public Builder trail(Trail trail) { this.trail = trail; return this; }
        public Builder sound(Sound sound) { sounds.add(Objects.requireNonNull(sound)); return this; }
        public Builder withoutSounds() { sounds.clear(); return this; }
        public OrbEffect build() { return new OrbEffect(timeline, layers, trail, sounds); }
    }
}
