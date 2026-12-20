package com.chronorelics.util;

import com.chronorelics.ChronoRelics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Freezes a mob in time and thaws it again, with no global state.
 *
 * <p>All bookkeeping lives on the mob itself (a scoreboard tag as a cheap marker plus a small compound in
 * its persistent data). Consequences: nothing to leak, it survives chunk unloads and server restarts, and a
 * mob that dies or is removed simply takes the data with it. A per-tick check thaws the mob once the
 * game time passes the stored end time.
 */
@Mod.EventBusSubscriber(modid = ChronoRelics.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TimeFreeze {
    private static final String MARKER_TAG = "chronorelics_frozen";
    private static final String DATA_KEY = "ChronoRelicsFreeze";
    private static final String UNTIL = "Until";
    private static final String WAS_NO_AI = "WasNoAi";
    private static final int MAX_FREEZE_TICKS = 20 * 60; // sanity cap against corrupted data
    private static final int MAX_AMPLIFIER = 255;

    private TimeFreeze() {}

    public static void freeze(Mob mob, int durationTicks) {
        long now = mob.level().getGameTime();
        long until = now + durationTicks;

        CompoundTag root = mob.getPersistentData();
        CompoundTag data;
        if (mob.getTags().contains(MARKER_TAG) && root.contains(DATA_KEY, Tag.TAG_COMPOUND)) {
            data = root.getCompound(DATA_KEY); // already frozen: just extend, keep the original NoAI flag
        } else {
            data = new CompoundTag();
            data.putBoolean(WAS_NO_AI, mob.isNoAi());
            root.put(DATA_KEY, data);
            mob.addTag(MARKER_TAG);
        }
        data.putLong(UNTIL, Math.max(until, data.getLong(UNTIL)));

        mob.setNoAi(true);
        mob.setTarget(null);
        mob.getNavigation().stop();
        if (mob instanceof Creeper creeper) {
            creeper.setSwellDir(-1); // a hissing creeper must not finish its fuse while frozen
        }
        // Belt and braces: maximum Slowness and Mining Fatigue, icon only, no swirling particles.
        mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationTicks, MAX_AMPLIFIER, false, false, true));
        mob.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, durationTicks, MAX_AMPLIFIER, false, false, true));
    }

    private static void thaw(Mob mob) {
        CompoundTag root = mob.getPersistentData();
        if (root.contains(DATA_KEY, Tag.TAG_COMPOUND)) {
            mob.setNoAi(root.getCompound(DATA_KEY).getBoolean(WAS_NO_AI));
            root.remove(DATA_KEY);
        } else {
            mob.setNoAi(false);
        }
        mob.removeTag(MARKER_TAG);
        removeIfMax(mob, MobEffects.MOVEMENT_SLOWDOWN);
        removeIfMax(mob, MobEffects.DIG_SLOWDOWN);
    }

    private static void removeIfMax(Mob mob, net.minecraft.world.effect.MobEffect effect) {
        MobEffectInstance instance = mob.getEffect(effect);
        if (instance != null && instance.getAmplifier() == MAX_AMPLIFIER) {
            mob.removeEffect(effect);
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide) {
            return;
        }
        if (!mob.getTags().contains(MARKER_TAG)) {
            return; // the cheap path every other mob takes
        }

        long now = mob.level().getGameTime();
        long until = mob.getPersistentData().getCompound(DATA_KEY).getLong(UNTIL);
        if (!mob.isAlive() || now >= until || until - now > MAX_FREEZE_TICKS) {
            thaw(mob);
            return;
        }

        mob.setTarget(null);
        if (mob.tickCount % 10 == 0 && mob.level() instanceof ServerLevel server) {
            RelicFx.burst(server, mob.getX(), mob.getY() + mob.getBbHeight() * 0.5, mob.getZ(),
                    ParticleTypes.END_ROD, 2, 0.3, 0.01);
        }
    }
}
