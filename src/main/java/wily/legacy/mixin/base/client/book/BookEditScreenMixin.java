package wily.legacy.mixin.base.client.book;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.BookSignScreen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WritableBookContent;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import wily.factoryapi.FactoryAPIClient;
import wily.legacy.Legacy4JClient;
import wily.legacy.client.ControlType;
import wily.legacy.client.controller.BindingState;
import wily.legacy.client.controller.Controller;
import wily.legacy.client.controller.ControllerBinding;
import wily.legacy.client.controller.LegacyKeyMapping;
import wily.legacy.client.screen.BookPanel;
import wily.legacy.client.screen.ConfirmationScreen;
import wily.legacy.client.screen.ControlTooltip;
import wily.legacy.util.LegacyComponents;

import java.util.List;
import java.util.Objects;

@Mixin(BookEditScreen.class)
public abstract class BookEditScreenMixin extends Screen implements Controller.Event, ControlTooltip.Event {

    private static final Component EXIT_BOOK = Component.translatable("legacy.menu.exit_book");
    private static final Component EXIT_BOOK_MESSAGE = Component.translatable("legacy.menu.exit_book_message");
    @Shadow
    private PageButton forwardButton;
    @Shadow
    private PageButton backButton;
    @Shadow
    private int currentPage;
    @Shadow
    private MultiLineEditBox page;
    @Shadow
    private Component numberOfPages;
    @Unique
    private List<String> initialPages;
    @Shadow
    @Final
    private List<String> pages;
    @Shadow
    @Final
    private BookSignScreen signScreen;
    @Unique
    private final BookPanel panel = new BookPanel(this) {
        @Override
        public @Nullable Component getAction(Context context) {
            return page.isFocused() ? context.actionOfContext(KeyContext.class, ControlTooltip::getKeyboardAction) : null;
        }
    };

    protected BookEditScreenMixin(Component component) {
        super(component);
    }

    @Shadow
    protected abstract void pageBack();

    @Shadow
    protected abstract void pageForward();

    @Shadow
    protected abstract int getNumPages();

    @Shadow
    protected abstract void saveChanges();

    @Shadow
    protected abstract void updatePageContent();

    @Shadow
    protected abstract Component getPageNumberMessage();

    @Inject(method = "<init>", at = @At("RETURN"))
    private void initReturn(Player player, ItemStack itemStack, InteractionHand interactionHand, WritableBookContent writableBookContent, CallbackInfo ci) {
        initialPages = List.copyOf(pages);
    }

    @Override
    public void added() {
        super.added();
        ControlTooltip.Renderer.of(this)
                .add(() -> ControlType.getActiveType().isKbm() ? getFocused() == panel ? null : ControlTooltip.CompoundComponentIcon.of(ControlTooltip.getKeyIcon(InputConstants.KEY_LSHIFT), ControlTooltip.PLUS_ICON, ControlTooltip.getKeyIcon(LegacyKeyMapping.of(Legacy4JClient.keyMenuPageLeft).getKey().getValue())) : ControllerBinding.LEFT_BUMPER.getIcon(), () -> currentPage != 0 ? LegacyComponents.PREVIOUS_PAGE : null)
                .add(() -> ControlType.getActiveType().isKbm() ? getFocused() == panel ? null : ControlTooltip.CompoundComponentIcon.of(ControlTooltip.getKeyIcon(InputConstants.KEY_LSHIFT), ControlTooltip.PLUS_ICON, ControlTooltip.getKeyIcon(LegacyKeyMapping.of(Legacy4JClient.keyMenuPageRight).getKey().getValue())) : ControllerBinding.RIGHT_BUMPER.getIcon(), () -> this.currentPage < this.getNumPages() - 1 ? LegacyComponents.NEXT_PAGE : LegacyComponents.ADD_PAGE);
    }

    @Override
    public void onClose() {
        if (!pages.equals(initialPages)) {
            FactoryAPIClient.setScreen(new ConfirmationScreen(this, EXIT_BOOK, EXIT_BOOK_MESSAGE, b -> FactoryAPIClient.setScreen(null)));
        } else super.onClose();
    }

    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    public void init(CallbackInfo ci) {
        ci.cancel();
        panel.init();
        addRenderableOnly(panel);

        this.page = MultiLineEditBox.builder().setShowDecorations(false).setTextColor(-16777216).setCursorColor(-16777216).setShowBackground(false).setTextShadow(false).setX(panel.textX()).setY(panel.textY()).build(this.font, panel.editWidth(), panel.editHeight(), CommonComponents.EMPTY);
        this.page.setCharacterLimit(1024);
        MultiLineEditBox var10000 = this.page;
        Objects.requireNonNull(this.font);
        var10000.setLineLimit(panel.editLineLimit(this.font.lineHeight));
        this.page.setValueListener((string) -> this.pages.set(this.currentPage, string));
        this.addRenderableWidget(this.page);
        this.updatePageContent();
        this.numberOfPages = this.getPageNumberMessage();
        this.addRenderableWidget(Button.builder(Component.translatable("book.signButton"), button -> FactoryAPIClient.setScreen(this.signScreen)).bounds(this.width / 2 - 108, panel.screenButtonY(), 100, 20).build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, (button) -> {
            FactoryAPIClient.setScreen(null);
            this.saveChanges();
        }).bounds(this.width / 2 + 8, panel.screenButtonY(), 100, 20).build());

        this.forwardButton = this.addRenderableWidget(panel.createLegacyPageButton(panel.nextPageButtonX(), panel.pageButtonY(), true, (button) -> this.pageForward(), true));
        this.backButton = this.addRenderableWidget(panel.createLegacyPageButton(panel.previousPageButtonX(), panel.pageButtonY(), false, (button) -> this.pageBack(), true));
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    public void renderBackground(GuiGraphicsExtractor GuiGraphicsExtractor, int i, int j, float f, CallbackInfo ci) {
        ci.cancel();
    }

    @Override
    public void bindingStateTick(BindingState state) {
        if ((state.is(ControllerBinding.RIGHT_BUMPER) || state.is(ControllerBinding.LEFT_BUMPER)) && state.canClick()) {
            (state.is(ControllerBinding.RIGHT_BUMPER) ? forwardButton : backButton).keyPressed(new KeyEvent(InputConstants.KEY_RETURN, 0, 0));
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    public void keyPressed(KeyEvent keyEvent, CallbackInfoReturnable<Boolean> cir) {
        if (keyEvent.hasShiftDown() && getFocused() != panel && (Legacy4JClient.keyMenuPageRight.matches(keyEvent) || Legacy4JClient.keyMenuPageLeft.matches(keyEvent))) {
            (Legacy4JClient.keyMenuPageRight.matches(keyEvent) ? forwardButton : backButton).keyPressed(new KeyEvent(InputConstants.KEY_RETURN, 0, 0));
            cir.setReturnValue(true);
            return;
        }
        cir.setReturnValue(super.keyPressed(keyEvent));
    }

    @ModifyArg(method = "visitText(Lnet/minecraft/client/gui/ActiveTextCollector;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/ActiveTextCollector;accept(Lnet/minecraft/client/gui/TextAlignment;IILnet/minecraft/network/chat/Component;)V"), index = 1)
    public int pageX(int anchorX) {
        return panel.pageNumberX();
    }

    @ModifyArg(method = "visitText(Lnet/minecraft/client/gui/ActiveTextCollector;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/ActiveTextCollector;accept(Lnet/minecraft/client/gui/TextAlignment;IILnet/minecraft/network/chat/Component;)V"), index = 2)
    public int pageY(int y) {
        return panel.pageNumberY();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
