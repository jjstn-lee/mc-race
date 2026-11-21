package name.race.mixin;

import name.race.AchievementCallback;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.Set;

@Mixin(PlayerAdvancements.class)
public class PlayerAdvancementsMixin {
    @Shadow
    private ServerPlayer player;

    @Unique
    private final Set<Identifier> race$granted = new HashSet<>();

    @Inject(at = @At("RETURN"), method = "award")
    private void onAward(AdvancementHolder advancement, String criterion, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()
                && player.getAdvancements().getOrStartProgress(advancement).isDone()
                && race$granted.add(advancement.id())) {
            AchievementCallback.EVENT.invoker().onAchievement(player, advancement);
        }
    }
}
