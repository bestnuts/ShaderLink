package me.bestnuts.shaderlink.fabric.render;

import net.minecraft.client.renderer.OrderedSubmitNodeCollector;

import java.util.List;

final class EntityOrderedSubmitNodeCollector extends EntityModelSubmitInterceptor {

    EntityOrderedSubmitNodeCollector(
            OrderedSubmitNodeCollector delegate,
            List<ScheduledRenderPass> passes,
            GeometryRenderTypeFactory renderTypes
    ) {
        super(delegate, passes, renderTypes);
    }
}
