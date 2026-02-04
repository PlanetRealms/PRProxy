package gg.mylittleplanet.proxy.config;


import gg.mylittleplanet.commons.file.FileLoader;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import java.io.File;
import java.io.IOException;

// FIXME do we even need this anymore??
@RequiredArgsConstructor
public class ConfigManager {
    private final @NotNull FileLoader fileLoader;

    /**
     * Loads the file from the paths
     *
     * @param file file to load
     * @return new ConfigurationNode
     */
    public ConfigurationNode getConfig(final File file) {
        try {
            // creates the file if not existent
            final File loaded = fileLoader.loadSingleFile(file);

            final YamlConfigurationLoader loader = YamlConfigurationLoader.builder()
                    .file(loaded)
                    .build();

            return loader.load();
        } catch (IOException e) {
            throw new RuntimeException("Failed to load config file " + file.getName(), e);
        }
    }
}