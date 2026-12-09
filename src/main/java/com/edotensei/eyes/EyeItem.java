package com.edotensei.eyes;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/** Olho extraido (Byakugan, Sharingan, Mangekyou, Eterno) ou olho humano comum. Botao direito abre a interface de transplante. */
public class EyeItem extends Item {
    public static final String OWNER_TAG = "Owner";

    public final EyeType eyeType;

    public EyeItem(EyeType eyeType) {
        super(new Item.Properties().stacksTo(16));
        this.eyeType = eyeType;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.edotensei.eyes.client.EyeClientHooks.openTransplantScreen(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String owner = stack.hasTag() ? stack.getTag().getString(OWNER_TAG) : "";
        if (!owner.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.edotensei.eye_owner", Component.translatable("eye_owner.edotensei." + owner)));
        }
        tooltip.add(Component.translatable("tooltip.edotensei.eye_use"));
    }
}
