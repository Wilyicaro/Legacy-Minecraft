package creepereater.legacy.client.screen;

import creepereater.legacy.client.LegacyOptions;
import creepereater.legacy.client.gui.LegacySlider;
import creepereater.legacy.client.gui.TickBox;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.options.GameOptions;
import net.minecraft.client.options.GameOptions.Option;
import net.minecraft.client.resource.language.I18n;

public class AdvancedGraphicsScreen extends LegacyOptionsScreen {
    public AdvancedGraphicsScreen(Screen parent) {
        super(parent);
    }

    @Override
    protected void addOptions() {
        GameOptions settings = minecraft.options;
        options.add(LegacySlider.ofCycle(settings, Option.RENDER_CLOUDS, 3, () -> settings.cloudRenderMode));
        options.add(LegacySlider.of(settings, Option.GAMMA));
        options.add(LegacySlider.ofCycle(settings, Option.AMBIENT_OCCLUSION, 3, () -> settings.ambientOcclusion));
        options.add(TickBox.of(settings, Option.USE_FULLSCREEN));
        options.add(TickBox.of(settings, Option.ENABLE_VSYNC));
        options.add(LegacySlider.of(settings, Option.FRAMERATE_LIMIT));
        options.add(LegacySlider.of(settings, Option.FOV));
        options.add(LegacySlider.of(settings, Option.RENDER_DISTANCE));
        options.add(LegacySlider.ofCycle(settings, Option.GRAPHICS, 2, () -> settings.fancyGraphics ? 1 : 0));
        options.add(LegacySlider.ofCycle(settings, Option.PARTICLES, 3, () -> settings.particles));
        options.add(LegacySlider.of(settings, Option.MIPMAP_LEVELS));
        options.add(LegacySlider.ofCycle(settings, Option.GUI_SCALE, 4, () -> settings.guiScale));
        options.add(LegacySlider.ofCycle(settings, Option.ATTACK_INDICATOR, 3, () -> settings.attackIndicator));
        options.add(TickBox.of(settings, Option.VIEW_BOBBING));
        options.add(TickBox.of(settings, Option.ENTITY_SHADOWS));
        options.add(TickBox.of(settings, Option.USE_VBO));
        options.add(TickBox.of(settings, Option.ANAGLYPH));
        options.add(new TickBox(I18n.translate("legacy.options.overrideTerrainFogStart"), () -> LegacyOptions.overrideTerrainFogStart, () -> LegacyOptions.overrideTerrainFogStart = !LegacyOptions.overrideTerrainFogStart));
        options.add(LegacySlider.ofInt(2, () -> settings.viewDistance, LegacyOptions::getTerrainFogStart, value -> LegacyOptions.terrainFogStart = value, () -> I18n.translate("legacy.options.terrainFogStart") + ": " + I18n.translate("options.chunks", LegacyOptions.getTerrainFogStart())).enabledWhen(() -> LegacyOptions.overrideTerrainFogStart));
        options.add(new TickBox(I18n.translate("legacy.options.overrideTerrainFogEnd"), () -> LegacyOptions.overrideTerrainFogEnd, () -> LegacyOptions.overrideTerrainFogEnd = !LegacyOptions.overrideTerrainFogEnd));
        options.add(LegacySlider.ofInt(2, () -> 32, () -> LegacyOptions.terrainFogEnd, value -> LegacyOptions.terrainFogEnd = value, () -> I18n.translate("legacy.options.terrainFogEnd") + ": " + I18n.translate("options.chunks", LegacyOptions.terrainFogEnd)).enabledWhen(() -> LegacyOptions.overrideTerrainFogEnd));
    }
}
