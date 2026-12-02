package me.bestnuts.shaderlink.api.pipeline;

public record ItemPositionYAbove(float value) implements ItemSelector {

    public ItemPositionYAbove {
        if (!Float.isFinite(value)) throw new IllegalArgumentException("value must be finite");
    }
}
