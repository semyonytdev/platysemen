package ru.semyon.plachushiy;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;

public final class HorrorEvents {
    private static final int SECRET_ANGEL_SPEED_TICKS = 20 * 60 * 10;
    private static final Map<UUID, ActiveRitual> ACTIVE_RITUALS = new HashMap<>();

    private HorrorEvents() {}

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(HorrorEvents::tickWorld);
    }

    private static void tickWorld(ServerLevel world) {
        cleanupFinishedSummons(world);
        if (!isNight(world)) return;

        // Keep the creature focused on the closest player in hunting range.
        for (Map.Entry<UUID, ActiveRitual> entry : ACTIVE_RITUALS.entrySet()) {
            if (!entry.getValue().dimension().equals(world.dimension())) continue;
            Entity entity = world.getEntity(entry.getKey());
            if (entity instanceof SemenEntity semen && semen.isAlive()) {
                keepRitualFireAlive(world, entry.getValue().center());
                Player nearest = world.getNearestPlayer(semen, 48.0D);
                if (nearest instanceof ServerPlayer target) {
                    semen.setTarget(target);
                    if (semen.distanceToSqr(target) <= 4.0D) {
                        RescueSystem.down(world, target);
                        semen.discard();
                    }
                }
            }
        }

        if (world.getGameTime() % 20 == 0) {
            checkRituals(world);
        }
    }

    private static void cleanupFinishedSummons(ServerLevel world) {
        Iterator<Map.Entry<UUID, ActiveRitual>> iterator = ACTIVE_RITUALS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, ActiveRitual> entry = iterator.next();
            ActiveRitual ritual = entry.getValue();
            if (!ritual.dimension().equals(world.dimension())) continue;

            Entity entity = world.getEntity(entry.getKey());
            if (!isNight(world) || entity == null || !entity.isAlive()) {
                if (entity instanceof SemenEntity semen && !isNight(world)) {
                    semen.discard();
                }
                extinguishFire(world, ritual.center());
                iterator.remove();
            }
        }
    }

    private static void checkRituals(ServerLevel world) {
        for (ServerPlayer player : world.getPlayers(p -> true)) {
            BlockPos origin = player.blockPosition();
            for (int x = -8; x <= 8; x++) {
                for (int z = -8; z <= 8; z++) {
                    for (int y = -2; y <= 2; y++) {
                        BlockPos center = origin.offset(x, y, z);
                        if (!isRitual(world, center) || isAlreadyActive(world, center)) continue;
                        summon(world, center, player);
                        return;
                    }
                }
            }
        }
    }

    private static boolean isAlreadyActive(ServerLevel world, BlockPos center) {
        return ACTIVE_RITUALS.values().stream().anyMatch(r ->
                r.dimension().equals(world.dimension()) && r.center().equals(center));
    }

    /*
     * 3x3 altar: netherrack corners, netherite side blocks,
     * two stacked diamond blocks in the middle, and fire above.
     */
    private static boolean isRitual(ServerLevel world, BlockPos center) {
        if (!hasAltarBase(world, center)) return false;

        BlockPos flame = center.above(2);
        var fireState = world.getBlockState(flame);
        if (!fireState.is(Blocks.FIRE) && !fireState.is(Blocks.SOUL_FIRE)) return false;

        // Reset fire's age while the ritual is being checked so an otherwise valid altar
        // does not lose its ignition before the next night-time scan.
        if (fireState.hasProperty(FireBlock.AGE) && fireState.getValue(FireBlock.AGE) > 0) {
            world.setBlock(flame, fireState.setValue(FireBlock.AGE, 0), 3);
        }
        return true;
    }

    private static boolean hasAltarBase(ServerLevel world, BlockPos center) {
        if (!world.getBlockState(center).is(Blocks.DIAMOND_BLOCK)
                || !world.getBlockState(center.above()).is(Blocks.DIAMOND_BLOCK)) {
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

    private static void keepRitualFireAlive(ServerLevel world, BlockPos center) {
        BlockPos flame = center.above(2);
        var fireState = world.getBlockState(flame);
        if (fireState.hasProperty(FireBlock.AGE) && fireState.getValue(FireBlock.AGE) > 0) {
            world.setBlock(flame, fireState.setValue(FireBlock.AGE, 0), 3);
        }
    }

    private static void summon(ServerLevel world, BlockPos center, ServerPlayer summoner) {
        BlockPos spawnPos = center.offset(4, 1, 0);
        SemenEntity semen = ModEntityTypes.SEMEN.spawn(world, spawnPos, EntitySpawnReason.TRIGGERED);
        if (semen == null) return;

        semen.setRitualCenter(center);
        semen.setCustomName(Component.literal("Плачущий Семён"));
        semen.setCustomNameVisible(false);
        semen.setPersistenceRequired();
        semen.setTarget(summoner);
        ACTIVE_RITUALS.put(semen.getUUID(), new ActiveRitual(world.dimension(), center.immutable()));

        world.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                center.getX() + 0.5, center.getY() + 2.1, center.getZ() + 0.5,
                55, 0.32, 0.2, 0.32, 0.02);
        world.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                center.getX() + 0.5, center.getY() + 2.0, center.getZ() + 0.5,
                35, 0.22, 0.12, 0.22, 0.01);

        summoner.addEffect(new MobEffectInstance(MobEffects.DARKNESS, Integer.MAX_VALUE, 3, false, true, true));
        summoner.addEffect(new MobEffectInstance(MobEffects.SPEED, SECRET_ANGEL_SPEED_TICKS, 2, false, true, true));
        world.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                summoner.getX(), summoner.getY() + 1.0, summoner.getZ(),
                24, 0.65, 0.8, 0.65, 0.08);
        summoner.displayClientMessage(Component.literal("§8Яма ответила на зов... Секретный Ангел дал т��бе шанс бежать!"), true);
        PlachushiySemyon.LOGGER.info("Плачущий Семён призван у ритуала {}", center);
    }

    static boolean isNight(ServerLevel world) {
        long time = Math.floorMod(world.getDayTime(), 24000L);
        return time >= 13000L && time < 23000L;
    }

    static void extinguishFire(ServerLevel world, BlockPos center) {
        if (center == null || center.equals(BlockPos.ZERO)) return;
        BlockPos flame = center.above(2);
        if (world.getBlockState(flame).is(Blocks.FIRE) || world.getBlockState(flame).is(Blocks.SOUL_FIRE)) {
            world.setBlock(flame, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    private record ActiveRitual(ResourceKey<Level> dimension, BlockPos center) {}
}
