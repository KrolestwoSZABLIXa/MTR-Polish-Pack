package pl.szablix.mtrpolishpids.block.entity;

import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.CompoundTag;
import org.mtr.mapping.mapper.BlockEntityExtension;
import pl.szablix.mtrpolishpids.MTRPolishPIDS;

public class BlockEntityStationSign extends BlockEntityExtension {

	public static final int MOUNT_SUSPENDED = 0;
	public static final int MOUNT_WALL = 1;
	public static final int MOUNT_FREESTANDING = 2;

	private static final String KEY_STATION_NAME = "station_name";
	private static final String KEY_WIDTH_BLOCKS = "width_blocks";
	private static final String KEY_MOUNT_TYPE = "mount_type";
	private static final String KEY_BACKLIT = "backlit";
	private static final String KEY_AUTO_WIDTH = "auto_width";
	private static final String KEY_SHOW_TRAIN_ICON = "show_train_icon";

	private String stationName = "Warszawa Centralna";
	private int widthBlocks = 2;
	private int mountType = MOUNT_SUSPENDED;
	private boolean backlit = false;
	private boolean autoWidth = true;
	private boolean showTrainIcon = false;

	public BlockEntityStationSign(BlockPos pos, BlockState state) {
		super(MTRPolishPIDS.BLOCK_ENTITY_TYPE_STATION_SIGN.get(), pos, state);
	}

	@Override
	public void readCompoundTag(CompoundTag compoundTag) {
		super.readCompoundTag(compoundTag);
		stationName = compoundTag.contains(KEY_STATION_NAME) ? compoundTag.getString(KEY_STATION_NAME) : "Warszawa Centralna";
		widthBlocks = compoundTag.contains(KEY_WIDTH_BLOCKS) ? Math.max(2, Math.min(3, compoundTag.getInt(KEY_WIDTH_BLOCKS))) : 2;
		mountType = compoundTag.contains(KEY_MOUNT_TYPE) ? Math.max(0, Math.min(2, compoundTag.getInt(KEY_MOUNT_TYPE))) : MOUNT_SUSPENDED;
		backlit = compoundTag.contains(KEY_BACKLIT) && compoundTag.getBoolean(KEY_BACKLIT);
		autoWidth = !compoundTag.contains(KEY_AUTO_WIDTH) || compoundTag.getBoolean(KEY_AUTO_WIDTH);
		showTrainIcon = compoundTag.contains(KEY_SHOW_TRAIN_ICON) && compoundTag.getBoolean(KEY_SHOW_TRAIN_ICON);
	}

	@Override
	public void writeCompoundTag(CompoundTag compoundTag) {
		super.writeCompoundTag(compoundTag);
		compoundTag.putString(KEY_STATION_NAME, stationName);
		compoundTag.putInt(KEY_WIDTH_BLOCKS, widthBlocks);
		compoundTag.putInt(KEY_MOUNT_TYPE, mountType);
		compoundTag.putBoolean(KEY_BACKLIT, backlit);
		compoundTag.putBoolean(KEY_AUTO_WIDTH, autoWidth);
		compoundTag.putBoolean(KEY_SHOW_TRAIN_ICON, showTrainIcon);
	}

	public String getStationName() {
		return stationName;
	}

	public void setStationName(String stationName) {
		this.stationName = (stationName == null || stationName.trim().isEmpty()) ? "Warszawa Centralna" : stationName.trim();
		markDirty2();
	}

	public int getWidthBlocks() {
		return widthBlocks;
	}

	public void setWidthBlocks(int widthBlocks) {
		this.widthBlocks = Math.max(2, Math.min(3, widthBlocks));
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

	public boolean isAutoWidth() {
		return autoWidth;
	}

	public void setAutoWidth(boolean autoWidth) {
		this.autoWidth = autoWidth;
		markDirty2();
	}

	public boolean isShowTrainIcon() {
		return showTrainIcon;
	}

	public void setShowTrainIcon(boolean showTrainIcon) {
		this.showTrainIcon = showTrainIcon;
		markDirty2();
	}

	/**
	 * Computes consistent half-width (in blocks/meters) for both renderer and block hitbox.
	 */
	public float computeHalfWidth() {
		if (!autoWidth) {
			return (widthBlocks == 3) ? 2.00f : 1.50f;
		}
		final int len = Math.max(5, stationName.length());
		final float extraIcon = showTrainIcon ? 0.55f : 0.0f;
		final float half = (len * 0.195f + 0.85f + extraIcon) / 2.0f;
		return Math.max(1.25f, Math.min(3.60f, half));
	}

	/**
	 * Exact CitySign-style post offset (guaranteed within Minecraft's [-16, 32] voxel hitbox range).
	 */
	public float computePostOffset() {
		return Math.min(1.38f, Math.max(0.55f, computeHalfWidth() * 0.65f));
	}
}
