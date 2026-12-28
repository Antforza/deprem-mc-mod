package com.depremmod;

import com.depremmod.net.TsunamiPushPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Gecici su dalgasi: merkez ussu yonunden gelir, gecip gider ve suyu geri toplar.
 * Sadece hava bloklarina su koyar, boylece dunyayi su altinda birakmaz.
 */
public final class Tsunami {
	private static final int HALF_WIDTH = 20;
	private static final int THICKNESS = 5;
	private static final int DISTANCE = 40;
	/** Komsu guncellemesi yok, su akmaz. */
	private static final int PLACE_FLAGS = 2 | 16 | 512;
	private static final int REMOVE_FLAGS = 2 | 16;

	private static ServerLevel level;
	private static BlockPos center;
	private static int fromX;
	private static int fromZ;
	private static int height;
	private static int delay;
	private static int ticks;
	private static int front;
	private static final ArrayDeque<List<BlockPos>> SLICES = new ArrayDeque<>();

	private Tsunami() {}

	public static int heightFor(double magnitude) {
		double mag = (DepremConfig.tsunamiBoyut >= 7 && DepremConfig.tsunamiBoyut <= 12)
				? DepremConfig.tsunamiBoyut : magnitude;
		return Math.max(3, Math.min(20, (int) Math.round((mag - 6.0) * 3.0)));
	}

	/** Ayarlanan sure, ayarlanmadiysa 1-5 saniye arasi rastgele. */
	public static int arrivalSeconds() {
		return DepremConfig.tsunamiSure > 0 ? DepremConfig.tsunamiSure : 1 + (int) (Math.random() * 5.0);
	}

	/**
	 * dirX/dirZ: oyuncudan dalganin geldigi yone. Dalga delayTicks sonra ortaya cikar
	 * ve arrivalSeconds saniyede oyuncunun oldugu yere varir.
	 */
	public static void start(ServerLevel world, BlockPos around, double dirX, double dirZ, int waveHeight, int delayTicks, int arrivalSeconds) {
		clear();
		// Oyuncu derin bir magaradaysa dalga olmaz
		int surface = world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, around.getX(), around.getZ());
		if (around.getY() < surface - 15) {
			return;
		}
		level = world;
		center = around.immutable();
		if (Math.abs(dirX) > Math.abs(dirZ)) {
			fromX = dirX > 0 ? 1 : -1;
			fromZ = 0;
		} else {
			fromX = 0;
			fromZ = dirZ > 0 ? 1 : -1;
		}
		height = waveHeight;
		delay = delayTicks;
		ticks = 0;
		front = arrivalSeconds * 10;   // dalga saniyede 10 blok gider

		String warning = "TSUNAMİ UYARISI! " + QuakeMath.direction(fromX * 1000.0, fromZ * 1000.0)
				+ " yönünden dalga gelecek, yükseğe çık!";
		for (ServerPlayer p : world.players()) {
			p.sendSystemMessage(Component.literal(warning));
		}
	}

	public static void clear() {
		while (!SLICES.isEmpty()) {
			remove(SLICES.pollFirst());
		}
		level = null;
	}

	public static void tick(MinecraftServer server) {
		if (level == null) {
			return;
		}
		if (delay > 0) {
			delay--;
			return;
		}
		push();
		if (ticks++ % 2 != 0) {
			return;
		}
		if (front >= -DISTANCE) {
			SLICES.addLast(place(front));
			front--;
		} else if (SLICES.isEmpty()) {
			level = null;
			return;
		}
		if (SLICES.size() > THICKNESS || front < -DISTANCE) {
			List<BlockPos> old = SLICES.pollFirst();
			if (old != null) {
				remove(old);
			}
		}
	}

	private static List<BlockPos> place(int distance) {
		List<BlockPos> placed = new ArrayList<>();
		for (int w = -HALF_WIDTH; w <= HALF_WIDTH; w++) {
			int x = center.getX() + fromX * distance + fromZ * w;
			int z = center.getZ() + fromZ * distance + fromX * w;
			int top = height + (int) Math.round(Math.sin(w * 0.35 + distance * 0.2));
			for (int dy = -3; dy < top; dy++) {
				BlockPos pos = new BlockPos(x, center.getY() + dy, z);
				if (DepremConfig.yikim && dy >= 0) {
					Yikim.smash(level, pos, 0.15 + height * 0.02);
				}
				if (level.getBlockState(pos).isAir()) {
					level.setBlock(pos, Blocks.WATER.defaultBlockState(), PLACE_FLAGS);
					placed.add(pos);
				}
			}
		}
		return placed;
	}

	private static void remove(List<BlockPos> slice) {
		if (level == null) {
			return;
		}
		for (BlockPos pos : slice) {
			if (level.getBlockState(pos).getBlock() == Blocks.WATER) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), REMOVE_FLAGS);
			}
		}
	}

	/** Dalganin icindeki canlilari surukler. */
	private static void push() {
		if (SLICES.isEmpty()) {
			return;
		}
		int near = front + 1;
		int far = front + SLICES.size();
		int x1 = center.getX() + (fromX != 0 ? Math.min(fromX * near, fromX * far) : -HALF_WIDTH);
		int x2 = center.getX() + (fromX != 0 ? Math.max(fromX * near, fromX * far) : HALF_WIDTH);
		int z1 = center.getZ() + (fromZ != 0 ? Math.min(fromZ * near, fromZ * far) : -HALF_WIDTH);
		int z2 = center.getZ() + (fromZ != 0 ? Math.max(fromZ * near, fromZ * far) : HALF_WIDTH);
		AABB box = new AABB(x1, center.getY() - 3, z1, x2 + 1, center.getY() + height, z2 + 1);

		float vx = -fromX * 0.14F;
		float vz = -fromZ * 0.14F;
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
			if (e instanceof ServerPlayer p) {
				ServerPlayNetworking.send(p, new TsunamiPushPayload(vx, vz));
			} else {
				e.push(vx, 0.03, vz);
			}
		}
	}
}
