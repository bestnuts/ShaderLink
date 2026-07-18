package me.bestnuts.shaderlink.fabric.uniform;

import net.minecraft.client.CameraType;

import java.util.Objects;

enum CameraPerspective {
    FIRST_PERSON(0),
    THIRD_PERSON_BACK(1),
    THIRD_PERSON_FRONT(2);

    private final int id;

    CameraPerspective(int id) {
        this.id = id;
    }

    int id() {
        return id;
    }

    static CameraPerspective from(CameraType cameraType) {
        return switch (Objects.requireNonNull(cameraType, "cameraType")) {
            case FIRST_PERSON -> FIRST_PERSON;
            case THIRD_PERSON_BACK -> THIRD_PERSON_BACK;
            case THIRD_PERSON_FRONT -> THIRD_PERSON_FRONT;
        };
    }
}
