package me.bestnuts.shaderlink.api.pipeline;

import java.util.Objects;

public record ItemVertexColor(ColorRange red, ColorRange green, ColorRange blue) implements ItemSelector {

    public ItemVertexColor {
        Objects.requireNonNull(red, "red");
        Objects.requireNonNull(green, "green");
        Objects.requireNonNull(blue, "blue");
    }

    public boolean matches(int color) {
        return red.contains(color >> 16 & 255) && green.contains(color >> 8 & 255) && blue.contains(color & 255);
    }
}
