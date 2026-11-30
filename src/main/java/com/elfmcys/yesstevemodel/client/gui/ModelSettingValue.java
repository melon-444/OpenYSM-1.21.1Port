package com.elfmcys.yesstevemodel.client.gui;

import com.elfmcys.yesstevemodel.YesSteveModel;
import com.elfmcys.yesstevemodel.config.ServerConfig;
import com.elfmcys.yesstevemodel.geckolib3.core.AnimatableEntity;
import com.elfmcys.yesstevemodel.geckolib3.resource.GeckoLibCache;
import com.elfmcys.yesstevemodel.molang.parser.ParseException;
import com.elfmcys.yesstevemodel.network.NetworkHandler;
import com.elfmcys.yesstevemodel.network.message.C2SRequestExecuteMolangPacket;
import net.minecraft.client.Minecraft;

import java.util.function.DoubleConsumer;

public final class ModelSettingValue {
    private ModelSettingValue() {
    }

    static void read(AnimatableEntity<?> model, String expression, DoubleConsumer consumer) {
        try {
            model.executeExpression(GeckoLibCache.parseSimpleExpression(expression), true, false, result -> {
                double value = parseValue(result);
                Minecraft.getInstance().execute(() -> consumer.accept(value));
            });
        } catch (ParseException e) {
            YesSteveModel.LOGGER.warn("Invalid model setting expression {}", expression, e);
        }
    }

    private static double parseValue(String result) {
        if ("true".equalsIgnoreCase(result)) return 1;
        if (result == null) return 0;
        try {
            double value = Double.parseDouble(result);
            return Double.isFinite(value) ? value : 0;
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    public static void write(AnimatableEntity<?> model, String expression) {
        try {
            model.executeExpression(GeckoLibCache.parseSimpleExpression(expression), true, false, null);
            if (!GeckoLibCache.isRoamingVariableAssignment(expression) && NetworkHandler.isClientConnected()
                    && !ServerConfig.LOW_BANDWIDTH_USAGE.get()) {
                NetworkHandler.sendToServer(new C2SRequestExecuteMolangPacket(expression, model.getEntity().getId()));
            }
        } catch (ParseException e) {
            YesSteveModel.LOGGER.warn("Invalid model setting expression {}", expression, e);
        }
    }
}
