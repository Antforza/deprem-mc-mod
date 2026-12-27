package com.depremmod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Sag tik: 5x5x5 alandaki yapi bloklarini guclendirir. Egilerek sag tik: tek blok. */
public class GuclendiriciItem extends Item {
	public GuclendiriciItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		if (!(level instanceof ServerLevel server)) {
			return InteractionResult.SUCCESS;
		}
		Player player = context.getPlayer();
		int r = player != null && player.isShiftKeyDown() ? 0 : 2;
		BlockPos center = context.getClickedPos();
		int count = 0;
		for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
			BlockState state = server.getBlockState(p);
			if (state.isAir() || (r > 0 && !Yikim.isBreakable(state))) {
				continue;
			}
			if (Guclu.add(server, p)) {
				count++;
				server.sendParticles(ParticleTypes.HAPPY_VILLAGER,
						p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 3, 0.5, 0.5, 0.5, 0.0);
			}
		}
		if (count > 0) {
			Guclu.save(server);
			server.playSound(null, center, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6F, 1.4F);
		}
		if (player instanceof ServerPlayer sp) {
			sp.sendSystemMessage(Component.literal(count > 0
					? count + " blok güçlendirildi."
					: "Burada güçlendirilecek yeni blok yok."));
		}
		return InteractionResult.SUCCESS;
	}
}
