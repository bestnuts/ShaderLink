package me.bestnuts.shaderlink.api.pipeline;

public record ItemTextureMarker(int red, int green, int blue, int minAlpha, int maxAlpha) implements ItemSelector {

    public ItemTextureMarker {
        requireChannel(red, "red");
        requireChannel(green, "green");
        requireChannel(blue, "blue");
        requireChannel(minAlpha, "minAlpha");
        requireChannel(maxAlpha, "maxAlpha");
        if (minAlpha > maxAlpha) throw new IllegalArgumentException("minAlpha must not exceed maxAlpha");
    }

    public boolean matches(int color) {
        int alpha = color >>> 24;
        return (color >> 16 & 255) == red
                && (color >> 8 & 255) == green
                && (color & 255) == blue
                && alpha >= minAlpha
                && alpha <= maxAlpha;
    }

    private static void requireChannel(int value, String name) {
        if (value < 0 || value > 255) throw new IllegalArgumentException(name + " must be between 0 and 255");
    }
}
