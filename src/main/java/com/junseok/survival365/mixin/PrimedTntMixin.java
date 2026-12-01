package com.junseok.survival365.mixin;

import com.junseok.survival365.scenario.baghdad.BombDamageCalculator;
import com.junseok.survival365.scenario.baghdad.TntBombardment;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.ExplosionDamageCalculator;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Bombardment TNT explodes normally, except that it spares the ender dragon and end crystals. */
@Mixin(PrimedTnt.class)
abstract class PrimedTntMixin {
	@ModifyArg(
		method = "explode",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;)V"),
		index = 2
	)
	private @Nullable ExplosionDamageCalculator survival365$spareDragonFight(@Nullable ExplosionDamageCalculator calculator) {
		PrimedTnt self = (PrimedTnt) (Object) this;
		// shortcut: also replaces vanilla's after-portal calculator (only tweaks block resistance), irrelevant for falling bombs.
		return self.entityTags().contains(TntBombardment.BOMB_TAG) ? new BombDamageCalculator(self) : calculator;
	}
}
