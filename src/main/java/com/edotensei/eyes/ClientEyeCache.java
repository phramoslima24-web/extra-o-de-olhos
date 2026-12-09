package com.edotensei.eyes;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Copia, no cliente, do estado dos olhos de cada jogador visivel (preenchida por EyesSyncPacket). */
public final class ClientEyeCache {
    private ClientEyeCache() {}

    private static final Map<UUID, PlayerEyes> CACHE = new ConcurrentHashMap<>();

    public static void put(UUID id, PlayerEyes eyes) {
        CACHE.put(id, eyes);
    }

    public static PlayerEyes get(UUID id) {
        return CACHE.get(id);
    }

    public static void clear() {
        CACHE.clear();
    }
}
