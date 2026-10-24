package dev.particlefxlib.api.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.particlefxlib.ParticleFXLib;
import dev.particlefxlib.api.ParticleTypes;
import dev.particlefxlib.api.animation.OrbTrail;
import dev.particlefxlib.api.style.OrbStyle;
import dev.particlefxlib.api.style.MistStyle;
import dev.particlefxlib.api.style.ParticleAppearance;
import dev.particlefxlib.api.style.LifetimeCurves;
import dev.particlefxlib.internal.render.AppearanceData;
import java.io.IOException;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/** Shared flowing light, interpolated motion and a soft wake for every native orb particle. */
@EventBusSubscriber(modid = ParticleFXLib.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class SoftOrbParticle extends TextureSheetParticle {
    private final int flowSeed;
    private OrbTrail trail = new OrbTrail();
    private OrbStyle style = OrbStyle.DEFAULT;
    private MistStyle mistStyle = MistStyle.DEFAULT;
    private LifetimeCurves curves=LifetimeCurves.DEFAULT;
    private java.util.UUID appearanceOwner = ParticleAppearance.owner();
    private boolean renderedTrail;
    private int renderedAge = -1;
    private float previousAlpha, nextAlpha, previousSize, nextSize;
    private static final Optional<net.minecraft.core.particles.ParticleGroup> GROUP =
        Optional.of(new net.minecraft.core.particles.ParticleGroup(256));
    private static ShaderInstance shader;
    private static SpriteSet orbSprites;
    public static SpriteSet sprites() { return orbSprites; }
    static ShaderInstance shader() { return shader; }
    static boolean drawingLate;
    public static final ParticleRenderType RENDER_TYPE = new ParticleRenderType() {
        @Override public BufferBuilder begin(Tesselator tesselator, TextureManager textures) {
            // The native engine retains lifecycle/culling/batching; SoftOrbRender draws
            // this queue once after clouds instead of stamping depth through faint glows.
            if (!drawingLate) return null;
            RenderSystem.setShader(() -> shader);
            shader.getUniform("Sharpness").set(ParticleAppearance.sharpness());
            shader.getUniform("Pixelization").set(ParticleAppearance.pixelization());
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc(); RenderSystem.depthMask(false);
            return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }
        @Override public String toString() { return "PARTICLEFXLIB_SOFT_ORB"; }
    };

    protected SoftOrbParticle(ClientLevel level, double x, double y, double z,
                            double dx, double dy, double dz, SpriteSet sprites) {
        this(level,x,y,z,dx,dy,dz,sprites,null);
    }

    /** Stable material phase for synchronized examples and fair appearance comparisons. */
    protected SoftOrbParticle(ClientLevel level, double x, double y, double z,
                            double dx, double dy, double dz, SpriteSet sprites, int materialSeed) {
        this(level,x,y,z,dx,dy,dz,sprites,Integer.valueOf(materialSeed));
    }

    private SoftOrbParticle(ClientLevel level, double x, double y, double z,
                            double dx, double dy, double dz, SpriteSet sprites, Integer materialSeed) {
        super(level, x, y, z);
        flowSeed = materialSeed == null ? random.nextInt(4096) : Math.floorMod(materialSeed,4096);
        hasPhysics = false; friction = .96f;
        xd = dx; yd = dy; zd = dz;
        quadSize = .09f; lifetime = 20; alpha = 0;
        pickSprite(sprites);
    }

    /** Client effects can reuse the registered particle with their own size, lifetime, tint and velocity. */
    public static SoftOrbParticle spawn(Vec3 position, Vec3 velocity, float halfSize, int life, int color) {
        return spawn(ParticleTypes.SOFT_ORB.get(), position, velocity, halfSize, life, color);
    }
    public static SoftOrbParticle spawn(SimpleParticleType type, Vec3 position, Vec3 velocity, float halfSize, int life, int color) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        var particle = mc.particleEngine.createParticle(type,
            position.x, position.y, position.z, velocity.x, velocity.y, velocity.z);
        if (!(particle instanceof SoftOrbParticle orb)) return null;
        orb.quadSize = halfSize; orb.setLifetime(life);
        orb.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f);
        return orb;
    }

    @Override public void tick() {
        super.tick();
        // Fade at the ends of the native lifetime.
        if(style.shape() == OrbStyle.Shape.MIST)alpha=mistStyle.opacity(age / (double) lifetime);
        else {
            float fade = Math.max(0f, Math.min(1f, Math.min(age / 2f, (lifetime - age) / 4f)));
            alpha = fade * fade * (3 - 2 * fade);
        }
    }
    public SoftOrbParticle colliding() { hasPhysics = true; return this; }
    /** Optional growth/fade profile; only affects mist materials. The immutable value is safe to share. */
    public SoftOrbParticle mistStyle(MistStyle profile) {mistStyle=java.util.Objects.requireNonNull(profile,"profile");return this;}
    public MistStyle mistStyle() {return mistStyle;}
    public SoftOrbParticle curves(LifetimeCurves curves) {this.curves=java.util.Objects.requireNonNull(curves,"curves");return this;}
    public LifetimeCurves curves() {return curves;}
    /** Normalized particle age for optional appearance curves; subclasses can provide their own clock. */
    protected float curveProgress(float partialTick) {return Math.clamp((age-1+partialTick)/lifetime,0,1);}

    /** Current immutable material settings. */
    public OrbStyle style() {return style;}
    /** Changes appearance without replacing native motion or the particle's lifetime. */
    public SoftOrbParticle style(OrbStyle style) {
        java.util.Objects.requireNonNull(style, "style");
        if (this.style.trail().historySize() != style.trail().historySize()) {
            trail = new OrbTrail(style.trail().historySize());
            renderedAge = -1;
        }
        this.style = style;
        return this;
    }

    /** Attribute this particle and its wake to an owner's live appearance. Client thread only. */
    public SoftOrbParticle owner(java.util.UUID owner) { appearanceOwner=owner; return this; }
    public java.util.UUID owner() { return appearanceOwner; }

    public SoftOrbParticle physics(float gravity, float friction, boolean collision) {
        if (!Float.isFinite(gravity) || !Float.isFinite(friction) || friction < 0 || friction > 1) {
            throw new IllegalArgumentException("Invalid particle physics");
        }
        this.gravity = gravity;
        this.friction = friction;
        hasPhysics = collision;
        return this;
    }
    void recordMotion() {
        // Capture after native ticking, including subclasses that own their tick
        // method. History keeps advancing when rendering falls below 20 FPS.
        if (renderedAge != age) {
            trail.update(age,xo,yo,zo,x,y,z);
            previousAlpha = renderedAge < 0 ? 0 : nextAlpha;
            previousSize = renderedAge < 0 ? quadSize : nextSize;
            nextAlpha = alpha; nextSize = quadSize; renderedAge = age;
        }
    }
    @Override public void render(VertexConsumer vertices, net.minecraft.client.Camera camera, float partialTick) {
        try (var appearance = ParticleAppearance.forOwner(appearanceOwner)) {
        recordMotion();
        float authoredAlpha = alpha, authoredSize = quadSize;
        float authoredRed=rCol,authoredGreen=gCol,authoredBlue=bCol;
        alpha = net.minecraft.util.Mth.lerp(partialTick,previousAlpha,nextAlpha) * style.opacity();
        quadSize = net.minecraft.util.Mth.lerp(partialTick,previousSize,nextSize);
        if (style.shape() == OrbStyle.Shape.MIST) {
            quadSize *= mistStyle.scale((age - 1 + partialTick) / lifetime);
        }
        if(curves.enabled()) {
            float progress=curveProgress(partialTick);
            alpha*=curves.opacityScale(progress);quadSize*=curves.sizeScale(progress);
            if(curves.color()!=null) {
                int rgb=curves.color().sample(progress);
                setColor((rgb>>16&255)/255f,(rgb>>8&255)/255f,(rgb&255)/255f);
            }
        }
        double savedX=x,savedY=y,savedZ=z,savedXo=xo,savedYo=yo,savedZo=zo;
        try {
            var wake = style.trail();
            if(wake.enabled()) {
                float wakeAlpha=alpha*wake.opacity()*Math.clamp(quadSize/.28f,.35f,1)*trailStrength();
                renderedTrail |= SoftSpellPaths.trail(vertices,camera.getPosition(),trail,partialTick,
                    quadSize*wake.width(),qaColor(),wakeAlpha,trailTicks(),wake.taper(),
                    Math.clamp(style.sharpness()*wake.sharpness(),.25f,4f),Math.max(style.pixelization(),wake.pixelization()));
            }
            var head=trail.sample(partialTick,0);
            x=xo=head.x();y=yo=head.y();z=zo=head.z();
            super.render(vertices,camera,partialTick);
        } finally {
            x=savedX;y=savedY;z=savedZ;xo=savedXo;yo=savedYo;zo=savedZo;
            alpha=authoredAlpha;quadSize=authoredSize;
            rCol=authoredRed;gCol=authoredGreen;bCol=authoredBlue;
        }
        }
    }
    protected float trailStrength() { return 1; }
    protected float trailTicks() { return style.trail().ticks(); }
    public boolean qaTrailRendered() { return renderedTrail; }
    // Local coordinates let the shared shader form and merge currents before
    // sampling the atlas, without bleeding into neighboring particle sprites.
    @Override protected float getU0() { return AppearanceData.pixelizationOffset(style.pixelization()); }
    @Override protected float getU1() { return getU0()+1; }
    @Override protected float getV0() { return 0; }
    @Override protected float getV1() { return 1; }
    @Override public ParticleRenderType getRenderType() { return RENDER_TYPE; }
    @Override protected int getLightColor(float partialTick) {
        int amount = Math.round(Math.clamp((quadSize-.035f)/.16f,0,1)*255);
        return AppearanceData.pack(flowSeed, 16384 + style.shape().code() * 256 + amount, AppearanceData.sharpnessCode(style.sharpness()));
    }
    @Override public Optional<net.minecraft.core.particles.ParticleGroup> getParticleGroup() { return GROUP; }

    @SubscribeEvent public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ParticleTypes.SOFT_ORB.get(), sprites -> {
            orbSprites = sprites;
            return
            (SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) ->
                new SoftOrbParticle(level, x, y, z, dx, dy, dz, sprites);
        });
        event.registerSpriteSet(ParticleTypes.AIR_SPARK.get(), sprites ->
            (SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) ->
                new SoftOrbParticle(level, x, y, z, dx, dy, dz, sprites));
    }
    @SubscribeEvent public static void registerShader(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
            ResourceLocation.fromNamespaceAndPath(ParticleFXLib.ID, "soft_orb"), DefaultVertexFormat.PARTICLE), loaded -> shader = loaded);
    }
    public static boolean ready() { return shader != null; }
    public int qaColor() { return Math.round(rCol * 255) << 16 | Math.round(gCol * 255) << 8 | Math.round(bCol * 255); }
    public ResourceLocation qaTexture() { return sprite.contents().name(); }

}
