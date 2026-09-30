package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.pipeline.RenderTarget;

import java.util.Objects;

record IntermediateTargets(
        RenderTarget ping,
        RenderTarget pong
) {

    IntermediateTargets {
        Objects.requireNonNull(ping, "ping");
        Objects.requireNonNull(pong, "pong");

        if (ping == pong) {
            throw new IllegalArgumentException("ping and pong targets must be different");
        }
    }

    RenderTarget output(int passIndex) {
        return passIndex % 2 == 0 ? ping : pong;
    }
}
