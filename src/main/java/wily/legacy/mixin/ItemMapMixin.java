package wily.legacy.mixin;

import com.google.common.collect.HashMultiset;
import com.google.common.collect.Iterables;
import com.google.common.collect.Multiset;
import com.google.common.collect.Multisets;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.BlockStone;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemMap;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.storage.MapData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemMap.class)
public abstract class ItemMapMixin {
    @Inject(method = "updateMapData", at = @At("HEAD"), cancellable = true)
    private void legacy$progressiveMapFill(World world, Entity viewer, MapData data, CallbackInfo ci) {
        ci.cancel();
        if (world.provider.getDimension() != data.dimension || !(viewer instanceof EntityPlayer)) return;
        int scale = 1 << data.scale;
        int centerX = data.xCenter;
        int centerZ = data.zCenter;
        int viewerX = MathHelper.floor(viewer.posX - (double) centerX) / scale + 64;
        int viewerZ = MathHelper.floor(viewer.posZ - (double) centerZ) / scale + 64;
        int radius = 128 / scale;
        boolean nether = world.provider.isNether();
        if (nether) radius /= 2;
        MapData.MapInfo info = data.getMapInfo((EntityPlayer) viewer);
        ++info.step;
        for (int x = viewerX - radius + 1; x < viewerX + radius; ++x) {
            if ((x & 15) != (info.step & 15)) continue;
            double previousHeight = 0.0D;
            for (int z = viewerZ - radius - 1; z < viewerZ + radius; ++z) {
                if (x < 0 || z < -1 || x >= 128 || z >= 128) continue;
                int dx = x - viewerX;
                int dz = z - viewerZ;
                boolean edge = dx * dx + dz * dz > (radius - 2) * (radius - 2);
                int blockX = (centerX / scale + x - 64) * scale;
                int blockZ = (centerZ / scale + z - 64) * scale;
                Multiset<MapColor> colors = HashMultiset.create();
                Chunk chunk = world.getChunk(new BlockPos(blockX, 0, blockZ));
                if (chunk.isEmpty()) continue;
                int localX = blockX & 15;
                int localZ = blockZ & 15;
                int waterDepth = 0;
                double height = 0.0D;
                if (nether) {
                    int noise = blockX + blockZ * 231871;
                    noise = noise * noise * 31287121 + noise * 11;
                    if ((noise >> 20 & 1) == 0) colors.add(Blocks.DIRT.getDefaultState().withProperty(BlockDirt.VARIANT, BlockDirt.DirtType.DIRT).getMapColor(world, BlockPos.ORIGIN), 10);
                    else colors.add(Blocks.STONE.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.STONE).getMapColor(world, BlockPos.ORIGIN), 100);
                    height = 100.0D;
                } else {
                    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
                    for (int ox = 0; ox < scale; ++ox) {
                        for (int oz = 0; oz < scale; ++oz) {
                            int y = chunk.getHeightValue(ox + localX, oz + localZ) + 1;
                            IBlockState state = Blocks.AIR.getDefaultState();
                            if (y <= 1) {
                                state = Blocks.BEDROCK.getDefaultState();
                            } else {
                                do {
                                    --y;
                                    state = chunk.getBlockState(ox + localX, y, oz + localZ);
                                    pos.setPos((chunk.x << 4) + ox + localX, y, (chunk.z << 4) + oz + localZ);
                                } while (state.getMapColor(world, pos) == MapColor.AIR && y > 0);
                                if (y > 0 && state.getMaterial().isLiquid()) {
                                    int depthY = y - 1;
                                    IBlockState below;
                                    do {
                                        below = chunk.getBlockState(ox + localX, depthY--, oz + localZ);
                                        ++waterDepth;
                                    } while (depthY > 0 && below.getMaterial().isLiquid());
                                }
                            }
                            height += (double) y / (double) (scale * scale);
                            colors.add(state.getMapColor(world, pos));
                        }
                    }
                }
                waterDepth = waterDepth / (scale * scale);
                double shade = (height - previousHeight) * 4.0D / (double) (scale + 4) + ((double) (x + z & 1) - 0.5D) * 0.4D;
                int brightness = 1;
                if (shade > 0.6D) brightness = 2;
                if (shade < -0.6D) brightness = 0;
                MapColor color = Iterables.getFirst(Multisets.copyHighestCountFirst(colors), MapColor.AIR);
                if (color == MapColor.WATER) {
                    shade = (double) waterDepth * 0.1D + (double) (x + z & 1) * 0.2D;
                    brightness = 1;
                    if (shade < 0.5D) brightness = 2;
                    if (shade > 0.9D) brightness = 0;
                }
                previousHeight = height;
                if (z >= 0 && dx * dx + dz * dz < radius * radius && (!edge || (x + z & 1) != 0)) {
                    byte updated = (byte) (color.colorIndex * 4 + brightness);
                    if (data.colors[x + z * 128] != updated) {
                        data.colors[x + z * 128] = updated;
                        data.updateMapData(x, z);
                    }
                }
            }
        }
    }
}
