package com.example.thundertrident;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/** Toàn bộ logic chiêu thức, chạy trên server. */
public final class Skills {
	private static final int WAVE_TICKS = 15 * 20;
	private static final int ARMOR_HITS = 15;
	private static final DustParticleOptions WATER = new DustParticleOptions(0x1E78D7, 2.5F);

	private static final Map<UUID, Flight> FLIGHTS = new HashMap<>();
	private static final Map<UUID, Integer> WAVES = new HashMap<>();
	private static final Map<UUID, Armor> ARMORS = new HashMap<>();

	private static final class Flight {
		ServerLevel level;
		Display.ItemDisplay display;
		Vec3 pos;
		Vec3 velocity;
		int age;
	}

	private static final class Armor {
		int hits = ARMOR_HITS;
		int age;
		final List<Display.ItemDisplay> tridents = new ArrayList<>();
	}

	// ---------- Chuột phải: phóng đinh ba ----------

	public static boolean throwTrident(ServerPlayer player, ItemStack stack) {
		if (FLIGHTS.containsKey(player.getUUID())) {
			return false;
		}
		Flight f = new Flight();
		f.level = (ServerLevel) player.level();
		f.pos = player.getEyePosition().add(player.getLookAngle());
		f.velocity = player.getLookAngle().scale(1.4);
		f.display = spawnDisplay(f.level, f.pos, stack.copy());
		aim(f.display, f.velocity);
		FLIGHTS.put(player.getUUID(), f);
		return true;
	}

	/** Trả về true khi cú phóng kết thúc. */
	private static boolean tickFlight(ServerPlayer owner, Flight f) {
		Vec3 next = f.pos.add(f.velocity);
		BlockHitResult block = f.level.clip(new ClipContext(f.pos, next,
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
		Vec3 end = block.getType() == HitResult.Type.MISS ? next : block.getLocation();

		// Trúng sinh vật trên đường bay
		for (LivingEntity target : f.level.getEntitiesOfClass(LivingEntity.class,
				new AABB(f.pos, end).inflate(0.8), e -> e != owner && e.isAlive())) {
			if (target.getBoundingBox().inflate(0.5).clip(f.pos, end).isPresent()) {
				target.hurtServer(f.level, f.level.damageSources().trident(f.display, owner), 9.0F);
				land(owner, f, target.position());
				return true;
			}
		}

		tsunami(owner, f, end);

		if (block.getType() != HitResult.Type.MISS || ++f.age >= 60) {
			land(owner, f, end);
			return true;
		}

		f.pos = next;
		f.display.setPos(next);
		aim(f.display, f.velocity);
		f.velocity = f.velocity.add(0.0, -0.03, 0.0);
		return false;
	}

	/** Bức tường sóng đi theo đinh ba và cuốn sinh vật (không đặt block nước). */
	private static void tsunami(ServerPlayer owner, Flight f, Vec3 center) {
		Vec3 side = new Vec3(-f.velocity.z, 0.0, f.velocity.x).normalize();
		for (double w = -4.0; w <= 4.0; w += 0.8) {
			Vec3 p = center.add(side.scale(w));
			double height = 3.0 - Math.abs(w) * 0.4;
			for (double h = -1.0; h <= height; h += 0.7) {
				f.level.sendParticles(WATER, p.x, p.y + h, p.z, 1, 0.2, 0.2, 0.2, 0.0);
			}
			f.level.sendParticles(ParticleTypes.SPLASH, p.x, p.y + height, p.z, 6, 0.3, 0.2, 0.3, 0.1);
		}
		for (LivingEntity target : f.level.getEntitiesOfClass(LivingEntity.class,
				new AABB(center, center).inflate(4.0, 3.0, 4.0), e -> e != owner && e.isAlive())) {
			Vec3 push = f.velocity.normalize().scale(0.6);
			target.setDeltaMovement(push.x, 0.35, push.z);
			target.hurtMarked = true;
		}
		if (f.age % 6 == 0) {
			splashSound(f.level, center);
		}
	}

	private static void land(ServerPlayer owner, Flight f, Vec3 at) {
		f.display.discard();
		for (int i = 0; i < 5; i++) {
			double angle = Math.PI * 2 * i / 5;
			lightning(f.level, at.add(Math.cos(angle) * 2.5, 0.0, Math.sin(angle) * 2.5));
		}
		// Sát thương sét tính riêng để không đánh trúng chủ nhân
		for (LivingEntity target : f.level.getEntitiesOfClass(LivingEntity.class,
				new AABB(at, at).inflate(4.0), e -> e != owner && e.isAlive())) {
			target.invulnerableTime = 0;
			target.hurtServer(f.level, f.level.damageSources().lightningBolt(), 8.0F);
		}
	}

	/** Tia sét chỉ có hình và tiếng: không gây cháy, không làm chủ nhân bị thương. */
	public static void lightning(ServerLevel level, Vec3 at) {
		LightningBolt bolt = new LightningBolt(EntityType.LIGHTNING_BOLT, level);
		bolt.setPos(at);
		bolt.setVisualOnly(true);
		level.addFreshEntity(bolt);
	}

	// ---------- Phím G: cưỡi sóng ----------

	public static void startWave(ServerPlayer player) {
		if (WAVES.containsKey(player.getUUID())) {
			return;
		}
		if (!player.getMainHandItem().is(ThunderTridentMod.TRIDENT)
				&& !player.getOffhandItem().is(ThunderTridentMod.TRIDENT)) {
			message(player, "Cần cầm Đinh Ba Sấm Sét");
			return;
		}
		WAVES.put(player.getUUID(), WAVE_TICKS);
		ServerPlayNetworking.send(player, new Payloads.Wave(WAVE_TICKS));
		splashSound((ServerLevel) player.level(), player.position());
	}

	private static void tickWave(ServerPlayer player, int left) {
		ServerLevel level = (ServerLevel) player.level();
		player.resetFallDistance();
		Vec3 p = player.position();
		for (double h = 0.0; h <= 5.0; h += 0.6) {
			double radius = 2.0 - h * 0.25;
			for (int i = 0; i < 6; i++) {
				double angle = Math.PI * 2 * i / 6 + left * 0.25 + h;
				level.sendParticles(WATER, p.x + Math.cos(angle) * radius, p.y - h,
						p.z + Math.sin(angle) * radius, 1, 0.1, 0.1, 0.1, 0.0);
			}
		}
		level.sendParticles(ParticleTypes.SPLASH, p.x, p.y, p.z, 20, 1.0, 0.1, 1.0, 0.1);
		if (left % 20 == 0) {
			splashSound(level, p);
		}
		if (left == 1) {
			player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80));
		}
	}

	// ---------- Phím J: giáp đinh ba ----------

	public static void startArmor(ServerPlayer player) {
		if (ARMORS.containsKey(player.getUUID())) {
			return;
		}
		if (!player.getMainHandItem().is(Items.TRIDENT)
				&& !player.getMainHandItem().is(ThunderTridentMod.TRIDENT)) {
			message(player, "Cần cầm đinh ba");
			return;
		}
		Armor armor = new Armor();
		for (int i = 0; i < 4; i++) {
			armor.tridents.add(spawnDisplay((ServerLevel) player.level(), player.position(),
					new ItemStack(Items.TRIDENT)));
		}
		ARMORS.put(player.getUUID(), armor);
		message(player, "Giáp đinh ba: còn " + ARMOR_HITS + " đòn");
	}

	/** Gọi từ mixin mỗi khi người chơi sắp nhận sát thương. */
	public static float reduceDamage(ServerPlayer player, float amount) {
		Armor armor = ARMORS.get(player.getUUID());
		// invulnerableTime > 10: đang trong khung miễn sát thương, không tính là một đòn
		if (armor == null || amount <= 0.0F || player.invulnerableTime > 10
				|| player.getAbilities().invulnerable) {
			return amount;
		}
		armor.hits--;
		message(player, "Giáp đinh ba: còn " + armor.hits + " đòn");
		if (armor.hits <= 0) {
			removeArmor(player.getUUID());
		}
		return amount * 0.5F;
	}

	private static void tickArmor(ServerPlayer player, Armor armor) {
		armor.age++;
		for (int i = 0; i < armor.tridents.size(); i++) {
			Display.ItemDisplay d = armor.tridents.get(i);
			// Đổi chiều không gian hoặc bị xóa thì tạo lại
			if (d.isRemoved() || d.level() != player.level()) {
				d.discard();
				d = spawnDisplay((ServerLevel) player.level(), player.position(), new ItemStack(Items.TRIDENT));
				armor.tridents.set(i, d);
			}
			double angle = armor.age * 0.15 + Math.PI / 2 * i;
			d.setPos(player.position().add(Math.cos(angle) * 1.3, 0.9, Math.sin(angle) * 1.3));
			d.setYRot((float) Math.toDegrees(angle));
		}
	}

	// ---------- Chung ----------

	public static void tick(MinecraftServer server) {
		FLIGHTS.entrySet().removeIf(entry -> {
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			Flight f = entry.getValue();
			if (player == null || !player.isAlive() || player.level() != f.level) {
				f.display.discard();
				return true;
			}
			return tickFlight(player, f);
		});

		WAVES.entrySet().removeIf(entry -> {
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			int left = entry.getValue();
			if (player == null || !player.isAlive()) {
				return true;
			}
			tickWave(player, left);
			entry.setValue(left - 1);
			return left <= 1;
		});

		for (UUID uuid : List.copyOf(ARMORS.keySet())) {
			ServerPlayer player = server.getPlayerList().getPlayer(uuid);
			if (player == null || !player.isAlive()) {
				removeArmor(uuid);
			} else {
				tickArmor(player, ARMORS.get(uuid));
			}
		}
	}

	public static void clear(UUID uuid) {
		Flight f = FLIGHTS.remove(uuid);
		if (f != null) {
			f.display.discard();
		}
		WAVES.remove(uuid);
		removeArmor(uuid);
	}

	public static void clearAll() {
		List<UUID> ids = new ArrayList<>(FLIGHTS.keySet());
		ids.addAll(WAVES.keySet());
		ids.addAll(ARMORS.keySet());
		ids.forEach(Skills::clear);
	}

	private static void removeArmor(UUID uuid) {
		Armor armor = ARMORS.remove(uuid);
		if (armor != null) {
			armor.tridents.forEach(Display.ItemDisplay::discard);
		}
	}

	private static Display.ItemDisplay spawnDisplay(ServerLevel level, Vec3 at, ItemStack stack) {
		Display.ItemDisplay display = new Display.ItemDisplay(EntityType.ITEM_DISPLAY, level);
		display.getSlot(0).set(stack);
		display.setPos(at);
		level.addFreshEntity(display);
		return display;
	}

	/** Xoay model (mũi hướng lên) cho mũi chĩa theo hướng bay. */
	private static void aim(Display.ItemDisplay display, Vec3 v) {
		display.setYRot((float) Math.toDegrees(Math.atan2(-v.x, v.z)));
		display.setXRot(90.0F - (float) Math.toDegrees(Math.atan2(v.y, v.horizontalDistance())));
	}

	private static void splashSound(ServerLevel level, Vec3 p) {
		level.playSound(null, p.x, p.y, p.z, SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 1.0F, 0.8F);
	}

	private static void message(ServerPlayer player, String text) {
		player.displayClientMessage(Component.literal(text), true);
	}
}
