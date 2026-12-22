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
							signEntity.isBacklit(),
							signEntity.isAutoWidth(),
							signEntity.isShowTrainIcon()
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
		float halfW = 1.50f;
		final BlockEntity entity = world.getBlockEntity(pos);
		if (entity != null && entity.data instanceof BlockEntityStationSign) {
			final BlockEntityStationSign sign = (BlockEntityStationSign) entity.data;
			mountType = sign.getMountType();
			halfW = sign.computeHalfWidth();
		}

		if (mountType == BlockEntityStationSign.MOUNT_WALL) {
			return IBlock.getVoxelShapeByDirection(0, 2.5, 13.5, 16, 13.5, 16.0, facing);
		} else if (mountType == BlockEntityStationSign.MOUNT_FREESTANDING) {
			// Exact unclamped hitbox directly on the two flush outer posts — 100% open underneath!
			final double postPx = (halfW + 0.055) * 16.0;
			final VoxelShape post1 = PKPShapeHelper.createRotatedBox(8.0 - postPx - 1.0, 0, 6.8, 8.0 - postPx + 1.0, 16, 9.2, facing);
			final VoxelShape post2 = PKPShapeHelper.createRotatedBox(8.0 + postPx - 1.0, 0, 6.8, 8.0 + postPx + 1.0, 16, 9.2, facing);
			return VoxelShapes.union(post1, post2);
		} else {
			return IBlock.getVoxelShapeByDirection(0, 1.2, 7.2, 16, 16.0, 8.8, facing);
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
