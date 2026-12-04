package com.elfmcys.yesstevemodel.client.compat.corpse;

import com.mojang.blaze3d.vertex.PoseStack;
import de.maxhenkel.corpse.Main;
import de.maxhenkel.corpse.entities.CorpseEntity;
import de.maxhenkel.corpse.entities.CorpseRenderer;
import de.maxhenkel.corpse.entities.DummyPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

final class YsmCorpseRenderer extends CorpseRenderer {
    private YsmCorpseRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    static void register() {
        EntityRenderers.register(Main.CORPSE_ENTITY_TYPE.get(), YsmCorpseRenderer::new);
    }

    static boolean isOwnerDummy(Entity corpse, Player player) {
        return player instanceof DummyPlayer && ((CorpseEntity) corpse).getCorpseUUID()
                .filter(player.getUUID()::equals).isPresent();
    }

    @Override
    public void render(CorpseEntity corpse, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        Entity previous = CorpseModelView.renderingCorpse;
        CorpseModelView.renderingCorpse = corpse;
        try {
            super.render(corpse, yaw, partialTick, pose, buffers, light);
        } finally {
            CorpseModelView.renderingCorpse = previous;
        }
    }
}
