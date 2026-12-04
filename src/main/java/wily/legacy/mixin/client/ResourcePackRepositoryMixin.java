package wily.legacy.mixin.client;

import java.io.File;
import java.util.List;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.ResourcePackRepository;
import net.minecraft.client.resources.data.MetadataSerializer;
import net.minecraft.client.settings.GameSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wily.legacy.client.LegacyBuiltInPacks;

@Mixin(ResourcePackRepository.class)
public abstract class ResourcePackRepositoryMixin {
    @Shadow
    private List<ResourcePackRepository.Entry> repositoryEntriesAll;

    @Inject(method = "updateRepositoryEntriesAll", at = @At("TAIL"))
    private void legacy$addBuiltInPacks(CallbackInfo ci) {
        repositoryEntriesAll.add(0, LegacyBuiltInPacks.getLegacyResources((ResourcePackRepository) (Object) this));
    }

    @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/ResourcePackRepository;updateRepositoryEntriesAll()V", shift = At.Shift.AFTER))
    private void legacy$addDefaultPacks(File directory, File serverDirectory, IResourcePack defaultPack, MetadataSerializer serializer, GameSettings settings, CallbackInfo ci) {
        LegacyBuiltInPacks.addDefaults(settings);
    }
}
