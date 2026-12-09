package com.edotensei.network;

import com.edotensei.EdoTenseiAddon;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private ModNetwork() {}

    private static final String PROTOCOL = "2";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(EdoTenseiAddon.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void init() {
        CHANNEL.registerMessage(0, LearnJutsuPacket.class, LearnJutsuPacket::encode, LearnJutsuPacket::decode, LearnJutsuPacket::handle);
        // Sistema de olhos (extracao, retirada e transplante de Dojutsus)
        CHANNEL.registerMessage(1, EyesSyncPacket.class, EyesSyncPacket::encode, EyesSyncPacket::decode, EyesSyncPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(2, EyeProcedurePacket.class, EyeProcedurePacket::encode, EyeProcedurePacket::decode, EyeProcedurePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(3, RemoveEyePacket.class, RemoveEyePacket::encode, RemoveEyePacket::decode, RemoveEyePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(4, InstallEyePacket.class, InstallEyePacket::encode, InstallEyePacket::decode, InstallEyePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
}
