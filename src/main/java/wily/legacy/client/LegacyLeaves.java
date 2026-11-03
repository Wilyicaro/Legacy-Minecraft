package wily.legacy.client;

import com.google.common.collect.ImmutableMap;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockNewLeaf;
import net.minecraft.block.BlockOldLeaf;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;

public final class LegacyLeaves {
    private static Map<BlockPlanks.EnumType, IBakedModel> fastModels = Collections.emptyMap();

    private LegacyLeaves() {
    }

    private static ResourceLocation fastSprite(BlockPlanks.EnumType type) {
        return new ResourceLocation("legacy", "block/fast_" + type.getName() + "_leaves");
    }

    public static void registerSprites(TextureMap map) {
        for (BlockPlanks.EnumType type : BlockPlanks.EnumType.values()) map.registerSprite(fastSprite(type));
    }

    public static void bakeModels() {
        IModel leaves = ModelLoaderRegistry.getModelOrMissing(new ResourceLocation("minecraft", "block/leaves"));
        Map<BlockPlanks.EnumType, IBakedModel> models = new EnumMap<>(BlockPlanks.EnumType.class);
        for (BlockPlanks.EnumType type : BlockPlanks.EnumType.values()) {
            IModel model = leaves.retexture(ImmutableMap.of("all", fastSprite(type).toString()));
            models.put(type, model.bake(model.getDefaultState(), DefaultVertexFormats.ITEM, ModelLoader.defaultTextureGetter()));
        }
        fastModels = models;
    }

    public static IBakedModel getFastModel(IBlockState state, IBlockAccess world, BlockPos pos) {
        Block block = state.getBlock();
        if (!LegacyOptions.fastLeavesCustomModels || block != Blocks.LEAVES && block != Blocks.LEAVES2) return null;
        if (Minecraft.getMinecraft().gameSettings.fancyGraphics && (!LegacyOptions.fastLeavesWhenBlocked || !isEnclosed(world, pos))) return null;
        return fastModels.get(block == Blocks.LEAVES ? state.getValue(BlockOldLeaf.VARIANT) : state.getValue(BlockNewLeaf.VARIANT));
    }

    private static boolean isEnclosed(IBlockAccess world, BlockPos pos) {
        for (EnumFacing facing : EnumFacing.values()) {
            IBlockState neighbor = world.getBlockState(pos.offset(facing));
            if (!(neighbor.getBlock() instanceof BlockLeaves) && !neighbor.isOpaqueCube()) return false;
        }
        return true;
    }
}
