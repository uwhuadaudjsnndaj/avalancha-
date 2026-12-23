package com.ikorex.avalancha;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class PezEntidad extends BlockEntity {
    public PezEntidad(BlockPos pos, BlockState state) {
        super(AvalanchaMod.PEZ_ENTIDAD, pos, state);
    }
}
