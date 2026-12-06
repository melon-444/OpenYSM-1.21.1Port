package com.elfmcys.yesstevemodel.client.gui;

import com.elfmcys.yesstevemodel.client.event.AnimationLockEvent;
import com.elfmcys.yesstevemodel.client.gui.custom.ExtraAnimationButtons;
import com.elfmcys.yesstevemodel.capability.PlayerCapability;
import com.elfmcys.yesstevemodel.capability.PlayerCapabilityProvider;
import com.elfmcys.yesstevemodel.resource.models.ModelProperties;
import com.elfmcys.yesstevemodel.client.gui.button.FlatColorButton;
import com.elfmcys.yesstevemodel.client.input.AnimationRouletteKey;
import com.elfmcys.yesstevemodel.client.input.ExtraAnimationKey;
import com.elfmcys.yesstevemodel.client.model.ModelAssembly;
import com.elfmcys.yesstevemodel.config.GeneralConfig;
import com.elfmcys.yesstevemodel.geckolib3.core.AnimatableEntity;
import com.elfmcys.yesstevemodel.geckolib3.core.molang.util.StringPool;
import com.elfmcys.yesstevemodel.network.NetworkHandler;
import com.elfmcys.yesstevemodel.network.message.C2SPlayAnimationPacket;
import com.elfmcys.yesstevemodel.util.data.OrderedStringMap;
import com.google.common.collect.Lists;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.MutablePair;
import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.*;

@OnlyIn(Dist.CLIENT)
public class AnimationRouletteScreen extends Screen {

    private static final String SUBMENU_PREFIX = "#";

    private static final String RETURN_KEY = "#return";

    private static final LinkedList<Pair<String, Integer>> navigationStack = Lists.newLinkedList();

    private static String lastModelId = StringPool.EMPTY;

    private int centerX;

    private int centerY;

    private int hoveredIndex;

    private int hoveredConfigIndex;

    private Pair<String, Integer> currentNavEntry;

    private final OrderedStringMap<String, String> currentProperties;

    private final Map<String, ExtraAnimationButtons> renderGroups;

    private final Map<String, OrderedStringMap<String, String>> textProperties;

    private final ModelProperties timingConfig;

    private final AnimatableEntity<?> animatableModel;

    private final ModelAssembly renderContext;

    public AnimationRouletteScreen(Map<String, ExtraAnimationButtons> map, Map<String, OrderedStringMap<String, String>> map2, ModelAssembly modelAssembly, AnimatableEntity<?> animatableEntity) {
        super(Component.literal("Animation Roulette GUI"));
        this.hoveredIndex = -1;
        this.hoveredConfigIndex = -1;
        this.renderContext = modelAssembly;
        this.timingConfig = modelAssembly.getModelData().getModelProperties();
        this.animatableModel = animatableEntity;
        this.textProperties = map2;
        this.renderGroups = map;
        this.currentNavEntry = navigationStack.peekLast();
        if (this.currentNavEntry != null && this.textProperties.containsKey(this.currentNavEntry.getLeft())) {
            this.currentProperties = this.textProperties.get(this.currentNavEntry.getLeft());
            return;
        }
        this.currentProperties = this.timingConfig.getExtraAnimation();
        navigationStack.clear();
        navigationStack.add(MutablePair.of(StringPool.EMPTY, this.currentNavEntry == null ? 0 : this.currentNavEntry.getRight()));
        this.currentNavEntry = navigationStack.peekLast();
    }

    public AnimationRouletteScreen(String str, ModelAssembly modelAssembly, AnimatableEntity<?> animatableEntity) {
        super(Component.literal("Animation Roulette GUI"));
        this.hoveredIndex = -1;
        this.hoveredConfigIndex = -1;
        this.renderContext = modelAssembly;
        this.timingConfig = modelAssembly.getModelData().getModelProperties();
        this.animatableModel = animatableEntity;
        this.textProperties = this.timingConfig.getExtraAnimationClassify();
        this.renderGroups = this.timingConfig.getExtraAnimationButtons();
        if (!lastModelId.equals(str)) {
            navigationStack.clear();
            lastModelId = str;
        }
        if (navigationStack.isEmpty()) {
            navigationStack.add(MutablePair.of(StringPool.EMPTY, 0));
        }
        this.currentNavEntry = navigationStack.peekLast();
        if (this.textProperties.containsKey(this.currentNavEntry.getLeft())) {
            this.currentProperties = this.textProperties.get(this.currentNavEntry.getLeft());
            return;
        }
        this.currentProperties = this.timingConfig.getExtraAnimation();
        navigationStack.clear();
        navigationStack.add(MutablePair.of(StringPool.EMPTY, this.currentNavEntry.getRight()));
        this.currentNavEntry = navigationStack.peekLast();
    }

    public static void open(String modelId, ModelAssembly model, AnimatableEntity<?> entity, @Nullable Screen parent) {
        ModelProperties properties = model.getModelData().getModelProperties();
        if (!properties.getExtraAnimation().isEmpty()) {
            Minecraft.getInstance().setScreen(GeneralConfig.effectiveModernRoulette() ? new ModernAnimationRouletteScreen(modelId, model, entity) : new AnimationRouletteScreen(modelId, model, entity));
        } else if (!properties.getExtraAnimationButtons().isEmpty()) {
            openSettings(model, entity, parent, null);
        }
    }

    public void init() {
        clearWidgets();
        this.centerX = (this.width / 2) - 70;
        this.centerY = (this.height / 2) - 8;
        if (this.currentProperties.size() < (this.currentNavEntry.getRight() * 8) + 1) {
            this.currentNavEntry.setValue(0);
        }
        if (this.currentProperties.size() <= this.hoveredIndex) {
            this.hoveredIndex = 0;
        }
        if (this.animatableModel.getEntity() instanceof Player) {
            addRenderableWidget(new FlatColorButton(this.centerX - 20, this.centerY - 10, 40, 20, Component.empty(), button -> {
                AnimationLockEvent.toggleLock();
            }) {
                @NotNull
                public Component getMessage() {
                    if (AnimationLockEvent.isLocked()) {
                        return Component.translatable("gui.yes_steve_model.roulette.lock_on");
                    }
                    return Component.translatable("gui.yes_steve_model.roulette.lock_off");
                }
            });
        } else {
            addRenderableWidget(new FlatColorButton(this.centerX - 20, this.centerY - 10, 40, 20, Component.translatable("gui.yes_steve_model.roulette.stop"), button2 -> {
                NetworkHandler.sendToServer(C2SPlayAnimationPacket.createWithIndex(this.animatableModel.getEntity().getId()));
                onClose();
            }));
        }
        addRenderableWidget(new FlatColorButton(this.centerX + 125, this.centerY - 102, 30, 30, Component.literal("<"), button3 -> {
            previousPage();
        }));
        addRenderableWidget(new FlatColorButton(this.centerX + 240, this.centerY - 102, 30, 30, Component.literal(">"), button4 -> {
            nextPage();
        }));
        addRenderableWidget(new FlatColorButton(this.centerX + 125, this.centerY - 70, 145, 22, Component.translatable("gui.yes_steve_model.model.return"), button5 -> {
            navigateBack();
        }));
        if (!this.renderGroups.isEmpty()) {
            addRenderableWidget(new FlatColorButton(this.centerX + 125, this.centerY - 44, 145, 20,
                    Component.translatable("gui.yes_steve_model.model_settings.title"), button -> showConfigGroup(null)));
        }
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderRadialBackground(guiGraphics.pose(), mouseX, mouseY);
        guiGraphics.drawCenteredString(this.font, Component.translatable("gui.yes_steve_model.roulette.path", StringUtils.joinWith(" > ", navigationStack.stream().map(Pair::getLeft).toArray())), this.centerX + 195, this.centerY - 100, 16777215);
        renderRadialButtons(guiGraphics);
        renderPageInfo(guiGraphics);
        for (var renderable : this.renderables) {
            renderable.render(guiGraphics, mouseX, mouseY, partialTick);
        }
        renderHoverTooltip(guiGraphics, mouseX, mouseY);
    }

    private void renderHoverTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (-1 < this.hoveredIndex && this.hoveredIndex < this.currentProperties.size()) {
            String str = ModelMetadataPresenter.getLocalizedModelString(this.renderContext, "properties.extra_animation.%s.desc".formatted(this.currentProperties.getKeyAt(this.hoveredIndex)), StringPool.EMPTY);
            if (StringUtils.isNotBlank(str)) {
                guiGraphics.renderTooltip(this.font, this.font.split(Component.literal(str), 240), mouseX, mouseY);
            }
        }
    }

    private void renderPageInfo(GuiGraphics guiGraphics) {
        guiGraphics.fill(this.centerX + 157, this.centerY - 87, this.centerX + 238, this.centerY - 72, 0, -822083584);
        if (ChatFormatting.AQUA.getColor() != null) {
            guiGraphics.drawCenteredString(this.font, String.format("%d/%d", this.currentNavEntry.getRight() + 1, ((this.currentProperties.size() - 1) / 8) + 1), this.centerX + 197, this.centerY - 83, ChatFormatting.AQUA.getColor());
        }
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY < 0) nextPage();
        if (scrollY > 0) previousPage();
        return scrollY != 0;
    }

    private void previousPage() {
        this.currentNavEntry.setValue(Math.max(0, this.currentNavEntry.getRight() - 1));
    }

    private void nextPage() {
        if (this.currentProperties.size() > (this.currentNavEntry.getRight() + 1) * 8) {
            this.currentNavEntry.setValue(this.currentNavEntry.getRight() + 1);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (-1 < this.hoveredIndex && this.hoveredIndex < this.currentProperties.size()) {
            getMinecraft().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
            String str = this.currentProperties.getKeyAt(this.hoveredIndex);
            if (RETURN_KEY.equals(str)) {
                navigateBack();
            } else if (str.startsWith(SUBMENU_PREFIX)) {
                navigateToSubmenu(str);
            } else {
                playAnimation(str);
            }
            return true;
        } else if (-1 < this.hoveredConfigIndex && this.hoveredConfigIndex < this.currentProperties.size()) {
            getMinecraft().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
            String str2 = this.currentProperties.getValueAt(this.hoveredConfigIndex);
            if (str2.startsWith(SUBMENU_PREFIX)) {
                String strSubstring = str2.substring(SUBMENU_PREFIX.length());
                if (this.renderGroups.containsKey(strSubstring)) {
                    showConfigGroup(strSubstring);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (AnimationRouletteKey.KEY_ROULETTE.matches(keyCode, scanCode) && AnimationRouletteKey.KEY_ROULETTE.getKeyModifier().isActive(null)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void showConfigGroup(@Nullable String id) {
        openSettings(renderContext, animatableModel, this, id);
    }

    private static void openSettings(ModelAssembly model, AnimatableEntity<?> entity, @Nullable Screen parent, @Nullable String group) {
        Minecraft.getInstance().setScreen(GeneralConfig.ROULETTE_SETTINGS_MODE.get() == GeneralConfig.RouletteSettingsMode.CLASSIC
                ? new ClassicModelSettingsScreen(model, entity, parent, group)
                : new ModelSettingsScreen(model, entity, parent, group));
    }

    private void playAnimation(String str) {
        LocalPlayer localPlayer = getMinecraft().player;
        if (NetworkHandler.isClientConnected()) {
            Pair<String, Integer> pairPeekLast = navigationStack.peekLast();
            String str2 = StringPool.EMPTY;
            if (pairPeekLast != null && StringUtils.isNotBlank(pairPeekLast.getLeft())) {
                str2 = pairPeekLast.getLeft();
            }
            Entity entity = this.animatableModel.getEntity();
            if (entity instanceof Player) {
                NetworkHandler.sendToServer(new C2SPlayAnimationPacket(this.hoveredIndex, str2));
            } else {
                NetworkHandler.sendToServer(new C2SPlayAnimationPacket(this.hoveredIndex, str2, entity.getId()));
            }
        } else if (localPlayer != null) {
            PlayerCapability cap = localPlayer.getCapability(PlayerCapabilityProvider.PLAYER_CAP);
            if (cap != null) {
                cap.requestModelSwitch(str);
            }
        }
        if (localPlayer != null && GeneralConfig.PRINT_ANIMATION_ROULETTE_MSG.get()) {
            localPlayer.sendSystemMessage(Component.translatable("message.yes_steve_model.model.animation_roulette.play", str));
        }
        getMinecraft().setScreen(null);
    }

    private void navigateToSubmenu(String str) {
        if (navigationStack.size() > 5) {
            LocalPlayer localPlayer = getMinecraft().player;
            if (localPlayer != null) {
                localPlayer.sendSystemMessage(Component.translatable("gui.yes_steve_model.roulette.too_long"));
                return;
            }
            return;
        }
        String strSubstring = str.substring(SUBMENU_PREFIX.length());
        if (this.textProperties.get(strSubstring) != null) {
            navigationStack.addLast(MutablePair.of(strSubstring, 0));
            getMinecraft().setScreen(new AnimationRouletteScreen(this.renderGroups, this.textProperties, this.renderContext, this.animatableModel));
        }
    }

    private void navigateBack() {
        if (navigationStack.size() > 1) {
            navigationStack.removeLast();
            getMinecraft().setScreen(new AnimationRouletteScreen(this.renderGroups, this.textProperties, this.renderContext, this.animatableModel));
            return;
        }
        getMinecraft().setScreen(null);
    }

    public static void setInitialSubmenu(String str) {
        navigationStack.clear();
        navigationStack.addLast(MutablePair.of(StringPool.EMPTY, 0));
        navigationStack.addLast(MutablePair.of(str, 0));
    }

    public boolean isPauseScreen() {
        return false;
    }

    private void renderRadialButtons(GuiGraphics guiGraphics) {
        float angle = 0.3926991f;
        int size = this.currentProperties.size() - (this.currentNavEntry.getRight() * 8);
        for (int i = 0; i < Math.min(8, size); i++) {
            int iIntValue = i + (this.currentNavEntry.getRight() * 8);
            int iCos = (int) (this.centerX + (65 * Mth.cos(angle)));
            float fSin = this.centerY + (65 * Mth.sin(angle));
            Objects.requireNonNull(this.font);
            int labelY = (int) (fSin - (9.0f / 2.0f));
            String str = this.currentProperties.getValueAt(iIntValue);
            boolean zStartsWith = this.currentProperties.getKeyAt(iIntValue).startsWith(SUBMENU_PREFIX);
            if (str.startsWith(SUBMENU_PREFIX)) {
                String strSubstring = str.substring(SUBMENU_PREFIX.length());
                if (this.renderGroups.containsKey(strSubstring)) {
                    str = this.renderGroups.get(strSubstring).getName();
                    int iCos2 = (int) (this.centerX + (35 * Mth.cos(angle)));
                    float fSin2 = this.centerY + (35 * Mth.sin(angle));
                    Objects.requireNonNull(this.font);
                    guiGraphics.drawCenteredString(this.font, Component.literal("⚙").withStyle(ChatFormatting.BOLD, ChatFormatting.GOLD), iCos2, (int) (fSin2 - (9.0f / 2.0f)), 16777215);
                }
            }
            if (StringUtils.isNoneBlank(str)) {
                renderWrappedLabel(guiGraphics, Component.literal(ModelMetadataPresenter.getLocalizedModelString(this.renderContext, "properties.extra_animation.%s".formatted(this.currentProperties.getKeyAt(iIntValue)), str)), iCos, labelY, zStartsWith);
            } else {
                guiGraphics.drawCenteredString(this.font, Component.literal(ModelMetadataPresenter.getLocalizedModelString(this.renderContext, "properties.extra_animation.%s".formatted(this.currentProperties.getKeyAt(iIntValue)), String.valueOf(iIntValue))), iCos, labelY - 8, 15986656);
            }
            if (this.currentNavEntry.getRight() == 0 && navigationStack.size() == 1) {
                renderKeyBindings(guiGraphics, iIntValue, iCos, labelY);
            }
            angle += 0.7853982f;
        }
    }

    private void renderKeyBindings(GuiGraphics guiGraphics, int slotIndex, int x, int y) {
        MutableComponent mutableComponentWithStyle = Component.literal("[ ").withStyle(ChatFormatting.YELLOW);
        KeyMapping keyMapping = ExtraAnimationKey.KEY_MAPPINGS.get(slotIndex);
        if (keyMapping.getKey() == InputConstants.UNKNOWN) {
            mutableComponentWithStyle.append(Component.translatable("key.yes_steve_model.extra_animation.none"));
        } else {
            mutableComponentWithStyle.append(keyMapping.getTranslatedKeyMessage());
        }
        mutableComponentWithStyle.append(" ]");
        guiGraphics.drawCenteredString(this.font, mutableComponentWithStyle, x, y + 4, 15986656);
    }

    private void renderWrappedLabel(GuiGraphics guiGraphics, MutableComponent mutableComponent, int x, int y, boolean isSubmenu) {
        Objects.requireNonNull(this.font);
        if (isSubmenu) {
            mutableComponent = mutableComponent.withStyle(ChatFormatting.RED);
        }
        List<FormattedCharSequence> listSplit = this.font.split(mutableComponent, 50);
        int lineY = (y - (listSplit.size() * 9)) + 2;
        if (this.currentNavEntry.getRight() != 0 || navigationStack.size() > 1) {
            lineY += 9;
        }
        for (FormattedCharSequence formattedCharSequence : listSplit) {
            guiGraphics.drawCenteredString(this.font, formattedCharSequence, x, lineY, 15986656);
            lineY += 9;
        }
    }

    private void renderRadialBackground(PoseStack poseStack, int mouseX, int mouseY) {
        // Rendering temporarily disabled - Tesselator/BufferBuilder API changed in 1.21.1
        if (this.currentProperties.isEmpty()) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder builder = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix4fPose = poseStack.last().pose();
        float pointerAngle = (float) Mth.atan2(mouseY - this.centerY, mouseX - this.centerX);
        if (pointerAngle < 0.0f) {
            pointerAngle = 6.2831855f + pointerAngle;
        }
        float pointerRadius = Mth.sqrt(Mth.square(mouseY - this.centerY) + Mth.square(mouseX - this.centerX));
        boolean hoveredAny = false;
        boolean hoveredConfig = false;
        for (int i = 0; i < Math.min(8, this.currentProperties.size() - (this.currentNavEntry.getRight() * 8)); i++) {
            float startAngle = ((6.2831855f / 8) * i) + 0.034906585f;
            float endAngle = ((6.2831855f / 8) * (i + 1)) - 0.034906585f;
            int iIntValue = i + (this.currentNavEntry.getRight() * 8);
            boolean zStartsWith = this.currentProperties.getValueAt(iIntValue).startsWith(SUBMENU_PREFIX);
            hoveredAny = checkRadialHover(startAngle, pointerAngle, endAngle, pointerRadius, hoveredAny, zStartsWith, i, builder, matrix4fPose);
            boolean isConfigSliceHovered = startAngle < pointerAngle && pointerAngle < endAngle && 20.0f < pointerRadius && pointerRadius < 50.0f;
            if (zStartsWith) {
                if (isConfigSliceHovered) {
                    drawRadialSegment(builder, matrix4fPose, 15.0f, 50.0f, startAngle, endAngle, -268382465);
                    hoveredConfig = true;
                    this.hoveredConfigIndex = iIntValue;
                } else {
                    drawRadialSegment(builder, matrix4fPose, 25.0f, 50.0f, startAngle, endAngle, 1879101183);
                }
            }
        }
        if (!hoveredAny) {
            this.hoveredIndex = -1;
        }
        if (!hoveredConfig) {
            this.hoveredConfigIndex = -1;
        }
        BufferUploader.drawWithShader(builder.buildOrThrow());
        RenderSystem.disableBlend();
    }

    private boolean checkRadialHover(float startAngle, float pointerAngle, float endAngle, float pointerRadius, boolean alreadyHovered, boolean isSubmenu, int index, BufferBuilder bufferBuilder, Matrix4f matrix4f) {
        boolean isHovered = startAngle < pointerAngle && pointerAngle < endAngle && 50.0f < pointerRadius && pointerRadius < 100.0f;
        if (isHovered) {
            alreadyHovered = true;
            this.hoveredIndex = index + (this.currentNavEntry.getRight() * 8);
        }
        if (isHovered && index < this.currentProperties.size()) {
            if (isSubmenu) {
                drawRadialSegment(bufferBuilder, matrix4f, 50.0f, 115.0f, startAngle, endAngle, -251678464);
                drawRadialSegment(bufferBuilder, matrix4f, 25.0f, 50.0f, startAngle, endAngle, -1879048192);
            } else {
                drawRadialSegment(bufferBuilder, matrix4f, 25.0f, 115.0f, startAngle, endAngle, -251678464);
            }
        } else {
            drawRadialSegment(bufferBuilder, matrix4f, 25.0f, 105.0f, startAngle, endAngle, -1879048192);
        }
        return alreadyHovered;
    }

    private void drawRadialSegment(BufferBuilder bufferBuilder, Matrix4f matrix4f, float innerRadius, float outerRadius, float startAngle, float endAngle, int color) {
        float alpha = ((color >> 24) & 255) / 255.0f;
        float red = ((color >> 16) & 255) / 255.0f;
        float green = ((color >> 8) & 255) / 255.0f;
        float blue = (color & 255) / 255.0f;
        bufferBuilder.addVertex(matrix4f, this.centerX + (outerRadius * Mth.cos(startAngle)), this.centerY + (outerRadius * Mth.sin(startAngle)), 0.0f).setColor(red, green, blue, alpha);
        bufferBuilder.addVertex(matrix4f, this.centerX + (innerRadius * Mth.cos(startAngle)), this.centerY + (innerRadius * Mth.sin(startAngle)), 0.0f).setColor(red, green, blue, alpha);
        bufferBuilder.addVertex(matrix4f, this.centerX + (innerRadius * Mth.cos(endAngle)), this.centerY + (innerRadius * Mth.sin(endAngle)), 0.0f).setColor(red, green, blue, alpha);
        bufferBuilder.addVertex(matrix4f, this.centerX + (outerRadius * Mth.cos(endAngle)), this.centerY + (outerRadius * Mth.sin(endAngle)), 0.0f).setColor(red, green, blue, alpha);
    }
}
