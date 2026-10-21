package dev.particlefxlib.qa;

import com.mojang.blaze3d.vertex.*;
import com.mojang.logging.LogUtils;
import com.sun.management.ThreadMXBean;
import dev.particlefxlib.api.animation.OrbTrail;
import dev.particlefxlib.api.client.SoftSpellPaths;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
import net.minecraft.world.phys.Vec3;

/** Compare actual packed vertices, then measure allocation in a running native client. */
final class TrailOptimizationQa {
    private static volatile long sink;

    static void run() {
        int comparisons=0;
        for(int capacity:new int[]{8,15,35})for(int route=0;route<5;route++) {
            var history=history(capacity,route);
            for(float partial:new float[]{0,.03f,.5f,1})for(var eye:new Vec3[]{new Vec3(0,0,10),new Vec3(0,12,0),new Vec3(3,-2,5)})
                for(float taper:new float[]{.65f,1.6f,2.4f})for(float sharpness:new float[]{.5f,1,3}) {
                    var before=vertices(false,history,eye,partial,taper,sharpness);
                    var after=vertices(true,history,eye,partial,taper,sharpness);
                    require(Arrays.equals(before,after),"Trail vertices changed: capacity="+capacity+", route="+route+", partial="+partial);
                    comparisons++;
                }
        }
        benchmark(history(15,0));
        var smooth=vertices(true,history(15,0),new Vec3(0,0,10),.5f,1.6f,1,0);
        var pixel=vertices(true,history(15,0),new Vec3(0,0,10),.5f,1.6f,1,1);
        var a=java.nio.ByteBuffer.wrap(smooth).order(java.nio.ByteOrder.nativeOrder());
        var b=java.nio.ByteBuffer.wrap(pixel).order(java.nio.ByteOrder.nativeOrder());
        int stride=DefaultVertexFormat.PARTICLE.getVertexSize(),uv=DefaultVertexFormat.PARTICLE.getOffset(VertexFormatElement.UV0);
        require(smooth.length>0 && smooth.length==pixel.length,"Pixelized wake geometry missing");
        for(int at=uv;at<pixel.length;at+=stride) {
            require(b.getFloat(at)==a.getFloat(at)+128,"Pixelized wake UV not encoded");
            b.putFloat(at,a.getFloat(at));
        }
        require(Arrays.equals(smooth,pixel),"Pixelization changed wake positions, alpha, UV V or light data");
        LogUtils.getLogger().info("PARTICLE TRAIL OPTIMIZATION QA PASS: {} byte-identical original/optimized meshes, curves, vertical/eye-aligned paths, stationary history, reversals, three lengths/tapers/sharpness modes and four partial ticks",comparisons);
    }

    private static OrbTrail history(int capacity,int route) {
        var history=new OrbTrail(capacity);
        double x=0,y=0,z=0;
        for(int i=0;i<50;i++) {
            double nx=route==1 || route==2 ? 0 : route==3 ? Math.sin(i*.3) : i*.03;
            double ny=route==1 ? i*.05 : route==2 ? 0 : Math.cos(i*.12)*.3;
            double nz=route==4 ? i*.08 : 0;
            history.update(i,x,y,z,nx,ny,nz);x=nx;y=ny;z=nz;
        }
        return history;
    }

    private static byte[] vertices(boolean optimized,OrbTrail history,Vec3 eye,float partial,float taper,float sharpness) {
        return vertices(optimized,history,eye,partial,taper,sharpness,0);
    }
    private static byte[] vertices(boolean optimized,OrbTrail history,Vec3 eye,float partial,float taper,float sharpness,float pixelization) {
        try(var memory=new ByteBufferBuilder(4096)) {
            var vertices=new BufferBuilder(memory,VertexFormat.Mode.QUADS,DefaultVertexFormat.PARTICLE);
            boolean drawn=pixelization==0 ? draw(optimized,vertices,history,eye,partial,taper,sharpness)
                : SoftSpellPaths.trail(vertices,eye,history,partial,.09f,0x77DDFF,.32f,12,taper,sharpness,pixelization);
            try(var mesh=vertices.build()) {
                if(mesh==null) {require(!drawn,"Missing trail mesh");return new byte[0];}
                require(drawn,"Unexpected trail mesh");var buffer=mesh.vertexBuffer();var bytes=new byte[buffer.remaining()];buffer.get(bytes);return bytes;
            }
        }
    }
    private static boolean draw(boolean optimized,VertexConsumer vertices,OrbTrail history,Vec3 eye,float partial,float taper,float sharpness) {
        return optimized ? SoftSpellPaths.trail(vertices,eye,history,partial,.09f,0x77DDFF,.32f,12,taper,sharpness)
            : ReferenceSpellPaths.trail(vertices,eye,history,partial,.09f,0x77DDFF,.32f,12,taper,sharpness);
    }

    private static void benchmark(OrbTrail history) {
        var memory=(ThreadMXBean)ManagementFactory.getThreadMXBean();memory.setThreadAllocatedMemoryEnabled(true);
        for(int i=0;i<4;i++) {measure(false,history,memory);measure(true,history,memory);}
        var oldNs=new double[7];var newNs=new double[7];var oldBytes=new double[7];var newBytes=new double[7];
        for(int i=0;i<7;i++) {
            var before=measure(false,history,memory);var after=measure(true,history,memory);
            oldNs[i]=before[0];oldBytes[i]=before[1];newNs[i]=after[0];newBytes[i]=after[1];
        }
        Arrays.sort(oldNs);Arrays.sort(newNs);Arrays.sort(oldBytes);Arrays.sort(newBytes);
        LogUtils.getLogger().info("TRAIL CPU BENCHMARK: original {} ns / {} B, optimized {} ns / {} B (median, per 60-vertex wake; excludes driver draw time)",oldNs[3],oldBytes[3],newNs[3],newBytes[3]);
    }

    private static double[] measure(boolean optimized,OrbTrail history,ThreadMXBean memory) {
        var vertices=new CountingVertices();var eye=new Vec3(0,0,10);int count=4000;
        long thread=Thread.currentThread().threadId(),bytes=memory.getThreadAllocatedBytes(thread),start=System.nanoTime();
        for(int i=0;i<count;i++)draw(optimized,vertices,history,eye,.5f,1.6f,1);
        long elapsed=System.nanoTime()-start,allocated=memory.getThreadAllocatedBytes(thread)-bytes;
        sink=vertices.checksum;return new double[]{elapsed/(double)count,allocated/(double)count};
    }

    private static final class CountingVertices implements VertexConsumer {
        long checksum;
        public VertexConsumer addVertex(float x,float y,float z) {checksum+=Float.floatToRawIntBits(x)+Float.floatToRawIntBits(y)+Float.floatToRawIntBits(z);return this;}
        public VertexConsumer setColor(int r,int g,int b,int a) {checksum+=r+g+b+a;return this;}
        public VertexConsumer setUv(float u,float v) {checksum+=Float.floatToRawIntBits(u)+Float.floatToRawIntBits(v);return this;}
        public VertexConsumer setUv1(int u,int v) {checksum+=u+v;return this;}
        public VertexConsumer setUv2(int u,int v) {checksum+=u+v;return this;}
        public VertexConsumer setNormal(float x,float y,float z) {return this;}
    }
    private static void require(boolean condition,String message) {if(!condition)throw new IllegalStateException("TRAIL OPTIMIZATION QA FAIL: "+message);}
}
