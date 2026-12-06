package com.elfmcys.yesstevemodel.client.gui.options.components;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import com.elfmcys.yesstevemodel.client.gui.options.Option;
import com.elfmcys.yesstevemodel.client.gui.options.OptionRow;

import java.math.BigDecimal;
import org.lwjgl.glfw.GLFW;

public class SliderOptionRow extends OptionRow<Double> {
    private final double min;
    private final double max;
    private final double step;
    private final String suffix;
    private boolean dragging;

    public SliderOptionRow(int x, int y, int width, int height, Option<Double> option, double min, double max, double step, String suffix) {
        super(x, y, width, height, option);
        this.min = decimal(min);
        this.max = decimal(max);
        this.step = Math.abs(decimal(step));
        this.active = this.min != this.max;
        this.suffix = suffix == null ? "" : suffix;
    }

    private static double decimal(double value) {
        return Float.isFinite((float) value) ? Double.parseDouble(Float.toString((float) value)) : 0;
    }

    @Override
    protected int controlWidth() {
        return Mth.clamp(width / 2, 100, 260);
    }

    @Override
    protected void renderControl(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int cx = controlX();
        int cy = controlY();
        int cw = controlWidth();
        int ch = controlHeight();
        boolean hover = isMouseOverControl(mouseX, mouseY) || dragging;

        g.fill(cx, cy, cx + cw, cy + ch, blendBg(hover, 0x41000000));
        g.renderOutline(cx, cy, cw, ch, 0x90FFFFFF);

        double value = option.get() == null ? min : option.get();
        double range = max - min;
        double t = range == 0 ? 0 : Mth.clamp((value - min) / range, 0.0d, 1.0d);
        int fillW = (int) (t * (cw - 2));
        g.fill(cx + 1, cy + 1, cx + 1 + fillW, cy + ch - 1, 0x50FFFFFF);

        String text = BigDecimal.valueOf(decimal(value)).stripTrailingZeros().toPlainString() + suffix;
        int tw = Minecraft.getInstance().font.width(text);
        g.drawString(Minecraft.getInstance().font, Component.literal(text), cx + (cw - tw) / 2, cy + (ch - 8) / 2, 0xFFFFFFFF, true);
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        if (isMouseOverControl(mouseX, mouseY)) {
            dragging = true;
            updateFromMouse(mouseX);
        }
    }

    @Override
    protected void onDrag(double mouseX, double mouseY, double dx, double dy) {
        if (dragging) updateFromMouse(mouseX);
    }

    @Override
    public void onRelease(double mouseX, double mouseY) {
        dragging = false;
    }

    private void updateFromMouse(double mouseX) {
        int cx = controlX();
        int cw = controlWidth();
        double t = Mth.clamp((mouseX - cx - 1) / (cw - 2), 0.0d, 1.0d);
        select(t == 1 ? max : Mth.lerp(t, min, max));
    }

    private void select(double value) {
        double low = Math.min(min, max);
        double high = Math.max(min, max);
        if (step > 0 && value > low && value < high) value = step * Math.round(value / step);
        option.setPending(decimal(Mth.clamp(value, low, high)));
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (active && (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT)) {
            double increment = step > 0 ? Math.copySign(step, max - min) : (max - min) / controlWidth();
            select(option.get() + (key == GLFW.GLFW_KEY_LEFT ? -increment : increment));
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }
}
