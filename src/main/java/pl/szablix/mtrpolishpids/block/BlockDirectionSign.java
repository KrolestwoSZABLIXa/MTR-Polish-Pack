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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityDirectionSign;
import pl.szablix.mtrpolishpids.packet.PacketOpenDirectionSignConfigScreen;

import java.util.List;

/**
 * PKP PLK Ipi-2 (§ 19-20) Wall / Underpass Directional Platform Entrance & Exit Sign.
 */
public class BlockDirectionSign extends BlockExtension implements DirectionHelper, BlockWithEntity, IBlock {

	public BlockDirectionSign() {
		super(BlockHelper.createBlockSettings(false, false));
		setDefaultState2(getDefaultState2().with(new Property<>(FACING.data), Direction.NORTH.data));
	}

	@Override
	public ActionResult onUse2(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		return IBlock.checkHoldingBrush(world, player, () -> {
			final BlockEntity entity = world.getBlockEntity(pos);
			if (entity != null && entity.data instanceof BlockEntityDirectionSign) {
				final BlockEntityDirectionSign sign = (BlockEntityDirectionSign) entity.data;
				if (!world.isClient()) {
					sign.markDirty2();
					MTRPolishPIDS.REGISTRY.sendPacketToClient(ServerPlayerEntity.cast(player), new PacketOpenDirectionSignConfigScreen(
							pos,
							sign.getPreset(),
							sign.getArrowDir(),
							sign.getMainText(),
							sign.getSubText(),
							sign.getMountType(),
							sign.isBacklit(),
							sign.isShowTrainIcon()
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
		int mount = BlockEntityDirectionSign.MOUNT_WALL;
		final BlockEntity entity = world.getBlockEntity(pos);
		if (entity != null && entity.data instanceof BlockEntityDirectionSign) {
			mount = ((BlockEntityDirectionSign) entity.data).getMountType();
		}
		if (mount == BlockEntityDirectionSign.MOUNT_SUSPENDED) {
			return IBlock.getVoxelShapeByDirection(0, 4.0, 7.2, 16, 16.0, 8.8, facing);
		}
		// Renderer places wall sign at local -Z (zCenter=-0.47), which maps to z=14.0..16.0 in getVoxelShapeByDirection
		return IBlock.getVoxelShapeByDirection(0, 3.5, 14.0, 16, 12.5, 16.0, facing);
	}

	@Override
	public VoxelShape getCollisionShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return getOutlineShape2(state, world, pos, context);
	}

	@Override
	public BlockEntityExtension createBlockEntity(BlockPos blockPos, BlockState blockState) {
		return new BlockEntityDirectionSign(blockPos, blockState);
	}
}
