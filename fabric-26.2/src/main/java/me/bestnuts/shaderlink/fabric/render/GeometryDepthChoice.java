package me.bestnuts.shaderlink.fabric.render;

import java.util.Objects;

record GeometryDepthChoice(GeometryDepthAttachment attachment, GeometryDepthKind kind) {

    GeometryDepthChoice {
        Objects.requireNonNull(attachment, "attachment");
        Objects.requireNonNull(kind, "kind");
    }
}
