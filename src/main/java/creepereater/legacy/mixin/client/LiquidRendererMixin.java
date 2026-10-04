package creepereater.legacy.mixin.client;

import creepereater.legacy.client.LegacyWater;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockState;
import net.minecraft.client.render.block.LiquidRenderer;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LiquidRenderer.class)
public abstract class LiquidRendererMixin {
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/vertex/BufferBuilder;color(FFFF)Lnet/minecraft/client/render/vertex/BufferBuilder;"))
    private BufferBuilder legacy$waterTransparency(BufferBuilder builder, float red, float green, float blue, float alpha, WorldView world, BlockState state, BlockPos pos, BufferBuilder buffer) {
        return builder.color(red, green, blue, LegacyWater.isAvailable() && state.getMaterial() == Material.WATER ? LegacyWater.WATER_TRANSPARENCY : alpha);
    }
}
