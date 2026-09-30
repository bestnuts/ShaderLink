package me.bestnuts.shaderlink.fabric.render;

import com.mojang.renderpearl.api.GpuFormat;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static me.bestnuts.shaderlink.fabric.render.RenderTargetTestSupport.target;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

class IntermediateRenderTargetPoolTest {

    @Test
    void reusesTargetsUntilDimensionsOrFormatChange() {
        List<RenderTargetTestSupport.TestRenderTarget> created = new ArrayList<>();
        IntermediateRenderTargetPool pool = new IntermediateRenderTargetPool((name, width, height, format) -> {
            RenderTargetTestSupport.TestRenderTarget target = target(name, width, height, format);
            created.add(target);
            return target;
        });

        IntermediateTargets first = pool.acquire(target("main", 320, 180));
        IntermediateTargets reused = pool.acquire(target("main", 320, 180));
        IntermediateTargets resized = pool.acquire(target("main", 640, 360));
        IntermediateTargets reformatted = pool.acquire(target("main", 640, 360, GpuFormat.RGBA16_FLOAT));

        assertSame(first, reused);
        assertNotSame(first, resized);
        assertNotSame(resized, reformatted);
        assertEquals(6, created.size());
        assertEquals(1, created.get(0).destroyCount());
        assertEquals(1, created.get(1).destroyCount());
        assertEquals(1, created.get(2).destroyCount());
        assertEquals(1, created.get(3).destroyCount());

        pool.close();
        pool.close();

        assertEquals(1, created.get(4).destroyCount());
        assertEquals(1, created.get(5).destroyCount());
    }
}
