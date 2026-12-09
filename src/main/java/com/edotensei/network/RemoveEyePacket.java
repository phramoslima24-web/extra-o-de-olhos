package com.edotensei.network;

import com.edotensei.eyes.EyeManager;
import com.edotensei.eyes.EyeSide;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** Cliente -> servidor: o jogador apertou P (olho esquerdo) ou SHIFT+P (olho direito). */
public class RemoveEyePacket {
    private final boolean right;

    public RemoveEyePacket(boolean right) {
        this.right = right;
    }

    public static void encode(RemoveEyePacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.right);
    }

    public static RemoveEyePacket decode(FriendlyByteBuf buf) {
        return new RemoveEyePacket(buf.readBoolean());
    }

    public static void handle(RemoveEyePacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) EyeManager.startRemoval(player, msg.right ? EyeSide.RIGHT : EyeSide.LEFT);
        });
        context.setPacketHandled(true);
    }
}
