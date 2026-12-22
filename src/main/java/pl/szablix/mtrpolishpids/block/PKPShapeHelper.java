package pl.szablix.mtrpolishpids.block;

import org.mtr.mapping.holder.Block;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.VoxelShape;

/**
 * Rotates cuboid VoxelShapes by Direction WITHOUT clamping coordinates to [0, 16],
 * allowing wide multi-block signs to have exact, 1:1 hitboxes on their outer posts
 * while keeping the space underneath completely open.
 */
public final class PKPShapeHelper {

	private PKPShapeHelper() {
	}

	/**
	 * Creates a VoxelShape rotated to match {@code facing} (same orientation convention as IBlock.getVoxelShapeByDirection,
	 * but without clamping x1/x2/z1/z2 to [0, 16]).
	 */
	public static VoxelShape createRotatedBox(double x1, double y1, double z1, double x2, double y2, double z2, Direction facing) {
		final double minX = Math.min(x1, x2);
		final double maxX = Math.max(x1, x2);
		final double minY = Math.min(y1, y2);
		final double maxY = Math.max(y1, y2);
		final double minZ = Math.min(z1, z2);
		final double maxZ = Math.max(z1, z2);

		switch (facing) {
			case SOUTH:
				return Block.createCuboidShape(16.0 - maxX, minY, 16.0 - maxZ, 16.0 - minX, maxY, 16.0 - minZ);
			case EAST:
				return Block.createCuboidShape(16.0 - maxZ, minY, minX, 16.0 - minZ, maxY, maxX);
			case WEST:
				return Block.createCuboidShape(minZ, minY, 16.0 - maxX, maxZ, maxY, 16.0 - minX);
			case NORTH:
			default:
				return Block.createCuboidShape(minX, minY, minZ, maxX, maxY, maxZ);
		}
	}
}
