package wily.legacy.client;

public final class LegacyFont {
	private static boolean enabled = true;
	private static float shadowScale = 1.0f;

	public static boolean isEnabled() {
		return enabled && LegacyOptions.legacyFont;
	}

	public static float getShadowOffset() {
		return (isEnabled() ? 0.4f : 1.0f) / shadowScale;
	}

	public static void enable() {
		LegacyFont.enabled = true;
	}

	public static void disable() {
		LegacyFont.enabled = false;
	}

	public static void applyShadowScale(float scale, Runnable fontRender) {
		float previousScale = shadowScale;
		shadowScale = scale > 0.0f ? scale : 1.0f;
		try {
			fontRender.run();
		} finally {
			shadowScale = previousScale;
		}
	}
}
