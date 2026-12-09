package com.edotensei.network;

import com.edotensei.eyes.EyeManager;
import com.edotensei.eyes.EyeSide;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.network.NetworkEvent;

/** Cliente -> servidor: instalar/substituir o olho segurado no olho esquerdo ou direito. */
public class InstallEyePacket {
    private final boolean offhand;
    private final boolean right;

    public InstallEyePacket(boolean offhand, boolean right) {
        this.offhand = offhand;
        this.right = right;
    }

    public static void encode(InstallEyePacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.offhand);
        buf.writeBoolean(msg.right);
    }

    public static InstallEyePacket decode(FriendlyByteBuf buf) {
        return new InstallEyePacket(buf.readBoolean(), buf.readBoolean());
    }

    public static void handle(InstallEyePacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;
            InteractionHand hand = msg.offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            EyeManager.install(player, hand, msg.right ? EyeSide.RIGHT : EyeSide.LEFT);
        });
        context.setPacketHandled(true);
    }
}
