package pl.szablix.mtrpolishpids.block;

import org.mtr.mapping.holder.*;
import org.mtr.mapping.mapper.BlockExtension;
import org.mtr.mapping.mapper.BlockHelper;
import org.mtr.mapping.tool.HolderBase;
import org.mtr.mod.block.IBlock;

import java.util.List;

/**
 * PKP PLK RAL 7047 structural platform support pole.
 *  - Exact same RAL 7047 color & diameter (2.5 px = 15.6 cm) as BlockPlatformSign.
 *  - No Z-fighting on arms (arms stop cleanly at the pole edge).
 *  - Automatically trims the upper stub ("kikut") when there is no pole/sign above
 *    and a horizontal arm or crossbar is attached.
 */
public class BlockSupportPole extends BlockExtension implements IBlock {

	public static final BooleanProperty NORTH = BooleanProperty.of("north");
	public static final BooleanProperty EAST = BooleanProperty.of("east");
	public static final BooleanProperty SOUTH = BooleanProperty.of("south");
	public static final BooleanProperty WEST = BooleanProperty.of("west");
	public static final BooleanProperty UP = BooleanProperty.of("up");
	public static final BooleanProperty BEAM_ONLY = BooleanProperty.of("beam_only");

	public BlockSupportPole() {
		super(BlockHelper.createBlockSettings(false, false));
		setDefaultState2(getDefaultState2()
				.with(new Property<>(NORTH.data), false)
				.with(new Property<>(EAST.data), false)
				.with(new Property<>(SOUTH.data), false)
				.with(new Property<>(WEST.data), false)
				.with(new Property<>(UP.data), true)
				.with(new Property<>(BEAM_ONLY.data), false));
	}

	private static boolean canConnectSide(BlockState neighbor) {
		final Block b = neighbor.getBlock();
		return b.data instanceof BlockSupportPole
				|| b.data instanceof BlockPlatformSign
				|| b.data instanceof BlockPidsCrossbar;
	}

	private static boolean hasSupportAbove(BlockState above) {
		final Block b = above.getBlock();
		return b.data instanceof BlockSupportPole
				|| b.data instanceof BlockPlatformSign
				|| b.data instanceof BlockStationSign
				|| b.data instanceof BlockPidsCrossbar
				|| !above.isAir();
	}

	private BlockState updateConnections(BlockState baseState, WorldAccess world, BlockPos pos) {
		final boolean n = canConnectSide(world.getBlockState(pos.north()));
		final boolean e = canConnectSide(world.getBlockState(pos.east()));
		final boolean s = canConnectSide(world.getBlockState(pos.south()));
		final boolean w = canConnectSide(world.getBlockState(pos.west()));
		final boolean anySide = n || e || s || w;
		final boolean up = !anySide || hasSupportAbove(world.getBlockState(pos.up()));
		return baseState
				.with(new Property<>(NORTH.data), n)
				.with(new Property<>(EAST.data), e)
				.with(new Property<>(SOUTH.data), s)
				.with(new Property<>(WEST.data), w)
				.with(new Property<>(UP.data), up);
	}

	@Override
	public BlockState getPlacementState2(ItemPlacementContext ctx) {
		final World world = ctx.getWorld();
		final BlockPos pos = ctx.getBlockPos();
		return updateConnections(getDefaultState2(), new WorldAccess(world.data), pos);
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
		properties.add(UP);
		properties.add(BEAM_ONLY);
	}

	@Override
	public VoxelShape getOutlineShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		final boolean beamOnly = IBlock.getStatePropertySafe(state, BEAM_ONLY);
		final boolean up = IBlock.getStatePropertySafe(state, UP);
		VoxelShape shape;
		if (beamOnly) {
			shape = Block.createCuboidShape(6.75, 0, 6.75, 9.25, 3.5, 9.25);
		} else {
			shape = Block.createCuboidShape(6.75, 0, 6.75, 9.25, up ? 16 : 9.25, 9.25);
		}

		final double armY1 = beamOnly ? 0.0 : 6.75;
		final double armY2 = beamOnly ? 3.5 : 9.25;
		if (IBlock.getStatePropertySafe(state, NORTH)) {
			shape = VoxelShapes.union(shape, Block.createCuboidShape(6.75, armY1, 0, 9.25, armY2, 6.75));
		}
		if (IBlock.getStatePropertySafe(state, SOUTH)) {
			shape = VoxelShapes.union(shape, Block.createCuboidShape(6.75, armY1, 9.25, 9.25, armY2, 16));
		}
		if (IBlock.getStatePropertySafe(state, WEST)) {
			shape = VoxelShapes.union(shape, Block.createCuboidShape(0, armY1, 6.75, 6.75, armY2, 9.25));
		}
		if (IBlock.getStatePropertySafe(state, EAST)) {
			shape = VoxelShapes.union(shape, Block.createCuboidShape(9.25, armY1, 6.75, 16, armY2, 9.25));
		}
		return shape;
	}

	@Override
	public VoxelShape getCollisionShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return getOutlineShape2(state, world, pos, context);
	}
}
