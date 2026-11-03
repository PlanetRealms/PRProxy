package com.planetrealms.proxy.data;

import com.google.common.cache.CacheBuilder;
import com.planetrealms.commons.mongo.MongoDataMapManager;
import com.planetrealms.morphia.Datastore;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Unmodifiable;

import java.util.List;

/** MongoDB-backed entities that expose protocol snapshots and persist each mutation explicitly. */
@NotNullByDefault
public abstract class ProtocolMongoDataMapManager<K, V extends ProtocolConvertible<P>, P>
        extends MongoDataMapManager<K, V> {

    protected ProtocolMongoDataMapManager(Datastore datastore, Class<V> entityClass) {
        super(CacheBuilder.newBuilder().build(), datastore, entityClass, key -> key);
    }

    @Override
    public void scheduleSaving(Runnable saveAction) {
        // Individual mutations are persisted explicitly.
    }

    @Override
    public boolean saveAction() {
        throw new UnsupportedOperationException("Entities are saved per operation.");
    }

    @Unmodifiable
    public List<P> snapshot() {
        return this.getValues().stream()
                .map(ProtocolConvertible::toProtocol)
                .toList();
    }
}
