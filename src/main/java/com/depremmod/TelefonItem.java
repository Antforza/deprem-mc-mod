package com.depremmod;

import com.depremmod.client.PhoneModels;
import com.depremmod.net.PhoneActionPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Telefon. Sag tik: (istemcide) telefon ekrani. Shift + sag tik: katlanabilenler katlanir,
 * digerlerinin ekrani kapanir. Cok yapilirsa ekran kirilir.
 */
public class TelefonItem extends Item {
	/** Eski "Deprem Telefonu" icin null. */
	private final PhoneModels.Variant variant;

	public TelefonItem(Properties properties) {
		this(properties, null);
	}

	public TelefonItem(Properties properties, PhoneModels.Variant variant) {
		super(properties);
		this.variant = variant;
	}

	public PhoneModels.Variant variant() {
		return variant;
	}

	/** Bu telefonun ekranini oyuncuda acar. */
	public void open(ServerPlayer player, ItemStack stack, String action) {
		if (!stack.has(ModComponents.SERI)) {
			stack.set(ModComponents.SERI, ThreadLocalRandom.current().nextInt(1, Integer.MAX_VALUE));
		}
		String name = variant != null ? variant.id() : "iphone_18_pro_max";
		String broken = stack.has(ModComponents.KIRIK) ? "1" : "0";
		String folded = stack.has(ModComponents.KATLI) ? "1" : "0";
		String kase = "yok";
		for (int i = 0; i < ModComponents.KILIFLAR.size(); i++) {
			if (stack.has(ModComponents.KILIFLAR.get(i))) {
				kase = PhoneModels.CASES[i][0];
			}
		}
		ServerPlayNetworking.send(player, new PhoneActionPayload(action + "|" + name + "|" + broken + "|" + folded + "|" + kase,
				stack.getOrDefault(ModComponents.SERI, 0)));
	}

	/** Katlanabilen telefon mu? (Flip ve Fold katli kalir, digerleri sag tikla uyanir.) */
	private boolean folds() {
		return variant != null && (variant.model().style() == PhoneModels.Style.FLIP
				|| variant.model().style() == PhoneModels.Style.FOLD);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide() || !(player instanceof ServerPlayer owner)) {
			return InteractionResult.SUCCESS;
		}
		ItemStack stack = player.getItemInHand(hand);
		if (!player.isShiftKeyDown()) {
			if (!folds()) {
				stack.remove(ModComponents.KATLI);
			}
			open(owner, stack, "ac");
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
