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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityPlatformSign;
import pl.szablix.mtrpolishpids.packet.PacketOpenPlatformSignConfigScreen;

import java.util.List;

public class BlockPlatformSign extends BlockExtension implements DirectionHelper, BlockWithEntity, IBlock {

	public BlockPlatformSign() {
		super(BlockHelper.createBlockSettings(false, false));
		setDefaultState2(getDefaultState2().with(new Property<>(FACING.data), Direction.NORTH.data));
	}

	@Override
	public ActionResult onUse2(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		return IBlock.checkHoldingBrush(world, player, () -> {
			final BlockEntity entity = world.getBlockEntity(pos);
			if (entity != null && entity.data instanceof BlockEntityPlatformSign) {
				final BlockEntityPlatformSign signEntity = (BlockEntityPlatformSign) entity.data;
				if (!world.isClient()) {
					signEntity.markDirty2();
					MTRPolishPIDS.REGISTRY.sendPacketToClient(ServerPlayerEntity.cast(player), new PacketOpenPlatformSignConfigScreen(
							pos,
							signEntity.getSignMode(),
							signEntity.getWingsMode(),
							signEntity.getLeftTop(),
							signEntity.getLeftMid(),
							signEntity.getLeftBottom(),
							signEntity.getRightTop(),
							signEntity.getRightMid(),
							signEntity.getRightBottom(),
							signEntity.isShowPole(),
							signEntity.isAutoMtr(),
							signEntity.isBacklit(),
							signEntity.getSelectedPlatformId()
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
	public void onPlaced2(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack itemStack) {
		if (!world.isClient()) {
			final BlockEntity entity = world.getBlockEntity(pos);
			if (entity != null && entity.data instanceof BlockEntityPlatformSign) {
				final BlockEntityPlatformSign ps = (BlockEntityPlatformSign) entity.data;
				if (ps.getSignMode() == BlockEntityPlatformSign.MODE_WIDE_PNT && ps.getWingsMode() == BlockEntityPlatformSign.WINGS_BOTH) {
					final Direction facing = IBlock.getStatePropertySafe(state, FACING);
					BlockSignHitboxPart.syncUpperHitboxes(world, pos, facing, true);
				}
			}
		}
		super.onPlaced2(world, pos, state, placer, itemStack);
	}

	@Override
	public void onBreak2(World world, BlockPos pos, BlockState state, PlayerEntity player) {
		if (!world.isClient()) {
			final Direction facing = IBlock.getStatePropertySafe(state, FACING);
			BlockSignHitboxPart.syncUpperHitboxes(world, pos, facing, false);
		}
		super.onBreak2(world, pos, state, player);
	}

	@Override
	public VoxelShape getOutlineShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		final Direction facing = IBlock.getStatePropertySafe(state, FACING);
		int mode = BlockEntityPlatformSign.MODE_PLATFORM_TRACK;
		int wings = BlockEntityPlatformSign.WINGS_BOTH;
		boolean showPole = true;
		final BlockEntity entity = world.getBlockEntity(pos);
		if (entity != null && entity.data instanceof BlockEntityPlatformSign) {
			final BlockEntityPlatformSign sign = (BlockEntityPlatformSign) entity.data;
			mode = sign.getSignMode();
			wings = sign.getWingsMode();
			showPole = sign.isShowPole();
		}

		if (mode == BlockEntityPlatformSign.MODE_WIDE_PNT) {
			if (wings == BlockEntityPlatformSign.WINGS_BOTH) {
				if (world.getBlockState(pos.up(2)).isOf(MTRPolishPIDS.BLOCK_SIGN_HITBOX_PART.get())) {
					return VoxelShapes.empty();
				}
				return IBlock.getVoxelShapeByDirection(4, 0, 7, 12, 4, 9, facing);
			} else if (wings == BlockEntityPlatformSign.WINGS_LEFT) {
				return IBlock.getVoxelShapeByDirection(0, 1.5, 7.2, 16, 16, 8.8, facing);
			} else if (wings == BlockEntityPlatformSign.WINGS_WALL) {
				return IBlock.getVoxelShapeByDirection(0, 3.0, 13.5, 16, 13.0, 16.0, facing);
			} else {
				final VoxelShape board = IBlock.getVoxelShapeByDirection(0, 6.0, 7.2, 16, 16.0, 8.8, facing);
				return showPole ? VoxelShapes.union(board, IBlock.getVoxelShapeByDirection(6.75, 0, 6.75, 9.25, 6.0, 9.25, facing)) : board;
			}
		}

		final double y1;
		final double y2;
		if (mode == BlockEntityPlatformSign.MODE_PLATFORM_TRACK_SECTOR) {
			y1 = 0.0;
			y2 = 16.0;
		} else if (mode == BlockEntityPlatformSign.MODE_PLATFORM_TRACK || mode == BlockEntityPlatformSign.MODE_TRACK_SECTOR) {
			y1 = 1.8;
			y2 = 14.2;
		} else {
			y1 = 4.8;
			y2 = 11.2;
		}

		if (wings == BlockEntityPlatformSign.WINGS_WALL) {
			return IBlock.getVoxelShapeByDirection(0, y1, 13.5, 16, y2, 16.0, facing);
		}

		final boolean effectivePole = (wings == BlockEntityPlatformSign.WINGS_BOTH) || showPole;
		if (!effectivePole) {
			// Side-mounted flush to neighboring block edge without any center pole hitbox
			return IBlock.getVoxelShapeByDirection(0.0, y1, 7.2, 16.0, y2, 8.8, facing);
		}

		final double x1 = (wings == BlockEntityPlatformSign.WINGS_RIGHT) ? 6.75 : 0.0;
		final double x2 = (wings == BlockEntityPlatformSign.WINGS_LEFT) ? 9.25 : 16.0;
		VoxelShape shape = IBlock.getVoxelShapeByDirection(x1, y1, 7.2, x2, y2, 8.8, facing);
		shape = VoxelShapes.union(shape, IBlock.getVoxelShapeByDirection(6.75, 0, 6.75, 9.25, 16, 9.25, facing));
		return shape;
	}

	@Override
	public VoxelShape getCollisionShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		final BlockEntity entity = world.getBlockEntity(pos);
		if (entity != null && entity.data instanceof BlockEntityPlatformSign) {
			final BlockEntityPlatformSign sign = (BlockEntityPlatformSign) entity.data;
			if (sign.getSignMode() == BlockEntityPlatformSign.MODE_WIDE_PNT && sign.getWingsMode() == BlockEntityPlatformSign.WINGS_BOTH) {
				return VoxelShapes.empty();
			}
		}
		return getOutlineShape2(state, world, pos, context);
	}

	@Override
	public BlockEntityExtension createBlockEntity(BlockPos blockPos, BlockState blockState) {
		return new BlockEntityPlatformSign(blockPos, blockState);
	}
}
