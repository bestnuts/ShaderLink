package me.bestnuts.shaderlink.fabric.uniform;

record PlayerUniformState(
        boolean available,
        int blockX,
        int blockY,
        int blockZ,
        float offsetX,
        float offsetY,
        float offsetZ,
        float yaw,
        float pitch,
        float health,
        float maxHealth,
        float absorption,
        float hunger,
        float saturation,
        float armor,
        float experienceProgress,
        int experienceLevel,
        int air,
        int maxAir
) {

    static final PlayerUniformState EMPTY = new PlayerUniformState(
            false,
            0,
            0,
            0,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0,
            0,
            0
    );
}
