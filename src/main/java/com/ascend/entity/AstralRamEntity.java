package com.ascend.entity;

import com.ascend.DomainBlocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

/** Celestial Highlands neutral giant. Its own body: client/CreatureBodies. */
public class AstralRamEntity extends NeutralGiant {
	public AstralRamEntity(EntityType<? extends PolarBear> type, Level level) {
		super(type, level);
	}

	@Override
	protected ItemLike food() {
		return DomainBlocks.STARFLOWER;
	}

	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
		return ModEntities.ASTRAL_RAM.create(level);
	}



}
