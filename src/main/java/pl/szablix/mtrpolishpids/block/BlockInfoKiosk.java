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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityInfoKiosk;
import pl.szablix.mtrpolishpids.client.PKPClientPacketHelper;
import pl.szablix.mtrpolishpids.packet.PacketOpenInfoKioskConfigScreen;

import java.util.List;

/**
 * PKP PLK Platform Info Kiosk (DYSTEN style):
 * 3-block tall (~2.82m) live departure/arrival LCD totem with working analog clock.
 */
public class BlockInfoKiosk extends BlockExtension implements DirectionHelper, BlockWithEntity, IBlock {

	public BlockInfoKiosk() {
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
			if (entity != null && entity.data instanceof BlockEntityInfoKiosk) {
				final BlockEntityInfoKiosk kiosk = (BlockEntityInfoKiosk) entity.data;
				if (!world.isClient()) {
					kiosk.markDirty2();
					MTRPolishPIDS.REGISTRY.sendPacketToClient(ServerPlayerEntity.cast(player), new PacketOpenInfoKioskConfigScreen(
							rootPos,
							kiosk.getModeFront(),
							kiosk.getModeBack(),
							kiosk.isTwoSided(),
							kiosk.getPlatformFilter(),
							kiosk.getRouteFilter(),
							kiosk.getFooterText()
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
					// Flags: 2 (NOTIFY_LISTENERS) | 16 (FORCE_STATE) | 32 (SKIP_DROPS) = 50
					// Avoids triggering getStateForNeighborUpdate on LOWER before creative break finishes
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
		final double yMax = (third == IBlock.EnumThird.UPPER) ? 13.2 : 16.0;
		return IBlock.getVoxelShapeByDirection(0.0, 0.0, 5.1, 16.0, yMax, 10.9, facing);
	}

	@Override
	public VoxelShape getCollisionShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return getOutlineShape2(state, world, pos, context);
	}

	@Override
	public BlockEntityExtension createBlockEntity(BlockPos blockPos, BlockState blockState) {
		final IBlock.EnumThird third = IBlock.getStatePropertySafe(blockState, THIRD);
		if (third == IBlock.EnumThird.LOWER) {
			return new BlockEntityInfoKiosk(blockPos, blockState);
		}
		return null;
	}
}
