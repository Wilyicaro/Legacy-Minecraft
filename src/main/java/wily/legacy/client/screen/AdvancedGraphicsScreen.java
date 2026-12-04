package wily.legacy.client.screen;

import wily.legacy.client.LegacyBuiltInPacks;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.gui.LegacySlider;
import wily.legacy.client.gui.TickBox;
import wily.legacy.mixin.client.GameSettingsAccessor;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings.Options;
import net.minecraft.client.settings.GameSettings;

public class AdvancedGraphicsScreen extends LegacyOptionsScreen {
    public AdvancedGraphicsScreen(GuiScreen parent) {
        super(parent);
    }

    @Override
    protected void addOptions() {
        GameSettings settings = mc.gameSettings;
        options.add(new TickBox(I18n.format("legacy.builtin.legacy_resources"), LegacyBuiltInPacks::isLegacyResourcesEnabled, () -> LegacyBuiltInPacks.setLegacyResourcesEnabled(!LegacyBuiltInPacks.isLegacyResourcesEnabled())));
        options.add(LegacySlider.ofCycle(settings, Options.RENDER_CLOUDS, 3, () -> settings.clouds));
        options.add(LegacySlider.of(settings, Options.GAMMA));
        options.add(LegacySlider.ofCycle(settings, Options.AMBIENT_OCCLUSION, 3, () -> settings.ambientOcclusion));
        options.add(TickBox.of(settings, Options.USE_FULLSCREEN));
        options.add(TickBox.of(settings, Options.ENABLE_VSYNC));
        options.add(LegacySlider.of(settings, Options.FRAMERATE_LIMIT));
        options.add(LegacySlider.of(settings, Options.FOV));
        options.add(LegacySlider.of(settings, Options.RENDER_DISTANCE));
        options.add(LegacySlider.ofCycle(settings, Options.GRAPHICS, 2, () -> settings.fancyGraphics ? 1 : 0));
        options.add(new TickBox(I18n.format("legacy.options.fastLeavesWhenBlocked"), () -> LegacyOptions.fastLeavesWhenBlocked, () -> {
            LegacyOptions.fastLeavesWhenBlocked = !LegacyOptions.fastLeavesWhenBlocked;
            mc.renderGlobal.loadRenderers();
        }));
        options.add(new TickBox(I18n.format("legacy.options.fastLeavesCustomModels"), () -> LegacyOptions.fastLeavesCustomModels, () -> {
            LegacyOptions.fastLeavesCustomModels = !LegacyOptions.fastLeavesCustomModels;
            mc.renderGlobal.loadRenderers();
        }));
        options.add(new TickBox(I18n.format("legacy.options.legacyTorchModel"), () -> LegacyOptions.legacyTorchModel, () -> {
            LegacyOptions.legacyTorchModel = !LegacyOptions.legacyTorchModel;
            mc.renderGlobal.loadRenderers();
        }));
        options.add(new TickBox(I18n.format("legacy.options.displayNameTagBorder"), () -> LegacyOptions.displayNameTagBorder, () -> LegacyOptions.displayNameTagBorder = !LegacyOptions.displayNameTagBorder));
        options.add(new TickBox(I18n.format("legacy.options.merchantTradingIndicator"), () -> LegacyOptions.merchantTradingIndicator, () -> LegacyOptions.merchantTradingIndicator = !LegacyOptions.merchantTradingIndicator));
        options.add(LegacySlider.ofCycle(settings, Options.PARTICLES, 3, () -> settings.particleSetting));
        options.add(LegacySlider.of(settings, Options.MIPMAP_LEVELS));
        options.add(new TickBox(I18n.format("legacy.options.nearestMipmapScaling"), () -> LegacyOptions.nearestMipmapScaling, () -> {
            LegacyOptions.nearestMipmapScaling = !LegacyOptions.nearestMipmapScaling;
            ((GameSettingsAccessor) settings).legacy$setNeedsBlockModelRefresh(true);
        }));
        options.add(LegacySlider.ofCycle(settings, Options.GUI_SCALE, 4, () -> settings.guiScale));
        options.add(LegacySlider.ofCycle(settings, Options.ATTACK_INDICATOR, 3, () -> settings.attackIndicator));
        options.add(TickBox.of(settings, Options.VIEW_BOBBING));
        options.add(new TickBox(I18n.format("legacy.options.flyingViewRolling"), () -> LegacyOptions.flyingViewRolling, () -> LegacyOptions.flyingViewRolling = !LegacyOptions.flyingViewRolling));
        options.add(TickBox.of(settings, Options.ENTITY_SHADOWS));
        options.add(new TickBox(I18n.format("legacy.options.legacyZombieAggressionAnimation"), () -> LegacyOptions.legacyZombieAggressionAnimation, () -> LegacyOptions.legacyZombieAggressionAnimation = !LegacyOptions.legacyZombieAggressionAnimation));
        options.add(TickBox.of(settings, Options.USE_VBO));
        options.add(TickBox.of(settings, Options.ANAGLYPH));
        options.add(new TickBox(I18n.format("legacy.options.overrideTerrainFogStart"), () -> LegacyOptions.overrideTerrainFogStart, () -> LegacyOptions.overrideTerrainFogStart = !LegacyOptions.overrideTerrainFogStart));
        options.add(LegacySlider.ofInt(2, () -> settings.renderDistanceChunks, LegacyOptions::getTerrainFogStart, value -> LegacyOptions.terrainFogStart = value, () -> I18n.format("legacy.options.terrainFogStart") + ": " + I18n.format("options.chunks", LegacyOptions.getTerrainFogStart())).enabledWhen(() -> LegacyOptions.overrideTerrainFogStart));
        options.add(new TickBox(I18n.format("legacy.options.overrideTerrainFogEnd"), () -> LegacyOptions.overrideTerrainFogEnd, () -> LegacyOptions.overrideTerrainFogEnd = !LegacyOptions.overrideTerrainFogEnd));
        options.add(LegacySlider.ofInt(2, () -> 32, () -> LegacyOptions.terrainFogEnd, value -> LegacyOptions.terrainFogEnd = value, () -> I18n.format("legacy.options.terrainFogEnd") + ": " + I18n.format("options.chunks", LegacyOptions.terrainFogEnd)).enabledWhen(() -> LegacyOptions.overrideTerrainFogEnd));
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        LegacyBuiltInPacks.applyChanges();
    }
}
