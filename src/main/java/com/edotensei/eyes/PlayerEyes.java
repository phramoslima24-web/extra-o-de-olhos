package com.edotensei.eyes;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/**
 * Estado dos dois olhos de um jogador. E guardado nos dados persistentes do jogador
 * (salvo no mundo, sobrevive a sair/entrar, reiniciar o servidor e - via PlayerEvent.Clone - a morrer).
 */
public final class PlayerEyes {
    public static final String KEY = "edotensei_eyes";

    public Eye left = Eye.NORMAL;
    public Eye right = Eye.NORMAL;
    /** false ate o addon ler o estado ja existente do Narutoto (Sharingan/Byakugan de cla). */
    public boolean initialized;

    public Eye get(EyeSide side) {
        return side == EyeSide.LEFT ? left : right;
    }

    public void set(EyeSide side, Eye eye) {
        if (side == EyeSide.LEFT) left = eye;
        else right = eye;
    }

    public boolean has(EyeType type) {
        return left.type == type || right.type == type;
    }

    public boolean hasFamily(EyeType.Family family) {
        return left.type.family == family || right.type.family == family;
    }

    /** Maior nivel Sharingan entre os dois olhos (0 = nenhum). */
    public int sharinganLevel() {
        int level = 0;
        if (left.type.family == EyeType.Family.SHARINGAN) level = Math.max(level, left.type.level);
        if (right.type.family == EyeType.Family.SHARINGAN) level = Math.max(level, right.type.level);
        return level;
    }

    public PlayerEyes copy() {
        PlayerEyes c = new PlayerEyes();
        c.left = left;
        c.right = right;
        c.initialized = initialized;
        return c;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.put("Left", left.toTag());
        tag.put("Right", right.toTag());
        tag.putBoolean("Init", initialized);
        return tag;
    }

    public static PlayerEyes fromTag(CompoundTag tag) {
        PlayerEyes eyes = new PlayerEyes();
        if (tag == null) return eyes;
        eyes.left = Eye.fromTag(tag.getCompound("Left"));
        eyes.right = Eye.fromTag(tag.getCompound("Right"));
        eyes.initialized = tag.getBoolean("Init");
        return eyes;
    }

    public static PlayerEyes load(Player player) {
        CompoundTag root = player.getPersistentData();
        return root.contains(KEY, 10) ? fromTag(root.getCompound(KEY)) : new PlayerEyes();
    }

    public void save(Player player) {
        player.getPersistentData().put(KEY, toTag());
    }
}
