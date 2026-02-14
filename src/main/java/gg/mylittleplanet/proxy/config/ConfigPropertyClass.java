// ConfigPropertyClass.java for Velocity
package gg.mylittleplanet.proxy.config;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Getter
public abstract class ConfigPropertyClass {
    protected final @NotNull Object plugin;
    protected final @NotNull Logger logger;
    protected final @NotNull Path dataDirectory;
    protected final @NotNull Path configPath;
    protected final @NotNull String resourceFileName;

    protected @NotNull CommentedConfigurationNode root;
    protected @NotNull YamlConfigurationLoader loader;

    protected final @NotNull List<@NotNull Runnable> reloadCallbacks = new ArrayList<>();

    /**
     * @param plugin        The plugin instance (your @Plugin annotated class)
     * @param logger        The SLF4J logger injected into your plugin
     * @param dataDirectory The data directory path injected via @DataDirectory
     * @param fileName      The config file name (e.g., "config.yml")
     */
    public ConfigPropertyClass(@NotNull Object plugin, 
                                @NotNull Logger logger,
                                @NotNull Path dataDirectory,
                                @NotNull String fileName) {
        this.plugin = plugin;
        this.logger = logger;
        this.dataDirectory = dataDirectory;
        this.configPath = dataDirectory.resolve(fileName);
        this.resourceFileName = fileName;

        this.ensureConfigExists();
        this.loader = YamlConfigurationLoader.builder()
                .path(configPath)
                .build();
        this.root = this.loadConfig();
        this.registerConfigProperties();
    }

    private void ensureConfigExists() {
        try {
            if (!Files.exists(dataDirectory))
                Files.createDirectories(dataDirectory);

            if (!Files.exists(configPath)) {
                // Copy default config from resources
                try (InputStream in = plugin.getClass().getResourceAsStream("/" + resourceFileName)) {
                    if (in != null) {
                        Files.copy(in, configPath);
                        logger.info("Created default config file: {}", configPath);
                    } else {
                        Files.createFile(configPath);
                        logger.warn("No default config found in resources, created empty file: {}", configPath);
                    }
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to ensure config file exists", e);
        }
    }

    private @NotNull CommentedConfigurationNode loadConfig() {
        try {
            return loader.load();
        } catch (IOException e) {
            throw new RuntimeException("Failed to load config file: " + configPath, e);
        }
    }

    public void save() {
        try {
            loader.save(root);
        } catch (IOException e) {
            throw new RuntimeException("Failed to save config file: " + configPath, e);
        }
    }

    public void reload() {
        this.root = loadConfig();
        reloadCallbacks.forEach(Runnable::run);
    }

    public void onReload(@NotNull Runnable callback) {
        reloadCallbacks.add(callback);
    }

    public void removeReloadCallback(@NotNull Runnable callback) {
        reloadCallbacks.remove(callback);
    }

    public void clearReloadCallbacks() {
        reloadCallbacks.clear();
    }

    /**
     * Loads the default configuration from the plugin's resources.
     * @return The default config node, or null if not found.
     */
    public @Nullable CommentedConfigurationNode loadDefaultConfig() {
        try (InputStream in = plugin.getClass().getResourceAsStream("/" + resourceFileName)) {
            if (in == null) return null;
            
            YamlConfigurationLoader defaultLoader = YamlConfigurationLoader.builder()
                    .source(() -> new BufferedReader(new java.io.InputStreamReader(in)))
                    .build();
            return defaultLoader.load();
        } catch (IOException e) {
            logger.error("Failed to load default config from resources", e);
            return null;
        }
    }

    private void registerConfigProperties() {
        this.processFieldsForClass(this.getClass(), this);
        
        for (Class<?> nestedClass : this.getClass().getDeclaredClasses()) {
            this.processFieldsForClass(nestedClass, this);
        }
    }

    private void processFieldsForClass(Class<?> clazz, Object instance) {
        for (Field field : clazz.getDeclaredFields()) {
            if (ConfigProperty.class.isAssignableFrom(field.getType())) {
                field.setAccessible(true);
                try {
                    final ConfigProperty<?> property = (ConfigProperty<?>) field.get(instance);
                    if (property != null) {
                        property.setPropertyClass(this);
                        this.onReload(property::onReload);
                        property.setDefault();
                    }
                } catch (IllegalAccessException e) {
                    throw new RuntimeException("Failed to access ConfigProperty field: " + field.getName(), e);
                }
            }
        }

        for (Class<?> nestedClass : clazz.getDeclaredClasses())
            this.processFieldsForClass(nestedClass, instance);
    }
}