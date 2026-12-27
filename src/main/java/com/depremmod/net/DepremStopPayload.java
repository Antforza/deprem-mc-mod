package com.depremmod.net;

import com.depremmod.DepremMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Sunucudan oyuncuya: sallanti bitti, "seconds" saniye surdu. */
public record DepremStopPayload(int seconds) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<DepremStopPayload> TYPE =
			new CustomPacketPayload.Type<>(DepremMod.id("stop"));

	public static final StreamCodec<RegistryFriendlyByteBuf, DepremStopPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, DepremStopPayload::seconds,
			DepremStopPayload::new
	);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
