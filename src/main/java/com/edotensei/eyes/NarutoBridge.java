package com.edotensei.eyes;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;

/**
 * Ponte (por reflexao, sem dependencia de compilacao) com as variaveis de jogador do Narutoto
 * (NarutotoModVariables.PlayerVariables). E assim que o addon liga/desliga os poderes ORIGINAIS de
 * Byakugan e Sharingan, que continuam sendo executados pelo proprio Narutoto.
 */
public final class NarutoBridge {
    private NarutoBridge() {}

    private static final String VARS_CLASS = "net.mcreator.narutoto.network.NarutotoModVariables";

    private static boolean resolved;
    private static Capability<Object> capability;
    private static Method syncMethod;
    private static final Map<String, Field> FIELDS = new HashMap<>();
    private static final Field MISSING = null;

    @SuppressWarnings("unchecked")
    private static synchronized void resolve() {
        if (resolved) return;
        resolved = true;
        try {
            Class<?> vars = Class.forName(VARS_CLASS);
            Field cap = vars.getField("PLAYER_VARIABLES_CAPABILITY");
            capability = (Capability<Object>) cap.get(null);
        } catch (Throwable t) {
            capability = null;
        }
    }

    public static boolean available() {
        resolve();
        return capability != null;
    }

    /** Objeto PlayerVariables do jogador, ou null se o Narutoto nao estiver presente. */
    @Nullable
    public static Object vars(Player player) {
        resolve();
        if (capability == null) return null;
        try {
            return player.getCapability(capability).resolve().orElse(null);
        } catch (Throwable t) {
            return null;
        }
    }

    @Nullable
    private static Field field(Object vars, String name) {
        synchronized (FIELDS) {
            if (FIELDS.containsKey(name)) return FIELDS.get(name);
            Field f;
            try {
                f = vars.getClass().getField(name);
            } catch (Throwable t) {
                f = MISSING;
            }
            FIELDS.put(name, f);
            return f;
        }
    }

    public static double getDouble(@Nullable Object vars, String name, double def) {
        if (vars == null) return def;
        try {
            Field f = field(vars, name);
            return f == null ? def : f.getDouble(vars);
        } catch (Throwable t) {
            return def;
        }
    }

    public static boolean getBoolean(@Nullable Object vars, String name) {
        if (vars == null) return false;
        try {
            Field f = field(vars, name);
            return f != null && f.getBoolean(vars);
        } catch (Throwable t) {
            return false;
        }
    }

    public static String getString(@Nullable Object vars, String name) {
        if (vars == null) return "";
        try {
            Field f = field(vars, name);
            Object value = f == null ? null : f.get(vars);
            return value == null ? "" : value.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    public static void setDouble(@Nullable Object vars, String name, double value) {
        if (vars == null) return;
        try {
            Field f = field(vars, name);
            if (f != null) f.setDouble(vars, value);
        } catch (Throwable ignored) {
        }
    }

    public static void setBoolean(@Nullable Object vars, String name, boolean value) {
        if (vars == null) return;
        try {
            Field f = field(vars, name);
            if (f != null) f.setBoolean(vars, value);
        } catch (Throwable ignored) {
        }
    }

    public static void setString(@Nullable Object vars, String name, String value) {
        if (vars == null) return;
        try {
            Field f = field(vars, name);
            if (f != null) f.set(vars, value);
        } catch (Throwable ignored) {
        }
    }

    /** Envia as variaveis do Narutoto ao cliente (metodo proprio do Narutoto). */
    public static void sync(@Nullable Object vars, Entity entity) {
        if (vars == null) return;
        try {
            if (syncMethod == null) syncMethod = vars.getClass().getMethod("syncPlayerVariables", Entity.class);
            syncMethod.invoke(vars, entity);
        } catch (Throwable ignored) {
        }
    }
}
