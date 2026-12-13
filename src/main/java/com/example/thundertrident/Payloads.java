package com.example.thundertrident;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class Payloads {
	/** Client gửi lên server khi bấm phím skill. */
	public record Skill(int skill) implements CustomPacketPayload {
		public static final int WAVE = 0;
		public static final int ARMOR = 1;
		public static final CustomPacketPayload.Type<Skill> TYPE =
				new CustomPacketPayload.Type<>(ThunderTridentMod.id("skill"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Skill> CODEC =
				StreamCodec.composite(ByteBufCodecs.VAR_INT, Skill::skill, Skill::new);

		@Override
		public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Server báo client: sóng thần đang nâng bạn trong bao nhiêu tick. */
	public record Wave(int ticks) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<Wave> TYPE =
				new CustomPacketPayload.Type<>(ThunderTridentMod.id("wave"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Wave> CODEC =
				StreamCodec.composite(ByteBufCodecs.VAR_INT, Wave::ticks, Wave::new);

		@Override
		public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
