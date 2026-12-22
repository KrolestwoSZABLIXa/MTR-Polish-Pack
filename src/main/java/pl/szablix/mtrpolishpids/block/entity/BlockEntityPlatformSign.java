package pl.szablix.mtrpolishpids.block.entity;

import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.CompoundTag;
import org.mtr.mapping.mapper.BlockEntityExtension;
import pl.szablix.mtrpolishpids.MTRPolishPIDS;

public class BlockEntityPlatformSign extends BlockEntityExtension {

	public static final int MODE_PLATFORM_TRACK = 0;        // 2 rows: peron + tor
	public static final int MODE_TRACK_SECTOR = 1;          // 2 rows: tor + sektor
	public static final int MODE_PLATFORM_TRACK_SECTOR = 2; // 3 rows: peron + tor + sektor
	public static final int MODE_PLATFORM_ONLY = 3;         // 1 row: peron
	public static final int MODE_TRACK_ONLY = 4;            // 1 row: tor
	public static final int MODE_SECTOR_ONLY = 5;           // 1 row: sektor
	public static final int MODE_WIDE_PNT = 6;              // Full-span Ipi-2 PNT: Tor | Peron | Tor

	public static final int WINGS_BOTH = 0;
	public static final int WINGS_LEFT = 1;
	public static final int WINGS_RIGHT = 2;
	public static final int WINGS_WALL = 3;

	private static final String KEY_MODE = "sign_mode";
	private static final String KEY_WINGS = "wings_mode";
	private static final String KEY_LEFT_TOP = "left_top";
	private static final String KEY_LEFT_MID = "left_mid";
	private static final String KEY_LEFT_BOTTOM = "left_bottom";
	private static final String KEY_RIGHT_TOP = "right_top";
	private static final String KEY_RIGHT_MID = "right_mid";
	private static final String KEY_RIGHT_BOTTOM = "right_bottom";
	private static final String KEY_SHOW_POLE = "show_pole";
	private static final String KEY_AUTO_MTR = "auto_mtr";
	private static final String KEY_BACKLIT = "backlit";
	private static final String KEY_SELECTED_PLATFORM_ID = "selected_platform_id";

	private int signMode = MODE_PLATFORM_TRACK;
	private int wingsMode = WINGS_BOTH;
	private String leftTop = "2";
	private String leftMid = "1";
	private String leftBottom = "A";
	private String rightTop = "2";
	private String rightMid = "3";
	private String rightBottom = "A";
	private boolean showPole = true;
	private boolean autoMtr = false;
	private boolean backlit = false;
	private long selectedPlatformId = 0L;

	public BlockEntityPlatformSign(BlockPos pos, BlockState state) {
		super(MTRPolishPIDS.BLOCK_ENTITY_TYPE_PLATFORM_SIGN.get(), pos, state);
	}

	@Override
	public void readCompoundTag(CompoundTag compoundTag) {
		super.readCompoundTag(compoundTag);
		signMode = compoundTag.contains(KEY_MODE) ? Math.max(0, Math.min(6, compoundTag.getInt(KEY_MODE))) : MODE_PLATFORM_TRACK;
		wingsMode = compoundTag.contains(KEY_WINGS) ? Math.max(0, Math.min(3, compoundTag.getInt(KEY_WINGS))) : WINGS_BOTH;
		leftTop = compoundTag.contains(KEY_LEFT_TOP) ? compoundTag.getString(KEY_LEFT_TOP) : "2";
		leftMid = compoundTag.contains(KEY_LEFT_MID) ? compoundTag.getString(KEY_LEFT_MID) : "1";
		leftBottom = compoundTag.contains(KEY_LEFT_BOTTOM) ? compoundTag.getString(KEY_LEFT_BOTTOM) : "A";
		rightTop = compoundTag.contains(KEY_RIGHT_TOP) ? compoundTag.getString(KEY_RIGHT_TOP) : "2";
		rightMid = compoundTag.contains(KEY_RIGHT_MID) ? compoundTag.getString(KEY_RIGHT_MID) : "3";
		rightBottom = compoundTag.contains(KEY_RIGHT_BOTTOM) ? compoundTag.getString(KEY_RIGHT_BOTTOM) : "A";
		showPole = !compoundTag.contains(KEY_SHOW_POLE) || compoundTag.getBoolean(KEY_SHOW_POLE);
		autoMtr = compoundTag.contains(KEY_AUTO_MTR) && compoundTag.getBoolean(KEY_AUTO_MTR);
		backlit = compoundTag.contains(KEY_BACKLIT) && compoundTag.getBoolean(KEY_BACKLIT);
		selectedPlatformId = compoundTag.contains(KEY_SELECTED_PLATFORM_ID) ? compoundTag.getLong(KEY_SELECTED_PLATFORM_ID) : 0L;
	}

	@Override
	public void writeCompoundTag(CompoundTag compoundTag) {
		super.writeCompoundTag(compoundTag);
		compoundTag.putInt(KEY_MODE, signMode);
		compoundTag.putInt(KEY_WINGS, wingsMode);
		compoundTag.putString(KEY_LEFT_TOP, leftTop);
		compoundTag.putString(KEY_LEFT_MID, leftMid);
		compoundTag.putString(KEY_LEFT_BOTTOM, leftBottom);
		compoundTag.putString(KEY_RIGHT_TOP, rightTop);
		compoundTag.putString(KEY_RIGHT_MID, rightMid);
		compoundTag.putString(KEY_RIGHT_BOTTOM, rightBottom);
		compoundTag.putBoolean(KEY_SHOW_POLE, showPole);
		compoundTag.putBoolean(KEY_AUTO_MTR, autoMtr);
		compoundTag.putBoolean(KEY_BACKLIT, backlit);
		compoundTag.putLong(KEY_SELECTED_PLATFORM_ID, selectedPlatformId);
	}

	public int getSignMode() {
		return signMode;
	}

	public void setSignMode(int signMode) {
		this.signMode = Math.max(0, Math.min(6, signMode));
		markDirty2();
	}

	public int getWingsMode() {
		return wingsMode;
	}

	public void setWingsMode(int wingsMode) {
		this.wingsMode = Math.max(0, Math.min(3, wingsMode));
		markDirty2();
	}

	public String getLeftTop() {
		return leftTop;
	}

	public void setLeftTop(String leftTop) {
		this.leftTop = (leftTop == null || leftTop.trim().isEmpty()) ? "1" : leftTop.trim();
		markDirty2();
	}

	public String getLeftMid() {
		return leftMid;
	}

	public void setLeftMid(String leftMid) {
		this.leftMid = (leftMid == null || leftMid.trim().isEmpty()) ? "1" : leftMid.trim();
		markDirty2();
	}

	public String getLeftBottom() {
		return leftBottom;
	}

	public void setLeftBottom(String leftBottom) {
		this.leftBottom = (leftBottom == null || leftBottom.trim().isEmpty()) ? "A" : leftBottom.trim();
		markDirty2();
	}

	public String getRightTop() {
		return rightTop;
	}

	public void setRightTop(String rightTop) {
		this.rightTop = (rightTop == null || rightTop.trim().isEmpty()) ? "1" : rightTop.trim();
		markDirty2();
	}

	public String getRightMid() {
		return rightMid;
	}

	public void setRightMid(String rightMid) {
		this.rightMid = (rightMid == null || rightMid.trim().isEmpty()) ? "2" : rightMid.trim();
		markDirty2();
	}

	public String getRightBottom() {
		return rightBottom;
	}

	public void setRightBottom(String rightBottom) {
		this.rightBottom = (rightBottom == null || rightBottom.trim().isEmpty()) ? "A" : rightBottom.trim();
		markDirty2();
	}

	public boolean isShowPole() {
		return showPole;
	}

	public void setShowPole(boolean showPole) {
		this.showPole = showPole;
		markDirty2();
	}

	public boolean isAutoMtr() {
		return autoMtr;
	}

	public void setAutoMtr(boolean autoMtr) {
		this.autoMtr = autoMtr;
		markDirty2();
	}

	public boolean isBacklit() {
		return backlit;
	}

	public void setBacklit(boolean backlit) {
		this.backlit = backlit;
		markDirty2();
	}

	public long getSelectedPlatformId() {
		return selectedPlatformId;
	}

	public void setSelectedPlatformId(long selectedPlatformId) {
		this.selectedPlatformId = selectedPlatformId;
		markDirty2();
	}
}
