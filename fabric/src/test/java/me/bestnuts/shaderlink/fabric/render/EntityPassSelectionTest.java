package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.api.pipeline.ColorRange;
import me.bestnuts.shaderlink.api.pipeline.ItemPositionYAbove;
import me.bestnuts.shaderlink.api.pipeline.ItemPositionYBelow;
import me.bestnuts.shaderlink.api.pipeline.ItemSelectorGroup;
import me.bestnuts.shaderlink.api.pipeline.ItemTextureMarker;
import me.bestnuts.shaderlink.api.pipeline.ItemVertexColor;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityPassSelectionTest {

    private static final int WHITE = 0xFFFFFFFF;

    @Test
    void matchesEveryModelWithoutSelectors() {
        assertTrue(EntityPassSelection.matches(List.of(), 0.0F, WHITE));
    }

    @Test
    void readsTheOriginHeightAfterThePose() {
        List<me.bestnuts.shaderlink.api.pipeline.ItemSelector> rig = List.of(
                new ItemPositionYBelow(-512.0F),
                new ItemPositionYAbove(512.0F)
        );

        assertTrue(EntityPassSelection.matches(rig, 1024.5F, WHITE));
        assertTrue(EntityPassSelection.matches(rig, -2048.0F, WHITE));
        assertFalse(EntityPassSelection.matches(rig, 64.0F, WHITE));
        assertFalse(EntityPassSelection.matches(rig, 512.0F, WHITE));
    }

    @Test
    void readsTheSubmittedTint() {
        ItemVertexColor red = new ItemVertexColor(new ColorRange(200, 255), new ColorRange(0, 255), new ColorRange(0, 0));

        assertTrue(EntityPassSelection.matches(List.of(red), 0.0F, 0xFFC80000));
        assertFalse(EntityPassSelection.matches(List.of(red), 0.0F, WHITE));
    }

    @Test
    void combinesGroups() {
        ItemSelectorGroup all = new ItemSelectorGroup(true, List.of(
                new ItemPositionYAbove(512.0F),
                new ItemVertexColor(new ColorRange(255, 255), new ColorRange(0, 255), new ColorRange(0, 255))
        ));

        assertTrue(EntityPassSelection.matches(List.of(all), 1024.0F, WHITE));
        assertFalse(EntityPassSelection.matches(List.of(all), 1024.0F, 0xFF000000));
        assertFalse(EntityPassSelection.matches(List.of(all), 0.0F, WHITE));
    }

    @Test
    void rejectsTextureMarkers() {
        assertThrows(
                IllegalArgumentException.class,
                () -> EntityPassSelection.matches(List.of(new ItemTextureMarker(1, 2, 3, 4, 4)), 0.0F, WHITE)
        );
    }
}
