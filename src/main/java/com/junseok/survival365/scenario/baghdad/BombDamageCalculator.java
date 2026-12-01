package com.junseok.survival365.scenario.baghdad;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.level.EntityBasedExplosionDamageCalculator;
import net.minecraft.world.level.Explosion;

/** Explosion rules for bombardment TNT: vanilla TNT, but the ender dragon and end crystals are never hurt or pushed. */
public final class BombDamageCalculator extends EntityBasedExplosionDamageCalculator {
	public BombDamageCalculator(Entity tnt) {
		super(tnt);
	}

	@Override
	public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
		return !isDragonFight(entity) && super.shouldDamageEntity(explosion, entity);
	}

	@Override
	public float getKnockbackMultiplier(Entity entity) {
		return isDragonFight(entity) ? 0.0F : super.getKnockbackMultiplier(entity);
	}

	private static boolean isDragonFight(Entity entity) {
		return entity instanceof EnderDragon || entity instanceof EnderDragonPart || entity instanceof EndCrystal;
	}
}
