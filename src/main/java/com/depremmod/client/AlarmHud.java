package com.depremmod.client;

import com.depremmod.ModItems;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;

/** Telefon envanterdeyken deprem boyunca ekranda "DEPREMMM!" ve kalan saniye. */
public final class AlarmHud {
	private static long endMillis = 0L;

	private AlarmHud() {}

	public static void start(int durationTicks) {
		endMillis = System.currentTimeMillis() + durationTicks * 50L;
	}

	public static void stop() {
		endMillis = 0L;
	}

	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		long left = endMillis - System.currentTimeMillis();
		Minecraft mc = Minecraft.getInstance();
		if (left <= 0 || mc.player == null || !hasPhone(mc.player)) {
			return;
		}
		int color = (System.currentTimeMillis() / 250L) % 2 == 0 ? 0xFFFF3333 : 0xFFFFFF55;

		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2.0F, g.guiHeight() / 4.0F);
		g.pose().scale(3.0F, 3.0F);
		g.centeredText(mc.font, "DEPREMMM!", 0, 0, color);
		g.pose().popMatrix();

		g.centeredText(mc.font, "Ada, deprem oluyor! Kalan: " + ((left + 999L) / 1000L) + " sn",
				g.guiWidth() / 2, g.guiHeight() / 4 + 32, 0xFFFFFFFF);
	}

	private static boolean hasPhone(Player player) {
		Inventory inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			if (inv.getItem(i).is(ModItems.TELEFON)) {
				return true;
			}
		}
		return false;
	}
}
