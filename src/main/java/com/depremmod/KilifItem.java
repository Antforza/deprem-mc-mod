package com.depremmod;

import com.depremmod.client.PhoneModels;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Telefon kilifi. Bir elde kilif, diger elde telefon: sag tik takar, shift + sag tik cikarir.
 */
public class KilifItem extends Item {
	private final String model;
	private final int style;

	public KilifItem(Properties properties, String model, int style) {
		super(properties);
		this.model = model;
		this.style = style;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide() || !(player instanceof ServerPlayer owner)) {
			return InteractionResult.SUCCESS;
		}
		InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
		ItemStack phone = player.getItemInHand(other);
		if (!(phone.getItem() instanceof TelefonItem item) || item.variant() == null) {
			owner.sendSystemMessage(Component.literal("Diğer eline telefonu al (F tuşu)."));
			return InteractionResult.SUCCESS;
		}
		if (!item.variant().model().name().equals(model)) {
			owner.sendSystemMessage(Component.literal("Bu kılıf " + model + " için."));
			return InteractionResult.SUCCESS;
		}
		// Takili kilifi cikarip envantere geri ver
		for (int i = 0; i < PhoneModels.CASES.length; i++) {
			if (phone.has(ModComponents.KILIFLAR.get(i))) {
				phone.remove(ModComponents.KILIFLAR.get(i));
				Item old = ModItems.CASE_ITEMS.get(model + "|" + i);
				if (old != null && !player.getAbilities().instabuild) {
					player.getInventory().add(new ItemStack(old));
				}
			}
		}
		if (!player.isShiftKeyDown()) {
			phone.set(ModComponents.KILIFLAR.get(style), true);
			if (!player.getAbilities().instabuild) {
				player.getItemInHand(hand).shrink(1);
			}
		}
		return InteractionResult.SUCCESS;
	}
}
