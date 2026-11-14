package wily.legacy.client.screen;

import wily.legacy.client.control.ControlTooltips;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraftforge.fml.client.FMLClientHandler;
import net.minecraftforge.fml.client.IModGuiFactory;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.ModMetadata;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import wily.legacy.client.LegacyOptions;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.gui.LegacyListButton;
import wily.legacy.client.control.ControllerScreen;

public class ModsScreen extends GuiScreen implements ControlTooltips.Provider, ControllerScreen {
    private static final ResourceLocation UNKNOWN_PACK = new ResourceLocation("textures/misc/unknown_pack.png");
    private static final Map<String, Logo> LOGOS = new HashMap<>();
    private static final int INFO_WIDTH = 176;
    private final GuiScreen parent;
    private final List<ModButton> mods = new ArrayList<>();
    private final List<String> infoLines = new ArrayList<>();
    private boolean alphabetical = true;
    private ModButton selected;
    private String homepage;
    private int homepageStart;
    private int homepageEnd;
    private int infoScroll;
    private int scroll;
    private boolean canScrollDown;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;

    public ModsScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        if (mods.isEmpty()) fillMods();
        boolean sd = LegacyOptions.getUIMode().isSD();;
        panelWidth = sd ? 180 : 282;
        panelHeight = sd ? 180 : 243;
        panelX = (width - panelWidth) / 2 - 95;
        panelY = (height - panelHeight) / 2;
        layoutList();
    }

    private void fillMods() {
        String selectedId = selected == null ? null : selected.mod.getModId();
        List<ModContainer> containers = new ArrayList<>(Loader.instance().getModList());
        if (alphabetical) containers.sort(Comparator.comparing(ModContainer::getName));
        mods.clear();
        selected = null;
        for (ModContainer mod : containers) {
            if (mod.getMetadata() != null && mod.getMetadata().parentMod != null) continue;
            ModButton button = new ModButton(mod);
            mods.add(button);
            if (mod.getModId().equals(selectedId)) selected = button;
        }
    }

    private void layoutList() {
        buttonList.clear();
        int listHeight = panelHeight - 21;
        int buttonHeight = LegacyOptions.getUIMode().isSD() ? 17 : 30;
        scroll = Math.max(0, Math.min(scroll, mods.size() - 1));
        canScrollDown = false;
        int y = 0;
        for (int i = 0; i < mods.size(); i++) mods.get(i).selected = mods.get(i) == selected;
        for (int i = scroll; i < mods.size(); i++) {
            if (y + buttonHeight + (i == mods.size() - 1 && scroll == 0 ? 0 : 12) > listHeight) {
                canScrollDown = true;
                break;
            }
            ModButton button = mods.get(i);
            button.x = panelX + 11;
            button.y = panelY + 11 + y;
            button.setWidth(panelWidth - 22);
            button.setHeight(buttonHeight);
            buttonList.add(button);
            y += buttonHeight;
        }
    }

    private void select(ModButton button) {
        selected = button;
        infoScroll = 0;
        infoLines.clear();
        homepage = null;
        for (ModButton entry : mods) entry.selected = entry == button;
        ModContainer mod = button.mod;
        ModMetadata metadata = mod.getMetadata();
        if (button.logo.getScaledWidth(28) >= 120) {
            addInfo(mod.getName());
            addInfo(I18n.format("legacy.menu.mods.id", mod.getModId()));
        }
        if (metadata == null) return;
        if (!metadata.authorList.isEmpty()) addInfo(I18n.format("legacy.menu.mods.authors", metadata.getAuthorList()));
        if (!metadata.credits.isEmpty()) addInfo(I18n.format("legacy.menu.mods.credits", metadata.credits));
        if (!metadata.url.isEmpty()) {
            homepage = metadata.url;
            homepageStart = infoLines.size();
            addInfo(I18n.format("legacy.menu.mods.homepage", homepage));
            homepageEnd = infoLines.size();
        }
        addInfo(metadata.description);
    }

    private void addInfo(String text) {
        if (!text.isEmpty()) infoLines.addAll(fontRenderer.listFormattedStringToWidth(text, INFO_WIDTH));
    }

    private void moveSelection(int direction) {
        if (mods.isEmpty()) return;
        int index = selected == null ? direction > 0 ? 0 : mods.size() - 1 : Math.floorMod(mods.indexOf(selected) + direction, mods.size());
        select(mods.get(index));
        if (index < scroll) scroll = index;
        layoutList();
        while (!buttonList.contains(selected) && scroll < index) {
            scroll++;
            layoutList();
        }
    }

    private boolean isOverInfo(int mouseX, int mouseY) {
        return mouseX >= panelX + panelWidth - 2 && mouseX < panelX + panelWidth + 190 && mouseY >= panelY + 5 && mouseY < panelY + panelHeight - 5;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        if (isOverInfo(Mouse.getEventX() * width / mc.displayWidth, height - Mouse.getEventY() * height / mc.displayHeight - 1)) {
            infoScroll += wheel < 0 ? 1 : -1;
            return;
        }
        if (wheel < 0 && canScrollDown) scroll++;
        else if (wheel > 0 && scroll > 0) scroll--;
        else return;
        layoutList();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0) {
            int line = Math.floorDiv(mouseY - panelY - 41, 12) + infoScroll;
            int infoX = panelX + panelWidth + 5;
            if (homepage != null && line >= homepageStart && line < homepageEnd && mouseX >= infoX && mouseX < infoX + INFO_WIDTH && mouseY >= panelY + 38 && mouseY < panelY + panelHeight - 22) {
                handleComponentClick(new TextComponentString(homepage).setStyle(new Style().setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, homepage))));
                return;
            }
            for (GuiButton button : buttonList) {
                if (button instanceof ModButton && button.mousePressed(mc, mouseX, mouseY)) {
                    button.playPressSound(mc.getSoundHandler());
                    ((ModButton) button).onClick(mouseX, mouseY);
                    return;
                }
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        ControlTooltips.addSelect(tooltips, buttonList);
        if (selected != null) tooltips.add(ControlTooltips.of(Keyboard.KEY_RETURN, "mco.template.button.select"));
        tooltips.add(ControlTooltips.of(Keyboard.KEY_ESCAPE, "gui.back"));
        tooltips.add(ControlTooltips.of(Keyboard.KEY_X, "legacy.menu.sorting", I18n.format(alphabetical ? "legacy.menu.sorting.alphabetical" : "legacy.options.none")));
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
        else if (keyCode == Keyboard.KEY_X) {
            alphabetical = !alphabetical;
            fillMods();
            layoutList();
        } else if (keyCode == Keyboard.KEY_UP) moveSelection(-1);
        else if (keyCode == Keyboard.KEY_DOWN) moveSelection(1);
        else if ((keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) && selected != null) selected.onPress();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        LegacyRenderUtil.renderDefaultBackground(this, false);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPointerPanel(panelX + panelWidth - 2, panelY + 5, 192, panelHeight - 10);
        if (selected != null) renderInfo();
        GlStateManager.enableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        LegacyRenderUtil.renderPanel(panelX, panelY, panelWidth, panelHeight, false);
        LegacyRenderUtil.renderPanelRecess(panelX + 7, panelY + 7, panelWidth - 14, panelHeight - 14, LegacyOptions.getUIMode().isSD());
        super.drawScreen(mouseX, mouseY, partialTicks);
        LegacyRenderUtil.renderScrollArrows(panelX + 11, panelY + 11, panelWidth - 22, panelHeight - 21, scroll > 0, canScrollDown);
    }

    private void renderInfo() {
        int infoX = panelX + panelWidth + 5;
        int regionY = panelY + 38;
        int regionHeight = panelHeight - 60;
        int logoWidth = selected.logo.getScaledWidth(28);
        mc.getTextureManager().bindTexture(selected.logo.location);
        Gui.drawModalRectWithCustomSizedTexture(infoX, panelY + 10, 0.0f, 0.0f, logoWidth, 28, logoWidth, 28);
        if (logoWidth < 120) {
            int textX = infoX + logoWidth + 5;
            int textRight = panelX + panelWidth + 185;
            LegacyRenderUtil.renderScrollingString(fontRenderer, I18n.format("legacy.menu.mods.id", selected.mod.getModId()), textX, panelY + 12, textRight, panelY + 24, 0xFFFFFF, true);
            LegacyRenderUtil.renderScrollingString(fontRenderer, I18n.format("legacy.menu.mods.version", selected.mod.getDisplayVersion()), textX, panelY + 24, textRight, panelY + 36, 0xFFFFFF, true);
        }
        int maxScroll = Math.max(0, MathHelper.ceil((infoLines.size() * 12 - regionHeight) / 12.0f));
        infoScroll = Math.max(0, Math.min(infoScroll, maxScroll));
        LegacyRenderUtil.enableScissor(infoX, regionY, infoX + INFO_WIDTH, regionY + regionHeight);
        for (int i = 0; i < infoLines.size(); i++) fontRenderer.drawStringWithShadow(infoLines.get(i), infoX, panelY + 41 + (i - infoScroll) * 12, 0xFFFFFF);
        LegacyRenderUtil.disableScissor();
        LegacyRenderUtil.renderScrollArrows(infoX, regionY, INFO_WIDTH, regionHeight + 11, infoScroll > 0, infoScroll < maxScroll);
    }

    private static Logo getLogo(ModContainer mod) {
        return LOGOS.computeIfAbsent(mod.getModId(), id -> {
            Minecraft minecraft = Minecraft.getMinecraft();
            BufferedImage image = null;
            try {
                if (id.equals("minecraft")) image = minecraft.getResourcePackRepository().rprDefaultResourcePack.getPackImage();
                else if (mod.getMetadata() != null && !mod.getMetadata().logoFile.isEmpty()) {
                    IResourcePack pack = FMLClientHandler.instance().getResourcePackFor(id);
                    if (pack != null) image = pack.getPackImage();
                }
            } catch (IOException | RuntimeException exception) {
                image = null;
            }
            if (image == null) return new Logo(UNKNOWN_PACK, 1, 1);
            return new Logo(minecraft.getTextureManager().getDynamicTextureLocation("modlogo", new DynamicTexture(image)), image.getWidth(), image.getHeight());
        });
    }

    private static final class Logo {
        private final ResourceLocation location;
        private final int width;
        private final int height;

        private Logo(ResourceLocation location, int width, int height) {
            this.location = location;
            this.width = width;
            this.height = height;
        }

        private int getScaledWidth(int scaledHeight) {
            return (int) (scaledHeight * ((float) width / height));
        }
    }

    private class ModButton extends LegacyListButton {
        private final ModContainer mod;
        private final Logo logo;

        private ModButton(ModContainer mod) {
            super(mod.getName());
            this.mod = mod;
            this.logo = getLogo(mod);
        }

        @Override
        protected void renderMessage(FontRenderer font, int color) {
            int textX = x + getIconPos() + (LegacyOptions.getUIMode().isSD() ? 8 : 10) + logo.getScaledWidth(getIconSize());
            LegacyRenderUtil.renderScrollingString(font, displayString, textX, y, x + width - 2, y + height, color, true);
        }

        @Override
        protected void renderIcon(Minecraft minecraft, int iconX, int iconY, int size) {
            int logoWidth = logo.getScaledWidth(size);
            minecraft.getTextureManager().bindTexture(logo.location);
            Gui.drawModalRectWithCustomSizedTexture(iconX, iconY, 0.0f, 0.0f, logoWidth, size, logoWidth, size);
        }

        @Override
        protected void renderIconHighlight(Minecraft minecraft, int mouseX, int mouseY, int iconX, int iconY, int size) {
        }

        @Override
        public void onClick(int mouseX, int mouseY) {
            if (selected) onPress();
            else select(this);
        }

        @Override
        public void onPress() {
            IModGuiFactory factory = FMLClientHandler.instance().getGuiFactoryFor(mod);
            if (factory != null && factory.hasConfigGui()) mc.displayGuiScreen(factory.createConfigGui(ModsScreen.this));
        }
    }

    @Override
    public boolean usesKeyNavigation() {
        return true;
    }
}
