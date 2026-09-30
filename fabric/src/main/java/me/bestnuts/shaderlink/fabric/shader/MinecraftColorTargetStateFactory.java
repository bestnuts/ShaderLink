package me.bestnuts.shaderlink.fabric.shader;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.ColorWriteMask;

import java.util.Objects;

final class MinecraftColorTargetStateFactory {

    ColorTargetState create(BlendMode blendMode, ColorWriteMask colorWrite) {
        ColorTargetState state = blend(Objects.requireNonNull(blendMode, "blendMode"));
        return new ColorTargetState(
                state.blendFunction(),
                state.format(),
                writeMask(Objects.requireNonNull(colorWrite, "colorWrite"))
        );
    }

    private int writeMask(ColorWriteMask colorWrite) {
        return switch (colorWrite) {
            case NONE -> ColorTargetState.WRITE_NONE;
            case RGB -> ColorTargetState.WRITE_COLOR;
            case RGBA -> ColorTargetState.WRITE_ALL;
        };
    }

    private ColorTargetState blend(BlendMode blendMode) {
        return switch (blendMode) {
            case OPAQUE -> ColorTargetState.DEFAULT;
            case ALPHA -> new ColorTargetState(BlendFunction.TRANSLUCENT);
            case ADD -> new ColorTargetState(BlendFunction.ADDITIVE);
            case MULTIPLY -> new ColorTargetState(new BlendFunction(BlendFactor.DST_COLOR, BlendFactor.ZERO));
            case SCREEN -> new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_COLOR));
        };
    }
}
