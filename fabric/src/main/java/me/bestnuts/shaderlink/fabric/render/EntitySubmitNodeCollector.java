package me.bestnuts.shaderlink.fabric.render;

import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;

import java.util.List;

final class EntitySubmitNodeCollector extends EntityModelSubmitInterceptor implements SubmitNodeCollector {

    private final SubmitNodeCollector root;

    EntitySubmitNodeCollector(
            SubmitNodeCollector delegate,
            List<ScheduledRenderPass> passes,
            GeometryRenderTypeFactory renderTypes
    ) {
        super(delegate, passes, renderTypes);
        this.root = delegate;
    }

    @Override
    public OrderedSubmitNodeCollector order(int order) {
        return new EntityOrderedSubmitNodeCollector(root.order(order), passes(), renderTypes());
    }
}
