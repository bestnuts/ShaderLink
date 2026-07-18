package me.bestnuts.shaderlink.fabric.uniform;

record WorldUniformState(
        boolean available,
        int dayTimeTicks,
        int day,
        float dayTime,
        float deltaTicks,
        float rainLevel,
        float thunderLevel,
        int skyDarken
) {

    static final WorldUniformState EMPTY = new WorldUniformState(
            false,
            0,
            0,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            0
    );
}
