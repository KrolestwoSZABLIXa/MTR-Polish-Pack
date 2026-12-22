package pl.szablix.mtrpolishpids.block;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import org.mtr.mapping.holder.*;
import org.mtr.mapping.mapper.BlockExtension;
import org.mtr.mapping.mapper.BlockHelper;
import org.mtr.mapping.mapper.DirectionHelper;
import org.mtr.mapping.tool.HolderBase;
import org.mtr.mod.block.IBlock;
import pl.szablix.mtrpolishpids.MTRPolishPIDS;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityDirectionTK;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityPlatformSign;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityStationSign;
import pl.szablix.mtrpolishpids.client.PKPClientPacketHelper;

import java.util.List;

/**
 * Invisible upper-board hitbox proxy block placed at y+2 (center, left, right)
 * for freestanding PKP signs (StationSign, DirectionTK, Wide PNT).
 * Puts the selectable/clickable hitbox directly ON THE BOARD itself, while
 * keeping the ground area underneath 100% unobstructed.
 */
public class BlockSignHitboxPart extends BlockExtension implements DirectionHelper, IBlock {

	public BlockSignHitboxPart() {
		super(BlockHelper.createBlockSettings(false, false));
		setDefaultState2(getDefaultState2().with(new Property<>(FACING.data), Direction.NORTH.data));
	}

	/**
	 * Finds the root freestanding sign BlockPos at y-2 (directly below or 1 block horizontally adjacent).
	 */
	public static BlockPos findRootSign(BlockView world, BlockPos partPos) {
		final BlockPos below2 = partPos.down(2);
		if (isFreestandingSignRoot(world, below2)) {
			return below2;
		}
		final BlockPos[] offsets = {below2.north(), below2.south(), below2.east(), below2.west()};
		for (BlockPos candidate : offsets) {
			if (isFreestandingSignRoot(world, candidate)) {
				return candidate;
			}
		}
		return null;
	}

	private static boolean isFreestandingSignRoot(BlockView world, BlockPos pos) {
		final BlockEntity be = world.getBlockEntity(pos);
		if (be == null) {
			return false;
		}
		if (be.data instanceof BlockEntityStationSign) {
			return ((BlockEntityStationSign) be.data).getMountType() == BlockEntityStationSign.MOUNT_FREESTANDING;
		}
		if (be.data instanceof BlockEntityDirectionTK) {
			return ((BlockEntityDirectionTK) be.data).getMountType() == BlockEntityDirectionTK.MOUNT_FREESTANDING;
		}
		if (be.data instanceof BlockEntityPlatformSign) {
			final BlockEntityPlatformSign ps = (BlockEntityPlatformSign) be.data;
			return ps.getSignMode() == BlockEntityPlatformSign.MODE_WIDE_PNT && ps.getWingsMode() == BlockEntityPlatformSign.WINGS_BOTH;
		}
		return false;
	}

	/**
	 * Spawns or removes the 3 upper-board hitbox blocks at rootPos.up(2) (center, left, right).
	 */
	public static void syncUpperHitboxes(World world, BlockPos rootPos, Direction facing, boolean active) {
		if (world == null || world.isClient()) {
			return;
		}
		final BlockPos center = rootPos.up(2);
		final Direction leftDir = facing.rotateYCounterclockwise();
		final Direction rightDir = facing.rotateYClockwise();
		final BlockPos[] targets = {center, center.offset(leftDir), center.offset(rightDir)};
		final Block partBlock = MTRPolishPIDS.BLOCK_SIGN_HITBOX_PART.get();
		final BlockState partState = partBlock.getDefaultState().with(new Property<>(FACING.data), facing.data);

		for (BlockPos p : targets) {
			final BlockState existing = world.getBlockState(p);
			if (active) {
				if (existing.isAir() || existing.isOf(partBlock)) {
					world.setBlockState(p, partState, 3);
				}
			} else {
				if (existing.isOf(partBlock)) {
					world.setBlockState(p, Blocks.getAirMapped().getDefaultState(), 3);
				}
			}
		}
	}

	@Override
	public ActionResult onUse2(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		final BlockPos rootPos = findRootSign(new BlockView(world.data), pos);
		if (rootPos != null) {
			final BlockState rootState = world.getBlockState(rootPos);
			final Block rootBlock = rootState.getBlock();
			if (rootBlock.data instanceof BlockExtension) {
				return ((BlockExtension) rootBlock.data).onUse2(rootState, world, rootPos, player, hand, hit);
			}
		}
		return ActionResult.PASS;
	}

	@Override
	public void onBreak2(World world, BlockPos pos, BlockState state, PlayerEntity player) {
		if (!world.isClient()) {
			final BlockPos rootPos = findRootSign(new BlockView(world.data), pos);
			if (rootPos != null) {
				final BlockState rootState = world.getBlockState(rootPos);
				final Direction facing = IBlock.getStatePropertySafe(rootState, FACING);
				syncUpperHitboxes(world, rootPos, facing, false);
				world.setBlockState(rootPos, Blocks.getAirMapped().getDefaultState(), 3);
			}
		}
		super.onBreak2(world, pos, state, player);
	}

	@Override
	public ItemStack getPickStack2(BlockView world, BlockPos pos, BlockState state) {
		final BlockPos rootPos = findRootSign(world, pos);
		if (rootPos != null) {
			final BlockState rootState = world.getBlockState(rootPos);
			final ItemStack stack = new ItemStack(new net.minecraft.item.ItemStack(rootState.getBlock().data.asItem()));
			if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
				PKPClientPacketHelper.attachBlockEntityNbtIfCtrl(world, rootPos, stack);
			}
			return stack;
		}
		return super.getPickStack2(world, pos, state);
	}

	@Override
	public void addBlockProperties(List<HolderBase<?>> properties) {
		properties.add(FACING);
	}

	@Override
	public VoxelShape getOutlineShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		final Direction facing = IBlock.getStatePropertySafe(state, FACING);
		// Exact board elevation: y = 2.40..3.08 -> 6.4..16.0 px inside the y+2 block!
		return IBlock.getVoxelShapeByDirection(0, 6.0, 7.0, 16, 16.0, 9.0, facing);
	}

	@Override
	public VoxelShape getCollisionShape2(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return getOutlineShape2(state, world, pos, context);
	}
}
