package me.bestnuts.shaderlink.api.pipeline;

public record ColorRange(int min, int max) {

    public ColorRange {
        if (min < 0 || max > 255 || min > max) throw new IllegalArgumentException("color range must satisfy 0 <= min <= max <= 255");
    }

    public boolean contains(int value) {
        return value >= min && value <= max;
    }
}
