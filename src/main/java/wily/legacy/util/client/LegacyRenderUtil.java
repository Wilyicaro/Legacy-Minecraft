package wily.legacy.util.client;

import com.google.common.collect.Ordering;
import it.unimi.dsi.fastutil.objects.Object2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
//? if >=26.2 {
import net.minecraft.client.gui.Hud;
//?}
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.navigation.ScreenDirection;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if forge {
/*import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.event.RenderTooltipEvent;
 *///?} else if neoforge {
/*import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
 *///?}
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector2ic;
import org.joml.Vector3f;
import org.lwjgl.sdl.SDLMouse;
import oshi.SystemInfo;
import wily.factoryapi.FactoryAPIClient;
import wily.factoryapi.base.client.FactoryGuiGraphics;
import wily.factoryapi.base.client.GuiAccessor;
import wily.factoryapi.base.client.MinecraftAccessor;
import wily.factoryapi.base.client.UIAccessor;
import wily.factoryapi.util.ColorUtil;
import wily.factoryapi.util.FactoryGuiElement;
import wily.factoryapi.util.FactoryScreenUtil;
import wily.legacy.Legacy4J;
import wily.legacy.Legacy4JClient;
import wily.legacy.client.control.ControlType;
import wily.legacy.skins.skin.ClientSkinAssets;
import wily.legacy.skins.skin.ClientSkinCache;
import wily.legacy.skins.skin.SkinFairness;
import wily.legacy.skins.skin.SkinIdUtil;
import wily.legacy.skins.skin.SkinPackLoader;
import wily.legacy.client.*;
import wily.legacy.client.screen.LegacyIconHolder;
import wily.legacy.client.screen.SaveInfoScreen;
import wily.legacy.network.TopMessage;
import wily.legacy.util.LegacyItemUtil;
import wily.legacy.util.LegacySprites;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import static wily.legacy.client.control.tooltip.ControlTooltip.MORE;

public class LegacyRenderUtil {
    public static final boolean isNvidia;
    public static boolean suppressInventoryElytraPose;
    @Nullable
    public static Integer tooltipTextColorOverride;
    public static boolean tooltipTextColorOverrideForcesStyle;
    public static boolean autoFocusedWidget = false;
    public static final LegacyIconHolder iconHolderRenderer = new LegacyIconHolder();
    public static final Identifier MINECRAFT = Legacy4J.createModLocation("textures/gui/title/minecraft.png");
    public static final Identifier PANORAMA_DAY = Legacy4J.createModLocation("textures/gui/title/panorama_day.png");
    public static final Identifier PANORAMA_NIGHT = Legacy4J.createModLocation("textures/gui/title/panorama_night.png");
    public static final Identifier MENU_BACKGROUND = Legacy4J.createModLocation("textures/gui/menu_background.png");
    public static final Identifier LOADING_BACKGROUND = Legacy4J.createModLocation("textures/gui/loading_background.png");
    protected static final LogoRenderer logoRenderer = new LogoRenderer(false);

    private static final Minecraft mc = Minecraft.getInstance();

    static {
        isNvidia = new SystemInfo().getHardware().getGraphicsCards().stream().anyMatch(s -> s.getVendor().contains("nvidia") || s.getVendor().contains("NVIDIA"));
    }

    public static void renderPointerPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        blitTranslucentOverlaySprite(graphics, LegacySprites.POINTER_PANEL, x, y, width, height);
    }

    public static void blitTranslucentOverlaySprite(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int width, int height) {
        blitTranslucentSprite(graphics, sprite, x, y, width, height);
    }

    public static void blitTranslucentSprite(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int width, int height) {
        FactoryGuiGraphics.of(graphics).blitSprite(sprite, x, y, width, height);
    }

    public static void renderPanelTranslucentRecess(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        blitTranslucentSprite(graphics, LegacySprites.PANEL_TRANSLUCENT_RECESS, x, y, width, height);
    }

    public static void drawAutoSavingIcon(GuiGraphicsExtractor graphics, int x, int y) {
        FactoryGuiGraphics.of(graphics).blitSprite(LegacySprites.SAVE_CHEST, x, y, 24, 24);
        graphics.pose().pushMatrix();
        float heightAnim = (Util.getMillis() / 50f) % 11;
        graphics.pose().translate(x + 5.5f, y - 8 - (heightAnim > 5 ? 10 - heightAnim : heightAnim));
        FactoryGuiGraphics.of(graphics).blitSprite(LegacySprites.SAVE_ARROW, 0, 0, 13, 16);
        graphics.pose().popMatrix();
    }

    public static void renderDefaultBackground(UIAccessor accessor, GuiGraphicsExtractor GuiGraphicsExtractor) {
        renderDefaultBackground(accessor, GuiGraphicsExtractor, true);
    }

    public static void renderDefaultBackground(UIAccessor accessor, GuiGraphicsExtractor GuiGraphicsExtractor, boolean title) {
        renderDefaultBackground(accessor, GuiGraphicsExtractor, false, title, true);
    }

    public static boolean isVisualNight() {
        return mc.level != null && mc.level./*? if <1.21.5 {*//*isNight*//*?} else {*/isDarkOutside/*?}*/();
    }

    public static void renderDefaultBackground(UIAccessor accessor, GuiGraphicsExtractor GuiGraphicsExtractor, boolean forcePanorama, boolean title, boolean username) {
        if (mc.level == null || accessor.getBoolean("forcePanorama", forcePanorama)) {
            renderPanorama(GuiGraphicsExtractor);
        } else accessor.getScreen().extractTransparentBackground(GuiGraphicsExtractor);
        if (accessor.getBoolean("hasTitle", title)) renderLogo(GuiGraphicsExtractor);
        if (accessor.getBoolean("hasUsername", username)) renderUsername(GuiGraphicsExtractor);
    }

    public static void renderLogo(GuiGraphicsExtractor GuiGraphicsExtractor) {
        logoRenderer.extractRenderState(GuiGraphicsExtractor, GuiGraphicsExtractor.guiWidth(), 1.0F);
    }

    public static float getLogoScale() {
        return LegacyOptions.getUIMode().isSD() ? 321 / 571f : 1.0f;
    }

    public static boolean hasLegacyLogo() {
        return ControlType.getActiveType().minecraftLogo().flatMap(mc.getResourceManager()::getResource).isPresent() || mc.getResourceManager().getResource(LegacyRenderUtil.MINECRAFT).isPresent();
    }

    public static void renderLegacyLogo(GuiGraphicsExtractor GuiGraphicsExtractor, int y) {
        FactoryScreenUtil.enableBlend();
        GuiGraphicsExtractor.pose().pushMatrix();
        GuiGraphicsExtractor.pose().translate((GuiGraphicsExtractor.guiWidth() - 285.5f * getLogoScale()) / 2, y);
        GuiGraphicsExtractor.pose().scale(0.5f * getLogoScale(), 0.5f * getLogoScale());
        FactoryGuiGraphics.of(GuiGraphicsExtractor).blit(mc.getResourceManager().getResource(MINECRAFT).isPresent() ? MINECRAFT : ControlType.getActiveType().minecraftLogo().get(), 0, 0, 0, 0, 571, 138, 571, 138);
        GuiGraphicsExtractor.pose().popMatrix();
        FactoryScreenUtil.disableBlend();
    }

    public static void extractTransparentBackground(GuiGraphicsExtractor graphics) {
        FactoryScreenUtil.enableBlend();
        FactoryGuiGraphics.of(graphics).blit(LegacyRenderUtil.MENU_BACKGROUND, 0, 0, 0, 0, graphics.guiWidth(), graphics.guiHeight(), graphics.guiWidth(), graphics.guiHeight());
        FactoryScreenUtil.disableBlend();
    }

    public static Identifier getSpriteOrFallback(Identifier main, Identifier fallback) {
        return FactoryGuiGraphics.getSprites().texturesByName.containsKey(main) ? main : fallback;
    }

    public static void renderUsername(GuiGraphicsExtractor graphics) {
        if (mc.level != null || !LegacyOptions.getUIMode().isFHD() || LegacyOptions.legacySettingsMenus.get()) return;
        String username = MCAccount.isOfflineUser() ? I18n.get("legacy.menu.offline_user", mc.getUser().getName()) : mc.getUser().getName();
        graphics.text(mc.font, username, graphics.guiWidth() - 33 - mc.font.width(username), graphics.guiHeight() - 27, 0xFFFFFFFF);
    }

    public static void renderPanorama(GuiGraphicsExtractor GuiGraphicsExtractor) {
        mc.gameRenderer
                //$ if >=26.2 '.panorama()' else '.getPanorama()'
                .panorama()
                .extractRenderState(GuiGraphicsExtractor, GuiGraphicsExtractor.guiWidth(), GuiGraphicsExtractor.guiHeight()
                        //? if <26.2
                        //, true
                );
    }

    public static void renderLegacyPanorama(GuiGraphicsExtractor GuiGraphicsExtractor) {
        renderLegacyPanorama(GuiGraphicsExtractor, isVisualNight());
    }

    public static void renderLegacyPanorama(GuiGraphicsExtractor GuiGraphicsExtractor, boolean isNight) {
        FactoryGuiGraphics.of(GuiGraphicsExtractor).blit(isNight ? PANORAMA_NIGHT : PANORAMA_DAY, 0, 0, mc.options.panoramaSpeed().get().floatValue() * Util.getMillis() * GuiGraphicsExtractor.guiHeight() / 360 / 66.32f, 1, GuiGraphicsExtractor.guiWidth(), GuiGraphicsExtractor.guiHeight() + 2, GuiGraphicsExtractor.guiHeight() * 820 / 144, GuiGraphicsExtractor.guiHeight() + 2);
    }

    public static void drawOutlinedString(GuiGraphicsExtractor graphics, Font font, Component component, int x, int y, int color, int outlineColor, int outlineDownColor, float outline) {
        drawOutlinedString(graphics, font, component.getVisualOrderText(), x, y, color, outlineColor, outlineDownColor, outline);
    }

    public static void drawOutlinedString(GuiGraphicsExtractor graphics, Font font, FormattedCharSequence formattedCharSequence, int x, int y, int color, int outlineColor, int outlineDownColor, float outline) {
        drawStringOutline(graphics, font, formattedCharSequence, x, y, outlineColor, outlineDownColor, outline);
        graphics.text(font, formattedCharSequence, x, y, color, false);
    }

    public static void drawStringOutline(GuiGraphicsExtractor graphics, Font font, FormattedCharSequence formattedCharSequence, int x, int y, int outlineColor, int outlineDownColor, float outline) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(-outline, -outline);
        graphics.text(font, formattedCharSequence, x, y, outlineColor, false);
        graphics.pose().translate(outline, 0);
        graphics.text(font, formattedCharSequence, x, y, outlineColor, false);
        graphics.pose().translate(outline, 0);
        graphics.text(font, formattedCharSequence, x, y, outlineColor, false);
        graphics.pose().popMatrix();

        graphics.pose().pushMatrix();
        graphics.pose().translate(outline, 0);
        graphics.text(font, formattedCharSequence, x, y, outlineDownColor, false);
        graphics.pose().translate(0, outline);
        graphics.text(font, formattedCharSequence, x, y, outlineDownColor, false);
        graphics.pose().translate(-outline, 0);
        graphics.text(font, formattedCharSequence, x, y, outlineDownColor, false);
        graphics.pose().translate(-outline, 0);
        graphics.text(font, formattedCharSequence, x, y, outlineDownColor, false);
        graphics.pose().translate(0, -outline);
        graphics.text(font, formattedCharSequence, x, y, outlineColor, false);
        graphics.pose().popMatrix();
    }

    public static boolean isMouseOver(double mouseX, double mouseY, double x, double y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    public static void applyHUDScale(GuiGraphicsExtractor graphics) {
        graphics.pose().scale(3f / getHUDScale(), 3f / getHUDScale());
    }

    public static void prepareHUDRender(GuiGraphicsExtractor graphics) {
        graphics.pose().pushMatrix();
        FactoryGuiGraphics.of(graphics).setBlitColor(1.0f, 1.0f, 1.0f, getHUDOpacity());
        graphics.pose().translate(0, getHUDDistance());
        FactoryScreenUtil.enableBlend();
    }

    public static void finalizeHUDRender(GuiGraphicsExtractor graphics) {
        graphics.pose().popMatrix();
        FactoryGuiGraphics.of(graphics).setBlitColor(1.0f, 1.0f, 1.0f, 1.0f);
        FactoryScreenUtil.disableBlend();
    }

    public static float getHUDScale() {
        return switch (LegacyOptions.hudSize.get()) {
            case 2 -> LegacyOptions.getUIMode().isFHD() ? 1.474f : LegacyOptions.getUIMode().isSD() ? 1.0f : 1.5f;
            case 3 -> LegacyOptions.getUIMode().isSD() ? 1.324f : 2.0f;
            default -> LegacyOptions.getUIMode().isSD() ? 0.8f : 1;
        };
    }

    public static float getHUDSize() {
        return 6 + LegacyRenderUtil.getHUDScale() * (35 + (mc.gameMode.canHurtPlayer() ? Math.max(2, Mth.ceil((Math.max(mc.player.getAttributeValue(Attributes.MAX_HEALTH), Math.max(FactoryAPIClient.getGuiOrHud(mc).displayHealth, mc.player.getHealth())) + mc.player.getAbsorptionAmount()) / 20f) + (mc.player.getArmorValue() > 0 ? 1 : 0)) * 10 : 0));
    }

    public static float getHUDDistance() {
        return -LegacyOptions.hudDistance.get().floatValue() * (22.4f + (LegacyOptions.inGameTooltips.get() ? 17.6f : 0));
    }

    public static float getHUDOpacity() {
        float f = (Util.getMillis() - LegacyGuiElements.lastHotbarSelectionChange) / 1200f;
        return getInterfaceOpacity() <= 0.8f ? Math.min(0.8f, getInterfaceOpacity() + (1 - getInterfaceOpacity()) * (f >= 3f ? Math.max(4 - f, 0) : 1)) : getInterfaceOpacity();
    }

    public static boolean hasTooltipBoxes() {
        return LegacyOptions.tooltipBoxes.get();
    }

    public static boolean hasTooltipBoxes(UIAccessor accessor) {
        return hasTooltipBoxes() && accessor.getBoolean("hasTooltipBox", true);
    }

    public static float getInterfaceOpacity() {
        return LegacyOptions.hudOpacity.get().floatValue();
    }

    public static int getDefaultTextColor(boolean forceWhite) {
        return !forceWhite ? CommonColor.HIGHLIGHTED_WIDGET_TEXT.get() : CommonColor.WIDGET_TEXT.get();
    }

    public static int getDefaultTextColor() {
        return getDefaultTextColor(false);
    }

    public static boolean hasProgrammerArt() {
        return mc.getResourcePackRepository().getSelectedPacks().stream().anyMatch(p -> p.getId().equals("programmer_art"));
    }

    public static void drawGenericLoading(GuiGraphicsExtractor graphics, int x, int y) {
        drawGenericLoading(graphics, x, y, 21, 6);
    }

    public static void drawGenericLoading(GuiGraphicsExtractor graphics, int x, int y, int blockSize, int blockDistance) {
        int blockD = (blockSize + blockDistance);
        for (int i = 0; i < 8; i++) {
            int v = (i + 1) * 100;
            int n = (i + 3) * 100;
            float l = (Util.getMillis() / 4f) % 1000;
            float alpha = l >= v - 100 ? (l <= v ? l / v : (n - l) / 200f) : 0;
            if (alpha > 0) {
                FactoryGuiGraphics.of(graphics).setBlitColor(1.0f, 1.0f, 1.0f, alpha);
                FactoryGuiGraphics.of(graphics).blitSprite(LegacySprites.LOADING_BLOCK, x + (i <= 2 ? i : i >= 4 ? i == 7 ? 0 : 6 - i : 2) * blockD, y + (i <= 2 ? 0 : i == 3 || i == 7 ? 1 : 2) * blockD, blockSize, blockSize);
            }
        }
        FactoryGuiGraphics.of(graphics).clearBlitColor();
    }

    public static void renderScrollingString(GuiGraphicsExtractor GuiGraphicsExtractor, Font font, Component component, int j, int k, int l, int m, int n, boolean shadow) {
        renderScrollingString(GuiGraphicsExtractor, font, component.getVisualOrderText(), j, k, l, m, n, shadow);
    }

    public static void renderScrollingString(GuiGraphicsExtractor GuiGraphicsExtractor, Font font, FormattedCharSequence charSequence, int j, int k, int l, int m, int n, boolean shadow) {
        renderScrollingString(GuiGraphicsExtractor, font, charSequence, j, k, l, m, n, shadow, font.width(charSequence));
    }

    public static void renderScrollingString(GuiGraphicsExtractor GuiGraphicsExtractor, Font font, FormattedCharSequence charSequence, int j, int k, int l, int m, int n, boolean shadow, int stringWidth) {
        int p = (k + m - font.lineHeight) / 2 + 1;
        int q = l - j;
        if (stringWidth > q) {
            int r = stringWidth - q;
            double d = (double) Util.getMillis() / 1000.0;
            double e = Math.max((double) r * 0.5, 3.0);
            double f = Math.sin(1.5707963267948966 * Math.cos(Math.PI * 2 * d / e)) / 2.0 + 0.5;
            double g = Mth.lerp(f, 0.0, r);
            FactoryGuiGraphics.of(GuiGraphicsExtractor).enableScissor(j, k, l, m);
            GuiGraphicsExtractor.text(font, charSequence, j - (int) g, p, n, shadow && CommonValue.WIDGET_TEXT_SHADOW.get());
            GuiGraphicsExtractor.disableScissor();
        } else {
            GuiGraphicsExtractor.text(font, charSequence, j, p, n, shadow && CommonValue.WIDGET_TEXT_SHADOW.get());
        }
    }

    public static boolean isHovering(Slot slot, int leftPos, int topPos, double d, double e) {
        LegacyIconHolder holder = LegacyRenderUtil.iconHolderRenderer.slotBounds(slot);
        int width = holder.getWidth();
        int height = holder.getHeight();
        double xCorner = holder.getXCorner() + holder.offset.x;
        double yCorner = holder.getYCorner() + holder.offset.y;
        return (d -= leftPos) >= xCorner && d < (xCorner + width) && (e -= topPos) >= yCorner && e < (yCorner + height);
    }

    public static void renderEntityInInventoryFollowsMouse(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j, int k, int l, int m, float f, float g, float h, LivingEntity livingEntity) {
        GuiGraphicsExtractor.enableScissor(i, j, k, l);
        float n = (i + k) / 2.0F;
        float o = (j + l) / 2.0F;
        float p = (float) Math.atan((n - g) / 40.0F);
        float q = (float) Math.atan((o - h) / 40.0F);
        Quaternionf quaternionf = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf quaternionf2 = new Quaternionf().rotateX(q * 20.0F * (float) (Math.PI / 180.0));
        quaternionf.mul(quaternionf2);
        float r = livingEntity.yBodyRot;
        float s = livingEntity.getYRot();
        float t = livingEntity.getXRot();
        float u = livingEntity.yHeadRotO;
        float v = livingEntity.yHeadRot;
        livingEntity.yBodyRot = 180.0F + p * 20.0F;
        livingEntity.setYRot(180.0F + p * 40.0F);
        livingEntity.setXRot(-q * 20.0F);
        livingEntity.yHeadRot = livingEntity.getYRot();
        livingEntity.yHeadRotO = livingEntity.getYRot();
        float w = livingEntity.getScale();
        Vector3f vector3f = new Vector3f(0.0F, livingEntity.getBbHeight() / 2.0F + f * w, 0.0F);
        float x = m / w;
        renderEntity(GuiGraphicsExtractor, i, j, k, l, x, vector3f, quaternionf, quaternionf2, livingEntity);
        livingEntity.yBodyRot = r;
        livingEntity.setYRot(s);
        livingEntity.setXRot(t);
        livingEntity.yHeadRotO = u;
        livingEntity.yHeadRot = v;
        GuiGraphicsExtractor.disableScissor();
    }

    public static void renderEntity(GuiGraphicsExtractor GuiGraphicsExtractor, int x, int y, int x0, int y0, float size, Vector3f vector3f, Quaternionf quaternionf, @Nullable Quaternionf quaternionf2, Entity entity) {
        renderEntity(GuiGraphicsExtractor, x, y, x0, y0, size, vector3f, quaternionf, quaternionf2, entity, false);
    }

    public static void renderEntity(GuiGraphicsExtractor GuiGraphicsExtractor, int x, int y, int x0, int y0, float size, Vector3f vector3f, Quaternionf quaternionf, @Nullable Quaternionf quaternionf2, Entity entity, boolean forceSize) {
        float h = forceSize ? size / Math.max(1, Math.max(entity.getBbWidth(), entity.getBbHeight())) : size;

        if (entity instanceof LivingEntity living) h /= living.getScale();

        EntityRenderDispatcher entityRenderDispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        EntityRenderer<? super Entity, ?> entityRenderer = entityRenderDispatcher.getRenderer(entity);
        EntityRenderState entityRenderState;
        suppressInventoryElytraPose = entity == mc.player && FactoryAPIClient.getScreen() instanceof InventoryScreen;
        try {
            entityRenderState = entityRenderer.createRenderState(entity, 1.0F);
        } finally {
            suppressInventoryElytraPose = false;
        }
        entityRenderState.lightCoords = 15728880;
        entityRenderState.shadowPieces.clear();
        entityRenderState.outlineColor = 0;
        ScreenRectangle scissorStack = GuiGraphicsExtractor.scissorStack.peek();
        GuiEntityRenderState guiRenderState = new GuiEntityRenderState(entityRenderState, vector3f, quaternionf, quaternionf2, x, y, x0, y0, h, scissorStack, PictureInPictureRenderState.getBounds(0, 0, GuiGraphicsExtractor.guiWidth(), GuiGraphicsExtractor.guiHeight(), scissorStack));
        MutablePIPRenderState.of(guiRenderState).setPose(GuiGraphicsExtractor.pose());
        GuiGraphicsExtractor.entity(entityRenderState, h, vector3f, quaternionf, quaternionf2, x, y, x0, y0);
    }

    public static void renderLocalPlayerHead(GuiGraphicsExtractor GuiGraphicsExtractor, int x, int y, int size) {
        if (mc.player == null) return;
        String skinId = getLocalPlayerSkinId();
        if (shouldRenderBoxHeadPreview(skinId)) {
            int x0 = x;
            int y0 = y;
            int x1 = x + size;
            int y1 = y + size;
            float centerX = (x0 + x1) / 2.0F;
            float centerY = (y0 + y1) / 2.0F;
            renderEntityInInventoryFollowsMouse(GuiGraphicsExtractor, x0, y0, x1, y1, size, 0.75F, centerX, centerY, mc.player);
            return;
        }
        PlayerFaceExtractor.extractRenderState(GuiGraphicsExtractor, mc.player.getSkin(), x, y, size);
    }

    public static void renderLocalPlayerAdvancementFace(GuiGraphicsExtractor GuiGraphicsExtractor, int x, int y, int size) {
        Identifier face = SkinPackLoader.getAdvancementFace(getLocalPlayerSkinId());
        if (face != null) {
            FactoryScreenUtil.enableBlend();
            FactoryGuiGraphics.of(GuiGraphicsExtractor).blit(face, x, y, 0.0f, 0.0f, size, size, size, size);
            FactoryScreenUtil.disableBlend();
            return;
        }
        renderLocalPlayerHead(GuiGraphicsExtractor, x, y, size);
    }

    private static boolean shouldRenderBoxHeadPreview(String skinId) {
        return !SkinIdUtil.isBlankOrAutoSelect(skinId) && ClientSkinAssets.hasHeadBox(ClientSkinAssets.resolveSkin(skinId));
    }

    private static String getLocalPlayerSkinId() {
        if (mc.player == null) return null;
        try {
            return SkinFairness.effectiveSkinId(mc, ClientSkinCache.get(mc.player.getUUID(), mc.player.getScoreboardName()));
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static float getAutoGuiScale() {
        return getStandardHeight() / (LegacyOptions.getUIMode().isSD() ? 240.0f : 360.0f);
    }

    public static int getStandardHeight() {
        return Math.round(mc.getWindow().getHeight() / 180f) * 180;
    }

    public static boolean is720p() {
        return getStandardHeight() <= 720;
    }

    public static float getTooltipScale() {
        return LegacyOptions.legacyItemTooltipScaling.get() && LegacyOptions.getUIMode().isFHD() ? 2 / 3.0f : 1.0f;
    }

    public interface ScaledTooltipPositioner extends ClientTooltipPositioner {
        float scale();
    }

    public static float getChatSafeZone() {
        return 29 * LegacyOptions.hudDistance.get().floatValue();
    }

    public static int getSelectedItemTooltipLines() {
        return LegacyOptions.selectedItemTooltipLines.get() == 0 ? 0 : LegacyOptions.selectedItemTooltipLines.get() + (LegacyOptions.itemTooltipEllipsis.get() ? 1 : 0);
    }

    public static boolean canDisplayHUD() {
        int hudDelay = LegacyOptions.hudDelay.get();
        return FactoryAPIClient.getScreen() == null && (hudDelay == 0 || Util.getMillis() - LegacyGuiElements.lastGui > hudDelay);
    }

    public static boolean hasAutoFocusButtonAnimation() {
        return autoFocusedWidget && CommonValue.AUTOFOCUS_BUTTON_ANIMATION.get();
    }

    public static void renderContainerEffects(GuiGraphicsExtractor GuiGraphicsExtractor, int leftPos, int topPos, int imageWidth, int imageHeight, int mouseX, int mouseY) {
        int x = leftPos + imageWidth + 3;
        int l = GuiGraphicsExtractor.guiWidth() - x;
        Collection<MobEffectInstance> collection = mc.player.getActiveEffects();
        if (collection.isEmpty() || l < 32) {
            return;
        }
        boolean bl = l >= 129;
        int m = 31;
        if (imageHeight < collection.size() * 28) {
            m = imageHeight / collection.size();
        }
        List<MobEffectInstance> iterable = Ordering.natural().sortedCopy(collection);
        int y = topPos + imageHeight - 28;
        for (MobEffectInstance mobEffectInstance : iterable) {
            LegacyRenderUtil.renderPointerPanel(GuiGraphicsExtractor, x, y, bl ? 129 : 28, 28);
            if (bl) {
                GuiGraphicsExtractor.pose().pushMatrix();
                GuiGraphicsExtractor.pose().translate(x + 25, y + 7);
                LegacyFontUtil.applySmallerFont(LegacyFontUtil.MOJANGLES_11_FONT, b -> {
                    Component effect = getEffectName(mobEffectInstance);
                    if (!b) GuiGraphicsExtractor.pose().scale(2 / 3f, 2 / 3f);
                    GuiGraphicsExtractor.text(mc.font, effect, 0, 0, 0xFFFFFFFF);
                    GuiGraphicsExtractor.pose().translate(0, 10 * (b ? 1 : 1.5f));
                    GuiGraphicsExtractor.text(mc.font, MobEffectUtil.formatDuration(mobEffectInstance, 1.0f, mc.level.tickRateManager().tickrate()), 0, 0, 0xFF7F7F7F);
                });
                GuiGraphicsExtractor.pose().popMatrix();
            }
            FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(
                    //$ gui_to_hud
                    Hud
                            .getMobEffectSprite(mobEffectInstance.getEffect()), x + (bl ? 3 : 5), y + 5, 18, 18);
            y -= m;
        }
        if (!bl && mouseX >= x && mouseX <= x + 28) {
            int n = topPos + imageHeight - 28;
            MobEffectInstance mobEffectInstance = null;
            for (MobEffectInstance mobEffectInstance2 : iterable) {
                if (mouseY >= n && mouseY <= n + m) {
                    mobEffectInstance = mobEffectInstance2;
                }
                n -= m;
            }
            if (mobEffectInstance != null) {
                List<Component> list = List.of(getEffectName(mobEffectInstance), MobEffectUtil.formatDuration(mobEffectInstance, 1.0f, mc.level.tickRateManager().tickrate()));
                GuiGraphicsExtractor.setTooltipForNextFrame(mc.font, list, Optional.empty(), mouseX, mouseY);
            }
        }
    }

    public static Component getEffectName(MobEffectInstance mobEffectInstance) {
        MutableComponent mutableComponent = mobEffectInstance.getEffect()/*? if >=1.20.5 {*/.value()/*?}*/.getDisplayName().copy();
        if (mobEffectInstance.getAmplifier() >= 1 && mobEffectInstance.getAmplifier() <= 9) {
            mutableComponent.append(CommonComponents.SPACE).append(Component.translatable("enchantment.level." + (mobEffectInstance.getAmplifier() + 1)));
        }

        return mutableComponent;
    }

    public static List<FormattedCharSequence> getTooltip(List<Component> tooltip, int width) {
        return tooltip.stream().map(c -> mc.font.split(c, width)).flatMap(List::stream).toList();
    }

    public static MutableComponent getAppendedComponent(List<Component> tooltip) {
        MutableComponent component = Component.empty();
        for (int i = 0; i < tooltip.size(); i++) {
            Component line = tooltip.get(i);
            component.append(line);
            if (i < tooltip.size() - 1) component.append("\n");
        }
        return component;
    }

    public static List<Component> getTooltip(ItemStack stack) {
        return getTooltip(stack, false);
    }

    public static List<Component> getTooltip(ItemStack stack, boolean removeBlankLines) {
        List<Component> lines = stack.getTooltipLines(/*? if >1.20.5 {*/Item.TooltipContext.of(mc.level),/*?}*/ mc.player, LegacyOptions.advancedHeldItemTooltip.get() ? TooltipFlag.ADVANCED : TooltipFlag.NORMAL);
        if (removeBlankLines) lines.removeIf(component -> component.getString().isBlank());
        return LegacyItemUtil.sanitizeTooltip(stack, lines);
    }

    public static List<FormattedCharSequence> getTooltip(ItemStack stack, int width) {
        return getTooltip(getTooltip(stack), width);
    }

    public static void renderHUDTooltip(GuiGraphicsExtractor GuiGraphicsExtractor, int shift) {
        if (!FactoryGuiElement.SELECTED_ITEM_NAME.isVisible(FactoryScreenUtil.getGuiAccessor()) || LegacyRenderUtil.getSelectedItemTooltipLines() == 0)
            return;
        LegacyRenderUtil.prepareHUDRender(GuiGraphicsExtractor);
        GuiGraphicsExtractor.pose().translate(0, GuiGraphicsExtractor.guiHeight() - Math.max(shift, LegacyRenderUtil.getHUDSize()));
        FactoryAPIClient.getProfiler().push("selectedItemName");
        LegacyFontUtil.applySDFont(sd -> {
        if (GuiAccessor.getInstance().getToolHighlightTimer() > 0 && !GuiAccessor.getInstance().getLastToolHighlight().isEmpty()) {
            Font font = /*? if forge || neoforge {*//*Objects.requireNonNullElse(IClientItemExtensions.of(GuiAccessor.getInstance().getLastToolHighlight()).getFont(GuiAccessor.getInstance().getLastToolHighlight(), IClientItemExtensions.FontContext.SELECTED_ITEM_NAME), mc.font)*//*?} else {*/  mc.font/*?}*/;
            List<Component> tooltip = LegacyRenderUtil.getTooltip(GuiAccessor.getInstance().getLastToolHighlight(), true);
            Object2IntMap<Component> tooltipLines = tooltip.stream().limit(LegacyRenderUtil.getSelectedItemTooltipLines()).map(c -> tooltip.indexOf(c) == LegacyRenderUtil.getSelectedItemTooltipLines() - 1 && LegacyOptions.itemTooltipEllipsis.get() ? MORE : c).collect(Collectors.toMap(Function.identity(), font::width, (a, b) -> b, Object2IntLinkedOpenHashMap::new));
            int l = Math.min((int) ((float) GuiAccessor.getInstance().getToolHighlightTimer() * 256.0f / 10.0f), 255);
            if (l > 0) {
                int itemNameText = CommonColor.ITEM_NAME_TEXT.get();
                int itemTooltipText = CommonColor.ITEM_TOOLTIP_TEXT.get();
                int itemNameColor = (itemNameText & 0x00FFFFFF) | Math.round((itemNameText >>> 24) * l / 255f * getHUDOpacity()) << 24;
                int itemTooltipColor = (itemTooltipText & 0x00FFFFFF) | Math.round((itemTooltipText >>> 24) * l / 255f * getHUDOpacity()) << 24;
                int defaultColor = 0x00FFFFFF | Math.round(l * getHUDOpacity()) << 24;
                boolean overrideItemNameColor = CommonColor.ITEM_NAME_TEXT.isOverridden();
                boolean overrideItemTooltipColor = CommonColor.ITEM_TOOLTIP_TEXT.isOverridden();
                int height = LegacyOptions.selectedItemTooltipSpacing.get() * (tooltipLines.size() - 1);
                GuiGraphicsExtractor.pose().translate(0, -height);
                if (!mc.options.backgroundForChatOnly().get()) {
                    int backgroundWidth = tooltipLines.values().intStream().max().orElse(0) + 4;
                    int backgroundX = (GuiGraphicsExtractor.guiWidth() - backgroundWidth) / 2;
                    FactoryGuiGraphics.of(GuiGraphicsExtractor).setBlitColor(1.0f, 1.0f, 1.0f, l / 255f);
                    LegacyRenderUtil.renderPointerPanel(GuiGraphicsExtractor, backgroundX, -4, backgroundWidth, height + 15);
                    FactoryGuiGraphics.of(GuiGraphicsExtractor).clearBlitColor();
                }
                int[] line = {0};
                tooltipLines.forEach((mutableComponent, width) -> {
                    int x = (GuiGraphicsExtractor.guiWidth() - width) / 2;
                    boolean itemNameLine = line[0]++ == 0;
                    boolean useItemNameColor = itemNameLine && overrideItemNameColor && (mutableComponent.getStyle().getColor() == null || mutableComponent.getStyle().getColor().getValue() == 0xFFFFFF);
                    boolean useItemTooltipColor = !itemNameLine && overrideItemTooltipColor;
                    Component text = mutableComponent;
                    int color = defaultColor;
                    if (useItemNameColor) {
                        text = mutableComponent.copy().withStyle(s -> s.withColor(itemNameText & 0x00FFFFFF));
                        color = itemNameColor;
                    } else if (useItemTooltipColor) {
                        text = mutableComponent.copy().withStyle(s -> s.withColor(itemTooltipText & 0x00FFFFFF));
                        color = itemTooltipColor;
                    }
                    GuiGraphicsExtractor.text(font, text, x, 0, color);
                    GuiGraphicsExtractor.pose().translate(0, LegacyOptions.selectedItemTooltipSpacing.get());
                });
            }
        }});
        FactoryAPIClient.getProfiler().pop();
        LegacyRenderUtil.finalizeHUDRender(GuiGraphicsExtractor);
    }

    public static void renderGuiEffects(GuiGraphicsExtractor GuiGraphicsExtractor) {
        Collection<MobEffectInstance> collection = mc.player.getActiveEffects();
        if (!FactoryGuiElement.EFFECTS.isVisible(FactoryScreenUtil.getGuiAccessor()) || collection.isEmpty()) {
            return;
        }
        int i = 0;
        int j = 0;
        float backAlpha = LegacyRenderUtil.getHUDOpacity();

        for (MobEffectInstance mobEffectInstance : Ordering.natural().reverse().sortedCopy(collection)) {
            Holder<MobEffect> mobEffect = /*? if <1.20.5 {*//*BuiltInRegistries.MOB_EFFECT.wrapAsHolder(mobEffectInstance.getEffect())*//*?} else {*/mobEffectInstance.getEffect()/*?}*/;
            if (!mobEffectInstance.showIcon()) continue;
            int k = GuiGraphicsExtractor.guiWidth() - 55;
            int l = 18;
            if (mc.isDemo()) {
                l += 15;
            }
            if (mobEffect.value().isBeneficial()) {
                k -= 24 * ++i;
            } else {
                k -= 24 * ++j;
                l += 24;
            }
            float f = 1.0f;
            FactoryGuiGraphics.of(GuiGraphicsExtractor).setBlitColor(1.0f, 1.0f, 1.0f, backAlpha);
            LegacyRenderUtil.renderPointerPanel(GuiGraphicsExtractor, k, l, 24, 24);
            if (mobEffectInstance.endsWithin(200)) {
                int m = mobEffectInstance.getDuration();
                f = Mth.clamp((float) m / 10.0f / 5.0f * 0.5f, 0.0f, 0.5f) + Mth.cos((float) m * (float) Math.PI / 5.0f) * Mth.clamp((10 - m / 20) / 10.0f * 0.25f, 0.0f, 0.25f);
            }
            FactoryScreenUtil.enableBlend();

            FactoryGuiGraphics.of(GuiGraphicsExtractor).setBlitColor(1.0f, 1.0f, 1.0f, f * backAlpha);
            FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(
                    //$ gui_to_hud
                    Hud
                            .getMobEffectSprite(mobEffect), k + 3, l + 3, 18, 18);
            FactoryScreenUtil.disableBlend();
        }
        FactoryGuiGraphics.of(GuiGraphicsExtractor).setBlitColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    public static void renderTooltipInternal(GuiGraphicsExtractor graphics, Font font, List<ClientTooltipComponent> list, int i, int j, ClientTooltipPositioner clientTooltipPositioner/*? if forge || neoforge {*//*, ItemStack tooltipStack*//*?}*/) {
        if (list.isEmpty()) return;
        //? if forge {
        /*RenderTooltipEvent.Pre preEvent = ForgeHooksClient.onRenderTooltipPre(tooltipStack, graphics, i, j, graphics.guiWidth(), graphics.guiHeight(), list, font, clientTooltipPositioner, null);
        if (preEvent == null) return;
        *///?} else if neoforge {
        /*RenderTooltipEvent.Pre preEvent = ClientHooks.onRenderTooltipPre(tooltipStack, graphics, i, j, graphics.guiWidth(), graphics.guiHeight(), list, font, clientTooltipPositioner);
        if (preEvent.isCanceled()) return;
        *///?}
        //? if forge || neoforge {
        /*font = preEvent.getFont();
        i = preEvent.getX();
        j = preEvent.getY();
        *///?}
        int k = 0;
        int l = 0;

        for (ClientTooltipComponent tooltipComponent : list) {
            k = Math.max(tooltipComponent.getWidth(font), k);
            l += tooltipComponent.getHeight(/*? if >=1.21.2 {*/font/*?}*/);
        }

        float scale = clientTooltipPositioner instanceof ScaledTooltipPositioner scaled ? scaled.scale() : LegacyRenderUtil.getTooltipScale();
        Vector2ic vector2ic = clientTooltipPositioner.positionTooltip(graphics.guiWidth(), graphics.guiHeight(), i, j, (int) (k * scale), (int) (l * scale));
        int p = vector2ic.x();
        int q = vector2ic.y();
        graphics.pose().pushMatrix();
        if (i == (int) Legacy4JClient.controllerManager.getPointerX() && j == (int) Legacy4JClient.controllerManager.getPointerY() && clientTooltipPositioner == DefaultTooltipPositioner.INSTANCE)
            graphics.pose().translate((float) (Legacy4JClient.controllerManager.getPointerX() - i), (float) (Legacy4JClient.controllerManager.getPointerY() - j));
        graphics.pose().translate(p, q);
        int scaledWidth = Math.round(scale * k);
        int scaledHeight = Math.round(scale * l);
        switch (LegacyOptions.getUIMode()) {
            case FHD -> LegacyRenderUtil.renderPointerPanel(graphics, -3, -6, scaledWidth + 7, scaledHeight + 9);
            case SD -> LegacyRenderUtil.renderPointerPanel(graphics, -3, -4, scaledWidth + 7, scaledHeight + 6);
            default -> LegacyRenderUtil.renderPointerPanel(graphics, -5, -9, scaledWidth + 11, scaledHeight + 13);
        }
        graphics.pose().scale(scale, scale);
        int s = 0;

        int t;
        ClientTooltipComponent tooltipComponent;
        try {
            Integer itemNameText = CommonColor.ITEM_NAME_TEXT.isOverridden() ? CommonColor.ITEM_NAME_TEXT.get() : null;
            Integer itemTooltipText = CommonColor.ITEM_TOOLTIP_TEXT.isOverridden() ? CommonColor.ITEM_TOOLTIP_TEXT.get() : null;
            for (t = 0; t < list.size(); ++t) {
                tooltipComponent = list.get(t);
                tooltipTextColorOverride = t == 0 ? itemNameText : itemTooltipText;
                tooltipTextColorOverrideForcesStyle = t == 0 && itemNameText != null;
                tooltipComponent.extractText(graphics, font, 0, s);
                s += tooltipComponent.getHeight(/*? if >=1.21.2 {*/font/*?}*/);
            }
        } finally {
            tooltipTextColorOverride = null;
            tooltipTextColorOverrideForcesStyle = false;
        }

        s = 0;

        for (t = 0; t < list.size(); ++t) {
            tooltipComponent = list.get(t);
            tooltipComponent.extractImage(font, 0, s,/*? if >=1.21.2 {*/k, l,/*?}*/ graphics);
            s += tooltipComponent.getHeight(/*? if >=1.21.2 {*/font/*?}*/);
        }
        graphics.pose().popMatrix();
    }

    public static void renderTopText(GuiGraphicsExtractor GuiGraphicsExtractor, TopMessage topMessage, int y, float scale, int ticks) {
        if (topMessage != null && ticks < topMessage.ticksOnScreen()) {
            FactoryScreenUtil.disableDepthTest();
            GuiGraphicsExtractor.pose().pushMatrix();
            GuiGraphicsExtractor.pose().translate(GuiGraphicsExtractor.guiWidth() / 2f, y);
            GuiGraphicsExtractor.pose().scale(scale, scale);
            if (topMessage.pulse()) {
                float pulse = Util.getMillis() / 400f % 1;
                pulse = 1 + (pulse > 0.5f ? 1 - pulse : pulse) / 10;
                GuiGraphicsExtractor.pose().scale(pulse, pulse);
            }
            GuiGraphicsExtractor.pose().translate(-mc.font.width(topMessage.message()) / 2f, 0);
            float maxFade = Math.min(topMessage.ticksOnScreen(), 20);
            float fade = topMessage.fade() ? Math.min(1, (topMessage.ticksOnScreen() - (ticks + FactoryAPIClient.getPartialTick())) / maxFade) : 1;
            GuiGraphicsExtractor.text(mc.font, topMessage.message(), 0, 0, fade < 1 ? ColorUtil.withAlpha(topMessage.baseColor(), fade) : topMessage.baseColor(), topMessage.shadow());
            GuiGraphicsExtractor.pose().popMatrix();
            FactoryScreenUtil.enableDepthTest();
        }
    }

    public static float getFlyingViewRollingRotation(float original) {
        if (LegacyOptions.flyingViewRolling.get() && mc.player != null && mc.player.isFallFlying()) {
            float f = FactoryAPIClient.getGamePartialTick(false);
            Vec3 vec3 = mc.player.getViewVector(f);
            Vec3 vec32 = mc.player.avatarState().deltaMovementOnPreviousTick().lerp(mc.player.getDeltaMovement(), f);
            double d = vec32.horizontalDistanceSqr();
            double e = vec3.horizontalDistanceSqr();
            if (d > 0.0 && e > 0.0) {
                double dot = (vec32.x * vec3.x + vec32.z * vec3.z) / Math.sqrt(d * e);
                double angle = Math.acos(Mth.clamp(dot, -1.0, 1.0));
                double z = Math.min(Math.PI / 8, angle / 2.5);
                if (z > 0.0) {
                    double dir = -Math.signum(vec32.x * vec3.z - vec32.z * vec3.x);
                    return (float)(original + dir * z);
                }
            }
        }
        return original;
    }

    public static float getFlyingViewYRotation(float original) {
        if (LegacyOptions.flyingViewRolling.get() && mc.player != null && mc.player.isFallFlying()) {
            float f = FactoryAPIClient.getGamePartialTick(false);
            Vec3 vec3 = mc.player.getViewVector(f);
            Vec3 vec32 = mc.player.avatarState().deltaMovementOnPreviousTick().lerp(mc.player.getDeltaMovement(), f);
            double d = vec32.horizontalDistanceSqr();
            double e = vec3.horizontalDistanceSqr();
            if (d > 0.01 && e > 0.01) {
                double dot = (vec32.x * vec3.x + vec32.z * vec3.z) / Math.sqrt(d * e);
                double angle = Math.acos(Mth.clamp(dot, -1.0, 1.0));
                double forwardAlignment = Mth.clamp(dot, 0.0, 1.0);
                if (angle > 0.0 && forwardAlignment > 0.0) {
                    double dir = -Math.signum(vec32.x * vec3.z - vec32.z * vec3.x);
                    return (float)(original + dir * angle * forwardAlignment * 0.25);
                }
            }
        }
        return original;
    }

    public static void renderGameOverlay(GuiGraphicsExtractor graphics) {
        if (!MinecraftAccessor.getInstance().hasGameLoaded()) return;
        float partialTick = FactoryAPIClient.getPartialTick();
        boolean canRenderElement = FactoryAPIClient.getScreen() != null || LegacyOptions.displayHUD.get() &&
                                                                           //? if <26.2 {
                                                                           /*!mc.options.hideGui;
                                                                           *///?} else {
                                                                           !mc.gui.hud.isHidden();
                                                                           //?}
        LegacyTip tip = LegacyTipManager.getActualTip();
        if ((!LegacyTipManager.tips.isEmpty() || tip != null) && canRenderElement) {
            if (tip == null) tip = LegacyTipManager.updateTip();
            tip.setX(graphics.guiWidth() - tip.getWidth() - 30);
        tip.extractRenderState(graphics, 0, 0, partialTick);
            if (tip.visibility == Toast.Visibility.HIDE) LegacyTipManager.updateTip();
        }

        if (mc.options.showAutosaveIndicator().get() && canRenderElement && (FactoryAPIClient.getGuiOrHud(mc).autosaveIndicatorValue > 0 || FactoryAPIClient.getGuiOrHud(mc).lastAutosaveIndicatorValue > 0) && Mth.clamp(Mth.lerp(FactoryAPIClient.getPartialTick(), FactoryAPIClient.getGuiOrHud(mc).lastAutosaveIndicatorValue, FactoryAPIClient.getGuiOrHud(mc).autosaveIndicatorValue), 0.0f, 1.0f) > 0.02) {
            FactoryScreenUtil.disableDepthTest();
            LegacyRenderUtil.drawAutoSavingIcon(graphics, graphics.guiWidth() - 66, 44);
            FactoryScreenUtil.enableDepthTest();
        }

        if (!ReplayCompat.isRendering() && /*cursor hidden check in case it isn't obvious*/!SDLMouse.SDL_GetWindowRelativeMouseMode(mc.getWindow().handle()) && !Legacy4JClient.controllerManager.isCursorDisabled && !LegacyOptions.hasSystemCursor()) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(Legacy4JClient.controllerManager.getVisualPointerX() + LegacyTipManager.getTipXOffset(), Legacy4JClient.controllerManager.getVisualPointerY());
            FactoryGuiGraphics.of(graphics).blitSprite(LegacyOptions.getUIMode().isFHD() ? LegacySprites.POINTER : LegacySprites.SMALL_POINTER, -8, -8, 16, 16);
            graphics.pose().popMatrix();
        }
    }

    public static void renderPotionLevel(GuiGraphicsExtractor graphics, int i, int j, ItemStack itemStack) {
        if (!LegacyOptions.legacyPotionsBar.get()) return;
        int potionLevel = Math.min(LegacyItemUtil.getPotionLevel(itemStack), 4);
        if (potionLevel > 0) {
            int x = i + 3;
            int y = j + 13;
            graphics.fill(x, y, x + 11, y + 2, -16777216);
            for (int k = 0; k < potionLevel; k++) {
                graphics.fill(x + k * 3, y, x + k * 3 + 2, y + 2, 0xFF00DDE5);
            }
        }
    }

    public static Screen getInitialScreen() {
        TitleScreen titleScreen = new TitleScreen(LegacyOptions.titleScreenFade.get());
        if (LegacyOptions.skipInitialSaveWarning.get()) {
            return titleScreen;
        } else return new SaveInfoScreen(titleScreen);
    }

    public static ScreenDirection getScreenDirection(double x, double y) {
        if (Math.abs(x) > Math.abs(y)) {
            if (x > 0)
                return ScreenDirection.RIGHT;
            else if (x < 0)
                return ScreenDirection.LEFT;
        }
        if (y > 0)
            return ScreenDirection.DOWN;
        else if (y < 0)
            return ScreenDirection.UP;
        return null;
    }

    public static int getBossBarTextColor(BossEvent.BossBarColor color) {
        return (switch (color) {
            case PINK -> CommonColor.DARK_PURPLE;
            case BLUE -> CommonColor.DARK_BLUE;
            case RED -> CommonColor.DARK_RED;
            case GREEN -> CommonColor.GREEN;
            case YELLOW -> CommonColor.YELLOW;
            case PURPLE -> CommonColor.LIGHT_PURPLE;
            case WHITE -> CommonColor.WHITE;
        }).get();
    }

    public static boolean hasHorizontalArtifacts() {
        return isNvidia;
    }
}
