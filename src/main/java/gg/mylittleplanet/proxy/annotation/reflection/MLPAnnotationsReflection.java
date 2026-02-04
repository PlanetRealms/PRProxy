package gg.mylittleplanet.proxy.annotation.reflection;

import com.google.gson.GsonBuilder;
import dev.jorel.commandapi.ExecutableCommand;
import gg.mylittleplanet.commons.utils.InitializeStatic;
import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.protocol.DebugSourceImpl;
import gg.mylittleplanet.protocol.command.AbstractUsageCommandTree;
import gg.mylittleplanet.proxy.MLPProxy;
import gg.mylittleplanet.proxy.annotation.MLPCommand;
import gg.mylittleplanet.proxy.config.ConfigPropertyClass;
import gg.mylittleplanet.proxy.core.annotations.MLPJsonAdapter;
import gg.mylittleplanet.proxy.core.annotations.MLPListener;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import lombok.experimental.UtilityClass;
import org.jetbrains.annotations.NotNull;
import org.reflections.Reflections;
import org.reflections.scanners.Scanners;
import org.reflections.util.ClasspathHelper;
import org.reflections.util.ConfigurationBuilder;

import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static gg.mylittleplanet.proxy.MLPProxy.DEBUG_LOGGER;

// FIXME can't we merge these classes into protocol or smth?
@UtilityClass
public class MLPAnnotationsReflection {

    public static @NotNull Map<@NotNull Class<? extends ConfigPropertyClass>, @NotNull ConfigPropertyClass> registerConfigs(@NotNull String packageName) {
        final Reflections reflections = new Reflections(
                new ConfigurationBuilder()
                        .setUrls(ClasspathHelper.forPackage(packageName))
                        .setScanners(Scanners.SubTypes)
        );

        return reflections.getSubTypesOf(ConfigPropertyClass.class)
                .stream()
                .filter(clazz -> !clazz.isInterface() && !Modifier.isAbstract(clazz.getModifiers()) || !clazz.isRecord())
                .map(clazz -> InitializeStatic.initializeAll(clazz).stream()
                        .filter(instance -> instance instanceof ConfigPropertyClass)
                        .map(instance -> (ConfigPropertyClass) instance)
                        .collect(Collectors.toMap(
                                instance -> (Class<? extends ConfigPropertyClass>) instance.getClass(),
                                instance -> instance
                        ))
                )
                .flatMap(map -> map.entrySet().stream())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    public static @NotNull Set<@NotNull ExecutableCommand<?, ?>> registerCommands(@NotNull String packageName) {
        final Reflections reflections = new Reflections(packageName);
        final Set<Class<?>> commandClasses = reflections.getTypesAnnotatedWith(MLPCommand.class);
        final Set<ExecutableCommand<?, ?>> registeredCommands = new HashSet<>();

        for (Class<?> clazz : commandClasses) {
            try {
                ExecutableCommand<?, ?> command = (ExecutableCommand<?, ?>) clazz.getDeclaredConstructor().newInstance();
                if (command instanceof AbstractUsageCommandTree<?, ?, ?> tree)
                    tree.load();

                command.register();
                registeredCommands.add(command);
            } catch (Exception e) {
                DEBUG_LOGGER.error(DebugSourceImpl.REFLECTION, "Failed to register command annotation: " + clazz.getName(), e);
            }
        }
        return registeredCommands;
    }

    public static void registerGsonAdapters(@NotNull String packageName, @NotNull GsonBuilder builder) {
        final Reflections reflections = new Reflections(packageName);
        final Set<Class<?>> adapterClasses = reflections.getTypesAnnotatedWith(MLPJsonAdapter.class);

        for (Class<?> clazz : adapterClasses) {
            try {
                MLPJsonAdapter annotation = clazz.getAnnotation(MLPJsonAdapter.class);
                final Object adapter = clazz.getDeclaredConstructor().newInstance();
                final boolean hierarchy = annotation.hierarchy();
                final Class<?> type = annotation.value();
                if (hierarchy)
                    builder.registerTypeHierarchyAdapter(type, adapter);
                else builder.registerTypeAdapter(type, adapter);
            } catch (Exception e) {
                DEBUG_LOGGER.error(DebugSourceImpl.REFLECTION, "Failed to register gson adapter annotation: " + clazz.getName(), e);
            }
        }
    }

    public static void registerAllListeners(@NotNull MLPProxy plugin, @NotNull String packageName) {
        final Reflections reflections = new Reflections(packageName);
        // Get classes with either MLPListener or MLPProxyListener annotation
        final Set<Class<?>> listenerClasses = new HashSet<>();
        listenerClasses.addAll(reflections.getTypesAnnotatedWith(MLPListener.class));
        listenerClasses.addAll(reflections.getTypesAnnotatedWith(MLPProxyListener.class));

        for (Class<?> clazz : listenerClasses) {
            try {
                Object instance = clazz.getDeclaredConstructor().newInstance();

                // Register as a velocity listener
                if (clazz.isAnnotationPresent(MLPListener.class))
                    plugin.getProxy().getEventManager().register(plugin, instance);

                // Register as remote event subscriber if it has the MLPProxyListener annotation and implements EventSubscriber
                if (instance instanceof EventSubscriber<?> subscriber && clazz.isAnnotationPresent(MLPProxyListener.class)) {
                    Class<?> eventType = clazz.getAnnotation(MLPProxyListener.class).value();
                    plugin.registerRemoteListener(eventType, subscriber);
                }
            } catch (Exception e) {
                DEBUG_LOGGER.error(DebugSourceImpl.REFLECTION, "Failed to register listener annotation: " + clazz.getName(), e);
            }
        }
    }
}
