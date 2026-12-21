package pl.szablix.mtrpolishpids.block;

import org.mtr.mapping.holder.*;
import org.mtr.mapping.mapper.BlockExtension;
import org.mtr.mapping.mapper.BlockHelper;
import org.mtr.mapping.tool.HolderBase;
import org.mtr.mod.block.IBlock;

import java.util.List;

/**
 * PKP PLK RAL 7047 structural platform support pole and overhead gantry crossbar.
 *  - Matches the thickened pole diameter of BlockPlatformSign (2.5 px = 15.6 cm).
 *  - Automatically connects horizontally to neighboring poles, crossbars, and platform signs.
 *  - Automatically spawns a PIDS mounting clamp when placed above BlockPKPPIDS or BlockPidsMountExtension.
 *  - Right-click with MTR brush toggles between vertical pole and horizontal-only crossbar beam.
 */
public class BlockSupportPole extends BlockExtension implements IBlock {

	public static final BooleanProperty NORTH = BooleanProperty.of("north");
	public static final BooleanProperty EAST = BooleanProperty.of("east");
	public static final BooleanProperty SOUTH = BooleanProperty.of("south");
	public static final BooleanProperty WEST = BooleanProperty.of("west");
	public static final BooleanProperty PIDS_BELOW = BooleanProperty.of("pids_below");
	public static final BooleanProperty BEAM_ONLY = BooleanProperty.of("beam_only");

	public BlockSupportPole() {
		super(BlockHelper.createBlockSettings(false, false));
		setDefaultState2(getDefaultState2()
				.with(new Property<>(NORTH.data), false)
				.with(new Property<>(EAST.data), false)
				.with(new Property<>(SOUTH.data), false)
				.with(new Property<>(WEST.data), false)
				.with(new Property<>(PIDS_BELOW.data), false)
				.with(new Property<>(BEAM_ONLY.data), false));
	}

	private static boolean canConnectSide(BlockState neighbor) {
		final Block b = neighbor.getBlock();
		return b.data instanceof BlockSupportPole
				|| b.data instanceof BlockPlatformSign
				|| b.data instanceof BlockPidsMountExtension;
	}

	private static boolean isPidsOrMount(BlockState neighbor) {
		final Block b = neighbor.getBlock();
		return b.data instanceof BlockPKPPIDS || b.data instanceof BlockPidsMountExtension;
	}

	private BlockState updateConnections(BlockState baseState, WorldAccess world, BlockPos pos) {
		return baseState
				.with(new Property<>(NORTH.data), canConnectSide(world.getBlockState(pos.north())))
				.with(new Property<>(EAST.data), canConnectSide(world.getBlockState(pos.east())))
				.with(new Property<>(SOUTH.data), canConnectSide(world.getBlockState(pos.south())))
				.with(new Property<>(WEST.data), canConnectSide(world.getBlockState(pos.west())))
				.with(new Property<>(PIDS_BELOW.data), isPidsOrMount(world.getBlockState(pos.down())));
	}

	@Override
	public BlockState getPlacementState2(ItemPlacementContext ctx) {
		final World world = ctx.getWorld();
		final BlockPos pos = ctx.getBlockPos();
		// If placed directly above a PIDS / mount extension with a pole beside it, default to crossbar beam
		final boolean pidsBelow = isPidsOrMount(world.getBlockState(pos.down()));
		final boolean sidePole = canConnectSide(world.getBlockState(pos.north()))
				|| canConnectSide(world.getBlockState(pos.south()))
				|| canConnectSide(world.getBlockState(pos.east()))
				|| canConnectSide(world.getBlockState(pos.west()));
		final boolean defaultBeam = pidsBelow && sidePole;
		return updateConnections(getDefaultState2().with(new Property<>(BEAM_ONLY.data), defaultBeam), new WorldAccess(world.data), pos);
	}

	@Override
	public BlockState getStateForNeighborUpdate2(BlockState state, Direction direction, BlockState neighborState, WorldAccess world, BlockPos pos, BlockPos neighborPos) {
		return updateConnections(state, world, pos);
	}

	@Override
	public ActionResult onUse2(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		return IBlock.checkHoldingBrush(world, player, () -> {
			if (!world.isClient()) {
				final boolean current = IBlock.getStatePropertySafe(state, BEAM_ONLY);
				world.setBlockState(pos, state.with(new Property<>(BEAM_ONLY.data), !current), 3);
			}
		});
	}

	@Override
	public void addBlockProperties(List<HolderBase<?>> properties) {
		properties.add(NORTH);
		properties.add(EAST);
		properties.add(SOUTH);
		properties.add(WEST);
		properties.add(PIDS_BELOW);
		properties.add(BEAM_ONLY);
	}

	@Override
	public VoxelShape getOutlineShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		final boolean beamOnly = IBlock.getStatePropertySafe(state, BEAM_ONLY);
		VoxelShape shape = beamOnly
				? Block.createCuboidShape(6.5, 6.5, 6.5, 9.5, 9.5, 9.5)
				: Block.createCuboidShape(6.75, 0, 6.75, 9.25, 16, 9.25);

		if (IBlock.getStatePropertySafe(state, NORTH)) {
			shape = VoxelShapes.union(shape, Block.createCuboidShape(6.75, 6.75, 0, 9.25, 9.25, 8));
		}
		if (IBlock.getStatePropertySafe(state, SOUTH)) {
			shape = VoxelShapes.union(shape, Block.createCuboidShape(6.75, 6.75, 8, 9.25, 9.25, 16));
		}
		if (IBlock.getStatePropertySafe(state, WEST)) {
			shape = VoxelShapes.union(shape, Block.createCuboidShape(0, 6.75, 6.75, 8, 9.25, 9.25));
		}
		if (IBlock.getStatePropertySafe(state, EAST)) {
			shape = VoxelShapes.union(shape, Block.createCuboidShape(8, 6.75, 6.75, 16, 9.25, 9.25));
		}
		if (IBlock.getStatePropertySafe(state, PIDS_BELOW)) {
			shape = VoxelShapes.union(shape, Block.createCuboidShape(6.5, 0, 6.5, 9.5, 9.5, 9.5));
		}
		return shape;
	}

	@Override
	public VoxelShape getCollisionShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return getOutlineShape2(state, world, pos, context);
	}
}
