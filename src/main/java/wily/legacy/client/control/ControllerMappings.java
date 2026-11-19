package wily.legacy.client.control;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import wily.legacy.client.LegacyOptions;

public final class ControllerMappings {
    private static final String PREFIX = "controllerBinding.";
    private static final String NONE = "none";
    private static final Map<String, String> OVERRIDES = new HashMap<>();
    private static final Map<KeyBinding, ControllerBinding> DEFAULTS = new IdentityHashMap<>();
    private static int defaultsSize = -1;

    private ControllerMappings() {
    }

    public static ControllerBinding getDefault(KeyBinding keyBinding) {
        KeyBinding[] keyBindings = Minecraft.getMinecraft().gameSettings.keyBindings;
        if (defaultsSize != keyBindings.length) {
            DEFAULTS.clear();
            for (ControllerBinding binding : ControllerBinding.ALL) {
                KeyBinding defaultKey = binding.getDefaultKeyBinding();
                if (defaultKey != null && !DEFAULTS.containsKey(defaultKey)) DEFAULTS.put(defaultKey, binding);
            }
            defaultsSize = keyBindings.length;
        }
        return DEFAULTS.get(keyBinding);
    }

    public static ControllerBinding get(KeyBinding keyBinding) {
        String value = OVERRIDES.get(keyBinding.getKeyDescription());
        if (value == null) return getDefault(keyBinding);
        ControllerBinding binding = ControllerBinding.byKey(value);
        return binding != null && binding.isBindable() ? binding : null;
    }

    public static boolean isDefault(KeyBinding keyBinding) {
        return !OVERRIDES.containsKey(keyBinding.getKeyDescription());
    }

    public static void set(KeyBinding keyBinding, ControllerBinding binding) {
        if (binding == getDefault(keyBinding)) OVERRIDES.remove(keyBinding.getKeyDescription());
        else OVERRIDES.put(keyBinding.getKeyDescription(), binding == null ? NONE : binding.key);
        LegacyOptions.save();
    }

    public static void resetAll() {
        OVERRIDES.clear();
        LegacyOptions.save();
    }

    public static void read(Properties properties) {
        OVERRIDES.clear();
        for (String name : properties.stringPropertyNames()) {
            if (name.startsWith(PREFIX)) OVERRIDES.put(name.substring(PREFIX.length()), properties.getProperty(name));
        }
    }

    public static void write(Properties properties) {
        for (Map.Entry<String, String> entry : OVERRIDES.entrySet()) properties.setProperty(PREFIX + entry.getKey(), entry.getValue());
    }
}
