package com.example.thundertrident;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class ThunderTridentClient implements ClientModInitializer {
	private int waveTicks;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(ThunderTridentMod.id("skills"));
		KeyMapping waveKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.thundertrident.wave", InputConstants.Type.KEYSYM, InputConstants.KEY_G, category));
		KeyMapping armorKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.thundertrident.armor", InputConstants.Type.KEYSYM, InputConstants.KEY_J, category));

		ClientPlayNetworking.registerGlobalReceiver(Payloads.Wave.TYPE,
				(payload, context) -> waveTicks = payload.ticks());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> waveTicks = 0);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (waveKey.consumeClick()) {
				ClientPlayNetworking.send(new Payloads.Skill(Payloads.Skill.WAVE));
			}
			while (armorKey.consumeClick()) {
				ClientPlayNetworking.send(new Payloads.Skill(Payloads.Skill.ARMOR));
			}

			LocalPlayer player = client.player;
			if (waveTicks <= 0 || player == null || client.isPaused()) {
				return;
			}
			if (!player.isAlive()) {
				waveTicks = 0;
				return;
			}
			waveTicks--;
			lift(player);
		});
	}

	/** Giữ người chơi cao 5 block so với mặt đất / mặt nước; đi ngang vẫn tự điều khiển. */
	private void lift(LocalPlayer player) {
		Vec3 from = player.position();
		BlockHitResult ground = player.level().clip(new ClipContext(from, from.add(0.0, -12.0, 0.0),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
		double vy = -0.3; // bay khỏi vực thì hạ từ từ
		if (ground.getType() != HitResult.Type.MISS) {
			double target = ground.getLocation().y + 5.0;
			vy = Math.max(-0.4, Math.min(0.5, (target - from.y) * 0.25));
		}
		Vec3 v = player.getDeltaMovement();
		player.setDeltaMovement(v.x, vy, v.z);
	}
}
