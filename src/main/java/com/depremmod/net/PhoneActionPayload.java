package com.depremmod.net;

import com.depremmod.DepremMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Sunucudaki komuttan oyuncunun telefonuna istek. */
public record PhoneActionPayload(String action, int value) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<PhoneActionPayload> TYPE =
			new CustomPacketPayload.Type<>(DepremMod.id("phone"));

	public static final StreamCodec<RegistryFriendlyByteBuf, PhoneActionPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, PhoneActionPayload::action,
			ByteBufCodecs.VAR_INT, PhoneActionPayload::value,
			PhoneActionPayload::new
	);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
