package com.edotensei.eyes;

/**
 * Tipos de olho. Para adicionar um novo Dojutsu: acrescente aqui, registre o item em ModRegistry,
 * a origem em EyeSources e a textura em client/EyeLayer.
 */
public enum EyeType {
    /** Olho humano comum (sem Dojutsu). */
    NORMAL("normal", Family.NONE, 0),
    /** Olho removido (orbita vazia). */
    REMOVED("removed", Family.NONE, 0),
    BYAKUGAN("byakugan", Family.BYAKUGAN, 1),
    SHARINGAN("sharingan", Family.SHARINGAN, 1),
    MANGEKYO("mangekyo", Family.SHARINGAN, 2),
    ETERNAL("eternal", Family.SHARINGAN, 3),
    /** Rinnegan: nivel 4 da mesma familia (so existe em olhos extraidos do Pain ou evoluidos pelo Narutoto). */
    RINNEGAN("rinnegan", Family.SHARINGAN, 4);

    /** Familia de poder: olhos da mesma familia compartilham o mesmo estado do Narutoto. */
    public enum Family { NONE, BYAKUGAN, SHARINGAN }

    public final String id;
    public final Family family;
    /** Nivel dentro da familia (Sharingan = 1, Mangekyou = 2, Eterno = 3, Rinnegan = 4). */
    public final int level;

    EyeType(String id, Family family, int level) {
        this.id = id;
        this.family = family;
        this.level = level;
    }

    public boolean isDojutsu() {
        return family != Family.NONE;
    }

    public static EyeType byId(String id) {
        for (EyeType type : values()) if (type.id.equals(id)) return type;
        return NORMAL;
    }

    /** Tipo da familia Sharingan para um nivel (1..3). */
    public static EyeType sharinganOfLevel(int level) {
        return level >= 4 ? RINNEGAN : level == 3 ? ETERNAL : level == 2 ? MANGEKYO : SHARINGAN;
    }
}
