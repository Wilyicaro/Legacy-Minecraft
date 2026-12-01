package wily.legacy.client;

import java.util.List;
import net.minecraft.client.audio.ISound;

public interface LegacySoundManager {
    void legacy$stopAllExceptMusic();

    List<ISound> legacy$getMusic();

    boolean legacy$isActive(ISound sound);
}
