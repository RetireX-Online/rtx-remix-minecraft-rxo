/*
 * SPDX-FileCopyrightText: Copyright (c) 2026 NVIDIA CORPORATION & AFFILIATES. All rights reserved.
 * SPDX-License-Identifier: Apache-2.0
 *
 * Modified for the RetireX Online (RXO) 26.3 build: added file.
 */
package com.nvidia.rtxremix.minecraft;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * An empty clientbound payload the client registers a receiver for and never expects.
 *
 * <p>Registering the receiver is the point: Fabric announces every play channel the
 * client can receive in {@code minecraft:register} when it joins, so a server sees
 * {@code rtx-remix-renderer:presence} there and knows the client renders with Remix. A
 * path tracer runs no resource-pack shaders and multiplies vertex colours into albedo,
 * so a server that encodes data in shader inputs or tints can send such a client plain
 * geometry instead. Nothing is ever sent on the channel.
 */
public record RendererPresencePayload() implements CustomPacketPayload {

    public static final RendererPresencePayload INSTANCE = new RendererPresencePayload();

    public static final Type<RendererPresencePayload> ID = new Type<>(
            Identifier.fromNamespaceAndPath(MinecraftPlatform.RESOURCE_NAMESPACE, "presence"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RendererPresencePayload> PACKET_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
