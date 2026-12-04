package wily.legacy.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class LegacyPackTextures {
    private static final String DEFAULT_PACK = "Default";
    private static final String BLOCKS = "blocks/";
    private static final ResourceLocation CHEST = new ResourceLocation("minecraft", "blocks/chest");
    private static final ResourceLocation ENDER_CHEST = new ResourceLocation("minecraft", "blocks/ender_chest");

    private LegacyPackTextures() {
    }

    @SubscribeEvent
    public static void onTextureStitch(TextureStitchEvent.Pre event) {
        TextureMap map = event.getMap();
        if (!"textures".equals(map.getBasePath())) return;
        IResourceManager manager = Minecraft.getMinecraft().getResourceManager();
        registerIfPresent(map, manager, CHEST);
        registerIfPresent(map, manager, ENDER_CHEST);
    }

    private static void registerIfPresent(TextureMap map, IResourceManager manager, ResourceLocation sprite) {
        if (exists(manager, new ResourceLocation(sprite.getNamespace(), "textures/" + sprite.getPath() + ".png"))) map.registerSprite(sprite);
    }

    public static TextureAtlasSprite getParticleTexture(IBlockState state) {
        Block block = state.getBlock();
        ResourceLocation sprite = block == Blocks.CHEST || block == Blocks.TRAPPED_CHEST ? CHEST : block == Blocks.ENDER_CHEST ? ENDER_CHEST : null;
        if (sprite == null) return null;
        TextureMap map = Minecraft.getMinecraft().getTextureMapBlocks();
        TextureAtlasSprite texture = map.getAtlasSprite(sprite.toString());
        return texture == map.getMissingSprite() ? null : texture;
    }

    public static void applyMipmaps(IResourceManager manager, TextureAtlasSprite sprite) {
        ResourceLocation name = new ResourceLocation(sprite.getIconName());
        if (!name.getNamespace().equals("minecraft") || !name.getPath().startsWith(BLOCKS) || sprite.getFrameCount() == 0) return;
        int levels = sprite.getFrameTextureData(0).length - 1;
        String folder = "textures/mipmap/" + name.getPath().substring(BLOCKS.length()) + "/";
        if (levels <= 0 || !exists(manager, new ResourceLocation(folder + "1.png")) || !isFromDefaultPack(manager, new ResourceLocation("textures/" + name.getPath() + ".png"))) return;
        for (int level = 1; level <= levels; level++) {
            int[] data = read(manager, new ResourceLocation(folder + level + ".png"), sprite.getIconWidth() >> level, sprite.getIconHeight() >> level);
            if (data == null) return;
            for (int frame = 0; frame < sprite.getFrameCount(); frame++) sprite.getFrameTextureData(frame)[level] = data;
        }
    }

    private static int[] read(IResourceManager manager, ResourceLocation location, int width, int height) {
        try (IResource resource = manager.getResource(location)) {
            BufferedImage image = TextureUtil.readBufferedImage(resource.getInputStream());
            if (image.getWidth() != width || image.getHeight() != height) return null;
            return image.getRGB(0, 0, width, height, null, 0, width);
        } catch (IOException exception) {
            return null;
        }
    }

    private static boolean exists(IResourceManager manager, ResourceLocation location) {
        try (IResource resource = manager.getResource(location)) {
            return resource != null;
        } catch (IOException exception) {
            return false;
        }
    }

    private static boolean isFromDefaultPack(IResourceManager manager, ResourceLocation location) {
        try (IResource resource = manager.getResource(location)) {
            return DEFAULT_PACK.equals(resource.getResourcePackName());
        } catch (IOException exception) {
            return false;
        }
    }
}
