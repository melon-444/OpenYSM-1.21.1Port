package com.elfmcys.yesstevemodel.client.event;

import com.elfmcys.yesstevemodel.client.ClientModelManager;
import com.elfmcys.yesstevemodel.YesSteveModel;
import com.elfmcys.yesstevemodel.network.NetworkHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber({Dist.CLIENT})
public class ClientPlayerJoinNotification {

    private static boolean notified = false;

    @SubscribeEvent
    public static void onPlayerLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        if (notified) {
            return;
        }
        ClientModelManager.runPendingModelCallback();
        notified = true;
        if (!YesSteveModel.isAvailable()) {
            YesSteveModel.sendUnavailableMessage();
        } else {
            if (ClientModelManager.usesLocalCatalog()) {
                ClientModelManager.loadLocalCatalog(event.getConnection());
                return;
            }
            if (Minecraft.getInstance().isLocalServer()) {
                return;
            }
            var connection = event.getConnection();
            long timeout = Math.round(com.elfmcys.yesstevemodel.config.GeneralConfig.HANDSHAKE_TIMEOUT.get() * 1000);
            Thread thread = new Thread(() -> {
                try {
                    Thread.sleep(timeout);
                    Minecraft.getInstance().execute(() -> {
                        LocalPlayer localPlayer = Minecraft.getInstance().player;
                        if (localPlayer != null && localPlayer.connection.getConnection() == connection && localPlayer.connection.isAcceptingMessages() && !NetworkHandler.isConnectionValid(localPlayer.connection.getConnection())) {
                            ClientModelManager.loadLocalCatalog(connection);
                            localPlayer.sendSystemMessage(Component.translatable("message.yes_steve_model.client.server_not_found"));
                        }
                    });
                } catch (InterruptedException e) {
                }
            });
            thread.setDaemon(true);
            thread.start();
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        if (notified) {
            notified = false;
            if (!YesSteveModel.isAvailable()) {
                return;
            }
            ClientModelManager.resetSync();
        }
    }
}