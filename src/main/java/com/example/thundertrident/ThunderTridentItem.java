package com.example.thundertrident;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ThunderTridentItem extends Item {
	private static final int THROW_COOLDOWN = 13; // bằng nhịp hồi đòn của kiếm

	public ThunderTridentItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);

		if (player instanceof ServerPlayer serverPlayer) {
			if (!Skills.throwTrident(serverPlayer, stack)) {
				return InteractionResult.FAIL; // cú phóng trước còn đang bay
			}
			stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
		}

		player.getCooldowns().addCooldown(stack, THROW_COOLDOWN);
		return InteractionResult.SUCCESS;
	}

	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		if (!(target.level() instanceof ServerLevel level)) {
			return;
		}
		if (level.getRandom().nextFloat() < 0.15F) { // 15% đòn lửa
			target.igniteForSeconds(5.0F);
		}
		if (level.getRandom().nextFloat() < 0.20F) { // 20% sét
			Skills.lightning(level, target.position());
			target.invulnerableTime = 0; // vừa bị chém nên phải bỏ khung miễn sát thương
			target.hurtServer(level, level.damageSources().lightningBolt(), 5.0F);
		}
	}
}
