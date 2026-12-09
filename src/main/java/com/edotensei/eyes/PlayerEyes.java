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
    /** O jogador ja teve o Mangekyou do Sasuke (condicao para despertar o Eterno com os olhos do Itachi). */
    public boolean sasukePath;
    /** A conquista learn_mangekyo_sasuke foi concedida por ESTE addon (so entao ela pode ser revogada por ele). */
    public boolean grantedMangekyo;
    /** Conquistas learn_sharingan / learn_byakugan concedidas por ESTE addon (so essas ele pode revogar). */
    public boolean grantedSharingan;
    public boolean grantedByakugan;
    /** Conquista learn_rinnegan concedida por este addon (olhos Rinnegan). */
    public boolean grantedRinnegan;
    /** O Sharingan / Byakugan de nascenca (despertar original do Narutoto) ja foi convertido em olhos. */
    public boolean nativeSharingan;
    public boolean nativeByakugan;
    /**
     * Implantes do addon Mangekyou (ids separados por virgula: itachi, shisui, madara, sasuke) concedidos por ESTE
     * addon a partir dos olhos instalados. So estes podem ser retirados por ele; implantes obtidos pelos itens do
     * Mangekyou nunca sao tocados.
     */
    public String grantedImplants = "";
    /** Registro PERMANENTE de tudo que ja foi instalado (itachi, shisui, madara, sasuke, byakugan, rinnegan). */
    public String everEyes = "";
    /** O Rinne Sharingan do Mangekyou ja foi liberado (todos os olhos ja instalados). */
    public boolean rinneUnlocked;
    /**
     * O Mangekyou Eterno ja foi liberado (permanente). A 1a vez so desperta pelo caminho do Sasuke + os dois olhos do
     * Itachi; depois disso, o par de olhos Mangekyou de qualquer personagem (Itachi, Shisui, Madara, Sasuke) vira Eterno.
     */
    public boolean eternalUnlocked;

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
        c.sasukePath = sasukePath;
        c.grantedMangekyo = grantedMangekyo;
        c.grantedSharingan = grantedSharingan;
        c.grantedByakugan = grantedByakugan;
        c.grantedRinnegan = grantedRinnegan;
        c.nativeSharingan = nativeSharingan;
        c.nativeByakugan = nativeByakugan;
        c.grantedImplants = grantedImplants;
        c.everEyes = everEyes;
        c.rinneUnlocked = rinneUnlocked;
        c.eternalUnlocked = eternalUnlocked;
        return c;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.put("Left", left.toTag());
        tag.put("Right", right.toTag());
        tag.putBoolean("Init", initialized);
        tag.putBoolean("SasukePath", sasukePath);
        tag.putBoolean("GrantedM", grantedMangekyo);
        tag.putBoolean("GrantedS", grantedSharingan);
        tag.putBoolean("GrantedB", grantedByakugan);
        tag.putBoolean("GrantedR", grantedRinnegan);
        tag.putBoolean("NativeS", nativeSharingan);
        tag.putBoolean("NativeB", nativeByakugan);
        tag.putString("GrantedImplants", grantedImplants);
        tag.putString("EverEyes", everEyes);
        tag.putBoolean("RinneUnlocked", rinneUnlocked);
        tag.putBoolean("EternalUnlocked", eternalUnlocked);
        return tag;
    }

    public static PlayerEyes fromTag(CompoundTag tag) {
        PlayerEyes eyes = new PlayerEyes();
        if (tag == null) return eyes;
        eyes.left = Eye.fromTag(tag.getCompound("Left"));
        eyes.right = Eye.fromTag(tag.getCompound("Right"));
        eyes.initialized = tag.getBoolean("Init");
        eyes.sasukePath = tag.getBoolean("SasukePath");
        eyes.grantedMangekyo = tag.getBoolean("GrantedM");
        eyes.grantedSharingan = tag.getBoolean("GrantedS");
        eyes.grantedByakugan = tag.getBoolean("GrantedB");
        eyes.grantedRinnegan = tag.getBoolean("GrantedR");
        eyes.nativeSharingan = tag.getBoolean("NativeS");
        eyes.nativeByakugan = tag.getBoolean("NativeB");
        eyes.grantedImplants = tag.getString("GrantedImplants");
        eyes.everEyes = tag.getString("EverEyes");
        eyes.rinneUnlocked = tag.getBoolean("RinneUnlocked");
        eyes.eternalUnlocked = tag.getBoolean("EternalUnlocked");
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
