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
	public void onPlaced2(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack itemStack) {
		if (!world.isClient()) {
			final BlockEntity entity = world.getBlockEntity(pos);
			if (entity != null && entity.data instanceof BlockEntityStationSign) {
				if (((BlockEntityStationSign) entity.data).getMountType() == BlockEntityStationSign.MOUNT_FREESTANDING) {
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
		int mountType = BlockEntityStationSign.MOUNT_SUSPENDED;
		final BlockEntity entity = world.getBlockEntity(pos);
		if (entity != null && entity.data instanceof BlockEntityStationSign) {
			mountType = ((BlockEntityStationSign) entity.data).getMountType();
		}

		if (mountType == BlockEntityStationSign.MOUNT_WALL) {
			return IBlock.getVoxelShapeByDirection(0, 2.5, 13.5, 16, 13.5, 16.0, facing);
		} else if (mountType == BlockEntityStationSign.MOUNT_FREESTANDING) {
			// Hitbox lives on the upper board itself (pkp_sign_part at y+2)!
			if (world.getBlockState(pos.up(2)).isOf(MTRPolishPIDS.BLOCK_SIGN_HITBOX_PART.get())) {
				return VoxelShapes.empty();
			}
			// Fallback tiny clickable spot only for legacy already-placed signs before first brush click
			return IBlock.getVoxelShapeByDirection(4, 0, 7, 12, 4, 9, facing);
		} else {
			return IBlock.getVoxelShapeByDirection(0, 1.2, 7.2, 16, 16.0, 8.8, facing);
		}
	}

	@Override
	public VoxelShape getCollisionShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		final BlockEntity entity = world.getBlockEntity(pos);
		if (entity != null && entity.data instanceof BlockEntityStationSign) {
			if (((BlockEntityStationSign) entity.data).getMountType() == BlockEntityStationSign.MOUNT_FREESTANDING) {
				return VoxelShapes.empty();
			}
		}
		return getOutlineShape2(state, world, pos, context);
	}

	@Override
	public BlockEntityExtension createBlockEntity(BlockPos blockPos, BlockState blockState) {
		return new BlockEntityStationSign(blockPos, blockState);
	}
}
