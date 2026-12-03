package wily.legacy.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.lang.reflect.Field;
import net.minecraft.advancements.Advancement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.advancements.GuiScreenAdvancements;
import net.minecraft.client.gui.toasts.AdvancementToast;
import net.minecraft.client.gui.toasts.GuiToast;
import net.minecraft.client.gui.toasts.IToast;
import net.minecraft.client.multiplayer.ClientAdvancementManager;
import net.minecraft.client.settings.KeyBinding;
import wily.legacy.client.screen.LegacyAdvancementsScreen;
import wily.legacy.client.ui.UIText;

public final class LegacyToasts {
    private static final int HOLD_TICKS = 10;
    private static Field visibleField;
    private static int inventoryHold;
    private static boolean inventoryHeld;

    private LegacyToasts() {
    }

    public interface Sized {
        int legacy$getWidth();

        int legacy$getHeight();
    }

    public interface Instance {
        IToast legacy$getToast();
    }

    public interface AdvancementHolder {
        Advancement legacy$getAdvancement();
    }

    public static int getWidth(IToast toast) {
        return toast instanceof Sized ? ((Sized) toast).legacy$getWidth() : 160;
    }

    public static int getHeight(IToast toast) {
        return toast instanceof Sized ? ((Sized) toast).legacy$getHeight() : 32;
    }

    public static float getY(int height, int slot, float visibility) {
        return -height + ((LegacyOptions.getUIMode().isSD() ? 20 : 50) + height + slot * 32) * visibility;
    }

    public static UIText holdToView() {
        JsonObject component = new JsonObject();
        component.addProperty("translate", "legacy.menu.advancements.toast");
        JsonArray args = new JsonArray();
        args.add("controlIcon.inventory");
        component.add("with", args);
        return UIText.of(component).withIconSize(LegacyOptions.getUIMode().isSD() ? 10 : 15);
    }

    public static boolean shouldWait(GuiToast gui, IToast next) {
        Object[] visible = getVisible(gui);
        if (visible == null) return false;
        boolean occupied = false;
        for (Object instance : visible) {
            if (instance == null) continue;
            if (((Instance) instance).legacy$getToast() instanceof AdvancementToast) return true;
            occupied = true;
        }
        return occupied && next instanceof AdvancementToast;
    }

    private static Object[] getVisible(GuiToast gui) {
        try {
            if (visibleField == null) {
                for (Field field : GuiToast.class.getDeclaredFields()) {
                    if (!field.getType().isArray()) continue;
                    field.setAccessible(true);
                    visibleField = field;
                }
            }
            return visibleField == null ? null : (Object[]) visibleField.get(gui);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    public static boolean consumeInventoryKey(Minecraft minecraft, KeyBinding key) {
        boolean clicked = key.isPressed();
        AdvancementToast toast = minecraft.getToastGui().getToast(AdvancementToast.class, IToast.NO_TOKEN);
        if (toast == null) {
            boolean released = inventoryHeld && !key.isKeyDown();
            inventoryHold = 0;
            inventoryHeld = false;
            return released || clicked;
        }
        if (key.isKeyDown() && (clicked || inventoryHeld)) {
            inventoryHeld = true;
            if (++inventoryHold >= HOLD_TICKS) {
                inventoryHold = 0;
                inventoryHeld = false;
                openAdvancement(minecraft, ((AdvancementHolder) toast).legacy$getAdvancement());
            }
            return false;
        }
        if (inventoryHeld) {
            inventoryHold = 0;
            inventoryHeld = false;
            return true;
        }
        return clicked;
    }

    private static void openAdvancement(Minecraft minecraft, Advancement advancement) {
        minecraft.getToastGui().clear();
        if (LegacyOptions.legacyAdvancements) {
            minecraft.displayGuiScreen(new LegacyAdvancementsScreen(null, advancement.getId()));
            return;
        }
        Advancement root = advancement;
        while (root.getParent() != null) root = root.getParent();
        ClientAdvancementManager manager = minecraft.player.connection.getAdvancementManager();
        manager.setSelectedTab(root, true);
        minecraft.displayGuiScreen(new GuiScreenAdvancements(manager));
    }
}
