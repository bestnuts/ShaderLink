package me.bestnuts.shaderlink.fabric.shader;

import java.util.List;

public enum MinecraftProgramVariant {
    DEFAULT(false, false, false),
    ITEM_FIRST_PERSON(false, false, false, "IS_FIRST_PERSON_ITEM"),
    BLOCK_MULTIDRAW(false, false, false, "MULTIDRAW_TERRAIN"),
    GUI_TEXT(true, false, false, "IS_GUI"),
    GUI_TEXT_GRAYSCALE(true, false, false, "IS_GUI", "IS_GRAYSCALE"),
    GUI_TEXT_BACKGROUND(true, true, false, "IS_GUI", "IS_BACKGROUND"),
    WORLD_TEXT(false, false, false),
    WORLD_TEXT_GRAYSCALE(false, false, false, "IS_GRAYSCALE"),
    WORLD_TEXT_SEE_THROUGH(false, false, true, "IS_SEE_THROUGH"),
    WORLD_TEXT_GRAYSCALE_SEE_THROUGH(false, false, true, "IS_GRAYSCALE", "IS_SEE_THROUGH"),
    WORLD_TEXT_BACKGROUND(false, true, false, "IS_BACKGROUND"),
    WORLD_TEXT_BACKGROUND_SEE_THROUGH(false, true, true, "IS_BACKGROUND", "IS_SEE_THROUGH");

    private final boolean gui;
    private final boolean background;
    private final boolean seeThrough;
    private final List<String> shaderDefines;

    MinecraftProgramVariant(boolean gui, boolean background, boolean seeThrough, String... shaderDefines) {
        this.gui = gui;
        this.background = background;
        this.seeThrough = seeThrough;
        this.shaderDefines = List.of(shaderDefines);
    }

    public boolean isGui() {
        return gui;
    }

    public boolean isBackground() {
        return background;
    }

    public boolean isSeeThrough() {
        return seeThrough;
    }

    public List<String> shaderDefines() {
        return shaderDefines;
    }

    public boolean usesSampler(String name) {
        String sampler = java.util.Objects.requireNonNull(name, "name");
        if (background && sampler.equals("Sampler0")) {
            return false;
        }
        return (!gui && !seeThrough) || !sampler.equals("Sampler2");
    }
}
