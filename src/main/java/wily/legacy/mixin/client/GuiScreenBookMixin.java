package wily.legacy.mixin.client;

import com.google.common.collect.Lists;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenBook;
import net.minecraft.client.gui.GuiUtilRenderComponents;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemWrittenBook;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.control.ControlTooltips;
import wily.legacy.client.control.ControllerBinding;
import wily.legacy.client.control.ControllerManager;
import wily.legacy.client.gui.LegacyBookPageButton;
import wily.legacy.client.screen.LegacyConfirmationScreen;

@Mixin(GuiScreenBook.class)
public abstract class GuiScreenBookMixin extends GuiScreen implements ControlTooltips.Provider {
    @Unique
    private static final ResourceLocation LEGACY_BOOK = new ResourceLocation("textures/gui/book.png");
    @Shadow
    @Final
    private EntityPlayer editingPlayer;
    @Shadow
    @Final
    private ItemStack book;
    @Shadow
    @Final
    private boolean bookIsUnsigned;
    @Shadow
    private boolean bookGettingSigned;
    @Shadow
    private int updateCount;
    @Shadow
    private int bookTotalPages;
    @Shadow
    private int currPage;
    @Shadow
    private NBTTagList bookPages;
    @Shadow
    private String bookTitle;
    @Shadow
    private List<ITextComponent> cachedComponents;
    @Shadow
    private int cachedPage;
    @Shadow
    private GuiButton buttonDone;
    @Shadow
    private GuiButton buttonSign;
    @Shadow
    private GuiButton buttonFinalize;
    @Shadow
    private GuiButton buttonCancel;
    @Unique
    private List<String> legacy$initialPages;
    @Unique
    private LegacyBookPageButton legacy$nextPage;
    @Unique
    private LegacyBookPageButton legacy$previousPage;
    @Unique
    private int legacy$x;
    @Unique
    private int legacy$y;

    @Shadow
    private String pageGetCurrent() {
        throw new AssertionError();
    }

    @Shadow
    private void pageSetCurrent(String text) {
        throw new AssertionError();
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void legacy$init(EntityPlayer player, ItemStack stack, boolean unsigned, CallbackInfo ci) {
        legacy$initialPages = legacy$pages();
    }

    @Inject(method = "initGui", at = @At("RETURN"))
    private void legacy$initGui(CallbackInfo ci) {
        boolean sd = legacy$sd();
        cachedPage = -1;
        legacy$x = (width - legacy$width()) / 2;
        legacy$y = sd ? (height - 180) / 2 : (height - 248) / 2 - 30;
        buttonList.removeIf(button -> button.id == 1 || button.id == 2);
        int buttonY = legacy$y + (sd ? 185 : 253);
        if (bookIsUnsigned) {
            legacy$place(buttonSign, width / 2 - 108, buttonY, 100);
            legacy$place(buttonDone, width / 2 + 8, buttonY, 100);
            legacy$place(buttonFinalize, width / 2 - 108, buttonY, 98);
            legacy$place(buttonCancel, width / 2 + 8, buttonY, 98);
        } else {
            buttonList.remove(buttonDone);
        }
        float scale = sd ? 1.0f : 1.5f;
        int pageY = legacy$y + (sd ? 155 : 214);
        legacy$nextPage = new LegacyBookPageButton(1, legacy$x + (sd ? 101 : 139), pageY, true, scale);
        legacy$previousPage = new LegacyBookPageButton(2, legacy$x + (sd ? 19 : 26), pageY, false, scale);
        legacy$updatePageButtons();
    }

    @Inject(method = "drawScreen", at = @At("HEAD"), cancellable = true)
    private void legacy$drawScreen(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        ci.cancel();
        boolean sd = legacy$sd();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        LegacyRenderUtil.blit(LEGACY_BOOK, legacy$x, legacy$y, legacy$width(), sd ? 180 : 248, 20 / 256f, 1 / 256f, 166 / 256f, 181 / 256f);
        int textX = legacy$textX();
        int textY = legacy$textY();
        String cursor = (updateCount / 6 % 2 == 0 ? TextFormatting.BLACK : TextFormatting.GRAY) + "_";
        if (bookGettingSigned) {
            fontRenderer.drawString(I18n.format("book.editTitle"), textX, textY, 0);
            fontRenderer.drawString(bookTitle + cursor, textX + (114 - fontRenderer.getStringWidth(bookTitle)) / 2, legacy$y + (sd ? 36 : 50), 0);
            fontRenderer.drawString(TextFormatting.DARK_GRAY + I18n.format("book.byAuthor", editingPlayer.getName()), textX, legacy$y + (sd ? 44 : 61), 0);
            fontRenderer.drawSplitString(I18n.format("book.finalizeWarning"), textX, legacy$y + (sd ? 62 : 85), legacy$splitWidth(), 0);
        } else {
            String indicator = I18n.format("book.pageIndicator", currPage + 1, bookTotalPages);
            fontRenderer.drawString(indicator, legacy$x + (sd ? 129 : 177) - fontRenderer.getStringWidth(indicator), legacy$y + (sd ? 16 : 22), 0);
            if (bookIsUnsigned) {
                fontRenderer.drawSplitString(pageGetCurrent() + (fontRenderer.getBidiFlag() ? "_" : cursor), textX + 4, textY + 4, legacy$editWidth(), 0);
            } else {
                legacy$cacheComponents();
                if (cachedComponents == null) {
                    fontRenderer.drawSplitString(pageGetCurrent(), textX, textY, legacy$splitWidth(), 0);
                } else {
                    int lines = Math.min(legacy$maxLines(), cachedComponents.size());
                    for (int line = 0; line < lines; line++) fontRenderer.drawString(cachedComponents.get(line).getUnformattedText(), textX, textY + line * fontRenderer.FONT_HEIGHT, 0);
                }
            }
        }
        legacy$updatePageButtons();
        legacy$nextPage.drawButton(mc, mouseX, mouseY, partialTicks);
        legacy$previousPage.drawButton(mc, mouseX, mouseY, partialTicks);
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (!bookGettingSigned && !bookIsUnsigned) {
            ITextComponent component = ((GuiScreenBook) (Object) this).getClickedComponentAt(mouseX, mouseY);
            if (component != null) handleComponentHover(component, mouseX, mouseY);
        }
    }

    @Inject(method = "getClickedComponentAt", at = @At("HEAD"), cancellable = true)
    private void legacy$getClickedComponentAt(int mouseX, int mouseY, CallbackInfoReturnable<ITextComponent> cir) {
        cir.setReturnValue(null);
        if (cachedComponents == null) return;
        int x = mouseX - legacy$textX();
        int y = mouseY - legacy$textY();
        int lines = Math.min(legacy$maxLines(), cachedComponents.size());
        if (x < 0 || y < 0 || x > legacy$splitWidth() || y >= lines * fontRenderer.FONT_HEIGHT) return;
        int width = 0;
        for (ITextComponent component : cachedComponents.get(y / fontRenderer.FONT_HEIGHT)) {
            if (!(component instanceof TextComponentString)) continue;
            width += fontRenderer.getStringWidth(((TextComponentString) component).getText());
            if (width > x) {
                cir.setReturnValue(component);
                return;
            }
        }
    }

    @Inject(method = "pageInsertIntoCurrent", at = @At("HEAD"), cancellable = true)
    private void legacy$pageInsertIntoCurrent(String text, CallbackInfo ci) {
        ci.cancel();
        String page = pageGetCurrent() + text;
        if (page.length() < 1024 && fontRenderer.getWordWrappedHeight(page + TextFormatting.BLACK + "_", legacy$editWidth()) <= 14 * fontRenderer.FONT_HEIGHT) pageSetCurrent(page);
    }

    @Inject(method = "keyTyped", at = @At("HEAD"), cancellable = true)
    private void legacy$keyTyped(char typedChar, int keyCode, CallbackInfo ci) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE && bookIsUnsigned && !bookGettingSigned && !legacy$pages().equals(legacy$initialPages)) {
            ci.cancel();
            mc.displayGuiScreen(LegacyConfirmationScreen.confirm(this, I18n.format("legacy.menu.exit_book"), I18n.format("legacy.menu.exit_book_message"), () -> mc.displayGuiScreen(null)));
            return;
        }
        if (bookGettingSigned) return;
        boolean pad = typedChar == '\0';
        if (keyCode == Keyboard.KEY_LEFT || pad && keyCode == Keyboard.KEY_LBRACKET) {
            ci.cancel();
            legacy$turnPage(legacy$previousPage);
        } else if (keyCode == Keyboard.KEY_RIGHT || pad && keyCode == Keyboard.KEY_RBRACKET) {
            ci.cancel();
            legacy$turnPage(legacy$nextPage);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void legacy$mouseClicked(int mouseX, int mouseY, int mouseButton, CallbackInfo ci) throws IOException {
        if (mouseButton != 0) return;
        legacy$updatePageButtons();
        for (LegacyBookPageButton button : new LegacyBookPageButton[]{legacy$nextPage, legacy$previousPage}) {
            if (!button.mousePressed(mc, mouseX, mouseY)) continue;
            ci.cancel();
            legacy$turnPage(button);
            return;
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        ControlTooltips.addSelect(tooltips, buttonList);
        tooltips.add(ControlTooltips.of(Keyboard.KEY_ESCAPE, "gui.back"));
        if (bookGettingSigned) return;
        if (currPage > 0) tooltips.add(ControlTooltips.of(Keyboard.KEY_LEFT, "legacy.action.previous_page").pad(ControllerBinding.LEFT_BUMPER));
        if (currPage < bookTotalPages - 1) tooltips.add(ControlTooltips.of(Keyboard.KEY_RIGHT, "legacy.action.next_page").pad(ControllerBinding.RIGHT_BUMPER));
        else if (bookIsUnsigned && bookPages != null && bookPages.tagCount() < 50) tooltips.add(ControlTooltips.of(Keyboard.KEY_RIGHT, "legacy.action.add_page").pad(ControllerBinding.RIGHT_BUMPER));
    }

    @Unique
    private void legacy$turnPage(LegacyBookPageButton button) throws IOException {
        legacy$updatePageButtons();
        if (!button.visible) return;
        button.press();
        if (!ControllerManager.getInstance().getKeyboard().isOpen(this)) button.playPressSound(mc.getSoundHandler());
        actionPerformed(button);
    }

    @Unique
    private void legacy$updatePageButtons() {
        legacy$nextPage.visible = !bookGettingSigned && (currPage < bookTotalPages - 1 || bookIsUnsigned);
        legacy$previousPage.visible = !bookGettingSigned && currPage > 0;
    }

    @Unique
    private void legacy$cacheComponents() {
        if (cachedPage == currPage) return;
        cachedPage = currPage;
        if (!ItemWrittenBook.validBookTagContents(book.getTagCompound())) {
            cachedComponents = Lists.newArrayList(new TextComponentString(TextFormatting.DARK_RED + "* Invalid book tag *"));
            return;
        }
        try {
            ITextComponent component = ITextComponent.Serializer.jsonToComponent(pageGetCurrent());
            cachedComponents = component != null ? GuiUtilRenderComponents.splitText(component, legacy$splitWidth(), fontRenderer, true, true) : null;
        } catch (JsonParseException exception) {
            cachedComponents = null;
        }
    }

    @Unique
    private List<String> legacy$pages() {
        List<String> pages = new ArrayList<>();
        if (bookPages != null) for (int i = 0; i < bookPages.tagCount(); i++) pages.add(bookPages.getStringTagAt(i));
        return pages;
    }

    @Unique
    private void legacy$place(GuiButton button, int x, int y, int width) {
        button.x = x;
        button.y = y;
        button.width = width;
    }

    @Unique
    private boolean legacy$sd() {
        return LegacyOptions.getUIMode().isSD();
    }

    @Unique
    private int legacy$width() {
        return legacy$sd() ? 146 : 201;
    }

    @Unique
    private int legacy$textX() {
        return legacy$x + (legacy$sd() ? 15 : 20);
    }

    @Unique
    private int legacy$textY() {
        return legacy$y + (legacy$sd() ? 27 : 37);
    }

    @Unique
    private int legacy$splitWidth() {
        return legacy$sd() ? 115 : 159;
    }

    @Unique
    private int legacy$editWidth() {
        return legacy$sd() ? 109 : 153;
    }

    @Unique
    private int legacy$maxLines() {
        return legacy$sd() ? 14 : 176 / fontRenderer.FONT_HEIGHT;
    }
}
