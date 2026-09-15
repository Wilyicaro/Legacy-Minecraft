package wily.legacy.mixin.base.client.smithing;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.CyclingSlotBackground;
import net.minecraft.client.gui.screens.inventory.ItemCombinerScreen;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.SmithingMenu;
//? if >=26.2 {
import org.joml.Quaternionfc;
import org.joml.Vector3fc;
//?} else {
/*import org.joml.Quaternionf;
import org.joml.Vector3f;
*///?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.factoryapi.base.client.FactoryGuiGraphics;
import wily.factoryapi.base.client.UIAccessor;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.control.navigation.LegacySlotDisplay;
import wily.legacy.util.LegacySprites;
import wily.legacy.util.client.LegacyFontUtil;

@Mixin(SmithingScreen.class)
public abstract class SmithingScreenMixin extends ItemCombinerScreen<SmithingMenu> {

    private static final LegacySlotDisplay SLOTS_DISPLAY = new LegacySlotDisplay() {
        public int getWidth() {
            return 30;
        }
    };
    private static final LegacySlotDisplay SD_SLOTS_DISPLAY = new LegacySlotDisplay() {
        public int getWidth() {
            return 20;
        }
    };
    //? if >1.20.1
    @Shadow
    @Final
    //~ if >=26.2 'Vector3f ARMOR_STAND_TRANSLATION' -> 'Vector3fc ARMOR_STAND_TRANSLATION'
    private static Vector3fc ARMOR_STAND_TRANSLATION;
    @Shadow
    @Final
    //~ if >=26.2 'Quaternionf ARMOR_STAND_ANGLE' -> 'Quaternionfc ARMOR_STAND_ANGLE'
    private static Quaternionfc ARMOR_STAND_ANGLE;
    @Shadow
    private ArmorStandRenderState armorStandPreview;
    @Shadow
    @Final
    private CyclingSlotBackground templateIcon;
    @Shadow
    @Final
    private CyclingSlotBackground baseIcon;
    @Shadow
    @Final
    private CyclingSlotBackground additionalIcon;

    public SmithingScreenMixin(SmithingMenu itemCombinerMenu, Inventory inventory, Component component, Identifier resourceLocation) {
        super(itemCombinerMenu, inventory, component, resourceLocation);
    }

    @Override
    public void init() {
        boolean sd = LegacyOptions.getUIMode().isSD();
        ((wily.legacy.mixin.base.client.AbstractContainerScreenAccessor) this).legacy$setImageWidth(sd ? 130 : 207);
        ((wily.legacy.mixin.base.client.AbstractContainerScreenAccessor) this).legacy$setImageHeight(sd ? 140 : 215);
        inventoryLabelX = sd ? 7 : 10;
        inventoryLabelY = sd ? 67 : 105;
        titleLabelX = sd ? 54 : 56;
        titleLabelY = sd ? 6 : 25;
        int slotsSize = sd ? 13 : 21;
        LegacySlotDisplay defaultDisplay = new LegacySlotDisplay() {
            @Override
            public int getWidth() {
                return slotsSize;
            }
        };
        super.init();
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot s = menu.slots.get(i);
            if (i == 0) {
                LegacySlotDisplay.override(s, sd ? 7 : 10, sd ? 40 : 60, defaultDisplay);
            } else if (i == 1) {
                LegacySlotDisplay.override(s, sd ? 20 : 31, sd ? 40 : 60, defaultDisplay);
            } else if (i == 2) {
                LegacySlotDisplay.override(s, sd ? 33 : 52, sd ? 40 : 60, defaultDisplay);
            } else if (i == 3) {
                LegacySlotDisplay.override(s, sd ? 80 : 127, sd ? 36 : 56, sd ? SD_SLOTS_DISPLAY : SLOTS_DISPLAY);
            } else if (i < menu.slots.size() - 9) {
                LegacySlotDisplay.override(s, inventoryLabelX + (s.getContainerSlot() - 9) % 9 * slotsSize, (sd ? 77 : 116) + (s.getContainerSlot() - 9) / 9 * slotsSize, defaultDisplay);
            } else {
                LegacySlotDisplay.override(s, inventoryLabelX + s.getContainerSlot() * slotsSize, (sd ? 122 : 185), defaultDisplay);
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j) {
        LegacyFontUtil.applySDFont(b -> super.extractLabels(GuiGraphicsExtractor, i, j));
    }

    //? if >1.20.1 {
    @Override
    public void extractBackground(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j, float f) {
        super.extractBackground(GuiGraphicsExtractor, i, j, f);
    }

    //?} else {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor GuiGraphicsExtractor) {
    }
    *///?}
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    public void renderBg(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j, float f, CallbackInfo ci) {
        ci.cancel();
        boolean sd = LegacyOptions.getUIMode().isSD();
        FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(UIAccessor.of(this).getResourceLocation("imageSprite", sd ? LegacySprites.PANEL : LegacySprites.SMALL_PANEL), leftPos, topPos, imageWidth, imageHeight);
        GuiGraphicsExtractor.pose().pushMatrix();
        GuiGraphicsExtractor.pose().translate(leftPos + (sd ? 6.5f : 13.5f), topPos + (sd ? 3.5f : 9.5f));
        GuiGraphicsExtractor.pose().scale(sd ? 2.0f : 2.5f, sd ? 2.0f : 2.5f);
        FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(LegacySprites.SMITHING_HAMMER, 0, 0, 15, 15);
        GuiGraphicsExtractor.pose().popMatrix();
        GuiGraphicsExtractor.pose().pushMatrix();
        GuiGraphicsExtractor.pose().translate(leftPos + (sd ? 54 : 82), topPos + (sd ? 38 : 59));
        if (!sd) GuiGraphicsExtractor.pose().scale(1.5f, 1.5f);
        FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(sd ? LegacySprites.SMALL_ARROW : LegacySprites.ARROW, 0, 0, sd ? 16 : 22, sd ? 14 : 15);
        if (menu.hasRecipeError())
            FactoryGuiGraphics.of(GuiGraphicsExtractor).blitSprite(LegacySprites.ERROR_CROSS, 4, 0, 15, 15);
        GuiGraphicsExtractor.pose().popMatrix();
        GuiGraphicsExtractor.entity(armorStandPreview, sd ? 20 : 35, ARMOR_STAND_TRANSLATION, ARMOR_STAND_ANGLE, null, this.leftPos, this.topPos, this.leftPos + (sd ? 228 : 364), this.topPos + (sd ? 100 : 150));
    }

    @Inject(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/ItemCombinerScreen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", shift = At.Shift.AFTER))
    public void extractRenderState(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j, float f, CallbackInfo ci) {
        this.templateIcon.extractRenderState(this.menu, GuiGraphicsExtractor, f, this.leftPos, this.topPos);
        this.baseIcon.extractRenderState(this.menu, GuiGraphicsExtractor, f, this.leftPos, this.topPos);
        this.additionalIcon.extractRenderState(this.menu, GuiGraphicsExtractor, f, this.leftPos, this.topPos);
    }
}
