package wily.legacy.mixin.client;

import wily.legacy.client.LegacyWater;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BlockFluidRenderer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BlockFluidRenderer.class)
public abstract class BlockFluidRendererMixin {
    @Redirect(method = "renderFluid", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/BufferBuilder;color(FFFF)Lnet/minecraft/client/renderer/BufferBuilder;"))
    private BufferBuilder legacy$waterTransparency(BufferBuilder builder, float red, float green, float blue, float alpha, IBlockAccess world, IBlockState state, BlockPos pos, BufferBuilder buffer) {
        return builder.color(red, green, blue, LegacyWater.isAvailable() && state.getMaterial() == Material.WATER ? LegacyWater.WATER_TRANSPARENCY : alpha);
    }
}
