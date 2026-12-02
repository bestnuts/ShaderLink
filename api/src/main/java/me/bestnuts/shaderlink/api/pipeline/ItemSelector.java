package me.bestnuts.shaderlink.api.pipeline;

public sealed interface ItemSelector permits ItemTextureMarker, ItemPositionYBelow, ItemPositionYAbove, ItemSelectorGroup, ItemVertexColor {
}
