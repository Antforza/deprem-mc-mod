package com.depremmod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;

/**
 * Guclu depremlerde yapilar asama asama coker:
 * once camlar patlar, sonra catlaklar olusur, sonra bloklar duser ve ustleri de gocer.
 */
public final class Yikim {
	/** Dusebilen yapi bloklari: data/deprem/tags/block/yikilabilir.json */
	private static final TagKey<Block> YIKILABILIR =
			TagKey.create(Registries.BLOCK, DepremMod.id("yikilabilir"));
	/** Kirilan bloklar (cam): data/deprem/tags/block/kirilir.json */
	private static final TagKey<Block> KIRILIR =
			TagKey.create(Registries.BLOCK, DepremMod.id("kirilir"));

	private static final double MIN_FELT = 5.5;
	private static final int RADIUS = 24;
	private static final int MAX_PER_TICK = 20;

	private static final Random RNG = new Random();
	private static final List<Job> JOBS = new ArrayList<>();
	private static int nextCrackId = -1000;

	private static final class Task {
		BlockPos pos;
		int time;
		int crack = -1;      // -1: catlak yok, hemen kirilir
		int id;
		boolean chain;       // alttaki cokunce gelen
		boolean cosmetic;    // sadece catlar, dusmez
	}

	private static final class Job {
		ServerLevel level;
		final PriorityQueue<Task> queue = new PriorityQueue<>(Comparator.comparingInt((Task t) -> t.time));
		final Set<BlockPos> planned = new HashSet<>();
		int now;
		int end;
		int budget;
	}

	private Yikim() {}

	public static void clear() {
		for (Job job : JOBS) {
			for (Task t : job.queue) {
				if (t.crack >= 0) {
					job.level.destroyBlockProgress(t.id, t.pos, -1);
				}
			}
		}
		JOBS.clear();
	}

	public static boolean isBreakable(BlockState state) {
		return (state.is(YIKILABILIR) || state.is(KIRILIR)) && !state.hasBlockEntity();
	}

	public static void add(ServerLevel level, BlockPos center, double felt, int durationTicks) {
		if (!DepremConfig.yikim || felt < MIN_FELT) {
			return;
		}
		List<BlockPos> glass = new ArrayList<>();
		List<BlockPos> solid = new ArrayList<>();
		for (BlockPos p : BlockPos.betweenClosed(center.offset(-RADIUS, -6, -RADIUS), center.offset(RADIUS, 24, RADIUS))) {
			BlockState state = level.getBlockState(p);
			if (isBreakable(state)) {
				(state.is(KIRILIR) ? glass : solid).add(p.immutable());
			}
		}

		double severity = Math.max(0.0, Math.min(1.0, (felt - MIN_FELT) / 4.0));
		Job job = new Job();
		job.level = level;
		job.end = durationTicks;
		job.budget = Math.min(900, (int) Math.ceil(solid.size() * (0.2 + 0.65 * severity)));

		// 1) Camlar once patlar
		for (BlockPos p : glass) {
			if (RNG.nextDouble() < 0.5 + 0.5 * severity) {
				schedule(job, p, time(durationTicks, 0.05, 0.35), -1);
			}
		}

		// 2) Catlak olusup cokmeye baslayan noktalar (alt katlar daha zayif)
		Collections.shuffle(solid, RNG);
		List<double[]> order = new ArrayList<>();
		for (int i = 0; i < solid.size(); i++) {
			order.add(new double[] {i, RNG.nextDouble() + 0.08 * Math.max(0, solid.get(i).getY() - center.getY())});
		}
		order.sort(Comparator.comparingDouble((double[] a) -> a[1]));

		int seeds = Math.min(250, (int) Math.ceil(solid.size() * (0.06 + 0.14 * severity)));
		for (int i = 0; i < order.size(); i++) {
			BlockPos p = solid.get((int) order.get(i)[0]);
			if (i < seeds) {
				schedule(job, p, time(durationTicks, 0.2, 0.8), 1);
			} else if (i < seeds + 150 && RNG.nextDouble() < 0.5) {
				Task t = schedule(job, p, time(durationTicks, 0.1, 0.6), 2 + RNG.nextInt(5));
				if (t != null) {
					t.cosmetic = true;
				}
			}
		}
		if (!job.queue.isEmpty()) {
			JOBS.add(job);
		}
	}

	private static int time(int duration, double from, double to) {
		return (int) (duration * (from + RNG.nextDouble() * (to - from)));
	}

	private static Task schedule(Job job, BlockPos pos, int time, int crack) {
		if (!job.planned.add(pos)) {
			return null;
		}
		Task t = new Task();
		t.pos = pos;
		t.time = time;
		t.crack = crack;
		t.id = nextCrackId--;
		job.queue.add(t);
		return t;
	}

	public static void tick(MinecraftServer server) {
		for (int i = JOBS.size() - 1; i >= 0; i--) {
			Job job = JOBS.get(i);
			job.now++;
			int done = 0;
			while (!job.queue.isEmpty() && job.queue.peek().time <= job.now && done++ < MAX_PER_TICK) {
				run(job, job.queue.poll());
			}
			if (job.queue.isEmpty() || job.now > job.end + 200) {
				JOBS.remove(i);
			}
		}
	}

	private static void run(Job job, Task t) {
		ServerLevel level = job.level;
		BlockState state = level.getBlockState(t.pos);
		if (!isBreakable(state) || Guclu.is(level, t.pos)) {
			level.destroyBlockProgress(t.id, t.pos, -1);
			return;
		}
		if (t.cosmetic) {
			level.destroyBlockProgress(t.id, t.pos, t.crack);
			BlockState cracked = cracked(state);
			if (cracked != null) {
				level.setBlock(t.pos, cracked, 2);
			}
			return;
		}
		if (state.is(KIRILIR)) {
			level.destroyBlock(t.pos, false);
			return;
		}
		if (job.budget <= 0) {
			return;
		}
		// Catlak buyusun, sonra dussun
		if (t.crack >= 0 && t.crack < 9) {
			level.destroyBlockProgress(t.id, t.pos, t.crack);
			t.crack += 3;
			t.time = job.now + 10;
			job.queue.add(t);
			return;
		}
		level.destroyBlockProgress(t.id, t.pos, -1);
		if (!collapse(level, t.pos, state, t.chain)) {
			return;
		}
		job.budget--;

		// Destegi giden ustteki blok pesinden gelir
		BlockPos above = t.pos.above();
		job.planned.remove(above);
		if (isBreakable(level.getBlockState(above))) {
			Task next = schedule(job, above, job.now + 3, -1);
			if (next != null) {
				next.chain = true;
			}
		}
		// Catlak yana da yayilir
		if (RNG.nextDouble() < 0.35) {
			BlockPos side = t.pos.relative(randomSides().get(0));
			if (isBreakable(level.getBlockState(side))) {
				schedule(job, side, job.now + 10 + RNG.nextInt(30), 2);
			}
		}
	}

	private static List<Direction> randomSides() {
		List<Direction> sides = new ArrayList<>();
		for (Direction d : Direction.Plane.HORIZONTAL) {
			sides.add(d);
		}
		Collections.shuffle(sides, RNG);
		return sides;
	}

	private static boolean collapse(ServerLevel level, BlockPos pos, BlockState state, boolean chain) {
		boolean airBelow = level.getBlockState(pos.below()).isAir();
		BlockPos out = null;
		boolean exposed = false;
		for (Direction d : randomSides()) {
			BlockPos side = pos.relative(d);
			if (level.getBlockState(side).isAir()) {
				exposed = true;
				if (level.getBlockState(side.below()).isAir()) {
					out = side;
					break;
				}
			}
		}
		// Ust katlardan gelen bloklarin bir kismi ufalanir, boylece bina alcalir
		if (chain && RNG.nextDouble() < 0.25) {
			level.destroyBlock(pos, RNG.nextDouble() < 0.35);
			return true;
		}
		BlockPos target;
		if (out != null && (!airBelow || RNG.nextDouble() < 0.5)) {
			target = out;          // yana savrulur
		} else if (airBelow) {
			target = pos;          // oldugu yerden duser
		} else if (exposed) {
			level.destroyBlock(pos, RNG.nextDouble() < 0.35);   // zemindeki duvar ezilir
			return true;
		} else {
			return false;
		}
		if (!target.equals(pos)) {
			level.removeBlock(pos, false);
		}
		FallingBlockEntity falling = FallingBlockEntity.fall(level, target, state);
		falling.setHurtsEntities(2.0F, 10);
		return true;
	}

	/** Tsunami dalgasi vurdugunda bir blogu soker. */
	static void smash(ServerLevel level, BlockPos pos, double chance) {
		BlockState state = level.getBlockState(pos);
		if (!isBreakable(state) || Guclu.is(level, pos)) {
			return;
		}
		if (state.is(KIRILIR)) {
			level.destroyBlock(pos, false);
		} else if (RNG.nextDouble() < chance) {
			collapse(level, pos, state, false);
		}
	}

	private static BlockState cracked(BlockState state) {
		Block b = state.getBlock();
		if (b == Blocks.STONE_BRICKS) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
		if (b == Blocks.DEEPSLATE_BRICKS) return Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
		if (b == Blocks.DEEPSLATE_TILES) return Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState();
		if (b == Blocks.NETHER_BRICKS) return Blocks.CRACKED_NETHER_BRICKS.defaultBlockState();
		return null;
	}
}
