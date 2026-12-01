package com.junseok.survival365.scenario.baghdad;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** One bombardment wave: a grid of falling primed TNT above each target player (SPEC §7.4). */
public final class TntBombardment {
	/** Marks our TNT so its explosion spares the ender dragon and end crystals (see PrimedTntMixin). */
	public static final String BOMB_TAG = "survival365_bomb";
	// Vanilla PrimedTnt physics: getDefaultGravity() = 0.04, Entity.getAirDrag() = 0.98, applied gravity → move → drag.
	private static final double GRAVITY = 0.04;
	private static final double AIR_DRAG = 0.98;
	private static final int MAX_FALL_TICKS = 400;

	private TntBombardment() {
	}

	public static void wave(ServerLevel level, List<ServerPlayer> targets, BaghdadConfig config) {
		LongSet used = new LongOpenHashSet();
		int spawned = 0;
		int half = (config.tntGridSize - 1) / 2;
		for (ServerPlayer player : targets) {
			BlockPos base = player.blockPosition();
			for (int gx = 0; gx < config.tntGridSize; gx++) {
				for (int gz = 0; gz < config.tntGridSize; gz++) {
					if (spawned >= config.maxTntPerWave) {
						return;
					}
					int x = base.getX() + (gx - half) * config.tntSpacing;
					int z = base.getZ() + (gz - half) * config.tntSpacing;
					if (!used.add(BlockPos.asLong(x, 0, z))) {
						continue;
					}
					if (!level.hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z))) {
						continue;
					}
					int landY;
					int spawnY;
					if (level.dimensionType().hasCeiling()) {
						// The heightmap would hit the bedrock roof, so drop inside the cave space the player is in.
						int[] drop = caveDrop(level, x, player.getBlockY(), z, config.tntDropHeight);
						if (drop == null) {
							continue;
						}
						landY = drop[0];
						spawnY = drop[1];
					} else {
						// First free block above the ground (players dug in below the surface are not targeted directly).
						landY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
						spawnY = Math.min(landY + config.tntDropHeight, level.getMaxY() - 2);
					}
					PrimedTnt tnt = new PrimedTnt(level, x + 0.5, spawnY, z + 0.5, null);
					tnt.setDeltaMovement(Vec3.ZERO);
					tnt.addTag(BOMB_TAG);
					tnt.setFuse(fallTicks(spawnY, landY) + config.tntFuseAfterLanding);
					level.addFreshEntity(tnt);
					spawned++;
				}
			}
		}
	}

	/**
	 * For dimensions with a ceiling: from the player's height, finds the floor below and the roof above in this column.
	 * Returns {landY, spawnY} (spawn just under the roof, at most {@code maxDrop} above the floor), or null if the
	 * column is solid at player height or too low to drop anything.
	 */
	static int @Nullable [] caveDrop(ServerLevel level, int x, int playerY, int z, int maxDrop) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, playerY, z);
		if (blocks(level, pos)) {
			return null;
		}
		int floor = playerY;
		while (floor > level.getMinY() && !blocks(level, pos.setY(floor - 1))) {
			floor--;
		}
		int roof = playerY;
		while (roof - floor < maxDrop && roof + 1 < level.getMaxY() && !blocks(level, pos.setY(roof + 1))) {
			roof++;
		}
		return roof - floor < 2 ? null : new int[] {floor, roof};
	}

	/** Solid or liquid: TNT stops falling there. */
	private static boolean blocks(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return !state.getCollisionShape(level, pos).isEmpty() || !state.getFluidState().isEmpty();
	}

	/** Ticks a TNT dropped from rest at {@code fromY} needs to reach {@code landY}. */
	static int fallTicks(double fromY, double landY) {
		double y = fromY;
		double vy = 0.0;
		int ticks = 0;
		while (y > landY && ticks < MAX_FALL_TICKS) {
			vy -= GRAVITY;
			y += vy;
			vy *= AIR_DRAG;
			ticks++;
		}
		return ticks;
	}
}
