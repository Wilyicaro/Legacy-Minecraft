package wily.legacy.util.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.renderer.extract.LevelExtractor;

@Deprecated(forRemoval = true)
public class LegacyMCUtil {
	private LegacyMCUtil() {

	}


	@Deprecated(forRemoval = true)
	public static ToastManager getToastManager(Minecraft minecraft) {
		return minecraft.gui.toastManager();
	}

	@Deprecated(forRemoval = true)
	public static LevelExtractor levelRendererOrExtractor(Minecraft minecraft) {
		return minecraft.levelExtractor;
	}
}
