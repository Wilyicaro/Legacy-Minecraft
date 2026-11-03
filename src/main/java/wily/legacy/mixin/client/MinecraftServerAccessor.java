package wily.legacy.mixin.client;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.storage.ISaveFormat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MinecraftServer.class)
public interface MinecraftServerAccessor {
    @Mutable
    @Accessor("anvilConverterForAnvilFile")
    void legacy$setSaveFormat(ISaveFormat format);
}
