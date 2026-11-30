package com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid;

import com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.capability.MaidCapability;
import com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.capability.MaidCapabilityProvider;
import com.elfmcys.yesstevemodel.client.gui.AnimationRouletteScreen;
import com.elfmcys.yesstevemodel.client.model.ModelAssembly;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class MaidAnimationRoulette {
    public static boolean canOpenRoulette() {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer == null) {
            return false;
        }
        HitResult hitResult = Minecraft.getInstance().hitResult;
        if (!(hitResult instanceof EntityHitResult)) {
            return false;
        }
        Entity entity = ((EntityHitResult) hitResult).getEntity();
        if (entity instanceof EntityMaid entityMaid) {
            if (!entityMaid.isYsmModel()) {
                return false;
            }
            return localPlayer.getUUID().equals(entityMaid.getOwnerUUID());
        }
        return false;
    }

    public static void openRouletteScreen() {
        HitResult hitResult = Minecraft.getInstance().hitResult;
        if (!(hitResult instanceof EntityHitResult)) {
            return;
        }
        Entity entity = ((EntityHitResult) hitResult).getEntity();
        if (entity instanceof EntityMaid) {
            MaidCapability cap = entity.getCapability(MaidCapabilityProvider.MAID_CAP);
            if (cap == null) return;
            ModelAssembly modelAssembly = cap.getModelAssembly();
            if (modelAssembly != null) {
                if (Minecraft.getInstance().screen == null) {
                    AnimationRouletteScreen.open(cap.getModelId(), modelAssembly, cap, null);
                } else if (Minecraft.getInstance().screen instanceof AnimationRouletteScreen) {
                    Minecraft.getInstance().setScreen(null);
                }
            }

        }
    }
}
