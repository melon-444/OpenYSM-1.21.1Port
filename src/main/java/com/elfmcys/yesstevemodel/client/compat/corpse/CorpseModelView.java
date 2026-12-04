package com.elfmcys.yesstevemodel.client.compat.corpse;

import com.elfmcys.yesstevemodel.network.message.S2CSetModelAndTexturePacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.attachment.AttachmentType;
import com.elfmcys.yesstevemodel.YesSteveModel;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(value = Dist.CLIENT, modid = YesSteveModel.MOD_ID)
public final class CorpseModelView {
    public static final AttachmentType<CorpseModelView> TYPE = AttachmentType.builder(CorpseModelView::new).build();
    private S2CSetModelAndTexturePacket snapshot;
    private Player dummy;

    // Scoped to CorpseRenderer.render on the render thread, including its nested player render.
    static Entity renderingCorpse;

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        if (ModList.get().isLoaded("corpse")) {
            event.enqueueWork(() -> YsmCorpseRenderer.register());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void beforePlayerRender(RenderPlayerEvent.Pre event) {
        if (renderingCorpse == null || !YsmCorpseRenderer.isOwnerDummy(renderingCorpse, event.getEntity())) return;
        var view = renderingCorpse.getData(TYPE);
        if (view.dummy != event.getEntity()) {
            view.dummy = event.getEntity();
            if (view.snapshot != null) S2CSetModelAndTexturePacket.applyOnClient(view.dummy, view.snapshot);
        }
    }

    public static void receive(Entity corpse, S2CSetModelAndTexturePacket snapshot) {
        var view = corpse.getData(TYPE);
        view.snapshot = snapshot;
        if (view.dummy != null) S2CSetModelAndTexturePacket.applyOnClient(view.dummy, snapshot);
    }
}
