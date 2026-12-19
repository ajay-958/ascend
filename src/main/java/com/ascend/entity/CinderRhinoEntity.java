package com.ascend.entity;

import com.ascend.DomainBlocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

/** Demon Wastes neutral giant. Its own body: client/CreatureBodies. */
public class CinderRhinoEntity extends NeutralGiant {
	public CinderRhinoEntity(EntityType<? extends PolarBear> type, Level level) {
		super(type, level);
	}

	@Override
	protected ItemLike food() {
		return DomainBlocks.ASHBLOOM;
	}

	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
		return ModEntities.CINDER_RHINO.create(level);
	}



}
