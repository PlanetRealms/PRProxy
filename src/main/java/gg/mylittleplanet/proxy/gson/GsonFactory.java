package gg.mylittleplanet.proxy.gson;

import com.google.gson.GsonBuilder;
import gg.mylittleplanet.commons.json.AbstractGsonFactory;
import gg.mylittleplanet.proxy.MLPProxy;
import gg.mylittleplanet.proxy.core.annotations.reflection.MLPAnnotationsReflection;
import org.jetbrains.annotations.NotNull;

public class GsonFactory extends AbstractGsonFactory {

    @Override
    public @NotNull GsonBuilder newBuilder() {
        return super.newBuilder();
    }

    public @NotNull GsonBuilder withAnnotations() {
        final GsonBuilder builder = this.newBuilder();
        MLPAnnotationsReflection.registerGsonAdapters(MLPProxy.class.getPackageName(), builder);
        return builder;
    }
}