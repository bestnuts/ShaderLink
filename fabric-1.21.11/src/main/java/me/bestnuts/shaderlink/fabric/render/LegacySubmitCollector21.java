package me.bestnuts.shaderlink.fabric.render;

import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;

import java.util.List;

final class LegacySubmitCollector21 extends LegacyOrderedCollector21 implements SubmitNodeCollector {

    private final SubmitNodeCollector root;
    private final List<ScheduledRenderPass> passes;
    private final LegacyRenderTypeFactory21 renderTypes;

    LegacySubmitCollector21(SubmitNodeCollector root, List<ScheduledRenderPass> passes, LegacyRenderTypeFactory21 renderTypes) {
        super(root, passes, renderTypes);
        this.root = root;
        this.passes = List.copyOf(passes);
        this.renderTypes = renderTypes;
    }

    @Override
    public OrderedSubmitNodeCollector order(int order) {
        return new LegacyOrderedCollector21(root.order(order), passes, renderTypes);
    }
}
