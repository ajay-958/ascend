package com.ascend.entity;

import com.ascend.AbyssBlocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

/** Aurora Tundra neutral giant (The Abyss). Its own body: client/CreatureBodies. */
public class AuroraBearEntity extends NeutralGiant {
	public AuroraBearEntity(EntityType<? extends PolarBear> type, Level level) {
		super(type, level);
	}

	@Override
	protected ItemLike food() {
		return AbyssBlocks.AURORA_FERN;
	}

	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
		return ModEntities.AURORA_BEAR.create(level);
	}

	@Override
	public float getVoicePitch() {
		return 0.8f + this.random.nextFloat() * 0.1f;
	}
}
