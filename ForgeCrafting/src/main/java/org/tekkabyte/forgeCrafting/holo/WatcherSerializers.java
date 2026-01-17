package org.tekkabyte.forgeCrafting.holo;

import com.comphenix.protocol.wrappers.WrappedDataWatcher;

public final class WatcherSerializers {

    private WatcherSerializers() {}

    @SuppressWarnings({"deprecation", "removal"})
    public static final WrappedDataWatcher.Serializer BOOL =
            WrappedDataWatcher.Registry.get(Boolean.class, false);

    public static final WrappedDataWatcher.Serializer OPT_CHAT_COMPONENT =
            WrappedDataWatcher.Registry.getChatComponentSerializer(true);
}