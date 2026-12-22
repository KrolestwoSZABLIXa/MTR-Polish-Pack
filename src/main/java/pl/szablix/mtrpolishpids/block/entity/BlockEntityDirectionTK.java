package pl.szablix.mtrpolishpids.block.entity;

import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.CompoundTag;
import org.mtr.mapping.mapper.BlockEntityExtension;
import pl.szablix.mtrpolishpids.MTRPolishPIDS;

public class BlockEntityDirectionTK extends BlockEntityExtension {

	public static final int MOUNT_SUSPENDED = 0;
	public static final int MOUNT_FREESTANDING = 1;
	public static final int MOUNT_WALL = 2;

	private static final String KEY_LEFT_CITIES = "left_cities";
	private static final String KEY_RIGHT_CITIES = "right_cities";
	private static final String KEY_MOUNT_TYPE = "mount_type";
	private static final String KEY_BACKLIT = "backlit";

	private String leftCities = "Opole";
	private String rightCities = "Zielona G\u00f3ra";
	private int mountType = MOUNT_SUSPENDED;
	private boolean backlit = false;

	public BlockEntityDirectionTK(BlockPos pos, BlockState state) {
		super(MTRPolishPIDS.BLOCK_ENTITY_TYPE_DIRECTION_TK.get(), pos, state);
	}

	@Override
	public void readCompoundTag(CompoundTag compoundTag) {
		super.readCompoundTag(compoundTag);
		leftCities = compoundTag.contains(KEY_LEFT_CITIES) ? compoundTag.getString(KEY_LEFT_CITIES) : "Opole";
		rightCities = compoundTag.contains(KEY_RIGHT_CITIES) ? compoundTag.getString(KEY_RIGHT_CITIES) : "Zielona G\u00f3ra";
		mountType = compoundTag.contains(KEY_MOUNT_TYPE) ? Math.max(0, Math.min(2, compoundTag.getInt(KEY_MOUNT_TYPE))) : MOUNT_SUSPENDED;
		backlit = compoundTag.contains(KEY_BACKLIT) && compoundTag.getBoolean(KEY_BACKLIT);
	}

	@Override
	public void writeCompoundTag(CompoundTag compoundTag) {
		super.writeCompoundTag(compoundTag);
		compoundTag.putString(KEY_LEFT_CITIES, leftCities);
		compoundTag.putString(KEY_RIGHT_CITIES, rightCities);
		compoundTag.putInt(KEY_MOUNT_TYPE, mountType);
		compoundTag.putBoolean(KEY_BACKLIT, backlit);
	}

	public String getLeftCities() {
		return leftCities;
	}

	public void setLeftCities(String leftCities) {
		this.leftCities = leftCities == null ? "" : leftCities.trim();
		markDirty2();
	}

	public String getRightCities() {
		return rightCities;
	}

	public void setRightCities(String rightCities) {
		this.rightCities = rightCities == null ? "" : rightCities.trim();
		markDirty2();
	}

	public int getMountType() {
		return mountType;
	}

	public void setMountType(int mountType) {
		this.mountType = Math.max(0, Math.min(2, mountType));
		markDirty2();
	}

	public boolean isBacklit() {
		return backlit;
	}

	public void setBacklit(boolean backlit) {
		this.backlit = backlit;
		markDirty2();
	}
}
