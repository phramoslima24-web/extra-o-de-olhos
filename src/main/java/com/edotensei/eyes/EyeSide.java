package com.edotensei.eyes;

/** Lado do olho, do ponto de vista do proprio jogador (LEFT = olho esquerdo do personagem). */
public enum EyeSide {
    LEFT("left"),
    RIGHT("right");

    public final String id;

    EyeSide(String id) {
        this.id = id;
    }

    public static EyeSide fromOrdinal(int ordinal) {
        return ordinal == 1 ? RIGHT : LEFT;
    }

    public static EyeSide byId(String id) {
        for (EyeSide side : values()) if (side.id.equals(id)) return side;
        return null;
    }

    public EyeSide other() {
        return this == LEFT ? RIGHT : LEFT;
    }
}
