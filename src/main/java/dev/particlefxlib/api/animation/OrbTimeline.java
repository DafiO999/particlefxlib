package dev.particlefxlib.api.animation;

import java.util.ArrayList;
import java.util.List;

/** Named phases let emitters, curves and sounds share one editable clock. */
public final class OrbTimeline {
    public enum Ease {
        LINEAR, SMOOTH, IN_CUBIC, OUT_CUBIC, IN_OUT_CUBIC;
        public double apply(double t) {
            t=Math.clamp(t,0,1);
            return switch(this) { case LINEAR -> t; case SMOOTH -> t*t*(3-2*t); case IN_CUBIC -> t*t*t;
                case OUT_CUBIC -> 1-Math.pow(1-t,3); case IN_OUT_CUBIC -> t<.5 ? 4*t*t*t : 1-Math.pow(-2*t+2,3)/2; };
        }
    }
    public record Phase(String name,int start,int duration,Ease ease) { public int end() { return start+duration; } }
    private final List<Phase> phases;
    private final java.util.Map<String,Phase> names;
    private OrbTimeline(List<Phase> phases) {
        this.phases=List.copyOf(phases);names=phases.stream().collect(java.util.stream.Collectors.toUnmodifiableMap(Phase::name,p -> p));
    }
    public List<Phase> phases() { return phases; }
    public int duration() { return phases.getLast().end(); }
    public Phase phase(String name) { var phase=names.get(name);if(phase==null)throw new IllegalArgumentException("Unknown phase: "+name);return phase; }
    public double progress(String name,double tick) { var p=phase(name);return Math.clamp((tick-p.start)/p.duration,0,1); }
    public double eased(String name,double tick) { return phase(name).ease.apply(progress(name,tick)); }
    public static Builder builder() { return new Builder(); }
    public static OrbTimeline standard() { return standard(20, 20, 20, 10, 30); }
    public static OrbTimeline standard(int gather, int orbit, int flight, int collapse, int burst) {
        return builder().phase("gather", gather, Ease.IN_CUBIC).phase("orbit", orbit, Ease.SMOOTH)
            .phase("flight", flight, Ease.IN_OUT_CUBIC).phase("collapse", collapse, Ease.IN_CUBIC)
            .phase("burst", burst, Ease.OUT_CUBIC).build();
    }
    public static final class Builder {
        private final List<Phase> phases=new ArrayList<>();
        private int cursor;
        public Builder phase(String name,int ticks,Ease ease) {
            if (name==null || name.isBlank() || ticks<1 || cursor+ticks>1200 || ease==null || phases.stream().anyMatch(p -> p.name.equals(name))) throw new IllegalArgumentException("Invalid animation phase");
            phases.add(new Phase(name,cursor,ticks,ease));cursor+=ticks;return this;
        }
        public OrbTimeline build() { if(phases.isEmpty())throw new IllegalArgumentException("Empty animation");return new OrbTimeline(phases); }
    }
}
