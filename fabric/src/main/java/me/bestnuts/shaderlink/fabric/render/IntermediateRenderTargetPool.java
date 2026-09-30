package me.bestnuts.shaderlink.fabric.render;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.renderpearl.api.textures.GpuTexture;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class IntermediateRenderTargetPool implements AutoCloseable {

    private final IntermediateTargetFactory targetFactory;
    private @Nullable IntermediateTargets targets;
    private @Nullable GpuFormat format;

    public IntermediateRenderTargetPool() {
        this((label, width, height, colorFormat) -> new TextureTarget(
                label,
                width,
                height,
                colorFormat,
                null
        ));
    }

    IntermediateRenderTargetPool(IntermediateTargetFactory targetFactory) {
        this.targetFactory = Objects.requireNonNull(targetFactory, "targetFactory");
    }

    IntermediateTargets acquire(RenderTarget input) {
        RenderTarget source = Objects.requireNonNull(input, "input");
        GpuTexture colorTexture = Objects.requireNonNull(source.getColorTexture(), "input color texture");
        GpuFormat inputFormat = colorTexture.getFormat();

        if (source.width <= 0 || source.height <= 0) {
            throw new IllegalArgumentException("input target dimensions must be positive");
        }

        if (targets == null
                || targets.ping().width != source.width
                || targets.ping().height != source.height
                || format != inputFormat) {
            replace(source.width, source.height, inputFormat);
        }

        return Objects.requireNonNull(targets, "targets");
    }

    private void replace(int width, int height, GpuFormat colorFormat) {
        close();
        RenderTarget ping = targetFactory.create("ShaderLink ping", width, height, colorFormat);

        try {
            RenderTarget pong = targetFactory.create("ShaderLink pong", width, height, colorFormat);
            targets = new IntermediateTargets(ping, pong);
            format = colorFormat;
        } catch (RuntimeException exception) {
            ping.destroyBuffers();
            throw exception;
        }
    }

    @Override
    public void close() {
        if (targets == null) {
            return;
        }

        RuntimeException failure = null;
        try {
            targets.pong().destroyBuffers();
        } catch (RuntimeException exception) {
            failure = exception;
        }
        try {
            targets.ping().destroyBuffers();
        } catch (RuntimeException exception) {
            if (failure == null) {
                failure = exception;
            } else {
                failure.addSuppressed(exception);
            }
        }

        targets = null;
        format = null;

        if (failure != null) {
            throw failure;
        }
    }
}
