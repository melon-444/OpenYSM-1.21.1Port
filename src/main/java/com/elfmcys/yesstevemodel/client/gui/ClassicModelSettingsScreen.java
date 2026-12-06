package com.elfmcys.yesstevemodel.client.gui;

import com.elfmcys.yesstevemodel.client.gui.button.AnimationSlider;
import com.elfmcys.yesstevemodel.client.gui.custom.AbstractConfig;
import com.elfmcys.yesstevemodel.client.gui.custom.ExtraAnimationButtons;
import com.elfmcys.yesstevemodel.client.gui.custom.configs.CheckboxConfig;
import com.elfmcys.yesstevemodel.client.gui.custom.configs.RadioConfig;
import com.elfmcys.yesstevemodel.client.gui.custom.configs.RangeConfig;
import com.elfmcys.yesstevemodel.client.model.ModelAssembly;
import com.elfmcys.yesstevemodel.geckolib3.core.AnimatableEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.stream.IntStream;

final class ClassicModelSettingsScreen extends Screen {
    private final ModelAssembly model;
    private final AnimatableEntity<?> animatable;
    @Nullable private final Screen parent;
    private final List<ExtraAnimationButtons> groups;
    private ExtraAnimationButtons selected;
    private SettingsList list;
    private int previewLeft;
    private int panelRight;
    private float zoom = 1;

    ClassicModelSettingsScreen(ModelAssembly model, AnimatableEntity<?> animatable, @Nullable Screen parent, @Nullable String groupId) {
        super(Component.translatable("gui.yes_steve_model.model_settings.title"));
        this.model = model;
        this.animatable = animatable;
        this.parent = parent;
        groups = model.getModelData().getModelProperties().getExtraAnimationButtons().values().stream()
                .sorted(Comparator.comparing(ExtraAnimationButtons::getId)).toList();
        selected = groups.stream().filter(group -> group.getId().equals(groupId)).findFirst().orElse(groups.getFirst());
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(width - 16, 600);
        int left = (width - panelWidth) / 2;
        panelRight = left + panelWidth;
        int previewWidth = animatable.getEntity() instanceof LivingEntity ? Math.min(190, panelWidth / 3) : 0;
        previewLeft = panelRight - previewWidth;
        int listWidth = previewLeft - left;
        list = addRenderableWidget(new SettingsList(minecraft, listWidth, height - 80, left));
        CycleButton<ExtraAnimationButtons> selector = CycleButton.builder(this::groupName)
                .withValues(groups).withInitialValue(selected).displayOnlyValue()
                .create(left + 6, 23, listWidth - 12, 20, title, (button, group) -> showGroup(group));
        selector.active = groups.size() > 1;
        addRenderableWidget(selector);
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(width / 2 - 50, height - 26, 100, 20).build());
        showGroup(selected);
    }

    private Component groupName(ExtraAnimationButtons group) {
        String name = group.getName();
        return localized("properties.extra_animation_buttons." + group.getId() + ".name",
                name == null || name.isBlank() ? group.getId() : name);
    }

    private Component localized(String key, @Nullable String fallback) {
        return Component.literal(ModelMetadataPresenter.getLocalizedModelString(model, key, fallback == null ? "" : fallback));
    }

    private void showGroup(ExtraAnimationButtons group) {
        selected = group;
        list.resetRows();
        AbstractConfig[] forms = group.getConfigForms();
        for (int i = 0; i < forms.length; i++) {
            String key = "properties.extra_animation_buttons.%s.config_forms.%d.".formatted(group.getId(), i);
            addForm(forms[i], key);
        }
    }

    private void addForm(AbstractConfig form, String key) {
        if (form == null || form.getValue() == null || form.getValue().isBlank()) return;
        Component label = localized(key + "title", form.getTitle());
        String expression = form.getValue();
        AbstractWidget widget;
        DoubleConsumer initialize;
        if (form instanceof RangeConfig range) {
            AnimationSlider slider = new AnimationSlider(0, 0, label, 0, animatable, expression,
                    range.getStep(), range.getMin(), range.getMax());
            widget = slider;
            initialize = slider::setModelValue;
        } else if (form instanceof CheckboxConfig) {
            CycleButton<Boolean> toggle = CycleButton.onOffBuilder(false).create(label, (button, state) ->
                    ModelSettingValue.write(animatable, expression + (state ? "=1" : "=0")));
            widget = toggle;
            initialize = value -> toggle.setValue(value > 0);
        } else if (form instanceof RadioConfig radio && !radio.getLabels().isEmpty()) {
            var labels = radio.getLabels();
            CycleButton<Integer> choices = CycleButton.<Integer>builder(index ->
                            localized(key + "labels." + index, labels.getKeyAt(index)))
                    .withValues(IntStream.range(0, labels.size()).boxed().toList())
                    .create(label, (button, index) -> ModelSettingValue.write(animatable, labels.getValueAt(index)));
            widget = choices;
            initialize = value -> {
                long index = Math.round(value);
                choices.setValue(index >= 0 && index < labels.size() ? (int) index : 0);
            };
        } else {
            return;
        }
        Component description = localized(key + "description", form.getDescription());
        if (!description.getString().isBlank()) widget.setTooltip(Tooltip.create(description));
        SettingRow row = list.append(widget);
        // Reads run with the model's next animation update. Keep form order and preserve newer input.
        ModelSettingValue.read(animatable, expression, value -> {
            if (!row.interacted) initialize.accept(value);
        });
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);
        if (animatable.getEntity() instanceof LivingEntity entity) {
            int bottom = height - 32;
            graphics.fill(previewLeft, 23, panelRight, bottom, 0x66000000);
            int scale = Math.max(1, (int) (Math.min(panelRight - previewLeft, bottom - 23) * 0.44f * zoom));
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, previewLeft, 23, panelRight, bottom,
                    scale, 0, mouseX, mouseY, entity);
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (x >= previewLeft && x < panelRight && y >= 23 && y < height - 32 && dy != 0) {
            zoom = Mth.clamp(zoom + (float) dy * 0.1f, 0.3f, 3f);
            return true;
        }
        return super.mouseScrolled(x, y, dx, dy);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static class SettingsList extends ContainerObjectSelectionList<SettingRow> {
        SettingsList(Minecraft minecraft, int width, int height, int left) {
            super(minecraft, width, height, 46, 24);
            setX(left);
        }

        @Override
        public int getRowWidth() {
            return getWidth() - 28;
        }

        void resetRows() {
            setFocused(null);
            clearEntries();
            setScrollAmount(0);
        }

        SettingRow append(AbstractWidget widget) {
            SettingRow row = new SettingRow(widget);
            addEntry(row);
            return row;
        }
    }

    private static class SettingRow extends ContainerObjectSelectionList.Entry<SettingRow> {
        private final AbstractWidget widget;
        private boolean interacted;

        SettingRow(AbstractWidget widget) {
            this.widget = widget;
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                           int mouseX, int mouseY, boolean hovered, float partialTick) {
            widget.setWidth(width);
            widget.setPosition(left, top + (height - widget.getHeight()) / 2);
            widget.render(graphics, mouseX, mouseY, partialTick);
        }

        @Override
        public boolean mouseClicked(double x, double y, int button) {
            boolean handled = super.mouseClicked(x, y, button);
            interacted |= handled;
            return handled;
        }

        @Override
        public boolean keyPressed(int key, int scanCode, int modifiers) {
            boolean handled = super.keyPressed(key, scanCode, modifiers);
            interacted |= handled;
            return handled;
        }

        @Override
        public List<AbstractWidget> children() {
            return List.of(widget);
        }

        @Override
        public List<AbstractWidget> narratables() {
            return children();
        }
    }
}
