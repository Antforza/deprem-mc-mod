package com.depremmod;

import com.depremmod.client.PhoneModels;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.function.BiConsumer;

/**
 * Telefon. Sag tik: (istemcide) telefon ekrani. Shift + sag tik: katlanabilenler katlanir,
 * digerlerinin ekrani kapanir. Cok yapilirsa ekran kirilir.
 */
public class TelefonItem extends Item {
	/** DepremClient tarafindan ayarlanir: (model, kirik mi). */
	public static BiConsumer<PhoneModels.Model, Boolean> openScreenHook = (model, broken) -> {};

	/** Eski "Deprem Telefonu" icin null. */
	private final PhoneModels.Model model;

	public TelefonItem(Properties properties) {
		this(properties, null);
	}

	public TelefonItem(Properties properties, PhoneModels.Model model) {
		super(properties);
		this.model = model;
	}

	public PhoneModels.Model model() {
		return model;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		boolean sneaking = player.isShiftKeyDown();
		if (level.isClientSide()) {
			if (!sneaking) {
				openScreenHook.accept(model, stack.has(ModComponents.KIRIK));
			}
			return InteractionResult.SUCCESS;
		}
		if (!sneaking) {
			stack.remove(ModComponents.KATLI);
			return InteractionResult.SUCCESS;
		}
		if (stack.has(ModComponents.KIRIK)) {
			return InteractionResult.SUCCESS;
		}
		if (stack.has(ModComponents.KATLI)) {
			stack.remove(ModComponents.KATLI);
		} else {
			stack.set(ModComponents.KATLI, true);
		}
		int count = stack.getOrDefault(ModComponents.KATLAMA, 0) + 1;
		stack.set(ModComponents.KATLAMA, count);
		if (DepremConfig.telKirilma > 0 && count >= DepremConfig.telKirilma) {
			stack.set(ModComponents.KIRIK, true);
			stack.remove(ModComponents.KATLI);
			level.playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0F, 1.0F);
		} else {
			level.playSound(null, player.blockPosition(), ModSounds.NOTA, SoundSource.PLAYERS, 0.5F, 0.6F);
		}
		return InteractionResult.SUCCESS;
	}
}
