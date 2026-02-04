// ConfigProperty.java for Velocity
package gg.mylittleplanet.proxy.config;

import lombok.Setter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;

import java.util.function.Function;

/**
 * A simple class to ease the use of config values for Velocity.
 * One instance of this class represents one value in the config.
 *
 * @param <T> The type of the property.
 */
public class ConfigProperty<T> {

    @Setter
    private ConfigPropertyClass propertyClass;

    private final @NotNull Function<@NotNull CommentedConfigurationNode, T> valueSupplier;
    private final @NotNull String[] path;
    private final @NotNull Class<T> type;
    private T value;

    public ConfigProperty(@NotNull Class<T> type, @NotNull String... path) {
        this(type, path, root -> {
            try {
                return root.node((Object[]) path).get(type);
            } catch (SerializationException e) {
                throw new RuntimeException("Failed to deserialize config value at path: " + String.join(".", path), e);
            }
        });
    }

    public ConfigProperty(@NotNull Class<T> type, @NotNull String[] path, 
                          @NotNull Function<@NotNull CommentedConfigurationNode, T> valueSupplier) {
        this.type = type;
        this.valueSupplier = valueSupplier;
        this.path = path;
    }

    public void onReload() {
        value = null;
        this.setDefault();
        this.get();
    }

    /**
     * @return The value of the property.
     */
    public T get() {
        if (value == null)
            value = valueSupplier.apply(propertyClass.getRoot());
        return value;
    }

    public void set(@Nullable Object value) {
        try {
            propertyClass.getRoot().node((Object[]) path).set(value);
            propertyClass.save();
            this.value = null;
        } catch (SerializationException e) {
            throw new RuntimeException("Failed to set config value at path: " + String.join(".", path), e);
        }
    }

    public void setDefault() {
        final CommentedConfigurationNode root = propertyClass.getRoot();
        final CommentedConfigurationNode node = root.node((Object[]) path);

        if (node.virtual() || node.raw() == null) {
            // Load default config from resources
            final CommentedConfigurationNode defaultRoot = propertyClass.loadDefaultConfig();
            if (defaultRoot == null) return;

            final CommentedConfigurationNode defaultNode = defaultRoot.node((Object[]) path);
            if (!defaultNode.virtual() && defaultNode.raw() != null) {
                try {
                    Object defaultValue = defaultNode.raw();
                    node.set(defaultValue);
                    propertyClass.getLogger().warn("Auto-populated missing config value: {} with default value: {}", 
                            String.join(".", path), defaultValue);
                    propertyClass.save();
                } catch (SerializationException e) {
                    throw new RuntimeException("Failed to set default value for path: " + String.join(".", path), e);
                }
            } else {
                propertyClass.getLogger().error("No default value found for missing config path: {}", 
                        String.join(".", path));
            }
        }
        // preload the value
        this.get();
    }

    public @NotNull String getPathString() {
        return String.join(".", path);
    }
}