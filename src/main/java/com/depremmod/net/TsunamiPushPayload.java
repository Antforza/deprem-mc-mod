package com.depremmod.net;

import com.depremmod.DepremMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Sunucudan oyuncuya: "dalga seni suruklyor". */
public record TsunamiPushPayload(float vx, float vz) implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<TsunamiPushPayload> TYPE =
			new CustomPacketPayload.Type<>(DepremMod.id("tsunami"));

	public static final StreamCodec<RegistryFriendlyByteBuf, TsunamiPushPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.FLOAT, TsunamiPushPayload::vx,
			ByteBufCodecs.FLOAT, TsunamiPushPayload::vz,
			TsunamiPushPayload::new
	);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
