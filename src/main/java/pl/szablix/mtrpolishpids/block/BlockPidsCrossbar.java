package pl.szablix.mtrpolishpids.block;

import org.mtr.mapping.holder.*;
import org.mtr.mapping.mapper.BlockExtension;
import org.mtr.mapping.mapper.BlockHelper;
import org.mtr.mapping.mapper.DirectionHelper;
import org.mtr.mapping.tool.HolderBase;
import org.mtr.mod.block.IBlock;

import java.util.List;

/**
 * Low-profile overhead crossbar beam (inspired by londonunderground:lu_crossbar).
 * Sits directly at y = 0..3.5 so PKP PIDS displays or hanger extensions directly below
 * connect seamlessly to its underside with zero gap.
 */
public class BlockPidsCrossbar extends BlockExtension implements DirectionHelper, IBlock {

	public BlockPidsCrossbar() {
		super(BlockHelper.createBlockSettings(false, false));
		setDefaultState2(getDefaultState2().with(new Property<>(FACING.data), Direction.NORTH.data));
	}

	@Override
	public BlockState getPlacementState2(ItemPlacementContext ctx) {
		final World world = ctx.getWorld();
		final BlockPos belowPos = ctx.getBlockPos().down();
		final BlockState belowState = world.getBlockState(belowPos);
		final Block belowBlock = belowState.getBlock();
		// Auto-align with PIDS or mount extension directly below if present
		if (belowBlock.data instanceof BlockPKPPIDS || belowBlock.data instanceof BlockPidsMountExtension) {
			final Direction inherited = IBlock.getStatePropertySafe(belowState, FACING);
			return getDefaultState2().with(new Property<>(FACING.data), inherited.data);
		}
		final Direction facing = ctx.getPlayerFacing();
		return getDefaultState2().with(new Property<>(FACING.data), facing.data);
	}

	@Override
	public void addBlockProperties(List<HolderBase<?>> properties) {
		properties.add(FACING);
	}

	@Override
	public VoxelShape getOutlineShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		final Direction facing = IBlock.getStatePropertySafe(state, FACING);
		return IBlock.getVoxelShapeByDirection(0, 0, 5.5, 16, 3.5, 10.5, facing);
	}

	@Override
	public VoxelShape getCollisionShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return getOutlineShape2(state, world, pos, context);
	}
}
