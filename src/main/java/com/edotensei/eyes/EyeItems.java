package com.edotensei.eyes;

import com.edotensei.ModRegistry;
import javax.annotation.Nullable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.RegistryObject;

/** Conversao entre {@link Eye} e itens. */
public final class EyeItems {
    private EyeItems() {}

    public static RegistryObject<Item> registryFor(EyeType type) {
        switch (type) {
            case BYAKUGAN:
                return ModRegistry.BYAKUGAN_EYE;
            case SHARINGAN:
                return ModRegistry.SHARINGAN_EYE;
            case MANGEKYO:
                return ModRegistry.MANGEKYO_EYE;
            case ETERNAL:
                return ModRegistry.ETERNAL_EYE;
            case RINNEGAN:
                return ModRegistry.RINNEGAN_EYE;
            default:
                return ModRegistry.HUMAN_EYE;
        }
    }

    /** Item correspondente a um olho (olho humano comum vira o item "human_eye"). */
    public static ItemStack create(Eye eye) {
        ItemStack stack = new ItemStack(registryFor(eye.type).get());
        if (!eye.owner.isEmpty()) stack.getOrCreateTag().putString(EyeItem.OWNER_TAG, eye.owner);
        return stack;
    }

    /** Olho representado pelo item, ou null se o item nao for um olho. */
    @Nullable
    public static Eye describe(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof EyeItem item)) return null;
        String owner = stack.hasTag() ? stack.getTag().getString(EyeItem.OWNER_TAG) : "";
        return new Eye(item.eyeType, owner);
    }
}
