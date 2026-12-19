/*
 * SPDX-FileCopyrightText: Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 *
 * Added for the RetireX Online (RXO) 26.3 build of RTX Remix for Minecraft (not part of NVIDIA's release).
 */
package com.nvidia.rtxremix.minecraft;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Tells a server that this client renders with Remix: {@code rtx-remix-renderer:presence},
 * carrying one VarInt, the {@link #VERSION} of what the client handles.
 *
 * <p>A path tracer runs no resource-pack shaders and multiplies vertex colours into
 * albedo, so a server that encodes data in shader inputs or tints can send such a client
 * plain geometry instead, and an extra pack of LabPBR sidecars. The server needs to know
 * before it offers its packs, which happens before the play phase, so the client sends the
 * version in the configuration phase, right after its brand (the configuration phase
 * of a server built on a protocol library is often over before the server could ask).
 * Servers that do not know the channel drop it, as they drop any unknown payload.
 *
 * <p>The client also registers a play-phase receiver for the same channel, so it is listed
 * in the {@code minecraft:register} Fabric sends at join. Once verified resources are
 * mounted, the client sends readiness flags (2 for karts, 3 with clips) in play.
 */
public record RendererPresencePayload(int version) implements CustomPacketPayload {

    /** 1: plain geometry is drawn path traced; {@code _s} sidecars give emission. */
    public static final int VERSION = 2; // R8 atlas budget + kart-v2 decoder. Play confirms mounted sheets separately.

    public static final RendererPresencePayload INSTANCE = new RendererPresencePayload(VERSION);

    public static final Type<RendererPresencePayload> ID = new Type<>(
            Identifier.fromNamespaceAndPath(MinecraftPlatform.RESOURCE_NAMESPACE, "presence"));

    /** One VarInt; a plain ByteBuf codec, so both the configuration and the play codecs take it. */
    public static final StreamCodec<ByteBuf, RendererPresencePayload> PACKET_CODEC =
            ByteBufCodecs.VAR_INT.map(RendererPresencePayload::new, RendererPresencePayload::version);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
