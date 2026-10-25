package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.binding.PassBindings;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static me.bestnuts.shaderlink.fabric.render.FullscreenPipelineExecutorTest.pass;
import static me.bestnuts.shaderlink.fabric.render.FullscreenPipelineExecutorTest.pipeline;
import static me.bestnuts.shaderlink.fabric.render.RenderTargetTestSupport.target;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AdaptiveFullscreenPassDeviceTest {

    @Test
    void switchesDevicesWithTheLiveShaderPackState() {
        AtomicBoolean active = new AtomicBoolean();
        RecordingDevice minecraft = new RecordingDevice();
        RecordingDevice postComposite = new RecordingDevice();
        AdaptiveFullscreenPassDevice device = new AdaptiveFullscreenPassDevice(
                active::get,
                minecraft,
                postComposite
        );
        CompiledRenderPass pass = pipeline(
                "shaderlink:test",
                pass("fullscreen", BlendMode.OPAQUE, 0)
        ).passes().getFirst();
        RenderTarget target = target("main", 320, 180);
        PassBindings bindings = new PassBindings(Map.of(), Map.of());

        device.draw(pass, target, bindings);
        active.set(true);
        device.draw(pass, target, bindings);
        device.copy(target, target);
        device.reset();
        device.close();

        assertEquals(1, minecraft.draws);
        assertEquals(1, postComposite.draws);
        assertEquals(0, minecraft.copies);
        assertEquals(1, postComposite.copies);
        assertEquals(1, minecraft.resets);
        assertEquals(1, postComposite.resets);
        assertEquals(1, minecraft.closes);
        assertEquals(1, postComposite.closes);
    }

    @Test
    void keepsTheMinecraftDeviceOnANonOpenGlBackend() {
        RecordingDevice minecraft = new RecordingDevice();
        RecordingDevice postComposite = new RecordingDevice();
        AdaptiveFullscreenPassDevice device = new AdaptiveFullscreenPassDevice(
                () -> true,
                () -> false,
                minecraft,
                postComposite
        );
        CompiledRenderPass pass = pipeline(
                "shaderlink:test",
                pass("fullscreen", BlendMode.OPAQUE, 0)
        ).passes().getFirst();
        RenderTarget target = target("main", 320, 180);

        device.draw(pass, target, new PassBindings(Map.of(), Map.of()));
        device.copy(target, target);

        assertEquals(1, minecraft.draws);
        assertEquals(1, minecraft.copies);
        assertEquals(0, postComposite.draws);
        assertEquals(0, postComposite.copies);
    }

    private static final class RecordingDevice implements FullscreenPassDevice {

        private int draws;
        private int copies;
        private int resets;
        private int closes;

        @Override
        public void draw(CompiledRenderPass pass, RenderTarget output, PassBindings bindings) {
            draws++;
        }

        @Override
        public void copy(RenderTarget source, RenderTarget destination) {
            copies++;
        }

        @Override
        public void reset() {
            resets++;
        }

        @Override
        public void close() {
            closes++;
        }
    }
}
