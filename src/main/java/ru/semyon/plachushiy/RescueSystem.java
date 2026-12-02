package ru.semyon.plachushiy;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

public final class RescueSystem {
    private static final int RESCUE_WINDOW = 20 * 60 * 2;
    private static final int CRAWL_WINDOW = 20 * 60 * 2;
    private static final int CRAWL_DAMAGE_INTERVAL = 20 * 15;
    private static final Map<UUID, DownedState> DOWNED = new HashMap<>();

    private RescueSystem() {}

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(RescueSystem::tickWorld);
        UseEntityCallback.EVENT.register(RescueSystem::onUseEntity);
    }

    public static boolean isDowned(UUID playerId) {
        return DOWNED.containsKey(playerId);
    }

    public static void down(ServerLevel world, ServerPlayer victim) {
        if (DOWNED.containsKey(victim.getUUID())) return;

        DownedState state = new DownedState(victim.isInvulnerable());
        DOWNED.put(victim.getUUID(), state);

        victim.setHealth(1.0F);
        victim.setInvulnerable(true);
        victim.setPose(Pose.SWIMMING);
        victim.setSwimming(true);
        victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, RESCUE_WINDOW + CRAWL_WINDOW + 200, 0, false, false, true));
        victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, RESCUE_WINDOW + 200, 0, false, false, true));
        victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, RESCUE_WINDOW + 200, 255, false, false, true));
        victim.displayClientMessage(Component.literal("§8Ты упал! Экран погружается во тьму. Союзникам нужно попасть в тебя тремя взрывными зельями лечения II и затем накормить зачарованным золотым яблоком."), true);

        for (ServerPlayer teammate : world.getPlayers(p -> p != victim && p.distanceToSqr(victim) <= 64 * 64)) {
            teammate.displayClientMessage(Component.literal("§c" + victim.getName().getString() + " упал! Спасите его: 3 взрывных зелья лечения II + зачарованное золотое яблоко."), false);
        }
    }

    private static InteractionResult onUseEntity(Player player, net.minecraft.world.level.Level level,
                                                   net.minecraft.world.InteractionHand hand, Entity entity,
                                                   net.minecraft.world.phys.EntityHitResult hitResult) {
        if (level.isClientSide() || !(player instanceof ServerPlayer rescuer)
                || !(entity instanceof ServerPlayer victim)) {
            return InteractionResult.PASS;
        }

        DownedState state = DOWNED.get(victim.getUUID());
        if (state == null) return InteractionResult.PASS;

        ItemStack held = rescuer.getItemInHand(hand);
        if (!held.is(Items.ENCHANTED_GOLDEN_APPLE)) return InteractionResult.PASS;

        if (state.healingPotions < 3) {
            rescuer.displayClientMessage(Component.literal("§bСначала нужно 3 взрывных зелья лечения II: " + state.healingPotions + "/3"), true);
            return InteractionResult.FAIL;
        }

        if (!rescuer.getAbilities().instabuild) held.shrink(1);
        revive(victim, rescuer, state);
        return InteractionResult.SUCCESS;
    }

    private static void tickWorld(ServerLevel world) {
        for (ServerPlayer victim : world.getPlayers(p -> DOWNED.containsKey(p.getUUID()))) {
            DownedState state = DOWNED.get(victim.getUUID());
            if (state == null) continue;

            state.ticks++;

            if (state.phase == Phase.RESCUE) {
                // Instant Health from splash potions raises health briefly; count each distinct hit.
                if (victim.getHealth() >= 8.0F) {
                    state.healingPotions = Math.min(3, state.healingPotions + 1);
                    victim.setHealth(1.0F);
                    victim.displayClientMessage(Component.literal("§bЛечение II: " + progress(state.healingPotions) + " " + state.healingPotions + "/3"), true);
                } else if (victim.getHealth() > 1.01F) {
                    victim.setHealth(1.0F);
                    victim.displayClientMessage(Component.literal("§cНужно именно взрывное зелье лечения II!"), true);
                }

                if (state.ticks % 20 == 0) {
                    int seconds = Math.max(0, (RESCUE_WINDOW - state.ticks) / 20);
                    victim.displayClientMessage(Component.literal("§8Ожидание спасения: " + seconds + " сек. §b" + state.healingPotions + "/3"), true);
                }

                if (state.ticks >= RESCUE_WINDOW) {
                    state.phase = Phase.CRAWL;
                    state.ticks = 0;
                    victim.setInvulnerable(state.wasInvulnerable);
                    victim.removeEffect(MobEffects.BLINDNESS);
                    victim.removeEffect(MobEffects.SLOWNESS);
                    victim.setHealth(10.0F);
                    victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, CRAWL_WINDOW + 100, 2, false, false, true));
                    victim.setPose(Pose.SWIMMING);
                    victim.setSwimming(true);
                    victim.displayClientMessage(Component.literal("§4Кровь повсюду... Ползи к товарищам! Если не доберёшься за 2 минуты — погибнешь."), false);
                    for (ServerPlayer teammate : world.getPlayers(p -> p != victim && p.distanceToSqr(victim) <= 64 * 64)) {
                        teammate.displayClientMessage(Component.literal("§c" + victim.getName().getString() + " теперь ползёт. Найдите его и завершите спасение яблоком!"), false);
                    }
                }
            } else {
                state.crawlTicks++;
                if (state.crawlTicks % 10 == 0) {
                    double angle = state.crawlTicks * 0.12D;
                    double radius = 0.65D;
                    world.sendParticles(net.minecraft.core.particles.ParticleTypes.WHITE_ASH,
                            victim.getX() + Math.cos(angle) * radius, victim.getY() + 0.8D,
                            victim.getZ() + Math.sin(angle) * radius, 1, 0, 0, 0, 0);
                    world.sendParticles(net.minecraft.core.particles.ParticleTypes.DAMAGE_INDICATOR,
                            victim.getX(), victim.getY() + 0.25D, victim.getZ(), 1, 0.25, 0.05, 0.25, 0.02);
                }
                if (state.crawlTicks % CRAWL_DAMAGE_INTERVAL == 0) {
                    victim.hurtServer(world, world.damageSources().generic(), 1.0F);
                }
                if (state.crawlTicks >= CRAWL_WINDOW) {
                    victim.hurtServer(world, world.damageSources().generic(), 1000.0F);
                    DOWNED.remove(victim.getUUID());
                } else if (state.crawlTicks % 20 == 0) {
                    int seconds = Math.max(0, (CRAWL_WINDOW - state.crawlTicks) / 20);
                    victim.displayClientMessage(Component.literal("§4Кровопотеря — доберись до союзника: " + seconds + " сек."), true);
                }
            }
        }
    }

    private static String progress(int count) {
        return switch (count) {
            case 0 -> "□□□";
            case 1 -> "■□□";
            case 2 -> "■■□";
            default -> "■■■";
        };
    }

    private static void revive(ServerPlayer victim, ServerPlayer rescuer, DownedState state) {
        DOWNED.remove(victim.getUUID());
        victim.setInvulnerable(state.wasInvulnerable);
        victim.removeEffect(MobEffects.DARKNESS);
        victim.removeEffect(MobEffects.BLINDNESS);
        victim.removeEffect(MobEffects.SLOWNESS);
        victim.setSwimming(false);
        victim.setPose(Pose.STANDING);
        victim.setHealth(12.0F);
        victim.displayClientMessage(Component.literal("§bТы спасён!"), false);
        rescuer.displayClientMessage(Component.literal("§aТы спас товарища!"), false);
    }

    private enum Phase { RESCUE, CRAWL }

    private static final class DownedState {
        private final boolean wasInvulnerable;
        private int ticks;
        private int crawlTicks;
        private int healingPotions;
        private Phase phase = Phase.RESCUE;

        private DownedState(boolean wasInvulnerable) {
            this.wasInvulnerable = wasInvulnerable;
        }
    }
}
