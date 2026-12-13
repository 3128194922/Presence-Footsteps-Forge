package eu.ha3.presencefootsteps.compat;

import eu.ha3.presencefootsteps.util.PlayerUtil;
import eu.ha3.presencefootsteps.world.Association;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.SoundType;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.ModList;

/**
 * Superior Combat Sounds derives its armor movement accents from Forge's
 * {@code PlayLevelSoundEvent.AtEntity}. Presence Footsteps suppresses the
 * vanilla step sound that normally posts that event, so this compatibility
 * hook re-posts the event for each footstep PF generates.
 */
public final class SuperiorCombatSoundsCompat {
    private static Boolean loaded;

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

        SoundType soundType = association.getSoundGroup();
        if (soundType == null) {
            return;
        }

        SoundEvent stepSound = soundType.getStepSound();
        if (stepSound == null) {
            return;
        }

        Holder<SoundEvent> sound = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(stepSound);
        ForgeEventFactory.onPlaySoundAtEntity(entity, sound, SoundSource.PLAYERS, soundType.getVolume(), soundType.getPitch());
    }

    private static boolean isLoaded() {
        if (loaded == null) {
            loaded = ModList.get() != null && ModList.get().isLoaded("superior_sounds");
        }
        return loaded;
    }
}
