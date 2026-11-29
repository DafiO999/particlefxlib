"""Prepare 26.x source files from the shared library and the port overlays."""
from pathlib import Path
import re
import shutil
import sys

library, port, game, output = sys.argv[1:]
library, port, output = map(Path, (library, port, output))


def replace(source, edits):
    for old, new in edits:
        source = source.replace(old, new)
    return source


def section(source, start, end, replacement):
    begin = source.index(start)
    return source[:begin] + replacement + source[source.index(end, begin):]


def java(name, source):
    source = replace(source, [
        ('ResourceLocation', 'Identifier'),
        ('net.minecraft.client.ParticleStatus', 'net.minecraft.server.level.ParticleStatus'),
        ('mc.level.random', 'mc.level.getRandom()'),
        ('BuiltInRegistries.SOUND_EVENT.get(id)', 'BuiltInRegistries.SOUND_EVENT.getValue(id)'),
        ('.dimension().location()', '.dimension().identifier()'),
        ('player.serverLevel()', 'player.level()'),
        (', bus = EventBusSubscriber.Bus.MOD', ''),
        (',bus=EventBusSubscriber.Bus.MOD', ''),
        ('FMLEnvironment.dist', 'FMLEnvironment.getDist()'),
    ])

    if name == 'MoteParticles.java':
        return source.replace('double dx, double dy, double dz) ->', 'double dx, double dy, double dz, net.minecraft.util.RandomSource random) ->')
    if name == 'PixelSpriteParticle.java':
        return replace(source, [
            ('TextureSheetParticle', 'SingleQuadParticle'),
            ('ParticleGroup', 'ParticleLimit'),
            ('import net.minecraft.client.particle.ParticleRenderType;\n', ''),
            ('super(level, x, y, z);', 'super(level, x, y, z, sprites.first());'),
            ('public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }',
             'protected Layer getLayer() { return Layer.TRANSLUCENT; }'),
            ('getLightColor', 'getLightCoords'),
            ('(type, level, x, y, z, dx, dy, dz) ->', '(type, level, x, y, z, dx, dy, dz, random) ->'),
        ])
    if name == 'MagicLines.java':
        return replace(source, [
            ('var vertices=SoftOrbParticle.RENDER_TYPE.begin(com.mojang.blaze3d.vertex.Tesselator.getInstance(),mc.getTextureManager());', 'event.submit(vertices -> {'),
            ('var mesh=vertices.build();if(mesh!=null)com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(mesh);', '});'),
            ('event.camera().getPosition()', 'event.camera().position()'),
        ])
    if name == 'CastingOrbTrails.java':
        return replace(source, [
            ('static void render(Camera camera,float partial) {', 'static void render(ParticleRenderEvent event) {\n        float partial = event.partialTick();'),
            ('import com.mojang.blaze3d.vertex.*;', 'import com.mojang.blaze3d.vertex.PoseStack;'),
            ('import net.minecraft.client.Camera;\n', ''),
            ('var vertices=SoftOrbParticle.RENDER_TYPE.begin(Tesselator.getInstance(),mc.getTextureManager());\n        Vec3 eye=camera.getPosition();', 'Vec3 eye = event.camera().position();\n        event.submit(vertices -> {'),
            ('var mesh=vertices.build();if(mesh!=null)BufferUploader.drawWithShader(mesh);', '});'),
        ])
    if name == 'ShowcaseDebug.java':
        return replace(source, [
            ('    public static final KeyMapping OPEN_MENU', '    private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(net.minecraft.resources.Identifier.fromNamespaceAndPath(ParticleFXLib.ID, "debug"));\n    public static final KeyMapping OPEN_MENU'),
            ('"key.categories.particlefxlib");', 'CATEGORY);'),
            ('InputConstants.Type.KEYSYM,InputConstants.UNKNOWN.getValue()', 'InputConstants.UNKNOWN.getValue()'),
            ('mc.screen', 'dev.particlefxlib.internal.client.RenderBackend.INSTANCE.screen(mc)'),
            ('mc.setScreen(new ShowcaseDebugMenu())', 'dev.particlefxlib.internal.client.RenderBackend.INSTANCE.setScreen(mc, new ShowcaseDebugMenu())'),
            ('{event.register(OPEN_MENU);}', '{event.registerCategory(CATEGORY);event.register(OPEN_MENU);}'),
        ])
    if name == 'ShowcaseDebugMenu.java':
        source = replace(source, [
            ('GuiGraphics', 'GuiGraphicsExtractor'),
            ('void render(GuiGraphicsExtractor', 'void extractRenderState(GuiGraphicsExtractor'),
            ('renderBackground(graphics', 'extractBackground(graphics'),
            ('super.render(graphics', 'super.extractRenderState(graphics'),
            ('drawCenteredString', 'centeredText'),
            ('int keyCode,int scanCode,int modifiers', 'net.minecraft.client.input.KeyEvent event'),
            ('matches(keyCode,scanCode)', 'matches(event)'),
            ('keyPressed(keyCode,scanCode,modifiers)', 'keyPressed(event)'),
        ])
        return re.sub(r',0x([0-9A-F]{6})\);', r',0xFF\1);', source)
    if name == 'ShowcasePlayer.java':
        source = section(source, '        var mc=Minecraft.getInstance();\n        var oldShader=', '\n    private static PoseStack pose', '''        for (var show : ACTIVE) {
            if (!show.started || show.localAge() >= ShowcaseCatalog.DURATION || show.variant != Variant.COMETS) continue;
            double time = Math.max(0, show.localAge() - 1 + event.partialTick());
            for (int i = 0; i < 24; i += 8) {
                var sample = ShowcaseCatalog.sample(show.variant, i, time, ShowcaseCatalog.SEED);
                var pose = pose(event, show.world(sample.position()));
                var style = OrbStyle.DEFAULT.withOpacity(sample.opacity());
                CastingOrbMaterial.draw(pose.last(), event.collector(), .3f, ShowcaseCatalog.color(show.variant, i),
                    ShowcaseCatalog.materialSeed(show.variant, i, ShowcaseCatalog.SEED), style);
            }
        }
    }
''')
        return replace(source, [
            ('import com.mojang.blaze3d.systems.RenderSystem;\n', ''),
            ('event.camera().getPosition()', 'event.camera().position()'),
            ('p.mulPose(event.camera().rotation())', 'p.last().pose().rotate(event.camera().rotation())'),
        ])
    if name == 'SoftOrbParticle.java':
        source = section(source, '    private static ShaderInstance shader;', '    protected SoftOrbParticle', '''    private static SpriteSet orbSprites;
    public static SpriteSet sprites() { return orbSprites; }
    public static final ParticleRenderType RENDER_TYPE = RenderBackend.INSTANCE.particleGroup();

''')
        source = section(source, '    @SubscribeEvent public static void registerShader', '    public int qaColor()', '    public static boolean ready() { return CastingOrbMaterial.ready() && orbSprites != null; }\n')
        source = section(source, '    @Override public ParticleRenderType getRenderType()', '    @SubscribeEvent public static void register', '''    @Override public ParticleRenderType getGroup() { return RENDER_TYPE; }
    @Override protected Layer getLayer() { return Layer.TRANSLUCENT; }
    @Override protected int getLightCoords(float partialTick) {
        int amount = Math.round(Math.clamp((quadSize-.035f)/.16f,0,1)*255);
        return AppearanceData.pack(flowSeed, 16384 + style.shape().code() * 256 + amount, AppearanceData.sharpnessCode(style.sharpness()));
    }
    @Override public Optional<ParticleLimit> getParticleLimit() { return GROUP; }

''')
        for unused in ('com.mojang.blaze3d.systems.RenderSystem', 'com.mojang.blaze3d.vertex.BufferBuilder',
                       'com.mojang.blaze3d.vertex.DefaultVertexFormat', 'com.mojang.blaze3d.vertex.Tesselator',
                       'com.mojang.blaze3d.vertex.VertexFormat', 'java.io.IOException', 'net.minecraft.client.renderer.ShaderInstance',
                       'net.minecraft.client.renderer.texture.TextureAtlas', 'net.minecraft.client.renderer.texture.TextureManager',
                       'net.neoforged.neoforge.client.event.RegisterShadersEvent'):
            source = source.replace(f'import {unused};\n', '')
        return replace(source, [
            ('import dev.particlefxlib.internal.render.AppearanceData;', '''import dev.particlefxlib.internal.render.AppearanceData;
import dev.particlefxlib.internal.client.RenderBackend;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.core.particles.ParticleLimit;
import net.minecraft.util.RandomSource;
import org.joml.Quaternionf;'''),
            ('TextureSheetParticle', 'SingleQuadParticle'),
            ('net.minecraft.core.particles.ParticleGroup', 'ParticleLimit'),
            ('super(level, x, y, z);', 'super(level, x, y, z, sprites.get(0, 1));'),
            ('        pickSprite(sprites);\n', ''),
            ('@Override public void render(VertexConsumer', 'public void render(VertexConsumer'),
            ('camera.getPosition()', 'camera.position()'),
            ('''            x=xo=head.x();y=yo=head.y();z=zo=head.z();
            super.render(vertices,camera,partialTick);''', '''            var pose = new PoseStack();
            var eye = camera.position();
            pose.translate(head.x() - eye.x, head.y() - eye.y, head.z() - eye.z);
            var rotation = new Quaternionf();
            getFacingCameraMode().setRotation(rotation, camera, partialTick);
            if (roll != 0) rotation.rotateZ(net.minecraft.util.Mth.lerp(partialTick, oRoll, roll));
            pose.last().pose().rotate(rotation);
            CastingOrbMaterial.quad(pose.last(), vertices, getQuadSize(partialTick), qaColor(), alpha,
                getLightCoords(partialTick), getU0());'''),
            ('double dx, double dy, double dz) ->', 'double dx, double dy, double dz, RandomSource random) ->'),
        ])
    return source


def backend():
    early = game in ('26.1', '26.1.1', '26.1.2')
    pearl = game == '26.3'
    values = {
        'CLASS': 'RenderBackend261' if early else 'RenderBackend26' + game[-1],
        'PIPELINE_PACKAGE': 'com.mojang.renderpearl.api.pipeline' if pearl else 'com.mojang.blaze3d.pipeline',
        'COMPARE_OP_PACKAGE': 'com.mojang.renderpearl.api.pipeline' if pearl else 'com.mojang.blaze3d.platform',
        'TOPOLOGY_IMPORT': ('com.mojang.blaze3d.vertex.VertexFormat;' if early else
                            'com.mojang.renderpearl.api.pipeline.PrimitiveTopology;' if pearl else 'com.mojang.blaze3d.PrimitiveTopology;'),
        'EXTRA_IMPORTS': '' if early else 'import net.minecraft.client.renderer.BindGroupLayouts;'
            + ('\nimport net.minecraft.client.renderer.oit.OitPipelineSet;' if pearl else ''),
        'SHADER_SUFFIX': '_263' if pearl else '',
        'DEPTH_TEST': 'LESS_THAN_OR_EQUAL' if early else 'GREATER_THAN_OR_EQUAL',
        'OIT_FIELD': '''private static final OitPipelineSet OIT = OitPipelineSet.builder(MATERIAL_ID,
        builder().withBindGroupLayout(BindGroupLayouts.SAMPLER0_OIT_COEFFS_DEPTH_BOUNDS_SAMPLER)).build();''' if pearl else '',
        'GLOBALS_SNIPPET': ', RenderPipelines.GLOBALS_SNIPPET' if early else '',
        'SAMPLER': '.withSampler("Sampler0")' if early else '.withBindGroupLayout(BindGroupLayouts.SAMPLER0)',
        'VERTEX_FORMAT': '.withVertexFormat(DefaultVertexFormat.PARTICLE, VertexFormat.Mode.QUADS)' if early
            else '.withVertexBinding(0, DefaultVertexFormat.PARTICLE)\n            .withPrimitiveTopology(PrimitiveTopology.QUADS)',
        'CAMERA': 'getMainCamera' if early else 'mainCamera',
        'SCREEN': 'minecraft.screen' if early else 'minecraft.gui.screen()',
        'SET_SCREEN': 'minecraft.setScreen(screen)' if early else 'minecraft.gui.setScreen(screen)',
        'SHORTHAND': '' if early else ', "PFX"',
        'REGISTER_OIT': 'event.registerOitPipelineSet(OIT);' if pearl else '',
        'SETUP_OIT': 'setup.setOitPipelines(OIT);' if pearl else '',
    }
    template = next((port / 'backend/java').rglob('*.template'))
    destination = output / 'java' / template.relative_to(port / 'backend/java').parent / (values['CLASS'] + '.java')
    destination.write_text(re.sub(r'@(\w+)@', lambda match: values[match[1]], template.read_text()))


def shaders():
    root = output / 'resources/assets/particlefxlib/shaders/core'
    for path in root.glob('*'):
        if path.name not in ('soft_orb.vsh', 'soft_orb.fsh'):
            path.unlink()
    for stage in ('vsh', 'fsh'):
        path = root / ('soft_orb.' + stage)
        source = replace(path.read_text(), [
            ('#version 150', '#version 330'),
            ('<fog.glsl>', '<minecraft:fog.glsl>'),
            ('uniform mat4 ModelViewMat;\nuniform mat4 ProjMat;\nuniform int FogShape;', '#moj_import <minecraft:projection.glsl>'),
            ('uniform float GameTime;', '#moj_import <minecraft:globals.glsl>\n#moj_import <minecraft:dynamictransforms.glsl>'),
            ('uniform vec4 ColorModulator;\n', ''),
            ('vertexDistance = fog_distance(Position, FogShape);', 'vertexDistance = fog_spherical_distance(Position);'),
            ('linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor)', 'apply_fog(color, vertexDistance, vertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor)'),
        ])
        if stage == 'fsh':
            source = source.replace('#moj_import <minecraft:fog.glsl>', '#moj_import <minecraft:fog.glsl>\n#moj_import <minecraft:dynamictransforms.glsl>')
            source = section(source, 'uniform float FogStart;', 'in float vertexDistance;', '')
            source = section(source, 'vec4 frontColors[5];', 'void main()', '')
            source = source[:source.index('    if (SceneLayerCount > 0)')] + '}\n'
        path.write_text(source)

        pearl = source.replace('#moj_import', '#include').replace('#version 330', '#version 330\n#extension GL_ARB_separate_shader_objects : require')
        locations = {'in': 0, 'out': 0}

        def location(match):
            direction = match[2]
            index = locations[direction]
            locations[direction] += 1
            return f'layout(location = {index}) {match[0]}'

        pearl = re.sub(r'^(flat )?(in|out) [^;]+;', location, pearl, flags=re.M)
        if stage == 'fsh':
            pearl = pearl.replace('layout(location = 0) out vec4 fragColor;',
                '#include <minecraft:oit.glsl>\n#ifndef OIT_ALPHA_ONLY\nlayout(location = 0) out vec4 fragColor;\n#endif')
            pearl = pearl.replace('    fragColor = apply_fog', '''    #ifdef OIT_ALPHA_ONLY
    executeAlphaOnlyPhase(gl_FragCoord.z, color.a);
    #else
    vec4 fogColor = FogColor;
    #ifdef OIT_ACCUMULATE
    color = sampleColorForAccumulation(color);
    fogColor.rgb *= color.a;
    #endif
    fragColor = apply_fog''').replace(', FogColor);\n}', ', fogColor);\n    #endif\n}')
        (root / ('soft_orb_263.' + stage)).write_text(pearl)

    for path in (root.parent / 'include').glob('*.glsl'):
        source = path.read_text()
        # The shared include files contain material functions only.
        assert '#moj_import' not in source, path


if output.exists():
    shutil.rmtree(output)
for root in (library / 'src/main/java', library / 'examples/src/main/java'):
    for path in root.rglob('*.java'):
        relative = path.relative_to(root)
        if (port / 'main/java' / relative).exists():
            continue
        target = output / 'java' / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(java(path.name, path.read_text()))
shutil.copytree(port / 'main/java', output / 'java', dirs_exist_ok=True)
shutil.copytree(library / 'src/main/resources', output / 'resources')
lang = output / 'resources/assets/particlefxlib/lang/en_us.json'
lang.write_text(lang.read_text().replace('"key.categories.particlefxlib"', '"key.category.particlefxlib.debug"'))
backend()
shaders()
