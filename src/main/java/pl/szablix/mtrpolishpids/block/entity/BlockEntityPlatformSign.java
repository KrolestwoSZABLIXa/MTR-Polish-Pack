package pl.szablix.mtrpolishpids.block.entity;

import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.CompoundTag;
import org.mtr.mapping.mapper.BlockEntityExtension;
import pl.szablix.mtrpolishpids.MTRPolishPIDS;

public class BlockEntityPlatformSign extends BlockEntityExtension {

	public static final int MODE_PLATFORM_TRACK = 0;
	public static final int MODE_TRACK_SECTOR = 1;
	public static final int MODE_PLATFORM_ONLY = 2;
	public static final int MODE_SECTOR_ONLY = 3;

	public static final int WINGS_BOTH = 0;
	public static final int WINGS_LEFT = 1;
	public static final int WINGS_RIGHT = 2;

	private static final String KEY_MODE = "sign_mode";
	private static final String KEY_WINGS = "wings_mode";
	private static final String KEY_LEFT_TOP = "left_top";
	private static final String KEY_LEFT_BOTTOM = "left_bottom";
	private static final String KEY_RIGHT_TOP = "right_top";
	private static final String KEY_RIGHT_BOTTOM = "right_bottom";
	private static final String KEY_SHOW_POLE = "show_pole";

	private int signMode = MODE_PLATFORM_TRACK;
	private int wingsMode = WINGS_BOTH;
	private String leftTop = "2";
	private String leftBottom = "1";
	private String rightTop = "2";
	private String rightBottom = "3";
	private boolean showPole = true;

	public BlockEntityPlatformSign(BlockPos pos, BlockState state) {
		super(MTRPolishPIDS.BLOCK_ENTITY_TYPE_PLATFORM_SIGN.get(), pos, state);
	}

	@Override
	public void readCompoundTag(CompoundTag compoundTag) {
		super.readCompoundTag(compoundTag);
		signMode = compoundTag.contains(KEY_MODE) ? Math.max(0, Math.min(3, compoundTag.getInt(KEY_MODE))) : MODE_PLATFORM_TRACK;
		wingsMode = compoundTag.contains(KEY_WINGS) ? Math.max(0, Math.min(2, compoundTag.getInt(KEY_WINGS))) : WINGS_BOTH;
		leftTop = compoundTag.contains(KEY_LEFT_TOP) ? compoundTag.getString(KEY_LEFT_TOP) : "2";
		leftBottom = compoundTag.contains(KEY_LEFT_BOTTOM) ? compoundTag.getString(KEY_LEFT_BOTTOM) : "1";
		rightTop = compoundTag.contains(KEY_RIGHT_TOP) ? compoundTag.getString(KEY_RIGHT_TOP) : "2";
		rightBottom = compoundTag.contains(KEY_RIGHT_BOTTOM) ? compoundTag.getString(KEY_RIGHT_BOTTOM) : "3";
		showPole = !compoundTag.contains(KEY_SHOW_POLE) || compoundTag.getBoolean(KEY_SHOW_POLE);
	}

	@Override
	public void writeCompoundTag(CompoundTag compoundTag) {
		super.writeCompoundTag(compoundTag);
		compoundTag.putInt(KEY_MODE, signMode);
		compoundTag.putInt(KEY_WINGS, wingsMode);
		compoundTag.putString(KEY_LEFT_TOP, leftTop);
		compoundTag.putString(KEY_LEFT_BOTTOM, leftBottom);
		compoundTag.putString(KEY_RIGHT_TOP, rightTop);
		compoundTag.putString(KEY_RIGHT_BOTTOM, rightBottom);
		compoundTag.putBoolean(KEY_SHOW_POLE, showPole);
	}

	public int getSignMode() {
		return signMode;
	}

	public void setSignMode(int signMode) {
		this.signMode = Math.max(0, Math.min(3, signMode));
		markDirty2();
	}

	public int getWingsMode() {
		return wingsMode;
	}

	public void setWingsMode(int wingsMode) {
		this.wingsMode = Math.max(0, Math.min(2, wingsMode));
		markDirty2();
	}

	public String getLeftTop() {
		return leftTop;
	}

	public void setLeftTop(String leftTop) {
		this.leftTop = (leftTop == null || leftTop.trim().isEmpty()) ? "1" : leftTop.trim();
		markDirty2();
	}

	public String getLeftBottom() {
		return leftBottom;
	}

	public void setLeftBottom(String leftBottom) {
		this.leftBottom = (leftBottom == null || leftBottom.trim().isEmpty()) ? "1" : leftBottom.trim();
		markDirty2();
	}

	public String getRightTop() {
		return rightTop;
	}

	public void setRightTop(String rightTop) {
		this.rightTop = (rightTop == null || rightTop.trim().isEmpty()) ? "1" : rightTop.trim();
		markDirty2();
	}

	public String getRightBottom() {
		return rightBottom;
	}

	public void setRightBottom(String rightBottom) {
		this.rightBottom = (rightBottom == null || rightBottom.trim().isEmpty()) ? "2" : rightBottom.trim();
		markDirty2();
	}

	public boolean isShowPole() {
		return showPole;
	}

	public void setShowPole(boolean showPole) {
		this.showPole = showPole;
		markDirty2();
	}
}
