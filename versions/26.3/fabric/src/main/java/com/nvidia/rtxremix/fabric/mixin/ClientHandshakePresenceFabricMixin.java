/*
 * SPDX-FileCopyrightText: Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 *
 * Added for the RetireX Online (RXO) 26.3 build of RTX Remix for Minecraft (not part of NVIDIA's release).
 */
package com.nvidia.rtxremix.fabric.mixin;

import com.nvidia.rtxremix.minecraft.MinecraftRuntime;
import com.nvidia.rtxremix.minecraft.RendererPresencePayload;
import com.nvidia.rtxremix.minecraft.RemixRenderer;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.login.ClientboundLoginFinishedPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sends {@link RendererPresencePayload} once at the start of the configuration phase.
 *
 * <p>{@code handleLoginFinished} switches the outbound protocol to configuration and sends
 * the brand and the client information; at its tail the payload follows them, so it reaches
 * the server before the client could answer anything the server sends in that phase.
 *
 * <p>Only a client whose Remix renderer started announces itself: without the runtime (a thin
 * jar whose player skipped NVIDIA's download) the game draws vanilla and wants vanilla data.
 */
@Mixin(ClientHandshakePacketListenerImpl.class)
public abstract class ClientHandshakePresenceFabricMixin {

    @Shadow
    @Final
    private Connection connection;

    @Inject(
        method = "handleLoginFinished",
        at = @At("TAIL")
    )
    private void rtxremix$announcePresence(ClientboundLoginFinishedPacket packet, CallbackInfo ci) {
        com.nvidia.rtxremix.minecraft.entity.RxoKartCapture.reset();
        RemixRenderer renderer = MinecraftRuntime.renderer();
        if (renderer != null && renderer.isInitialized()) {
            connection.send(new ServerboundCustomPayloadPacket(Boolean.getBoolean("rxo.disableClientKarts")
                ? new RendererPresencePayload(1) : RendererPresencePayload.INSTANCE));
        }
    }
}
