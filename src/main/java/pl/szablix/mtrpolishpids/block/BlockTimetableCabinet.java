package pl.szablix.mtrpolishpids.block;

import org.mtr.mapping.holder.*;
import org.mtr.mapping.mapper.BlockEntityExtension;
import org.mtr.mapping.mapper.BlockExtension;
import org.mtr.mapping.mapper.BlockHelper;
import org.mtr.mapping.mapper.BlockWithEntity;
import org.mtr.mapping.mapper.DirectionHelper;
import org.mtr.mapping.tool.HolderBase;
import org.mtr.mod.block.IBlock;
import pl.szablix.mtrpolishpids.MTRPolishPIDS;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityTimetableCabinet;
import pl.szablix.mtrpolishpids.packet.PacketOpenTimetableCabinetConfigScreen;

import java.util.List;

public class BlockTimetableCabinet extends BlockExtension implements DirectionHelper, BlockWithEntity, IBlock {

	public BlockTimetableCabinet() {
		super(BlockHelper.createBlockSettings(false, false));
		setDefaultState2(getDefaultState2()
				.with(new Property<>(FACING.data), Direction.NORTH.data)
				.with(new Property<>(THIRD.data), IBlock.EnumThird.LOWER));
	}

	private static BlockPos getRootPos(BlockState state, BlockPos pos) {
		final IBlock.EnumThird third = IBlock.getStatePropertySafe(state, THIRD);
		switch (third) {
			case UPPER:
				return pos.down(2);
			case MIDDLE:
				return pos.down();
			case LOWER:
			default:
				return pos;
		}
	}

	@Override
	public ActionResult onUse2(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		final BlockPos rootPos = getRootPos(state, pos);
		return IBlock.checkHoldingBrush(world, player, () -> {
			final BlockEntity entity = world.getBlockEntity(rootPos);
			if (entity != null && entity.data instanceof BlockEntityTimetableCabinet) {
				final BlockEntityTimetableCabinet cab = (BlockEntityTimetableCabinet) entity.data;
				if (!world.isClient()) {
					cab.markDirty2();
					MTRPolishPIDS.REGISTRY.sendPacketToClient(ServerPlayerEntity.cast(player), new PacketOpenTimetableCabinetConfigScreen(
							rootPos,
							cab.getStationName(),
							cab.getLogoText(),
							cab.getFriezeMode(),
							cab.getPosterFront(),
							cab.getPosterBack(),
							cab.isTwoSided()
					));
				}
			}
		});
	}

	@Override
	public BlockState getPlacementState2(ItemPlacementContext ctx) {
		final Direction facing = ctx.getPlayerFacing().getOpposite();
		return IBlock.isReplaceable(ctx, Direction.UP, 3)
				? getDefaultState2().with(new Property<>(FACING.data), facing.data).with(new Property<>(THIRD.data), IBlock.EnumThird.LOWER)
				: null;
	}

	@Override
	public void onPlaced2(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack itemStack) {
		if (!world.isClient()) {
			final Direction facing = IBlock.getStatePropertySafe(state, FACING);
			world.setBlockState(pos.up(), getDefaultState2().with(new Property<>(FACING.data), facing.data).with(new Property<>(THIRD.data), IBlock.EnumThird.MIDDLE), 3);
			world.setBlockState(pos.up(2), getDefaultState2().with(new Property<>(FACING.data), facing.data).with(new Property<>(THIRD.data), IBlock.EnumThird.UPPER), 3);
			world.updateNeighbors(pos, Blocks.getAirMapped());
			state.updateNeighbors(new WorldAccess(world.data), pos, 3);
		}
	}

	@Override
	public BlockState getStateForNeighborUpdate2(BlockState state, Direction direction, BlockState neighborState, WorldAccess world, BlockPos pos, BlockPos neighborPos) {
		final IBlock.EnumThird third = IBlock.getStatePropertySafe(state, THIRD);
		if (direction == Direction.UP && third != IBlock.EnumThird.UPPER) {
			if (!neighborState.isOf(new Block(this))) {
				return Blocks.getAirMapped().getDefaultState();
			}
		}
		if (direction == Direction.DOWN && third != IBlock.EnumThird.LOWER) {
			if (!neighborState.isOf(new Block(this))) {
				return Blocks.getAirMapped().getDefaultState();
			}
		}
		return state;
	}

	@Override
	public void onBreak2(World world, BlockPos pos, BlockState state, PlayerEntity player) {
		final IBlock.EnumThird third = IBlock.getStatePropertySafe(state, THIRD);
		if (!world.isClient() && player != null && player.isCreative()) {
			if (third != IBlock.EnumThird.LOWER) {
				IBlock.onBreakCreative(world, player, getRootPos(state, pos));
			}
		}
		super.onBreak2(world, pos, state, player);
	}

	@Override
	public void addBlockProperties(List<HolderBase<?>> properties) {
		properties.add(FACING);
		properties.add(THIRD);
	}

	@Override
	public VoxelShape getOutlineShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		final Direction facing = IBlock.getStatePropertySafe(state, FACING);
		final IBlock.EnumThird third = IBlock.getStatePropertySafe(state, THIRD);
		switch (third) {
			case UPPER:
				// Top of frieze ends at 2.32m -> 5.12 px into 3rd block
				return IBlock.getVoxelShapeByDirection(0.3, 0, 6.5, 15.7, 5.5, 9.5, facing);
			case MIDDLE:
				return IBlock.getVoxelShapeByDirection(0.3, 0, 6.5, 15.7, 16, 9.5, facing);
			case LOWER:
			default:
				// Two legs up to 0.77m + lower part of cabinet box
				final VoxelShape leftLeg = IBlock.getVoxelShapeByDirection(0.3, 0, 7, 1.5, 16, 9, facing);
				final VoxelShape rightLeg = IBlock.getVoxelShapeByDirection(14.5, 0, 7, 15.7, 16, 9, facing);
				final VoxelShape boxBottom = IBlock.getVoxelShapeByDirection(0.3, 12.3, 6.5, 15.7, 16, 9.5, facing);
				return VoxelShapes.union(VoxelShapes.union(leftLeg, rightLeg), boxBottom);
		}
	}

	@Override
	public VoxelShape getCollisionShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return getOutlineShape2(state, world, pos, context);
	}

	@Override
	public BlockEntityExtension createBlockEntity(BlockPos blockPos, BlockState blockState) {
		final IBlock.EnumThird third = IBlock.getStatePropertySafe(blockState, THIRD);
		if (third == IBlock.EnumThird.LOWER) {
			return new BlockEntityTimetableCabinet(blockPos, blockState);
		}
		return null;
	}
}
