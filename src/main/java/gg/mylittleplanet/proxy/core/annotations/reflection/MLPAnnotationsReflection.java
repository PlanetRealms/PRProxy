package gg.mylittleplanet.proxy.core.annotations.reflection;

import com.google.gson.GsonBuilder;
import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.proxy.MLPProxy;
import gg.mylittleplanet.proxy.core.annotations.MLPJsonAdapter;
import gg.mylittleplanet.proxy.core.annotations.MLPListener;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyEvent;
import gg.mylittleplanet.proxy.core.annotations.MLPProxyListener;
import gg.mylittleplanet.proxy.logger.DebugSource;
import lombok.experimental.UtilityClass;
import org.jetbrains.annotations.NotNull;
import org.reflections.Reflections;

import java.util.HashSet;
import java.util.Set;

import static gg.mylittleplanet.proxy.MLPProxy.DEBUG_LOGGER;

@UtilityClass
public class MLPAnnotationsReflection {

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
                DEBUG_LOGGER.error(DebugSource.REFLECTION, "Failed to register gson adapter annotation: " + clazz.getName(), e);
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
                DEBUG_LOGGER.error(DebugSource.REFLECTION, "Failed to register listener annotation: " + clazz.getName(), e);
            }
        }
    }

    public static void registerProxyEvents(@NotNull MLPProxy plugin, @NotNull String packageName) {
        final Reflections reflections = new Reflections(packageName);
        final Set<Class<?>> adapterClasses = reflections.getTypesAnnotatedWith(MLPProxyEvent.class);

        for (Class<?> clazz : adapterClasses) {
            try {
                MLPProxyEvent annotation = clazz.getAnnotation(MLPProxyEvent.class);
                final String eventId = annotation.value();

                plugin.registerEventConstructor(eventId, clazz);
            } catch (Exception e) {
                DEBUG_LOGGER.error(DebugSource.REFLECTION, "Failed to register proxy event annotation: " + clazz.getName(), e);
            }
        }
    }
}
