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
							signEntity.isAutoWidth()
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
		float halfW = 1.35f;
		final BlockEntity entity = world.getBlockEntity(pos);
		if (entity != null && entity.data instanceof BlockEntityStationSign) {
			final BlockEntityStationSign sign = (BlockEntityStationSign) entity.data;
			mountType = sign.getMountType();
			halfW = sign.computeHalfWidth();
		}

		final double halfWPx = Math.min(24.0, Math.max(8.0, halfW * 16.0));
		if (mountType == BlockEntityStationSign.MOUNT_WALL) {
			// Renderer places wall panel at local -Z (zCenter=-0.455), which maps to z=13.5..16.0 in getVoxelShapeByDirection
			return IBlock.getVoxelShapeByDirection(8.0 - halfWPx, 3.0, 13.5, 8.0 + halfWPx, 13.0, 16.0, facing);
		} else if (mountType == BlockEntityStationSign.MOUNT_FREESTANDING) {
			// Two outer posts only — completely open space underneath the board!
			final double postPx = (halfW + 0.055f) * 16.0;
			final VoxelShape leftPost = IBlock.getVoxelShapeByDirection(8.0 - postPx - 1.0, 0, 7.0, 8.0 - postPx + 1.0, 16, 9.0, facing);
			final VoxelShape rightPost = IBlock.getVoxelShapeByDirection(8.0 + postPx - 1.0, 0, 7.0, 8.0 + postPx + 1.0, 16, 9.0, facing);
			return VoxelShapes.union(leftPost, rightPost);
		} else {
			// Suspended board (y=0.14..0.76 + struts to 1.0)
			return IBlock.getVoxelShapeByDirection(8.0 - halfWPx, 2.2, 7.2, 8.0 + halfWPx, 16.0, 8.8, facing);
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
