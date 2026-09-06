//? fabric || neoforge {
package wily.legacy.mixin.base.compat.sodium;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.caffeinemc.mods.sodium.client.render.chunk.ShaderChunkRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import wily.factoryapi.FactoryAPI;
import wily.legacy.Legacy4J;
import wily.legacy.client.screen.compat.IrisCompat;

import java.io.IOException;
import java.io.Reader;
import java.util.Optional;

@Mixin(value = ShaderChunkRenderer.class, remap = false)
public class ShaderLoaderMixin {
    @WrapOperation(method = "createShader", at = @At(value = "INVOKE", target = "Lnet/minecraft/resources/Identifier;fromNamespaceAndPath(Ljava/lang/String;Ljava/lang/String;)Lnet/minecraft/resources/Identifier;"))
    private static Identifier legacy$loadWaterShader(String namespace, String path, Operation<Identifier> original) {
        if (!namespace.equals("sodium") || !path.equals("blocks/block_layer_opaque")) return original.call(namespace, path);
        if (FactoryAPI.isModLoaded("iris") && IrisCompat.isShaderPackInUse()) return null;
        Identifier modLocation = Legacy4J.createModLocation("shaders/core/sodium_terrain.vsh");
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(modLocation);
        if (resource.isEmpty()) return null;
        try (Reader reader = resource.get().openAsReader()) {
            return modLocation.withPath(a -> a.substring(0, a.length()-4));
        } catch (IOException exception) {
            Legacy4J.LOGGER.warn("Unable to load Legacy water shader", exception);
        }
        return original.call(namespace, path);
    }
}
//?}
