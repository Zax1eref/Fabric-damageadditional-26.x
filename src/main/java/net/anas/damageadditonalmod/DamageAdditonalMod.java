package net.anas.damageadditonalmod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Map;
import java.util.WeakHashMap;

public class DamageAdditonalMod implements ModInitializer {
	private static final int COMBO_WINDOW_TICKS = 10 * 20;
	private static final int KILLS_PER_COMBO = 3;
	private final Map<ServerPlayer, KillStreak> streaks = new WeakHashMap<>();

	private record KillStreak(int kills, int lastKillTick) {}

	@Override
	public void onInitialize() {
		DamageAdditionalConfig.load();
		DamageAdditionalCommands.register();

		ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
			if (entity instanceof Mob && damageSource.getEntity() instanceof ServerPlayer player) {
				rewardKill(player);
			}
		});
	}

	private void rewardKill(ServerPlayer player) {
		AttributeInstance attack = player.getAttribute(Attributes.ATTACK_DAMAGE);
		double bonus = DamageAdditionalConfig.INSTANCE.killDamageBonus;
		if (attack == null || !Double.isFinite(bonus) || bonus <= 0) return;

		int now = player.tickCount;
		KillStreak previous = streaks.get(player);
		int kills = previous != null && Integer.toUnsignedLong(now - previous.lastKillTick()) <= COMBO_WINDOW_TICKS
				? previous.kills() + 1 : 1;
		if (kills == KILLS_PER_COMBO) {
			streaks.remove(player);
			bonus *= 2;
			player.sendOverlayMessage(Component.translatableWithFallback(
					"damageadditional.combo", "3-kill combo! +%s attack damage", bonus));
		} else {
			streaks.put(player, new KillStreak(kills, now));
		}
		attack.setBaseValue(attack.getBaseValue() + bonus);
	}
}
