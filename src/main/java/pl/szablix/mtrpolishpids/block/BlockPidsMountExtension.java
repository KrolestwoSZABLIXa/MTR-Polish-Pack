package pl.szablix.mtrpolishpids.block;

import org.mtr.mapping.holder.*;
import org.mtr.mapping.mapper.BlockExtension;
import org.mtr.mapping.mapper.BlockHelper;
import org.mtr.mapping.mapper.DirectionHelper;
import org.mtr.mapping.tool.HolderBase;
import org.mtr.mod.block.IBlock;

import java.util.List;

/**
 * Galvanized steel ceiling hanger extension rod matching BlockPKPPIDS mount coordinates
 * ([7.40, 0, 12.0] to [8.60, 16, 13.0]) to the millimeter.
 * Automatically inherits facing from a PKP PIDS or another mount extension directly below it.
 */
public class BlockPidsMountExtension extends BlockExtension implements DirectionHelper, IBlock {

	public BlockPidsMountExtension() {
		super(BlockHelper.createBlockSettings(false, false));
		setDefaultState2(getDefaultState2().with(new Property<>(FACING.data), Direction.NORTH.data));
	}

	@Override
	public BlockState getPlacementState2(ItemPlacementContext ctx) {
		final World world = ctx.getWorld();
		final BlockPos belowPos = ctx.getBlockPos().down();
		final BlockState belowState = world.getBlockState(belowPos);
		final Block belowBlock = belowState.getBlock();

		// Auto-inherit exact facing from PKP PIDS or another PIDS mount extension directly below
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
		return IBlock.getVoxelShapeByDirection(7.0, 0, 11.6, 9.0, 16, 13.4, facing);
	}

	@Override
	public VoxelShape getCollisionShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return getOutlineShape2(state, world, pos, context);
	}
}
