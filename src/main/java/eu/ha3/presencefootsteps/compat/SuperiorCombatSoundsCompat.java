package eu.ha3.presencefootsteps.compat;

import eu.ha3.presencefootsteps.PresenceFootsteps;
import eu.ha3.presencefootsteps.util.PlayerUtil;
import eu.ha3.presencefootsteps.world.Association;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.SoundType;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;

/**
 * Superior Combat Sounds derives its armor movement accents from Forge's
 * {@code PlayLevelSoundEvent.AtEntity}. Presence Footsteps suppresses the
 * vanilla step sound that normally posts that event. Prefer its own armor
 * movement entrypoint so the accent still plays, and fall back to re-posting
 * the Forge event for versions where that entrypoint changes.
 */
public final class SuperiorCombatSoundsCompat {
    private static Boolean loaded;
    private static boolean reflectionResolved;
    private static Method playArmorMovementAccents;
    private static Method enableArmorMovementSounds;
    private static long lastArmorTick = Long.MIN_VALUE;
    private static boolean loggedDirect;
    private static boolean loggedFallback;

    private SuperiorCombatSoundsCompat() {
    }

    public static void onStep(LivingEntity entity, Association association) {
        if (!isLoaded()
                || !PlayerUtil.isClientPlayer(entity)
                || association == null
                || !association.isResult()
                || association.isNotEmitter()) {
            return;
        }

        if (entity instanceof LocalPlayer player && tryPlayDirect(player)) {
            return;
        }

        SoundType soundType = association.getSoundGroup();
        if (soundType == null) {
            return;
        }

        SoundEvent stepSound = soundType.getStepSound();
        if (stepSound == null) {
            return;
        }

        Holder<SoundEvent> sound = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(stepSound);
        if (!loggedFallback) {
            loggedFallback = true;
            PresenceFootsteps.logger.info("[PFCompat] Superior armor hook uses event fallback");
        }
        ForgeEventFactory.onPlaySoundAtEntity(entity, sound, SoundSource.PLAYERS, soundType.getVolume(), soundType.getPitch());
    }

    private static boolean tryPlayDirect(LocalPlayer player) {
        resolveReflection();
        if (playArmorMovementAccents == null) {
            return false;
        }

        try {
            if (enableArmorMovementSounds != null && !(Boolean) enableArmorMovementSounds.invoke(null)) {
                return true;
            }

            long now = player.level().getGameTime();
            if (lastArmorTick == now) {
                return true;
            }
            lastArmorTick = now;

            if (!loggedDirect) {
                loggedDirect = true;
                PresenceFootsteps.logger.info("[PFCompat] Superior armor hook active");
            }
            playArmorMovementAccents.invoke(null, player);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            playArmorMovementAccents = null;
            PresenceFootsteps.logger.warn("[PFCompat] Superior armor hook failed; using event fallback", e);
            return false;
        }
    }

    private static void resolveReflection() {
        if (reflectionResolved) {
            return;
        }
        reflectionResolved = true;

        try {
            Class<?> handlers = Class.forName("com.superior.sounds.client.SoundEventHandlers");
            Method method = handlers.getDeclaredMethod("playArmorMovementAccents", LocalPlayer.class);
            method.setAccessible(true);
            playArmorMovementAccents = method;

            try {
                Class<?> config = Class.forName("com.superior.sounds.config.SuperiorSoundsClientConfig");
                enableArmorMovementSounds = config.getMethod("enableArmorMovementSounds");
                enableArmorMovementSounds.setAccessible(true);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            PresenceFootsteps.logger.warn("[PFCompat] Superior armor hook unavailable; using event fallback", e);
        }
    }

    private static boolean isLoaded() {
        if (loaded == null) {
            loaded = ModList.get() != null && ModList.get().isLoaded("superior_sounds");
        }
        return loaded;
    }
}
