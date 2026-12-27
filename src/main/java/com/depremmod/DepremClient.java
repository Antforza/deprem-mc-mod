package com.depremmod;

import com.depremmod.client.AlarmHud;
import com.depremmod.client.PhoneScreen;
import com.depremmod.client.QuakeHistory;
import com.depremmod.client.ShakeController;
import com.depremmod.net.DepremStartPayload;
import com.depremmod.net.DepremStopPayload;
import com.depremmod.net.TsunamiPushPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

public class DepremClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Telefon sag tiklaninca uygulama ekrani acilsin
		TelefonItem.openScreenHook = () -> Minecraft.getInstance().gui.setScreen(new PhoneScreen());

		ClientPlayNetworking.registerGlobalReceiver(DepremStartPayload.TYPE, (payload, context) -> {
			QuakeHistory.add(payload);
			ShakeController.start(payload);
			AlarmHud.start(payload.durationTicks());
		});

		ClientPlayNetworking.registerGlobalReceiver(DepremStopPayload.TYPE, (payload, context) -> {
			ShakeController.stop();
			AlarmHud.stop();
		});

		// Tsunami oyuncuyu surukler
		ClientPlayNetworking.registerGlobalReceiver(TsunamiPushPayload.TYPE, (payload, context) -> {
			Player player = Minecraft.getInstance().player;
			if (player != null) {
				player.setDeltaMovement(player.getDeltaMovement().add(payload.vx(), 0.03, payload.vz()));
			}
		});

		HudElementRegistry.addLast(DepremMod.id("alarm"), AlarmHud::render);

		// Kamera sallanmasi her client tick'te uygulanir
		ClientTickEvents.END_CLIENT_TICK.register(client -> ShakeController.tick(client.player));
	}
}
