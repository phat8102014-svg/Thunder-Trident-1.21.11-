package com.example.thundertrident.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.example.thundertrident.Skills;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
	private float thundertrident$armor(float amount) {
		if ((Object) this instanceof ServerPlayer player) {
			return Skills.reduceDamage(player, amount);
		}
		return amount;
	}
}
