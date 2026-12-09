package com.edotensei.network;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Servidor -> cliente: inicia/termina/cancela o efeito visual da retirada do proprio olho. */
public class EyeProcedurePacket {
    public static final int START = 0;
    public static final int DONE = 1;
    public static final int CANCEL = 2;

    private final int mode;
    private final int side;
    private final int duration;

    public EyeProcedurePacket(int mode, int side, int duration) {
        this.mode = mode;
        this.side = side;
        this.duration = duration;
    }

    public static void encode(EyeProcedurePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.mode);
        buf.writeVarInt(msg.side);
        buf.writeVarInt(msg.duration);
    }

    public static EyeProcedurePacket decode(FriendlyByteBuf buf) {
        return new EyeProcedurePacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(EyeProcedurePacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.edotensei.eyes.client.EyeClientHooks.procedure(msg.mode, msg.side, msg.duration)));
        context.setPacketHandled(true);
    }
}
