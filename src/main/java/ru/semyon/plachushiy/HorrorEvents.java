package ru.semyon.plachushiy;

import java.util.Map;
import java.util.UUID;

import net.minecraft.resources.ResourceKey;
import java.util.concurrent.ConcurrentHashMap;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * Server-authoritative gameplay loop for the summoning ritual and the
 * caught/rescue sequence. The named zombie is an interim visual/AI host;
 * a dedicated Semen entity and renderer can replace it without changing
 * the gameplay state machine.
 */
public final class HorrorEvents {
    private static final String SEMEN_TAG = PlachushiySemyon.MOD_ID + ".semen";
    private static final int RESCUE_TIMEOUT_TICKS = 2 * 60 * 20;
    private static final Map<UUID, DownedState> DOWNED = new ConcurrentHashMap<>();

    private HorrorEvents() {}

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(HorrorEvents::tickWorld);
    }

    private static void tickWorld(ServerLevel world) {
        if (world.getGameTime() % 20 == 0) {
            checkRituals(world);
        }
        tickSemen(world);
        tickDownedPlayers(world);
    }

    private static void checkRituals(ServerLevel world) {
        for (ServerPlayer player : world.getPlayers(p -> true)) {
            BlockPos origin = player.blockPosition();
            for (int x = -8; x <= 8; x++) {
                for (int z = -8; z <= 8; z++) {
                    for (int y = -2; y <= 2; y++) {
                        BlockPos center = origin.offset(x, y, z);
                        if (isRitual(world, center) && isNight(world)) {
                            summon(world, center, player);
                            return;
                        }
                    }
                }
            }
        }
    }

    /*
     * Base pattern: netherrack corners, netherite-block sides, diamond
     * block in the middle, a second diamond block above it, fire on top.
     */
    private static boolean isRitual(ServerLevel world, BlockPos center) {
        if (!world.getBlockState(center).is(Blocks.DIAMOND_BLOCK)
                || !world.getBlockState(center.above()).is(Blocks.DIAMOND_BLOCK)
                || !world.getBlockState(center.above(2)).is(Blocks.FIRE)) {
            return false;
        }

        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (x == 0 && z == 0) continue;
                BlockPos p = center.offset(x, 0, z);
                boolean corner = Math.abs(x) == 1 && Math.abs(z) == 1;
                if (corner && !world.getBlockState(p).is(Blocks.NETHERRACK)) return false;
                if (!corner && !world.getBlockState(p).is(Blocks.NETHERITE_BLOCK)) return false;
            }
        }
        return true;
    }

    private static void summon(ServerLevel world, BlockPos center, ServerPlayer summoner) {
        // Replace the ordinary flame with a brief green soul-flame visual.
        world.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME,
                center.getX() + 0.5, center.getY() + 2.1, center.getZ() + 0.5,
                45, 0.25, 0.15, 0.25, 0.015);

        BlockPos spawnPos = center.offset(4, 1, 0);
        Zombie semen = EntityType.ZOMBIE.spawn(world, spawnPos, EntitySpawnReason.TRIGGERED);
        if (semen == null) return;

        semen.addTag(SEMEN_TAG);
        semen.setCustomName(Component.literal("Плачущий Семён"));
        semen.setCustomNameVisible(true);
        semen.setPersistenceRequired();
        semen.setCanPickUpLoot(false);
        if (semen.getAttribute(Attributes.MOVEMENT_SPEED) != null) {
            semen.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.34);
        }
        semen.setTarget(summoner);

        // The pit's darkness and the invisible Secret Angel's escape gift.
        summoner.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 20 * 60 * 10, 3, false, true, true));
        summoner.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 60 * 10, 2, false, true, true));
        summoner.displayClientMessage(Component.literal("§8Яма ответила на зов... БЕГИ!"), true);
        PlachushiySemyon.LOGGER.info("Ритуал Плачущего Семёна активирован в {}", center);
    }

    private static void tickSemen(ServerLevel world) {
        for (Zombie semen : world.getEntitiesOfClass(Zombie.class,
                new AABB(-3.0E7, world.getMinY(), -3.0E7, 3.0E7, world.getMaxY(), 3.0E7),
                z -> z.getTags().contains(SEMEN_TAG))) {
            if (!isNight(world)) {
                semen.discard();
                BlockPos fire = semen.blockPosition();
                // The ritual flame is extinguished at dawn if it still exists.
                for (int dx = -8; dx <= 8; dx++) {
                    for (int dz = -8; dz <= 8; dz++) {
                        BlockPos p = fire.offset(dx, 0, dz);
                        if (world.getBlockState(p).is(Blocks.FIRE)) {
                            world.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
                continue;
            }

            ServerPlayer target = world.getNearestPlayer(semen, 48.0);
            if (target != null && !DOWNED.containsKey(target.getUUID())) {
                semen.setTarget(target);
                if (semen.distanceToSqr(target) < 2.25) {
                    downPlayer(world, target);
                    semen.discard();
                }
            }
        }
    }

    private static void downPlayer(ServerLevel world, ServerPlayer player) {
        DOWNED.put(player.getUUID(), new DownedState());
        player.setHealth(1.0F);
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, RESCUE_TIMEOUT_TICKS + 200, 0, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, RESCUE_TIMEOUT_TICKS + 200, 255, false, false, true));
        player.displayClientMessage(Component.literal("§8Тебя настиг Семён. Не отключайся..."), true);
        for (ServerPlayer other : world.getPlayers(p -> p != player && p.distanceToSqr(player) < 48 * 48)) {
            other.displayClientMessage(Component.literal("§cИгрок упал! Его ещё можно спасти."), true);
        }
    }

    private static void tickDownedPlayers(ServerLevel world) {
        for (ServerPlayer victim : world.getPlayers(p -> DOWNED.containsKey(p.getUUID()))) {
            DownedState state = DOWNED.get(victim.getUUID());
            if (state == null) continue;
            state.ticks++;

            // Splash healing potions cause an instant-health pulse. Count each
            // pulse, then return the victim to the downed one-heart state.
            if (victim.getHealth() > 1.01F) {
                state.healingPotions = Math.min(3, state.healingPotions + 1);
                victim.setHealth(1.0F);
                victim.displayClientMessage(Component.literal("§bЛечение: " + state.healingPotions + "/3"), true);
            }

            if (state.healingPotions >= 3) {
                ServerPlayer rescuer = world.getPlayers(p -> p != victim
                        && p.distanceToSqr(victim) <= 16.0
                        && p.isCrouching()
                        && p.getMainHandItem().is(Items.ENCHANTED_GOLDEN_APPLE)).stream().findFirst().orElse(null);
                if (rescuer != null) {
                    ItemStack apple = rescuer.getMainHandItem();
                    if (!rescuer.getAbilities().instabuild) apple.shrink(1);
                    revive(victim, rescuer);
                    continue;
                }
            }

            if (state.ticks == RESCUE_TIMEOUT_TICKS) {
                victim.removeEffect(MobEffects.BLINDNESS);
                victim.removeEffect(MobEffects.SLOWNESS);
                victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20 * 60 * 5, 3, false, false, true));
                victim.displayClientMessage(Component.literal("§4Ты не дождался помощи. Ползи к товарищу!"), true);
                for (ServerPlayer other : world.getPlayers(p -> p != victim && p.distanceToSqr(victim) < 64 * 64)) {
                    other.displayClientMessage(Component.literal("§cСлишком поздно! Семён оставил его ползти..."), true);
                }
            }

            if (state.ticks > RESCUE_TIMEOUT_TICKS && state.ticks % 100 == 0) {
                victim.hurtServer(world, world.damageSources().generic(), 1.0F);
            }
        }
    }

    private static void revive(ServerPlayer victim, ServerPlayer rescuer) {
        DOWNED.remove(victim.getUUID());
        victim.removeEffect(MobEffects.BLINDNESS);
        victim.removeEffect(MobEffects.SLOWNESS);
        victim.setHealth(Math.max(8.0F, victim.getHealth()));
        victim.displayClientMessage(Component.literal("§bТы спасён!"), true);
        rescuer.displayClientMessage(Component.literal("§aТы вытащил товарища из ямы."), true);
    }

    private static boolean isNight(ServerLevel world) {
        long time = Math.floorMod(world.getDayTime(), 24000L);
        return time >= 13000L && time < 23000L;
    }

    private static final class DownedState {
        private int ticks;
        private int healingPotions;
    }
}
