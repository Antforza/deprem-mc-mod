package com.depremmod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Guclu depremlerde oyuncunun cevresindeki yapilar yavas yavas yikilir. */
public final class Yikim {
	/** Dusebilen yapi bloklari: data/deprem/tags/block/yikilabilir.json */
	private static final TagKey<Block> YIKILABILIR =
			TagKey.create(Registries.BLOCK, DepremMod.id("yikilabilir"));
	/** Kirilan bloklar (cam): data/deprem/tags/block/kirilir.json */
	private static final TagKey<Block> KIRILIR =
			TagKey.create(Registries.BLOCK, DepremMod.id("kirilir"));

	private static final double MIN_FELT = 6.0;
	private static final int RADIUS = 24;
	private static final int STEEL_RADIUS = 4;
	private static final int MAX_PER_QUAKE = 600;
	private static final int MAX_PER_TICK = 12;

	private static final Random RNG = new Random();
	private static final List<Job> JOBS = new ArrayList<>();

	private static final class Job {
		ServerLevel level;
		ArrayDeque<BlockPos> queue;
		int delay;
		int ticksLeft;
		int remaining;
		double perTick;
		double budget;
	}

	private Yikim() {}

	public static void clear() {
		JOBS.clear();
	}

	public static void add(ServerLevel level, BlockPos center, double felt, int durationTicks) {
		if (!DepremConfig.yikim || felt < MIN_FELT) {
			return;
		}
		List<BlockPos> found = new ArrayList<>();
		for (BlockPos p : BlockPos.betweenClosed(center.offset(-RADIUS, -6, -RADIUS), center.offset(RADIUS, 24, RADIUS))) {
			if (isBreakable(level.getBlockState(p))) {
				found.add(p.immutable());
			}
		}
		if (found.isEmpty()) {
			return;
		}
		Collections.shuffle(found, RNG);

		double severity = Math.min(1.0, (felt - MIN_FELT) / 3.5);

		Job job = new Job();
		job.level = level;
		job.queue = new ArrayDeque<>(found);
		job.delay = durationTicks / 10;
		job.ticksLeft = durationTicks;
		job.remaining = Math.min(MAX_PER_QUAKE, (int) Math.ceil(found.size() * (0.2 + 0.6 * severity)));
		job.perTick = Math.min(MAX_PER_TICK, job.remaining / Math.max(1.0, durationTicks * 0.6));
		JOBS.add(job);
	}

	public static void tick(MinecraftServer server) {
		Iterator<Job> it = JOBS.iterator();
		while (it.hasNext()) {
			Job job = it.next();
			if (job.delay > 0) {
				job.delay--;
				continue;
			}
			job.budget = Math.min(MAX_PER_TICK, job.budget + job.perTick);
			int attempts = 0;
			while (job.budget >= 1.0 && job.remaining > 0 && !job.queue.isEmpty() && attempts++ < 60) {
				BlockPos pos = job.queue.poll();
				if (tryBreak(job.level, pos)) {
					job.budget -= 1.0;
					job.remaining--;
					// Destegi giden ustteki blok da pesinden dussun
					if (isBreakable(job.level.getBlockState(pos.above())) && RNG.nextDouble() < 0.6) {
						job.queue.addFirst(pos.above());
					}
				}
			}
			job.ticksLeft--;
			if (job.ticksLeft <= 0 || job.remaining <= 0 || job.queue.isEmpty()) {
				it.remove();
			}
		}
	}

	private static boolean isBreakable(BlockState state) {
		return (state.is(YIKILABILIR) || state.is(KIRILIR)) && !state.hasBlockEntity();
	}

	private static boolean isProtected(ServerLevel level, BlockPos pos) {
		for (BlockPos p : BlockPos.betweenClosed(
				pos.offset(-STEEL_RADIUS, -STEEL_RADIUS, -STEEL_RADIUS),
				pos.offset(STEEL_RADIUS, STEEL_RADIUS, STEEL_RADIUS))) {
			if (level.getBlockState(p).getBlock() == ModBlocks.CELIK_BLOK) {
				return true;
			}
		}
		return false;
	}

	private static boolean tryBreak(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!isBreakable(state)) {
			return false;
		}
		if (state.is(KIRILIR)) {
			if (isProtected(level, pos)) {
				return false;
			}
			level.destroyBlock(pos, false);
			return true;
		}

		// Alti bossa oldugu yerden, degilse duvardan disari firlayip duser
		BlockPos target = null;
		if (level.getBlockState(pos.below()).isAir()) {
			target = pos;
		} else {
			List<Direction> sides = new ArrayList<>();
			for (Direction d : Direction.Plane.HORIZONTAL) {
				sides.add(d);
			}
			Collections.shuffle(sides, RNG);
			for (Direction d : sides) {
				BlockPos side = pos.relative(d);
				if (level.getBlockState(side).isAir() && level.getBlockState(side.below()).isAir()) {
					target = side;
					break;
				}
			}
		}
		if (target == null || isProtected(level, pos)) {
			return false;
		}
		if (!target.equals(pos)) {
			level.removeBlock(pos, false);
		}
		FallingBlockEntity falling = FallingBlockEntity.fall(level, target, state);
		falling.setHurtsEntities(1.0F, 6);
		return true;
	}
}
