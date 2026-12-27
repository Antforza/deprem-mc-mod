package com.depremmod;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Guclendirilmis blok konumlari. Dunyayla birlikte kaydedilir. */
public final class Guclu {
	private static final AttachmentType<List<Long>> TYPE =
			AttachmentRegistry.createPersistent(DepremMod.id("guclu"), Codec.LONG.listOf());

	private static final Map<ServerLevel, Set<Long>> CACHE = new HashMap<>();

	private Guclu() {}

	/** Sinifin mod acilirken yuklenmesi icin. */
	public static void initialize() {}

	private static Set<Long> set(ServerLevel level) {
		return CACHE.computeIfAbsent(level, l -> {
			List<Long> saved = ((AttachmentTarget) (Object) l).getAttachedOrElse(TYPE, List.of());
			return new HashSet<>(saved);
		});
	}

	public static boolean is(ServerLevel level, BlockPos pos) {
		return set(level).contains(pos.asLong());
	}

	public static boolean add(ServerLevel level, BlockPos pos) {
		return set(level).add(pos.asLong());
	}

	public static void remove(ServerLevel level, BlockPos pos) {
		if (set(level).remove(pos.asLong())) {
			save(level);
		}
	}

	public static void save(ServerLevel level) {
		((AttachmentTarget) (Object) level).setAttached(TYPE, new ArrayList<>(set(level)));
	}

	public static void clearCache() {
		CACHE.clear();
	}
}
