package com.elfmcys.yesstevemodel.client.compat.corpse;

import com.elfmcys.yesstevemodel.YesSteveModel;
import com.elfmcys.yesstevemodel.capability.ModelInfoCapabilityProvider;
import com.elfmcys.yesstevemodel.model.ServerModelManager;
import com.elfmcys.yesstevemodel.network.NetworkHandler;
import com.elfmcys.yesstevemodel.network.message.S2CSetModelAndTexturePacket;
import com.elfmcys.yesstevemodel.network.message.S2CSyncPlayerStatePacket;
import de.maxhenkel.corpse.entities.CorpseEntity;
import it.unimi.dsi.fastutil.objects.Object2FloatOpenHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = YesSteveModel.MOD_ID)
public final class CorpseEvents {
    private static final ResourceLocation CORPSE = ResourceLocation.fromNamespaceAndPath("corpse", "corpse");
    private static final String KEY = "yes_steve_model:death_appearance";

    public static boolean isCorpse(Entity entity) {
        return CORPSE.equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && !event.loadedFromDisk()
                && isCorpse(event.getEntity()) && YesSteveModel.isAvailable()
                && !event.getEntity().getPersistentData().contains(KEY)) {
            OptionalCorpse.captureOwner(level, event.getEntity());
        }
    }

    private static final class OptionalCorpse {
        static void captureOwner(ServerLevel level, Entity entity) {
            CorpseEntity corpse = (CorpseEntity) entity;
            corpse.getCorpseUUID().map(level.getServer().getPlayerList()::getPlayer)
                    .ifPresent(owner -> capture(owner, corpse));
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && isCorpse(event.getTarget())
                && YesSteveModel.isAvailable() && viewer.connection.hasChannel(S2CSetModelAndTexturePacket.TYPE)) {
            sync(event.getTarget(), viewer);
        }
    }

    private static void capture(Player owner, Entity corpse) {
        var info = owner.getCapability(ModelInfoCapabilityProvider.MODEL_INFO_CAP);
        if (info == null) return;
        var tag = new CompoundTag();
        tag.putString("model", info.getModelId());
        tag.putString("texture", info.getSelectTexture());
        tag.putBoolean("disabled", info.isDisabled());
        var variables = new CompoundTag();
        info.getMolangVars().ifPresent(values -> values.object2FloatEntrySet()
                .forEach(entry -> variables.putFloat(entry.getKey(), entry.getFloatValue())));
        tag.put("variables", variables);
        corpse.getPersistentData().put(KEY, tag);
    }

    private static void sync(Entity corpse, ServerPlayer viewer) {
        var persistent = corpse.getPersistentData();
        if (!persistent.contains(KEY, Tag.TAG_COMPOUND)) return;
        var tag = persistent.getCompound(KEY);
        String model = tag.getString("model");
        var state = new S2CSyncPlayerStatePacket(corpse.getId());
        state.markFullSync();
        ServerModelManager.getModelDefinition(model).ifPresent(definition -> {
            var values = new Object2FloatOpenHashMap<String>();
            var variables = tag.getCompound("variables");
            variables.getAllKeys().forEach(key -> values.put(key, variables.getFloat(key)));
            state.setMolangVars(definition.getLoadedModelData().getHashId(), values);
        });
        NetworkHandler.sendToClientPlayer(new S2CSetModelAndTexturePacket(corpse.getId(), model,
                tag.getString("texture"), tag.getBoolean("disabled"), state), viewer);
    }
}
