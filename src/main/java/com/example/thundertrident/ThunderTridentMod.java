package com.example.thundertrident;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public class ThunderTridentMod implements ModInitializer {
	public static final String MOD_ID = "thundertrident";
	public static Item TRIDENT;

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id("thunder_trident"));

		// Sát thương 9, tốc độ đánh bằng kiếm thường
		TRIDENT = new ThunderTridentItem(new Item.Properties()
				.sword(ToolMaterial.NETHERITE, 4.0F, -2.4F)
				.fireResistant()
				.setId(key));
		Registry.register(BuiltInRegistries.ITEM, key, TRIDENT);

		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT)
				.register(group -> group.accept(TRIDENT));

		PayloadTypeRegistry.playC2S().register(Payloads.Skill.TYPE, Payloads.Skill.CODEC);
		PayloadTypeRegistry.playS2C().register(Payloads.Wave.TYPE, Payloads.Wave.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(Payloads.Skill.TYPE, (payload, context) -> {
			if (payload.skill() == Payloads.Skill.WAVE) {
				Skills.startWave(context.player());
			} else if (payload.skill() == Payloads.Skill.ARMOR) {
				Skills.startArmor(context.player());
			}
		});

		ServerTickEvents.END_SERVER_TICK.register(Skills::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> Skills.clear(handler.player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> Skills.clearAll());
	}
}
