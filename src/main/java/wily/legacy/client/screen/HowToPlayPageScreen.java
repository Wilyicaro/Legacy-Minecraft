package wily.legacy.client.screen;

import java.io.IOException;
import java.util.List;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.init.SoundEvents;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import wily.legacy.Legacy4J;
import wily.legacy.client.LegacyRenderUtil;
import wily.legacy.client.control.ControlTooltips;
import wily.legacy.client.control.ControllerBinding;
import wily.legacy.client.control.ControllerScreen;
import wily.legacy.client.ui.UIDefinition;

public class HowToPlayPageScreen extends GuiScreen implements ControlTooltips.Provider, ControllerScreen {
    private final GuiScreen parent;
    private final List<HowToPlayScreen.Section> sections;
    private final int index;
    private UIDefinition definition;
    private boolean failed;

    public HowToPlayPageScreen(GuiScreen parent, List<HowToPlayScreen.Section> sections, int index) {
        this.parent = parent;
        this.sections = sections;
        this.index = index;
    }

    @Override
    public void initGui() {
        if (definition != null || failed) return;
        try {
            definition = UIDefinition.load(sections.get(index).definition, this);
        } catch (Exception exception) {
            failed = true;
            Legacy4J.LOGGER.warn("Failed to load How To Play page " + sections.get(index).definition, exception);
        }
    }

    private boolean hasNextPage() {
        return index < sections.size() - 1;
    }

    private boolean hasPreviousPage() {
        return index > 0;
    }

    private void openPage(int page) {
        mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0f));
        mc.displayGuiScreen(new HowToPlayPageScreen(parent, sections, page));
    }

    @Override
    public void updateScreen() {
        if (definition != null) definition.tick();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            if (hasNextPage()) openPage(index + 1);
        } else if (keyCode == Keyboard.KEY_X) {
            if (hasPreviousPage()) openPage(index - 1);
        } else if (keyCode == Keyboard.KEY_UP) scrollList(-1);
        else if (keyCode == Keyboard.KEY_DOWN) scrollList(1);
        else if (keyCode == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scrollList(wheel < 0 ? 1 : -1);
    }

    @Override
    public boolean usesKeyNavigation() {
        return true;
    }

    @Override
    public boolean scrollList(int direction) {
        return definition != null && definition.scroll(direction);
    }

    @Override
    public void addControlTooltips(List<ControlTooltips.Entry> tooltips) {
        if (hasNextPage()) tooltips.add(ControlTooltips.of(Keyboard.KEY_RETURN, "legacy.action.next_page").pad(ControllerBinding.DOWN_BUTTON));
        tooltips.add(ControlTooltips.of(Keyboard.KEY_ESCAPE, "gui.back").pad(ControllerBinding.RIGHT_BUTTON));
        if (hasPreviousPage()) tooltips.add(ControlTooltips.of(Keyboard.KEY_X, "legacy.action.previous_page").pad(ControllerBinding.LEFT_BUTTON));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        LegacyRenderUtil.renderDefaultBackground(this);
        if (definition != null) definition.render(partialTicks);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
