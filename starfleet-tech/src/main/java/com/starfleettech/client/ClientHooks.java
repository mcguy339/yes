package com.starfleettech.client;

import com.starfleettech.OpenPdaPacket;
import net.minecraft.client.Minecraft;

/** Client-only entry points. Only ever called through DistExecutor. */
public final class ClientHooks {
    private ClientHooks() {}

    public static void openPda(OpenPdaPacket packet) {
        Minecraft.getInstance().setScreen(new PdaScreen(packet.completed(), packet.scans(), packet.dimension()));
    }
}
