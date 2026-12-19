package com.ascend.entity;

import com.ascend.DomainBlocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

/** Frozen Kingdom neutral giant. Its own body: client/CreatureBodies. */
public class GlacierMammothEntity extends NeutralGiant {
	public GlacierMammothEntity(EntityType<? extends PolarBear> type, Level level) {
		super(type, level);
	}

	@Override
	protected ItemLike food() {
		return DomainBlocks.FROSTTHORN;
	}

	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
		return ModEntities.GLACIER_MAMMOTH.create(level);
	}

	@Override
	public float getVoicePitch() {
		return 0.55f + this.random.nextFloat() * 0.1f; // a deep trumpeting growl
	}
}
