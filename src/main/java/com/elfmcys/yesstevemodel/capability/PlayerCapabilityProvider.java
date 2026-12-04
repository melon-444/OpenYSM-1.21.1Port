package com.elfmcys.yesstevemodel.capability;

import com.elfmcys.yesstevemodel.YesSteveModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.EntityCapability;
import net.neoforged.neoforge.capabilities.ICapabilityProvider;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
import com.elfmcys.yesstevemodel.client.compat.corpse.CorpseModelView;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@OnlyIn(Dist.CLIENT)
public final class PlayerCapabilityProvider implements ICapabilityProvider<Entity, Void, PlayerCapability> {

    public static final EntityCapability<PlayerCapability, Void> PLAYER_CAP =
            EntityCapability.createVoid(ResourceLocation.fromNamespaceAndPath(YesSteveModel.MOD_ID, "animatable"), PlayerCapability.class);

    public static final PlayerCapabilityProvider INSTANCE = new PlayerCapabilityProvider();

    // Render-only players never enter or leave a level. Their animation state belongs to the instance.
    private static final AttachmentType<PlayerCapability> ANIMATION = AttachmentType.builder(holder -> {
        Player player = (Player) holder;
        PlayerCapability cap = new PlayerCapability(player);
        if (player instanceof LocalPlayer && PlayerCapabilityProvider.persistedModelId != null) {
            cap.initModelWithTexture(PlayerCapabilityProvider.persistedModelId, PlayerCapabilityProvider.persistedTextureName);
        }
        return cap;
    }).build();

    private static volatile String persistedModelId;
    private static volatile String persistedTextureName;

    public static void savePersistedModel(String modelId, String textureName) {
        persistedModelId = modelId;
        persistedTextureName = textureName;
    }

    private PlayerCapabilityProvider() {
    }

    @Override
    @Nullable
    public PlayerCapability getCapability(@NotNull Entity entity, Void context) {
        return entity instanceof Player ? entity.getData(ANIMATION) : null;
    }

    @EventBusSubscriber(value = Dist.CLIENT, modid = YesSteveModel.MOD_ID)
    private static class CleanupHandler {
        @SubscribeEvent
        public static void registerAttachments(RegisterEvent event) {
            event.register(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, registry -> {
                registry.register(ResourceLocation.fromNamespaceAndPath(YesSteveModel.MOD_ID, "player_animation"), ANIMATION);
                registry.register(ResourceLocation.fromNamespaceAndPath(YesSteveModel.MOD_ID, "corpse_view"), CorpseModelView.TYPE);
            });
        }

        @SubscribeEvent
        public static void onPlayerLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            var player = event.getPlayer();
            if (player != null) {
                PlayerCapability cap = player.getCapability(PLAYER_CAP);
                if (cap != null && cap.isModelReady()) {
                    savePersistedModel(cap.getModelId(), cap.currentTextureName);
                }
            }
        }
    }
}
