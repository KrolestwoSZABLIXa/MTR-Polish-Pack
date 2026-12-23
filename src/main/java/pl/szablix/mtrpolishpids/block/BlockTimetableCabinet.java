package pl.szablix.mtrpolishpids.block;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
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
import pl.szablix.mtrpolishpids.client.PKPClientPacketHelper;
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
							cab.isTwoSided(),
							cab.getPanelCount(),
							cab.getPlatformFilter(),
							cab.getRouteFilter(),
							cab.isBacklit(),
							cab.isShowTrainIcon(),
							cab.getRouteMapPlatformId(),
							cab.getRouteMapPlatformBackId()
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
		if (!world.isClient() && player != null && player.isCreative()) {
			final BlockPos rootPos = getRootPos(state, pos);
			final BlockPos[] parts = {rootPos, rootPos.up(), rootPos.up(2)};
			for (BlockPos p : parts) {
				if (!p.equals(pos) && world.getBlockState(p).isOf(new Block(this))) {
					world.setBlockState(p, Blocks.getAirMapped().getDefaultState(), 50);
				}
			}
		}
		super.onBreak2(world, pos, state, player);
	}

	@Override
	public ItemStack getPickStack2(BlockView world, BlockPos pos, BlockState state) {
		final ItemStack stack = super.getPickStack2(world, pos, state);
		final IBlock.EnumThird third = IBlock.getStatePropertySafe(state, THIRD);
		if (third != IBlock.EnumThird.LOWER && FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
			PKPClientPacketHelper.attachBlockEntityNbtIfCtrl(world, getRootPos(state, pos), stack);
		}
		return stack;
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
		int panels = 1;
		final BlockEntity entity = world.getBlockEntity(getRootPos(state, pos));
		if (entity != null && entity.data instanceof BlockEntityTimetableCabinet) {
			panels = ((BlockEntityTimetableCabinet) entity.data).getPanelCount();
		}
		final double halfSpanPx = Math.min(8.0, (0.92 * panels / 2.0) * 16.0);
		final double postWPx = 0.07 * 16.0;
		final double outerLeft = Math.max(0.0, 8.0 - halfSpanPx - postWPx);
		final double outerRight = Math.min(16.0, 8.0 + halfSpanPx + postWPx);

		switch (third) {
			case UPPER:
				return IBlock.getVoxelShapeByDirection(outerLeft, 0, 6.8, outerRight, 8.8, 9.2, facing);
			case MIDDLE:
				return IBlock.getVoxelShapeByDirection(outerLeft, 0, 6.8, outerRight, 16, 9.2, facing);
			case LOWER:
			default:
				final VoxelShape leftLeg = IBlock.getVoxelShapeByDirection(outerLeft, 0, 7.0, outerLeft + postWPx, 16, 9.0, facing);
				final VoxelShape rightLeg = IBlock.getVoxelShapeByDirection(outerRight - postWPx, 0, 7.0, outerRight, 16, 9.0, facing);
				final VoxelShape boxBottom = IBlock.getVoxelShapeByDirection(outerLeft, 13.1, 6.8, outerRight, 16, 9.2, facing);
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
