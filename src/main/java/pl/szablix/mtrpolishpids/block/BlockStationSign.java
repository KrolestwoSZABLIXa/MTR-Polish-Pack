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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityStationSign;
import pl.szablix.mtrpolishpids.packet.PacketOpenStationSignConfigScreen;

import java.util.List;

public class BlockStationSign extends BlockExtension implements DirectionHelper, BlockWithEntity, IBlock {

	public BlockStationSign() {
		super(BlockHelper.createBlockSettings(false, false));
		setDefaultState2(getDefaultState2().with(new Property<>(FACING.data), Direction.NORTH.data));
	}

	@Override
	public ActionResult onUse2(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		return IBlock.checkHoldingBrush(world, player, () -> {
			final BlockEntity entity = world.getBlockEntity(pos);
			if (entity != null && entity.data instanceof BlockEntityStationSign) {
				final BlockEntityStationSign signEntity = (BlockEntityStationSign) entity.data;
				if (!world.isClient()) {
					signEntity.markDirty2();
					MTRPolishPIDS.REGISTRY.sendPacketToClient(ServerPlayerEntity.cast(player), new PacketOpenStationSignConfigScreen(
							pos,
							signEntity.getStationName(),
							signEntity.getWidthBlocks(),
							signEntity.getMountType(),
							signEntity.isBacklit()
					));
				}
			}
		});
	}

	@Override
	public BlockState getPlacementState2(ItemPlacementContext ctx) {
		final Direction facing = ctx.getPlayerFacing().getOpposite();
		return getDefaultState2().with(new Property<>(FACING.data), facing.data);
	}

	@Override
	public void addBlockProperties(List<HolderBase<?>> properties) {
		properties.add(FACING);
	}

	@Override
	public VoxelShape getOutlineShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		final Direction facing = IBlock.getStatePropertySafe(state, FACING);
		int mountType = BlockEntityStationSign.MOUNT_SUSPENDED;
		final BlockEntity entity = world.getBlockEntity(pos);
		if (entity != null && entity.data instanceof BlockEntityStationSign) {
			mountType = ((BlockEntityStationSign) entity.data).getMountType();
		}

		if (mountType == BlockEntityStationSign.MOUNT_WALL) {
			return IBlock.getVoxelShapeByDirection(0, 3, 0, 16, 13, 3, facing);
		} else if (mountType == BlockEntityStationSign.MOUNT_FREESTANDING) {
			return IBlock.getVoxelShapeByDirection(0, 0, 6, 16, 16, 10, facing);
		} else {
			return IBlock.getVoxelShapeByDirection(0, 1, 6, 16, 16, 10, facing);
		}
	}

	@Override
	public VoxelShape getCollisionShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return getOutlineShape2(state, world, pos, context);
	}

	@Override
	public BlockEntityExtension createBlockEntity(BlockPos blockPos, BlockState blockState) {
		return new BlockEntityStationSign(blockPos, blockState);
	}
}
