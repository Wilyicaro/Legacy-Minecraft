package wily.legacy.mixin.base.client;

//? if <1.21.5 {
/*import com.mojang.blaze3d.platform.GlStateManager;
 *///?}

import com.mojang.blaze3d.platform.InputConstants;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.ChatFormatting;
import net.minecraft.util.Util;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.WinScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.Music;
import net.minecraft.util.FormattedCharSequence;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.factoryapi.base.client.FactoryGuiGraphics;
import wily.factoryapi.util.FactoryScreenUtil;
import wily.legacy.Legacy4J;
import wily.legacy.client.CommonColor;
import wily.legacy.client.control.ControlType;
import wily.legacy.client.control.BindingState;
import wily.legacy.client.control.Controller;
import wily.legacy.client.control.ControllerBinding;
import wily.legacy.client.control.ControllerManager;
import wily.legacy.client.control.tooltip.ControlTooltip;
import wily.legacy.client.control.tooltip.ControlTooltipList;
import wily.legacy.client.control.tooltip.ControlTooltipRenderer;
import wily.legacy.client.control.tooltip.ControlTooltips;
import wily.legacy.client.screen.LegacyCreditsScreen;
import wily.legacy.util.client.LegacyFontUtil;
import wily.legacy.util.client.LegacyRenderUtil;

import java.io.Reader;
import java.util.List;

@Mixin(WinScreen.class)
public abstract class WinScreenMixin extends Screen implements Controller.Listener, ControlTooltip.Listener {

    @Unique
    Identifier POEM_BACKGROUND = Legacy4J.createModLocation("textures/gui/end_poem_background.png");
    @Unique
    Identifier CREDITS_BACKGROUND = Legacy4J.createModLocation(/*? if <1.21 {*//*"textures/gui/credits_background_120.png"*//*?} else if <26.1 {*//*"textures/gui/credits_background_121.png"*//*?} else {*/"textures/gui/credits_background.png"/*?}*/);
    @Unique
    Identifier CREDITS_BACKGROUND_FADE = Legacy4J.createModLocation(/*? if <1.21 {*//*"textures/gui/credits_background_fade_120.png"*//*?} else if <26.1 {*//*"textures/gui/credits_background_fade_121.png"*//*?} else {*/"textures/gui/credits_background_fade.png"/*?}*/);
    @Unique
    Identifier LEGACY_CREDITS = Legacy4J.createModLocation("texts/credits.json");
    @Shadow
    @Final
    private boolean poem;
    @Unique
    private IntSet titleLines;
    @Unique
    private IntSet nameLines;
    @Shadow
    private IntSet centeredLines;
    @Shadow
    private float scroll;
    @Shadow
    private float scrollSpeed;
    @Shadow
    private int totalScrollLength;
    @Shadow
    private List<FormattedCharSequence> lines;
    @Shadow
    private boolean speedupActive;
    @Shadow
    private int direction;
    @Shadow
    private void addCreditsFile(Reader reader) {
    }
    @Shadow
    private void addCreditsLine(Component component, boolean centered, boolean narrated) {
    }

    protected WinScreenMixin(Component component) {
        super(component);
    }

    @Unique
    private boolean isLegacyCredits() {
        return (Object) this instanceof LegacyCreditsScreen;
    }


    @Override
    public void addControlTooltips(ControlTooltipList list) {
        ControlTooltip.setupDefaultScreen(list, this);
        if (poem || isLegacyCredits()) list.clear().add(() -> ControlType.getActiveType().isKbm() ? ControlTooltip.getKeyIcon(InputConstants.KEY_ESCAPE) : ControllerBinding.RIGHT_BUTTON.getIcon(), () -> poem ? CommonComponents.GUI_CONTINUE : CommonComponents.GUI_BACK);
    }

    @Shadow
    protected abstract void extractVignette(GuiGraphicsExtractor arg);

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    public void extractRenderState(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j, float f, CallbackInfo ci) {
        if (!poem && !isLegacyCredits()) return;
        this.scroll = Math.max(0.0F, this.scroll + f * this.scrollSpeed * (poem ? 1.0f : 2f));
        if (poem) this.scroll = Math.min(this.scroll, totalScrollLength + height / 2f - 18);
        float g = -this.scroll;
        int m = height;
        if (poem) {
            FactoryGuiGraphics.of(GuiGraphicsExtractor).blit(POEM_BACKGROUND, 0, 0, 0, Util.getMillis() / 280f, GuiGraphicsExtractor.guiWidth(), GuiGraphicsExtractor.guiHeight(), 80, 80);
            extractVignette(GuiGraphicsExtractor);
            GuiGraphicsExtractor.pose().pushMatrix();
            GuiGraphicsExtractor.pose().translate(0.0F, g);
            LegacyFontUtil.defaultFontOverride = LegacyFontUtil.MOJANGLES_11_FONT;
            int k = this.width / 2 - 161;
            for (int n = 0; n < this.lines.size(); ++n) {
                int lineAdvance = getPoemLineAdvance(n);
                if (n == this.lines.size() - 1) {
                    float h = (float) m + g - (float) (this.height / 2 - 6);
                    if (h < 0.0F) {
                        GuiGraphicsExtractor.pose().translate(0.0F, -h);
                    }
                }

                if ((float) m + g + 12.0F + 8.0F > 0.0F && (float) m + g < (float) this.height) {
                    FormattedCharSequence formattedCharSequence = this.lines.get(n);

                    if (formattedCharSequence != FormattedCharSequence.EMPTY) {
                        boolean centered = this.centeredLines.contains(n);
                        GuiGraphicsExtractor.pose().pushMatrix();
                        GuiGraphicsExtractor.pose().translate(k, centered ? width / 2 : m);
                        GuiGraphicsExtractor.pose().scale(2, 2);
                        if (centered) {
                            GuiGraphicsExtractor.centeredText(this.font, formattedCharSequence, 0, 0, 0xFFFFFFFF);
                        } else {
                            GuiGraphicsExtractor.text(this.font, formattedCharSequence, 0, 0, 0xFFFFFFFF);
                        }
                        GuiGraphicsExtractor.pose().popMatrix();
                    }
                }

                m += lineAdvance;
            }
            GuiGraphicsExtractor.pose().popMatrix();
            LegacyFontUtil.defaultFontOverride = null;
        } else {
            int fixedWidth = Math.max(GuiGraphicsExtractor.guiHeight() * 16 / 9, GuiGraphicsExtractor.guiWidth());
            int fixedHeight = Math.max(GuiGraphicsExtractor.guiWidth() * 9 / 16, GuiGraphicsExtractor.guiHeight());
            float x = (fixedWidth - GuiGraphicsExtractor.guiWidth()) / 2f;
            float y = (fixedHeight - GuiGraphicsExtractor.guiHeight()) / 2f;
            FactoryGuiGraphics.of(GuiGraphicsExtractor).blit(CREDITS_BACKGROUND, 0, 0, x, y, GuiGraphicsExtractor.guiWidth(), GuiGraphicsExtractor.guiHeight(), fixedWidth, fixedHeight);

            GuiGraphicsExtractor.pose().pushMatrix();
            GuiGraphicsExtractor.pose().translate(0.0F, g);
            int k = this.width / 2;

            for (int n = 0; n < this.lines.size(); ++n) {
                if (n == this.lines.size() - 1) {
                    float h = (float) m + g - (float) (this.height / 2 - 6);
                    if (h < 0.0F) {
                        GuiGraphicsExtractor.pose().translate(0.0F, -h);
                    }
                }

                if ((float) m + g + 12.0F + 8.0F > 0.0F && (float) m + g < (float) this.height) {
                    FormattedCharSequence formattedCharSequence = this.lines.get(n);
                    boolean title = titleLines.contains(n);
                    GuiGraphicsExtractor.pose().pushMatrix();
                    GuiGraphicsExtractor.pose().translate(k - font.width(formattedCharSequence) * (title ? 1.5f : 1) / 2, m);
                    if (title) GuiGraphicsExtractor.pose().scale(1.5f, 1.5f);
                    LegacyRenderUtil.drawOutlinedString(GuiGraphicsExtractor, font, formattedCharSequence, 0, 0, (nameLines.contains(n) ? CommonColor.YELLOW : CommonColor.WHITE).get(), 0xFF000000, 0xFF000000, 0.4f);
                    GuiGraphicsExtractor.pose().popMatrix();
                }

                m += 18;
            }
            GuiGraphicsExtractor.pose().popMatrix();
            FactoryScreenUtil.enableBlend();
            FactoryGuiGraphics.of(GuiGraphicsExtractor).blit(CREDITS_BACKGROUND_FADE, 0, 0, x, y, GuiGraphicsExtractor.guiWidth(), GuiGraphicsExtractor.guiHeight(), fixedWidth, fixedHeight);
            FactoryScreenUtil.disableBlend();
            LegacyRenderUtil.renderLogo(GuiGraphicsExtractor);
        }
        ci.cancel();
    }

    @Unique
    private int getPoemLineAdvance(int index) {
        return 24;
    }

    @ModifyConstant(method = "calculateScrollSpeed", constant = @Constant(floatValue = 5.0F))
    private float useLegacyPoemScrollSpeed(float speed) {
        return poem ? 3.0F : speed;
    }

    @Override
    public void simulateKeyAction(ControllerManager manager, BindingState state) {
        if (!poem && !isLegacyCredits()) return;
        Controller.Listener.super.simulateKeyAction(manager, state);
        if (poem) {
            manager.simulateKeyAction(s -> s.is(ControllerBinding.RIGHT_STICK_UP), InputConstants.KEY_UP, InputConstants.KEYCODE_UP, state, true);
            manager.simulateKeyAction(s -> s.is(ControllerBinding.RIGHT_STICK_DOWN), InputConstants.KEY_DOWN, InputConstants.KEYCODE_DOWN, state, true);
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"))
    public void keyPressed(KeyEvent keyEvent, CallbackInfoReturnable<Boolean> cir) {
        if ((poem || isLegacyCredits()) && (keyEvent.isUp() || keyEvent.isDown())) {
            speedupActive = true;
            if (poem) direction = keyEvent.isUp() ? -1 : 1;
        }
    }

    @Inject(method = "keyReleased", at = @At("HEAD"))
    public void keyReleased(KeyEvent keyEvent, CallbackInfoReturnable<Boolean> cir) {
        if ((poem || isLegacyCredits()) && (keyEvent.isUp() || keyEvent.isDown())) {
            speedupActive = false;
        }
    }

    @Inject(method = "init", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/WinScreen;lines:Ljava/util/List;", opcode = Opcodes.PUTFIELD))
    private void initLineSets(CallbackInfo ci) {
        if (isLegacyCredits()) {
            this.titleLines = new IntOpenHashSet();
            this.nameLines = new IntOpenHashSet();
        }
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void updateTotalScrollLength(CallbackInfo ci) {
        if (poem) {
            while (!lines.isEmpty() && lines.get(lines.size() - 1) == FormattedCharSequence.EMPTY) lines.remove(lines.size() - 1);
            totalScrollLength = 0;
            for (int i = 0; i < lines.size(); i++) {
                totalScrollLength += getPoemLineAdvance(i);
            }
        } else if (isLegacyCredits()) {
            totalScrollLength = lines.size() * 18;
        }
    }

    @Inject(method = "init", at = @At(value = "INVOKE", target = /*? if <1.20.5 {*//*"Lnet/minecraft/client/gui/screens/WinScreen;wrapCreditsIO(Ljava/lang/String;Lnet/minecraft/client/gui/screens/WinScreen$CreditsReader;)V"*//*?} else {*/"Lnet/minecraft/client/gui/screens/WinScreen;wrapCreditsIO(Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/gui/screens/WinScreen$CreditsReader;)V"/*?}*/, ordinal = 1))
    private void addLegacyCredits(CallbackInfo ci) {
        if (!isLegacyCredits()) return;
        minecraft.getResourceManager().getResource(LEGACY_CREDITS).ifPresent(resource -> {
            try (Reader reader = resource.openAsReader()) {
                addCreditsFile(reader);
            } catch (Exception exception) {
                Legacy4J.LOGGER.error("Couldn't load Legacy4J credits from {}", LEGACY_CREDITS, exception);
            }
        });
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/WinScreen;respawn()V"), cancellable = true)
    private void loopLegacyCredits(CallbackInfo ci) {
        if (!isLegacyCredits()) return;
        scroll = 0;
        ci.cancel();
    }

    @ModifyArg(method = "init", at = @At(value = "INVOKE", target = /*? if <1.20.5 {*//*"Lnet/minecraft/client/gui/screens/WinScreen;wrapCreditsIO(Ljava/lang/String;Lnet/minecraft/client/gui/screens/WinScreen$CreditsReader;)V"*//*?} else {*/"Lnet/minecraft/client/gui/screens/WinScreen;wrapCreditsIO(Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/gui/screens/WinScreen$CreditsReader;)V"/*?}*/, ordinal = 0))
    private /*? if <1.20.5 {*//*String*//*?} else {*/Identifier/*?}*/ addPoemFile(/*? if <1.20.5 {*//*String*//*?} else {*/Identifier/*?}*/ arg) {
        Identifier langLocation = Legacy4J.createModLocation("end_poem/" + minecraft.getLanguageManager().getSelected() + ".txt");
        return minecraft.getResourceManager().getResource(langLocation).isPresent() ? langLocation/*? if <1.20.5 {*//*.toString()*//*?}*/ : arg;
    }

    @Inject(method = "addPoemFile", at = @At("HEAD"), cancellable = true)
    private void skipPostCredits(Reader reader, CallbackInfo ci) {
        if (poem && !lines.isEmpty()) ci.cancel();
    }

    @Inject(method = "addCreditsFile", at = @At("HEAD"), cancellable = true)
    private void skipCredits(Reader reader, CallbackInfo ci) {
        if (poem) ci.cancel();
    }

    @Inject(method = "getBackgroundMusic", at = @At("HEAD"), cancellable = true)
    private void useLevelMusic(CallbackInfoReturnable<Music> cir) {
        if (poem || isLegacyCredits()) cir.setReturnValue(null);
    }

    @Redirect(method = "addCreditsFile", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/WinScreen;addCreditsLine(Lnet/minecraft/network/chat/Component;ZZ)V", ordinal = 0))
    private void addCreditsFileHeading(WinScreen instance, Component arg, boolean bl, boolean bl2) {
        if (!isLegacyCredits()) addCreditsLine(arg, bl, bl2);
    }

    @Redirect(method = "addCreditsFile", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/WinScreen;addCreditsLine(Lnet/minecraft/network/chat/Component;ZZ)V", ordinal = 2))
    private void addCreditsFileSecondHeading(WinScreen instance, Component arg, boolean bl, boolean bl2) {
        if (!isLegacyCredits()) addCreditsLine(arg, bl, bl2);
    }

    @ModifyArg(method = "addCreditsFile", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;", ordinal = 0))
    private String addCreditsFileSectionToUppercase(String string) {
        return isLegacyCredits() ? string.toUpperCase() : string;
    }

    @Redirect(method = "addCreditsFile", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/MutableComponent;withStyle(Lnet/minecraft/ChatFormatting;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent addCreditsFileSectionStyle(MutableComponent instance, ChatFormatting arg) {
        return isLegacyCredits() ? instance : instance.withStyle(arg);
    }

    @Inject(method = "addCreditsFile", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/WinScreen;addCreditsLine(Lnet/minecraft/network/chat/Component;ZZ)V", ordinal = 1))
    private void addCreditsFileSectionTitle(Reader reader, CallbackInfo ci) {
        if (isLegacyCredits()) titleLines.add(lines.size());
    }

    @Inject(method = "addCreditsFile", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/WinScreen;addCreditsLine(Lnet/minecraft/network/chat/Component;ZZ)V", ordinal = 3))
    private void addCreditsFileDisciplineTitle(Reader reader, CallbackInfo ci) {
        if (isLegacyCredits()) titleLines.add(lines.size());
    }

    @Inject(method = "addCreditsFile", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/WinScreen;addCreditsLine(Lnet/minecraft/network/chat/Component;ZZ)V", ordinal = 5))
    private void addCreditsFileNames(Reader reader, CallbackInfo ci) {
        if (isLegacyCredits()) nameLines.add(lines.size());
    }

    @Redirect(method = "addCreditsFile", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;", ordinal = 3))
    private MutableComponent addCreditsFileRemoveNameSpacing(String string) {
        return isLegacyCredits() ? Component.empty() : Component.literal(string);
    }

    @ModifyArg(method = "addCreditsFile", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/MutableComponent;withStyle(Lnet/minecraft/ChatFormatting;)Lnet/minecraft/network/chat/MutableComponent;", ordinal = 3))
    private ChatFormatting addCreditsFileNameStyle(ChatFormatting arg) {
        return isLegacyCredits() ? ChatFormatting.YELLOW : arg;
    }

}
