package com.depremmod;

import com.depremmod.net.DepremStartPayload;
import com.depremmod.net.DepremStopPayload;
import com.depremmod.net.TsunamiPushPayload;
import com.depremmod.net.PhoneActionPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DepremMod implements ModInitializer {
	public static final String MOD_ID = "deprem";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		DepremConfig.load();
		ModSounds.initialize();
		Guclu.initialize();
		ModComponents.initialize();
		ModOres.initialize();
		ModItems.initialize();

		// Yikim sistemi
		ServerTickEvents.END_SERVER_TICK.register(Yikim::tick);
		ServerTickEvents.END_SERVER_TICK.register(Tsunami::tick);
		// Dunya kaydedilmeden dalganin suyu toplansin
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			Tsunami.clear();
			Yikim.clear();
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Guclu.clearCache();
			EarthquakeManager.reset();
		});
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (level instanceof ServerLevel server) {
				Guclu.remove(server, pos);
			}
		});

		// Sunucu -> istemci paketleri (hem sunucuda hem istemcide kayitli olmali)
		PayloadTypeRegistry.clientboundPlay().register(DepremStartPayload.TYPE, DepremStartPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(DepremStopPayload.TYPE, DepremStopPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(TsunamiPushPayload.TYPE, TsunamiPushPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(PhoneActionPayload.TYPE, PhoneActionPayload.CODEC);

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
				DepremCommand.register(dispatcher));

		// Kendiliginden deprem zamanlayicisi
		ServerTickEvents.END_SERVER_TICK.register(EarthquakeManager::tick);

		LOGGER.info("Deprem modu yuklendi.");
	}
}
