package com.ascend.entity;

import com.ascend.AbyssBlocks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

/** Crystal Expanse neutral giant (The Abyss). Its own body: client/CreatureBodies. */
public class ShardbackEntity extends NeutralGiant {
	public ShardbackEntity(EntityType<? extends PolarBear> type, Level level) {
		super(type, level);
	}

	@Override
	protected ItemLike food() {
		return AbyssBlocks.PRISM_BLOOM;
	}

	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
		return ModEntities.SHARDBACK.create(level);
	}



}
