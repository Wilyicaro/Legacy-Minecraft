package wily.legacy.mixin.base.client.gui;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.AttackIndicatorStatus;
//? if >=1.21 {
import net.minecraft.client.DeltaTracker;
//?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if >=26.2 {
import net.minecraft.client.gui.Hud;
//?}
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
//? if >1.20.2 {
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerScoreEntry;
//?} else {
/*import net.minecraft.world.scores.Score;
 *///?}
//? if <1.21.5 {
/*import com.mojang.blaze3d.platform.GlStateManager;
 *///?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.factoryapi.base.client.FactoryGuiGraphics;
import wily.factoryapi.base.config.FactoryConfig;
import wily.legacy.client.LegacyGuiItemRenderer;
import wily.legacy.client.LegacyOptions;
import wily.legacy.config.LegacyCommonOptions;
import wily.legacy.util.LegacySprites;
import wily.legacy.client.control.tooltip.ControlTooltip;
import wily.legacy.client.screen.LegacyIconHolder;
import wily.legacy.util.client.LegacyRenderUtil;

import java.util.*;


@Mixin(
        //? if <26.2 {
        /*Gui.class
        *///?} else {
        Hud.class
        //?}
)
public abstract class GuiMixin implements ControlTooltip.Listener {
    @Final
    @Shadow
    private static Comparator<? super PlayerScoreEntry> SCORE_DISPLAY_ORDER;
    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    private long healthBlinkTime;

    @Shadow
    public abstract Font getFont();

    @Redirect(method = "extractSlot", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getPopTime()I"))
    public int renderSlot(ItemStack instance) {
        return 0;
    }

    @Redirect(method = "extractCrosshair", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
    public Object renderCrosshair(OptionInstance<AttackIndicatorStatus> instance) {
        return FactoryConfig.hasCommonConfigEnabled(LegacyCommonOptions.legacyCombat) ? AttackIndicatorStatus.OFF : instance.get();
    }

    @Redirect(method = "extractItemHotbar", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
    public Object renderItemHotbar(OptionInstance<AttackIndicatorStatus> instance) {
        return FactoryConfig.hasCommonConfigEnabled(LegacyCommonOptions.legacyCombat) ? AttackIndicatorStatus.OFF : instance.get();
    }

    @ModifyArg(method = "extractCrosshair", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    public RenderPipeline renderCrosshair(RenderPipeline renderPipeline) {
        return LegacyOptions.invertedCrosshair.get() ? renderPipeline : RenderPipelines.GUI_TEXTURED;
    }

    @ModifyArg(method = "extractCrosshair", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIII)V"))
    public RenderPipeline renderCrosshairAttackIndicator(RenderPipeline renderPipeline) {
        return LegacyOptions.invertedCrosshair.get() ? renderPipeline : RenderPipelines.GUI_TEXTURED;
    }

    @Inject(method = "extractEffects", at = @At("HEAD"), cancellable = true)
    public void renderEffects(GuiGraphicsExtractor GuiGraphicsExtractor, DeltaTracker deltaTracker, CallbackInfo ci) {
        ci.cancel();
        LegacyRenderUtil.renderGuiEffects(GuiGraphicsExtractor);
    }

    @Inject(method = "extractItemHotbar", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V", ordinal = 1))
    private void renderHotbarSelection(GuiGraphicsExtractor GuiGraphicsExtractor, DeltaTracker deltaTracker, CallbackInfo ci) {
        FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(LegacySprites.HOTBAR_SELECTION, 24, 24, 0, 23, GuiGraphicsExtractor.guiWidth() / 2 - 91 - 1 + minecraft.player.getInventory()./*? if <1.21.5 {*//*selected*//*?} else {*/getSelectedSlot()/*?}*/ * 20, GuiGraphicsExtractor.guiHeight(), 0, 24, 1);
    }

    @WrapWithCondition(method = "extractCrosshair", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V", ordinal = 0))
    private boolean renderCrosshair(GuiGraphicsExtractor instance, RenderPipeline renderPipeline, Identifier arg, int i, int j, int k, int l) {
        if (LegacyOptions.getUIMode().isFHD()) {
            int size = 15 * minecraft.getWindow().getGuiScale() - 1;
            instance.pose().pushMatrix();
            instance.pose().translate(instance.guiWidth() / 2, instance.guiHeight() / 2);
            instance.pose().scale(1f / minecraft.getWindow().getGuiScale());
            instance.blitSprite(renderPipeline, arg, -size / 2, -size / 2, size, size);
            instance.pose().popMatrix();
            return false;
        }
        return true;
    }


    //? if <26.2 {
    /*@WrapMethod(method = "extractSlot")
    void renderSlotWithTransparency(GuiGraphicsExtractor graphics, int i, int j, DeltaTracker deltaTracker, Player player, ItemStack itemStack, int k, Operation<Void> original) {
        LegacyGuiItemRenderer.secureTranslucentRender(true, LegacyRenderUtil.getHUDOpacity(), b -> original.call(graphics, i, j, deltaTracker, player, itemStack, k));
    }
    *///?} else {
    @Inject(method = "extractSlot", at = @At("HEAD"))
    private void pushHotbarSlotOpacity(GuiGraphicsExtractor graphics, int i, int j, DeltaTracker deltaTracker, Player player, ItemStack itemStack, int k, CallbackInfo ci) {
        LegacyGuiItemRenderer.pushOpacity(LegacyRenderUtil.getHUDOpacity());
    }

    @Inject(method = "extractSlot", at = @At("RETURN"))
    private void popHotbarSlotOpacity(GuiGraphicsExtractor graphics, int i, int j, DeltaTracker deltaTracker, Player player, ItemStack itemStack, int k, CallbackInfo ci) {
        LegacyGuiItemRenderer.popOpacity();
    }
    //?}

    @WrapOperation(method = "extractSlot", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;item(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;III)V"))
    private void renderHotbarItem(GuiGraphicsExtractor graphics, LivingEntity entity, ItemStack itemStack, int i, int j, int k, Operation<Void> original) {
        if (!LegacyIconHolder.usesSlotPadding(itemStack)) {
            original.call(graphics, entity, itemStack, i, j, k);
            return;
        }
        LegacyIconHolder.renderPaddedItem(graphics, itemStack, i, j, () -> original.call(graphics, entity, itemStack, 0, 0, k));
    }

    @Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void displayScoreboardSidebar(GuiGraphicsExtractor GuiGraphicsExtractor, Objective objective, CallbackInfo ci) {
        ci.cancel();
        if (!LegacyRenderUtil.canDisplayHUD()) return;
        Scoreboard scoreboard = objective.getScoreboard();
        NumberFormat numberFormat = objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
        List<PlayerScoreEntry> scores = scoreboard.listPlayerScores(objective).stream().filter((playerScoreEntry) -> !playerScoreEntry.isHidden()).sorted(SCORE_DISPLAY_ORDER).limit(15L).toList();
        Component component = objective.getDisplayName();
        int i = this.getFont().width(component);
        int k = this.getFont().width(": ");
        int j = Math.max(i, scores.stream().mapToInt(lv -> {
            int w = getFont().width(lv.formatValue(numberFormat));
            return this.getFont().width(PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(lv.owner()), lv.ownerName())) + (w > 0 ? k + w : 0);
        }).max().orElse(0));

        Objects.requireNonNull(this.getFont());
        int l = scores.size() * 9;
        int m = GuiGraphicsExtractor.guiHeight() / 2 + l / 3;
        int x = GuiGraphicsExtractor.guiWidth() - 8;
        int o = x - j;
        int p = x + 2;
        Objects.requireNonNull(this.getFont());
        int s = m - scores.size() * 9;
        Objects.requireNonNull(this.getFont());
        LegacyRenderUtil.renderPointerPanel(GuiGraphicsExtractor, o - 6, s - 16, j + 12, scores.size() * 9 + 22);
        Font var18 = this.getFont();
        int var10003 = o + j / 2 - i / 2;
        Objects.requireNonNull(this.getFont());
        GuiGraphicsExtractor.text(var18, component, var10003, s - 9, -1, false);

        for (int t = 0; t < scores.size(); ++t) {
            PlayerScoreEntry lv = scores.get(t);
            x = scores.size() - t;
            Objects.requireNonNull(this.getFont());
            int u = m - x * 9;
            GuiGraphicsExtractor.text(this.getFont(), PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(lv.owner()), lv.ownerName()), o, u, -1, false);
            Component score = lv.formatValue(numberFormat);
            GuiGraphicsExtractor.text(this.getFont(), score, p - getFont().width(score), u, -1, false);
        }
    }

    @Inject(method = "extractSavingIndicator", at = @At("HEAD"), cancellable = true)
    public void renderAutoSaveIndicator(GuiGraphicsExtractor GuiGraphicsExtractor,/*? if >=1.21 {*/ DeltaTracker deltaTracker,/*?}*/ CallbackInfo ci) {
        ci.cancel();
    }

    @WrapWithCondition(method = "extractDebugOverlay", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/DebugScreenOverlay;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
    private boolean extractDebugOverlay(DebugScreenOverlay instance, GuiGraphicsExtractor GuiGraphicsExtractor) {
        return minecraft.level != null;
    }

    @Redirect(method = "tick()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z"))
    private boolean tick(ItemStack instance) {
        return !LegacyRenderUtil.getTooltip(instance).equals(LegacyRenderUtil.getTooltip(minecraft.player.getInventory()./*? if <1.21.5 {*//*getSelected()*//*?} else {*/getSelectedItem()/*?}*/));
    }

    @Redirect(method = "tick()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
    private Object tick(OptionInstance<Double> instance) {
        return Math.min(LegacyRenderUtil.getSelectedItemTooltipLines(), LegacyRenderUtil.getTooltip(minecraft.player.getInventory()./*? if <1.21.5 {*//*getSelected()*//*?} else {*/getSelectedItem()/*?}*/).size()) * instance.get();
    }

    @Inject(method = /*? if forge {*/ /*"renderSelectedItemName(Lnet/minecraft/client/gui/GuiGraphicsExtractor;I)V" *//*?} else if neoforge {*/ /*"extractSelectedItemName(Lnet/minecraft/client/gui/GuiGraphicsExtractor;I)V" *//*?} else {*/"extractSelectedItemName"/*?}*/, at = @At("HEAD"), cancellable = true/*? if forge || neoforge {*//*, remap = false*//*?}*/)
    public void renderSelectedItemName(GuiGraphicsExtractor GuiGraphicsExtractor, /*? if forge || neoforge {*/ /*int shift, *//*?}*/ CallbackInfo ci) {
        ci.cancel();
        LegacyRenderUtil.renderHUDTooltip(GuiGraphicsExtractor, /*? if forge || neoforge {*/ /*shift *//*?} else {*/0/*?}*/);
    }

    @Redirect(method = /*? if neoforge {*//*"extractHealthLevel"*//*?} else {*/"extractPlayerHealth"/*?}*/, at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/" + /*? if <26.2 {*//*"Gui"*//*?} else {*/"Hud"/*?}*/ + ";healthBlinkTime:J", opcode = Opcodes.PUTFIELD))
    private void renderPlayerHealth(/*? if <26.2 {*//*Gui*//*?} else {*/Hud/*?}*/ instance, long value) {
        healthBlinkTime = value - (LegacyOptions.legacyHearts.get() ? 6 : 0);
    }

    @WrapWithCondition(method = "extractHearts", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/" + /*? if <26.2 {*//*"Gui"*//*?} else {*/"Hud"/*?}*/ + ";extractHeart(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/" + /*? if <26.2 {*//*"Gui"*//*?} else {*/"Hud"/*?}*/ + "$HeartType;IIZZZ)V", ordinal = 2))
    private boolean noFlashingHeart(/*? if <26.2 {*//*Gui*//*?} else {*/Hud/*?}*/ instance, GuiGraphicsExtractor arg, /*? if <26.2 {*//*Gui*//*?} else {*/Hud/*?}*/.HeartType arg2, int i, int j, boolean bl, boolean bl2, boolean bl3) {
        return !LegacyOptions.legacyHearts.get();
    }

    @ModifyArg(method = "extractHearts", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/" + /*? if <26.2 {*//*"Gui"*//*?} else {*/"Hud"/*?}*/ + ";extractHeart(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/" + /*? if <26.2 {*//*"Gui"*//*?} else {*/"Hud"/*?}*/ + "$HeartType;IIZZZ)V", ordinal = 3), index = 5)
    private boolean renderRemainingAsFlashing(boolean original, @Local(ordinal = 0, argsOnly = true) boolean flash) {
        return LegacyOptions.legacyHearts.get() ? flash : original;
    }
}
