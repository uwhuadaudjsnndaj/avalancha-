package com.ikorex.avalancha;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** El pez no se gasta: cada jugador puede recogerlo una vez, así alcanza para los 150. */
public class PezBlock extends Block implements EntityBlock {
    private static final VoxelShape FORMA = Block.box(2, 0, 2, 14, 12, 14);

    public PezBlock(Properties p) {
        super(p);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState antes, boolean movido) {
        if (!level.isClientSide) Juego.pezPuesto(level, pos);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState despues, boolean movido) {
        if (!level.isClientSide && !despues.is(this)) Juego.pezQuitado(level, pos);
        super.onRemove(state, level, pos, despues, movido);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PezEntidad(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE; // lo dibuja PezRender, flotando
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource azar) {
        if (azar.nextInt(3) == 0)
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.2 + azar.nextDouble() * 0.6,
                    pos.getY() + 0.2 + azar.nextDouble() * 0.6, pos.getZ() + 0.2 + azar.nextDouble() * 0.6, 0, 0.01, 0);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
        return FORMA;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp) Juego.recogerPez(sp, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
