/*
 * SPDX-FileCopyrightText: Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 *
 * Added for the RetireX Online (RXO) 26.3 build of RTX Remix for Minecraft (not part of NVIDIA's release).
 */
package com.nvidia.rtxremix.fabric.mixin;

import com.nvidia.rtxremix.minecraft.MinecraftRuntime;
import com.nvidia.rtxremix.minecraft.RendererPresencePayload;
import com.nvidia.rtxremix.minecraft.entity.RxoKartCapture;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Play flags (2 = karts, 3 = karts + clips) are sent only after validation of the mounted pack. */
@Mixin(Connection.class)
public abstract class KartReadyFabricMixin {
    @Unique private boolean rxo$kartReady;

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("HEAD"))
    private void rxo$beforePackAck(Packet<?> packet, io.netty.channel.ChannelFutureListener listener,
                                    boolean flush, CallbackInfo ci) {
        if (rxo$kartReady || !(packet instanceof ServerboundResourcePackPacket ack)
            || ack.action() != ServerboundResourcePackPacket.Action.SUCCESSFULLY_LOADED
            || Boolean.getBoolean("rxo.disableClientKarts")) return;
        var renderer = MinecraftRuntime.renderer();
        if (renderer != null && renderer.isInitialized() && RxoKartCapture.prepare()) {
            rxo$kartReady = true;
            int flags = RxoKartCapture.prepareClips() ? 3 : 2;
            ((Connection)(Object)this).send(new ServerboundCustomPayloadPacket(new RendererPresencePayload(flags)));
        }
    }
}
