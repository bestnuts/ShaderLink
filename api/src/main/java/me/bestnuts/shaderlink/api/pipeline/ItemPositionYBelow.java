package me.bestnuts.shaderlink.api.pipeline;

public record ItemPositionYBelow(float value) implements ItemSelector {

    public ItemPositionYBelow {
        if (!Float.isFinite(value)) throw new IllegalArgumentException("value must be finite");
    }
}
