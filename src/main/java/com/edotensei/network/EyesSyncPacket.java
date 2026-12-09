package com.edotensei.network;

import com.edotensei.eyes.ClientEyeCache;
import com.edotensei.eyes.Eye;
import com.edotensei.eyes.EyeType;
import com.edotensei.eyes.PlayerEyes;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** Servidor -> cliente: estado dos olhos de um jogador (para o proprio jogador e para quem o enxerga). */
public class EyesSyncPacket {
    private final UUID player;
    private final Eye left;
    private final Eye right;

    public EyesSyncPacket(UUID player, Eye left, Eye right) {
        this.player = player;
        this.left = left;
        this.right = right;
    }

    public static void encode(EyesSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.player);
        writeEye(buf, msg.left);
        writeEye(buf, msg.right);
    }

    public static EyesSyncPacket decode(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        Eye left = readEye(buf);
        Eye right = readEye(buf);
        return new EyesSyncPacket(id, left, right);
    }

    private static void writeEye(FriendlyByteBuf buf, Eye eye) {
        buf.writeUtf(eye.type.id, 32);
        buf.writeUtf(eye.owner, 32);
    }

    private static Eye readEye(FriendlyByteBuf buf) {
        EyeType type = EyeType.byId(buf.readUtf(32));
        String owner = buf.readUtf(32);
        return new Eye(type, owner);
    }

    public static void handle(EyesSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            PlayerEyes eyes = new PlayerEyes();
            eyes.left = msg.left;
            eyes.right = msg.right;
            eyes.initialized = true;
            ClientEyeCache.put(msg.player, eyes);
        });
        context.setPacketHandled(true);
    }
}
