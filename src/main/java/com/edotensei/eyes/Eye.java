package com.edotensei.eyes;

import java.util.Objects;
import net.minecraft.nbt.CompoundTag;

/** Um olho: tipo + dono original (usado pelo Mangekyou para escolher a textura). Imutavel. */
public final class Eye {
    public static final Eye NORMAL = new Eye(EyeType.NORMAL, "");
    public static final Eye REMOVED = new Eye(EyeType.REMOVED, "");

    public final EyeType type;
    public final String owner;

    public Eye(EyeType type, String owner) {
        this.type = type;
        this.owner = owner == null ? "" : owner;
    }

    public static Eye of(EyeType type) {
        return type == EyeType.NORMAL ? NORMAL : type == EyeType.REMOVED ? REMOVED : new Eye(type, "");
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Type", type.id);
        if (!owner.isEmpty()) tag.putString("Owner", owner);
        return tag;
    }

    public static Eye fromTag(CompoundTag tag) {
        if (tag == null || !tag.contains("Type")) return NORMAL;
        return new Eye(EyeType.byId(tag.getString("Type")), tag.getString("Owner"));
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Eye e && e.type == type && e.owner.equals(owner);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, owner);
    }
}
