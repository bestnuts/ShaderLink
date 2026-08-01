package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

final class IntermediateRenderTargetPool26 implements AutoCloseable {

    private @Nullable RenderTarget ping;
    private @Nullable RenderTarget pong;

    RenderTarget output(RenderTarget input, int index) {
        RenderTarget source = Objects.requireNonNull(input, "input");
        if (source.width <= 0 || source.height <= 0) throw new IllegalArgumentException("input target dimensions must be positive");
        if (ping == null || ping.width != source.width || ping.height != source.height) replace(source.width, source.height);
        return index % 2 == 0 ? Objects.requireNonNull(ping) : Objects.requireNonNull(pong);
    }

    private void replace(int width, int height) {
        close();
        ping = new TextureTarget("ShaderLink ping", width, height, false);
        pong = new TextureTarget("ShaderLink pong", width, height, false);
    }

    @Override
    public void close() {
        if (ping != null) ping.destroyBuffers();
        if (pong != null) pong.destroyBuffers();
        ping = null;
        pong = null;
    }
}
