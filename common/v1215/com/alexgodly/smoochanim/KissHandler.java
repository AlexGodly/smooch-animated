package com.alexgodly.smoochanim;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class KissHandler {
    private static final int HOLD_HEART_INTERVAL = 5;

    private static final Set<UUID> wasCrouching = new HashSet<>();
    private static final Map<UUID, Integer> heartTimer = new HashMap<>();
    private static final Map<UUID, Long> cooldownUntil = new HashMap<>();
    private static final Map<UUID, UUID> lastPartner = new HashMap<>();
    private static final Map<UUID, Long> pairCooldownUntil = new HashMap<>();
    private static final Map<UUID, Integer> lastStyle = new HashMap<>();
    private static final Map<UUID, Long> blowCooldownUntil = new HashMap<>();
    /** Who each player last kissed, and when (game time). */
    /** Set by /kiss <player> <style> <version> for the kiss it starts; -1 = random version. */
    static int forcedVariant = -1;
    private static final Map<UUID, UUID> lastKissed = new HashMap<>();
    private static final Map<UUID, Long> lastKissAt = new HashMap<>();
    /** Kiss each player picked as favorite, and whether crouch-kissing should use it (sent by their client). */
    private static final Map<UUID, Integer> favorite = new HashMap<>();
    private static final Map<UUID, Boolean> crouchUsesFavorite = new HashMap<>();
    private static final java.util.Random RANDOM = new java.util.Random();

    private KissHandler() {}

    public static void tick(MinecraftServer server) {
        SmoochConfig cfg = SmoochConfig.get();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID id = player.getUUID();
            boolean crouching = player.isShiftKeyDown() && !player.isSpectator();
            boolean started = crouching && !wasCrouching.contains(id);
            if (crouching) wasCrouching.add(id); else wasCrouching.remove(id);

            int timer = heartTimer.getOrDefault(id, 0);
            if (timer > 0) heartTimer.put(id, timer - 1);

            if (!crouching || !cfg.kissByCrouching) continue;
            ServerPlayer target = findTarget(player, cfg.reach);
            if (target == null) continue;

            if (started) {
                int style = Boolean.TRUE.equals(crouchUsesFavorite.get(id)) ? favorite.getOrDefault(id, -1) : -1;
                kiss(player, target, cfg, style);
            } else if (timer <= 0) {
                if (cfg.heartsWhileHolding) hearts(player, target);
                // keep the animation going while they stay crouched
                Smooch.ANIMATE.send(player, player.getId(), target.getId(), lastStyle.getOrDefault(id, Kisses.SWEET), cfg.animationTicks());
                heartTimer.put(id, HOLD_HEART_INTERVAL);
            }
        }
    }

    public static void onKeybind(ServerPlayer player) {
        onKeybind(player, -1);
    }

    /** A kiss key was pressed. style: one of {@link Kisses}, or -1 for a random one. */
    public static void onKeybind(ServerPlayer player, int style) {
        SmoochConfig cfg = SmoochConfig.get();
        if (!cfg.kissByKeybind || player.isSpectator()) return;
        ServerPlayer target = findTarget(player, Math.max(cfg.reach, 4.0));
        if (target != null) {
            kiss(player, target, cfg, style);
        } else if (cfg.blowKiss) {
            // too far apart for a kiss: blow one instead
            ServerPlayer far = findTarget(player, cfg.blowReach, 1.5);
            if (far != null) blow(player, far, cfg);
        }
    }

    /** /kiss: kiss a named player if they're close, blow them a kiss if they're further away. Returns a message key. */
    public static String kissCommand(ServerPlayer player, ServerPlayer target, int style) {
        SmoochConfig cfg = SmoochConfig.get();
        if (target == player) return "commands.smooch_animated.self";
        if (target.serverLevel() != player.serverLevel()) return "commands.smooch_animated.too_far";
        double dist = player.distanceTo(target);
        if (dist <= cfg.reach + 0.5) {
            kiss(player, target, cfg, style);
            return null;
        }
        if (cfg.blowKiss && dist <= cfg.blowReach) {
            blow(player, target, cfg);
            return null;
        }
        return "commands.smooch_animated.too_far";
    }

    /** The client tells us its favorite kiss and whether crouch-kissing should use it. */
    public static void onPrefs(ServerPlayer player, int fav, boolean crouchFav) {
        favorite.put(player.getUUID(), Kisses.valid(fav) ? fav : -1);
        crouchUsesFavorite.put(player.getUUID(), crouchFav);
    }

    /** Blow a kiss toward whoever the player is looking at, or into the air if nobody is there. */
    public static void onBlow(ServerPlayer player) {
        SmoochConfig cfg = SmoochConfig.get();
        if (!cfg.blowKiss || player.isSpectator()) return;
        blow(player, findTarget(player, cfg.blowReach, 1.5), cfg);
    }

    static void blow(ServerPlayer player, ServerPlayer target, SmoochConfig cfg) {
        if (!cfg.blowKiss || player.isSpectator()) return;
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (blowCooldownUntil.getOrDefault(player.getUUID(), 0L) > now) return;
        blowCooldownUntil.put(player.getUUID(), now + Kisses.BLOW_TICKS);
        Smooch.ANIMATE.send(player, player.getId(), target == null ? -1 : target.getId(),
                Kisses.pack(Kisses.BLOW, level.getRandom().nextInt(Kisses.VARIANTS)), Kisses.BLOW_TICKS);
        if (cfg.sounds) {
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), Smooch.KISS.get(), SoundSource.PLAYERS, 0.8F, 1.2F);
        }
        if (target != null) {
            if (cfg.sounds) {
                level.playSound(null, target.getX(), target.getEyeY(), target.getZ(), Smooch.SPARKLE.get(), SoundSource.PLAYERS, 0.6F, 1.1F);
            }
            if (cfg.blowKissEffects) {
                if (!cfg.cooldownEnabled) reward(target, cfg);
                else if (cfg.cooldownMode == SmoochConfig.CooldownMode.PER_PAIR) pairReward(target, player, now, cfg.cooldownSeconds * 20L, cfg);
                else playerReward(target, now, cfg.cooldownSeconds * 20L, cfg);
            }
        }
    }

    private static int pick(int style, SmoochConfig cfg) {
        if (Kisses.valid(style) && cfg.enabled(style)) return style;
        int[] on = new int[Kisses.COUNT];
        int n = 0;
        for (int i = 0; i < Kisses.COUNT; i++) if (cfg.enabled(i)) on[n++] = i;
        return n == 0 ? Kisses.SWEET : on[RANDOM.nextInt(n)];
    }

    /**
     * Who a kiss is for: the player you're looking at, or if your aim is a bit off, the closest player
     * right in front of you within reach. Only when nobody is close does a kiss key blow a kiss instead.
     */
    static ServerPlayer findTarget(ServerPlayer player, double reach) {
        ServerPlayer aimed = findTarget(player, reach + 0.5, 1.0);
        if (aimed != null) return aimed;
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1.0E-4) return null;
        flat = flat.normalize();
        ServerPlayer best = null;
        double bestDist = Double.MAX_VALUE;
        for (ServerPlayer other : player.serverLevel().players()) {
            if (other == player || other.isSpectator()) continue;
            Vec3 to = other.getEyePosition().subtract(eye);
            double dist = to.length();
            if (dist > reach + 0.5 || dist >= bestDist) continue;
            Vec3 toFlat = new Vec3(to.x, 0, to.z);
            if (toFlat.lengthSqr() > 1.0E-4 && toFlat.normalize().dot(flat) < 0.55) continue;
            if (!player.hasLineOfSight(other)) continue;
            best = other;
            bestDist = dist;
        }
        return best;
    }

    static ServerPlayer findTarget(ServerPlayer player, double reach, double width) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        ServerPlayer best = null;
        double bestDist = Double.MAX_VALUE;
        for (ServerPlayer other : player.serverLevel().players()) {
            if (other == player || other.isSpectator()) continue;
            Vec3 toHead = other.getEyePosition().subtract(eye);
            double along = toHead.dot(look);
            if (along <= 0 || along > reach) continue;
            double off = toHead.subtract(look.scale(along)).length();
            if (off > width || along >= bestDist) continue;
            if (!player.hasLineOfSight(other)) continue;
            best = other;
            bestDist = along;
        }
        return best;
    }

    private static void kiss(ServerPlayer player, ServerPlayer target, SmoochConfig cfg, int wanted) {
        ServerLevel level = player.serverLevel();
        long time = level.getGameTime();
        // did they just kiss us too? then it's a kiss together
        boolean together = cfg.togetherKiss && player.getUUID().equals(lastKissed.get(target.getUUID()))
                && time - lastKissAt.getOrDefault(target.getUUID(), Long.MIN_VALUE / 2) <= Kisses.TOGETHER_WINDOW;
        lastKissed.put(player.getUUID(), target.getUUID());
        lastKissAt.put(player.getUUID(), time);
        if (together) {
            kissTogether(player, target, cfg);
            return;
        }
        int style = pick(wanted, cfg);
        // every kiss comes in a few versions; all players see the same one
        int packed = Kisses.pack(style, forcedVariant >= 0 ? forcedVariant : level.getRandom().nextInt(Kisses.VARIANTS));
        lastStyle.put(player.getUUID(), packed);
        Smooch.ANIMATE.send(player, player.getId(), target.getId(), packed, cfg.animationTicks());
        if (cfg.heartsOnKiss) {
            hearts(player, target);
            heartTimer.put(player.getUUID(), HOLD_HEART_INTERVAL);
            if (cfg.sounds) {
                level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), Smooch.SPARKLE.get(), SoundSource.PLAYERS, 0.7F, 1.0F);
            }
        }
        if (cfg.sounds) {
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), Smooch.KISS.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }

        long now = level.getGameTime();
        long cooldown = cfg.cooldownSeconds * 20L;
        if (!cfg.cooldownEnabled) {
            reward(player, cfg);
            reward(target, cfg);
        } else if (cfg.cooldownMode == SmoochConfig.CooldownMode.PER_PAIR) {
            pairReward(player, target, now, cooldown, cfg);
            pairReward(target, player, now, cooldown, cfg);
        } else {
            playerReward(player, now, cooldown, cfg);
            playerReward(target, now, cooldown, cfg);
        }
    }

    /** Both kissed each other at the same moment: a longer kiss, a burst of hearts and a little chime. */
    private static void kissTogether(ServerPlayer player, ServerPlayer target, SmoochConfig cfg) {
        ServerLevel level = player.serverLevel();
        int packed = Kisses.pack(Kisses.TOGETHER, level.getRandom().nextInt(Kisses.VARIANTS));
        lastStyle.put(player.getUUID(), packed);
        lastStyle.put(target.getUUID(), packed);
        lastKissed.remove(player.getUUID());
        lastKissed.remove(target.getUUID());
        Smooch.ANIMATE.send(player, player.getId(), target.getId(), packed, cfg.animationTicks() * 3 / 2);
        Vec3 mid = player.getEyePosition().add(target.getEyePosition()).scale(0.5);
        level.sendParticles(ParticleTypes.HEART, mid.x, mid.y + 0.4, mid.z, 10, 0.5, 0.35, 0.5, 0.0);
        if (cfg.sounds) {
            level.playSound(null, mid.x, mid.y, mid.z, Smooch.KISS.get(), SoundSource.PLAYERS, 1.0F, 1.15F);
            level.playSound(null, mid.x, mid.y, mid.z, Smooch.SPARKLE.get(), SoundSource.PLAYERS, 1.0F, 1.3F);
            level.playSound(null, mid.x, mid.y, mid.z, Smooch.EFFECTS.get(), SoundSource.PLAYERS, 0.7F, 1.5F);
        }
        net.minecraft.network.chat.Component msg = net.minecraft.network.chat.Component.translatable("message.smooch_animated.together");
        Compat.overlay(player, msg);
        Compat.overlay(target, msg);
        // same cooldown as any other kiss
        long now = level.getGameTime();
        long cooldown = cfg.cooldownSeconds * 20L;
        if (!cfg.cooldownEnabled) {
            reward(player, cfg);
            reward(target, cfg);
        } else if (cfg.cooldownMode == SmoochConfig.CooldownMode.PER_PAIR) {
            pairReward(player, target, now, cooldown, cfg);
            pairReward(target, player, now, cooldown, cfg);
        } else {
            playerReward(player, now, cooldown, cfg);
            playerReward(target, now, cooldown, cfg);
        }
    }

    private static void playerReward(ServerPlayer p, long now, long cooldown, SmoochConfig cfg) {
        if (cooldownUntil.getOrDefault(p.getUUID(), 0L) > now) return;
        reward(p, cfg);
        cooldownUntil.put(p.getUUID(), now + cooldown);
    }

    private static void pairReward(ServerPlayer p, ServerPlayer partner, long now, long cooldown, SmoochConfig cfg) {
        UUID id = p.getUUID();
        boolean samePartner = partner.getUUID().equals(lastPartner.get(id));
        if (samePartner && pairCooldownUntil.getOrDefault(id, 0L) > now) return;
        reward(p, cfg);
        lastPartner.put(id, partner.getUUID());
        pairCooldownUntil.put(id, now + cooldown);
    }

    private static void reward(ServerPlayer p, SmoochConfig cfg) {
        boolean any = false;
        for (SmoochConfig.EffectEntry e : cfg.effects) {
            if (!e.enabled) continue;
            ResourceLocation key = ResourceLocation.tryParse(e.id);
            if (key == null) continue;
            Holder<MobEffect> effect = BuiltInRegistries.MOB_EFFECT.get(key).orElse(null);
            if (effect == null) continue;
            p.addEffect(new MobEffectInstance(effect, e.seconds * 20, e.level - 1, false, false, true));
            any = true;
        }
        if (any && cfg.sounds) {
            p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), Smooch.EFFECTS.get(), SoundSource.PLAYERS, 0.5F, 1.0F);
        }
    }

    private static void hearts(ServerPlayer player, ServerPlayer target) {
        ServerLevel level = player.serverLevel();
        Vec3 a = player.getEyePosition();
        Vec3 b = target.getEyePosition();
        Vec3 mid = a.add(b).scale(0.5);
        level.sendParticles(ParticleTypes.HEART, mid.x, mid.y + 0.3, mid.z, 3, 0.25, 0.2, 0.25, 0.0);
        level.sendParticles(ParticleTypes.HEART, b.x, b.y + 0.4, b.z, 1, 0.2, 0.1, 0.2, 0.0);
    }

    public static void forget(ServerPlayer player) {
        UUID id = player.getUUID();
        wasCrouching.remove(id);
        heartTimer.remove(id);
        lastStyle.remove(id);
        favorite.remove(id);
        crouchUsesFavorite.remove(id);
        blowCooldownUntil.remove(id);
        lastKissed.remove(id);
        lastKissAt.remove(id);
    }

    public static void clear() {
        wasCrouching.clear();
        heartTimer.clear();
        cooldownUntil.clear();
        lastPartner.clear();
        pairCooldownUntil.clear();
        lastStyle.clear();
        favorite.clear();
        crouchUsesFavorite.clear();
        blowCooldownUntil.clear();
        lastKissed.clear();
        lastKissAt.clear();
    }
}
