package wily.legacy.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import org.lwjgl.input.Mouse;
import wily.legacy.Legacy4J;
import wily.legacy.client.control.ControllerManager;

public final class LegacyTips implements IResourceManagerReloadListener {
    private static final ResourceLocation LOCATION = new ResourceLocation("legacy", "tips.json");
    private static Map<String, String> items = Collections.emptyMap();
    private static Map<String, String> entities = Collections.emptyMap();
    private static final int SLIDE_TICKS = 15;
    private static final int MAX_SLIDE_TICKS = SLIDE_TICKS * 2 + 10;
    private static LegacyTip current;
    private static GuiScreen slideScreen;
    private static boolean returning;
    private static int slideTicks = -1;
    private static KnownListing knownBlocks;
    private static KnownListing knownEntities;

    public interface HoveredItem {
        ItemStack getHoveredItem();
    }

    public interface Slidable {
        int getMenuLeft();

        default int getTipXOffset() {
            return -132;
        }
    }

    @Override
    public void onResourceManagerReload(IResourceManager resourceManager) {
        Map<String, String> loadedItems = new HashMap<>();
        Map<String, String> loadedEntities = new HashMap<>();
        try (IResource resource = resourceManager.getResource(LOCATION); Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            JsonObject json = new JsonParser().parse(reader).getAsJsonObject();
            json.getAsJsonObject("items").entrySet().forEach(entry -> loadedItems.put(entry.getKey(), entry.getValue().getAsString()));
            json.getAsJsonObject("entities").entrySet().forEach(entry -> loadedEntities.put(entry.getKey(), entry.getValue().getAsString()));
        } catch (Exception exception) {
            Legacy4J.LOGGER.warn("Failed to load {}", LOCATION, exception);
        }
        items = loadedItems;
        entities = loadedEntities;
    }

    public static String getTipKey(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem().getRegistryName() == null) return null;
        String id = stack.getItem().getRegistryName().toString();
        String key = items.get(id + ":" + stack.getMetadata());
        if (key == null) key = items.get(id);
        return key != null && I18n.hasKey(key) ? key : null;
    }

    public static boolean hasTip(ItemStack stack) {
        return getTipKey(stack) != null;
    }

    public static LegacyTip getTip(ItemStack stack) {
        String key = getTipKey(stack);
        return key == null ? null : new LegacyTip(stack.getDisplayName(), I18n.format(key), stack);
    }

    public static LegacyTip getTip(Entity entity) {
        ResourceLocation id = EntityList.getKey(entity);
        String key = id == null ? null : entities.get(id.toString());
        if (key != null && I18n.hasKey(key)) return new LegacyTip(I18n.format("entity." + EntityList.getTranslationName(id) + ".name"), I18n.format(key), ItemStack.EMPTY);
        ItemStack pick = entity.getPickedResult(null);
        return pick == null || pick.getItem() instanceof ItemMonsterPlacer ? null : getTip(pick);
    }

    public static LegacyTip getCurrent() {
        return current;
    }

    public static boolean show(LegacyTip tip) {
        if (tip == null) return false;
        current = tip;
        if (slideTicks < 0) {
            slideScreen = Minecraft.getMinecraft().currentScreen;
            slideTicks = 0;
            returning = false;
        }
        return true;
    }

    private static void hide() {
        current = null;
        if (slideTicks >= 0) returning = true;
    }

    public static void tick() {
        GuiScreen screen = Minecraft.getMinecraft().currentScreen;
        if (current != null && current.isExpired(screen)) hide();
        if (screen == null) showLookedAtTip();
        if (slideTicks < 0) return;
        if (screen != slideScreen || slideTicks >= MAX_SLIDE_TICKS) slideTicks = -1;
        else if (slideTicks < SLIDE_TICKS || returning) slideTicks++;
    }

    public static KnownListing getKnownBlocks() {
        if (knownBlocks == null) knownBlocks = new KnownListing("block");
        return knownBlocks;
    }

    public static KnownListing getKnownEntities() {
        if (knownEntities == null) knownEntities = new KnownListing("entity_type");
        return knownEntities;
    }

    private static void showLookedAtTip() {
        Minecraft minecraft = Minecraft.getMinecraft();
        RayTraceResult hit = minecraft.objectMouseOver;
        if (!LegacyOptions.hints || current != null || minecraft.world == null || hit == null) return;
        if (hit.typeOfHit == RayTraceResult.Type.BLOCK) {
            IBlockState state = minecraft.world.getBlockState(hit.getBlockPos());
            if (state.getMaterial() == Material.AIR || state.getMaterial().isLiquid()) return;
            ItemStack stack = state.getBlock().getPickBlock(state, hit, minecraft.world, hit.getBlockPos(), minecraft.player);
            if (stack.isEmpty() || stack.getItem().getRegistryName() == null) return;
            String id = stack.getItem().getRegistryName() + ":" + stack.getMetadata();
            if (!getKnownBlocks().contains(id) && show(getTip(stack))) getKnownBlocks().add(id);
        } else if (hit.typeOfHit == RayTraceResult.Type.ENTITY) {
            ResourceLocation id = EntityList.getKey(hit.entityHit);
            if (id != null && !getKnownEntities().contains(id.toString()) && show(getTip(hit.entityHit))) getKnownEntities().add(id.toString());
        }
    }

    public static float getSlideOffset(GuiScreen screen) {
        if (!LegacyOptions.hints || slideTicks < 0 || screen == null || screen != slideScreen) return 0.0f;
        int offset;
        int left;
        if (screen instanceof Slidable) {
            offset = ((Slidable) screen).getTipXOffset();
            left = ((Slidable) screen).getMenuLeft();
        } else if (screen instanceof GuiContainer) {
            offset = screen instanceof GuiInventory ? -186 : -132;
            left = ((GuiContainer) screen).getGuiLeft();
        } else {
            return 0.0f;
        }
        float ticks = slideTicks + Minecraft.getMinecraft().getRenderPartialTicks();
        float progress = MathHelper.clamp(returning ? MAX_SLIDE_TICKS - ticks : ticks, 0.0f, SLIDE_TICKS) / SLIDE_TICKS;
        return Math.min(0, Math.max(offset, 50 - left)) * progress;
    }

    public static int getSlideShift(GuiScreen screen) {
        return Math.round(getSlideOffset(screen));
    }

    public static int getMouseX(GuiScreen screen) {
        int[] virtualMouse = ControllerManager.getInstance().getVirtualMouse(screen);
        return virtualMouse != null ? virtualMouse[0] : Mouse.getX() * screen.width / Minecraft.getMinecraft().displayWidth - getSlideShift(screen);
    }

    public static int getMouseY(GuiScreen screen) {
        int[] virtualMouse = ControllerManager.getInstance().getVirtualMouse(screen);
        return virtualMouse != null ? virtualMouse[1] : screen.height - Mouse.getY() * screen.height / Minecraft.getMinecraft().displayHeight - 1;
    }

    public static int getEventMouseX(GuiScreen screen) {
        return Mouse.getEventX() * screen.width / Minecraft.getMinecraft().displayWidth - getSlideShift(screen);
    }

    public static void render(int width) {
        LegacyTip tip = current;
        if (tip == null) return;
        if (tip.isExpired(Minecraft.getMinecraft().currentScreen)) hide();
        else tip.render(width - tip.getWidth() - 30, 25);
    }
}
