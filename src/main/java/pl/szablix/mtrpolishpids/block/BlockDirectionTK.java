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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityDirectionTK;
import pl.szablix.mtrpolishpids.packet.PacketOpenDirectionTKConfigScreen;

import java.util.List;

/**
 * PKP PLK Ipi-2 (§ 18) Train Direction Board (TK):
 * "kierunek / direction" with left & right destination cities and MTR auto-direction detection.
 */
public class BlockDirectionTK extends BlockExtension implements DirectionHelper, BlockWithEntity, IBlock {

	public BlockDirectionTK() {
		super(BlockHelper.createBlockSettings(false, false));
		setDefaultState2(getDefaultState2().with(new Property<>(FACING.data), Direction.NORTH.data));
	}

	@Override
	public ActionResult onUse2(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		return IBlock.checkHoldingBrush(world, player, () -> {
			final BlockEntity entity = world.getBlockEntity(pos);
			if (entity != null && entity.data instanceof BlockEntityDirectionTK) {
				final BlockEntityDirectionTK tk = (BlockEntityDirectionTK) entity.data;
				if (!world.isClient()) {
					tk.markDirty2();
					MTRPolishPIDS.REGISTRY.sendPacketToClient(ServerPlayerEntity.cast(player), new PacketOpenDirectionTKConfigScreen(
							pos,
							tk.getLeftCities(),
							tk.getRightCities(),
							tk.getMountType(),
							tk.isBacklit()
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
			if (entity != null && entity.data instanceof BlockEntityDirectionTK) {
				if (((BlockEntityDirectionTK) entity.data).getMountType() == BlockEntityDirectionTK.MOUNT_FREESTANDING) {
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
		int mount = BlockEntityDirectionTK.MOUNT_SUSPENDED;
		final BlockEntity entity = world.getBlockEntity(pos);
		if (entity != null && entity.data instanceof BlockEntityDirectionTK) {
			mount = ((BlockEntityDirectionTK) entity.data).getMountType();
		}
		if (mount == BlockEntityDirectionTK.MOUNT_WALL) {
			return IBlock.getVoxelShapeByDirection(0, 1.5, 13.5, 16, 14.5, 16.0, facing);
		} else if (mount == BlockEntityDirectionTK.MOUNT_FREESTANDING) {
			if (world.getBlockState(pos.up(2)).isOf(MTRPolishPIDS.BLOCK_SIGN_HITBOX_PART.get())) {
				return VoxelShapes.empty();
			}
			return IBlock.getVoxelShapeByDirection(4, 0, 7, 12, 4, 9, facing);
		}
		return IBlock.getVoxelShapeByDirection(0, 0.5, 7.2, 16, 16.0, 8.8, facing);
	}

	@Override
	public VoxelShape getCollisionShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		final BlockEntity entity = world.getBlockEntity(pos);
		if (entity != null && entity.data instanceof BlockEntityDirectionTK) {
			if (((BlockEntityDirectionTK) entity.data).getMountType() == BlockEntityDirectionTK.MOUNT_FREESTANDING) {
				return VoxelShapes.empty();
			}
		}
		return getOutlineShape2(state, world, pos, context);
	}

	@Override
	public BlockEntityExtension createBlockEntity(BlockPos blockPos, BlockState blockState) {
		return new BlockEntityDirectionTK(blockPos, blockState);
	}
}
