package wily.legacy.mixin.client;

import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.ResourcePackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ResourcePackRepository.Entry.class)
public interface ResourcePackRepositoryEntryAccessor {
    @Invoker("<init>")
    static ResourcePackRepository.Entry legacy$create(ResourcePackRepository repository, IResourcePack pack) {
        throw new AssertionError();
    }
}
