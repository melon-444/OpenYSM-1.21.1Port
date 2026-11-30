package com.elfmcys.yesstevemodel.client.gui.button;

import com.elfmcys.yesstevemodel.client.gui.ISpecialWidget;
import com.elfmcys.yesstevemodel.client.gui.ModelSettingValue;
import com.elfmcys.yesstevemodel.geckolib3.core.AnimatableEntity;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.math.BigDecimal;

public class AnimationSlider extends AbstractSliderButton implements ISpecialWidget {
    private final Component title;
    private final AnimatableEntity<?> model;
    private final String controllerName;
    private final double min;
    private final double max;
    private final double step;
    private float modelValue;

    public AnimationSlider(int x, int y, Component title, double currentValue, AnimatableEntity<?> model, String controllerName, double step, double min, double max) {
        super(x, y, 115, 15, title, 0);
        this.title = title;
        this.model = model;
        this.controllerName = controllerName;
        this.min = modelDecimal(min);
        this.max = modelDecimal(max);
        this.step = Math.abs(modelDecimal(step));
        this.active = this.min != this.max;
        setModelValue(currentValue);
    }

    // Model metadata stores floats. Use their decimal values when snapping e.g. 0.05 increments.
    private static double modelDecimal(double number) {
        float value = (float) number;
        return Float.isFinite(value) ? Double.parseDouble(Float.toString(value)) : 0;
    }

    public void setModelValue(double currentValue) {
        double clamped = Mth.clamp(Double.isFinite(currentValue) ? currentValue : min, Math.min(min, max), Math.max(min, max));
        this.modelValue = (float) clamped;
        this.value = min == max ? 0 : (clamped - min) / (max - min);
        updateMessage();
    }

    public double getSliderValue() {
        return this.modelValue;
    }

    public String getValueString() {
        // The MoLang lexer accepts decimal literals and does not parse Java's exponent notation.
        return new BigDecimal(Float.toString(this.modelValue)).stripTrailingZeros().toPlainString();
    }

    @Override
    protected void updateMessage() {
        setMessage(title.copy().append(" ").append(getValueString()));
    }

    @Override
    public void applyValue() {
        ModelSettingValue.write(model, controllerName + "=" + getValueString());
    }

    private void selectValue(double requested) {
        double low = Math.min(min, max);
        double high = Math.max(min, max);
        if (step > 0 && requested > low && requested < high) {
            requested = step * Math.floor(requested / step + 0.5);
        }
        float previous = modelValue;
        setModelValue(requested);
        if (modelValue != previous) {
            applyValue();
        }
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        double fraction = Mth.clamp((mouseX - getX() - 4) / Math.max(1, getWidth() - 8), 0, 1);
        selectValue(fraction == 1 ? max : Mth.lerp(fraction, min, max));
    }

    @Override
    protected void onDrag(double mouseX, double mouseY, double dragX, double dragY) {
        onClick(mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (active && (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_RIGHT)) {
            double increment = step > 0 ? Math.copySign(step, max - min) : (max - min) / Math.max(1, getWidth() - 8);
            selectValue(modelDecimal(modelValue) + (keyCode == GLFW.GLFW_KEY_LEFT ? -increment : increment));
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
