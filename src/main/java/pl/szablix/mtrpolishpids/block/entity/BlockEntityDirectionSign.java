package pl.szablix.mtrpolishpids.block.entity;

import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.CompoundTag;
import org.mtr.mapping.mapper.BlockEntityExtension;
import pl.szablix.mtrpolishpids.MTRPolishPIDS;

public class BlockEntityDirectionSign extends BlockEntityExtension {

	public static final int PRESET_PLATFORM = 0;   // peron X / platform
	public static final int PRESET_PLATFORMS = 1;  // perony 1, 2 / platforms
	public static final int PRESET_EXIT = 2;       // wyjście / exit (+ optional white street strip)
	public static final int PRESET_UNDERPASS = 3;  // przejście pod torami / underpass
	public static final int PRESET_CUSTOM = 4;     // custom PL / EN

	public static final int ARROW_LEFT = 0;
	public static final int ARROW_RIGHT = 1;
	public static final int ARROW_UP = 2;
	public static final int ARROW_DOWN = 3;
	public static final int ARROW_UP_LEFT = 4;
	public static final int ARROW_UP_RIGHT = 5;
	public static final int ARROW_NONE = 6;

	public static final int MOUNT_WALL = 0;
	public static final int MOUNT_SUSPENDED = 1;

	private static final String KEY_PRESET = "preset";
	private static final String KEY_ARROW = "arrow_dir";
	private static final String KEY_MAIN_TEXT = "main_text";
	private static final String KEY_SUB_TEXT = "sub_text";
	private static final String KEY_MOUNT = "mount_type";
	private static final String KEY_BACKLIT = "backlit";
	private static final String KEY_SHOW_TRAIN_ICON = "show_train_icon";

	private int preset = PRESET_PLATFORM;
	private int arrowDir = ARROW_UP;
	private String mainText = "1";
	private String subText = "";
	private int mountType = MOUNT_WALL;
	private boolean backlit = false;
	private boolean showTrainIcon = true;

	public BlockEntityDirectionSign(BlockPos pos, BlockState state) {
		super(MTRPolishPIDS.BLOCK_ENTITY_TYPE_DIRECTION_SIGN.get(), pos, state);
	}

	@Override
	public void readCompoundTag(CompoundTag compoundTag) {
		super.readCompoundTag(compoundTag);
		preset = compoundTag.contains(KEY_PRESET) ? Math.max(0, Math.min(4, compoundTag.getInt(KEY_PRESET))) : PRESET_PLATFORM;
		arrowDir = compoundTag.contains(KEY_ARROW) ? Math.max(0, Math.min(6, compoundTag.getInt(KEY_ARROW))) : ARROW_UP;
		mainText = compoundTag.contains(KEY_MAIN_TEXT) ? compoundTag.getString(KEY_MAIN_TEXT) : "1";
		subText = compoundTag.contains(KEY_SUB_TEXT) ? compoundTag.getString(KEY_SUB_TEXT) : "";
		mountType = compoundTag.contains(KEY_MOUNT) ? Math.max(0, Math.min(1, compoundTag.getInt(KEY_MOUNT))) : MOUNT_WALL;
		backlit = compoundTag.contains(KEY_BACKLIT) && compoundTag.getBoolean(KEY_BACKLIT);
		showTrainIcon = !compoundTag.contains(KEY_SHOW_TRAIN_ICON) || compoundTag.getBoolean(KEY_SHOW_TRAIN_ICON);
	}

	@Override
	public void writeCompoundTag(CompoundTag compoundTag) {
		super.writeCompoundTag(compoundTag);
		compoundTag.putInt(KEY_PRESET, preset);
		compoundTag.putInt(KEY_ARROW, arrowDir);
		compoundTag.putString(KEY_MAIN_TEXT, mainText);
		compoundTag.putString(KEY_SUB_TEXT, subText);
		compoundTag.putInt(KEY_MOUNT, mountType);
		compoundTag.putBoolean(KEY_BACKLIT, backlit);
		compoundTag.putBoolean(KEY_SHOW_TRAIN_ICON, showTrainIcon);
	}

	public int getPreset() {
		return preset;
	}

	public void setPreset(int preset) {
		this.preset = Math.max(0, Math.min(4, preset));
		markDirty2();
	}

	public int getArrowDir() {
		return arrowDir;
	}

	public void setArrowDir(int arrowDir) {
		this.arrowDir = Math.max(0, Math.min(6, arrowDir));
		markDirty2();
	}

	public String getMainText() {
		return mainText;
	}

	public void setMainText(String mainText) {
		this.mainText = mainText == null ? "" : mainText.trim();
		markDirty2();
	}

	public String getSubText() {
		return subText;
	}

	public void setSubText(String subText) {
		this.subText = subText == null ? "" : subText.trim();
		markDirty2();
	}

	public int getMountType() {
		return mountType;
	}

	public void setMountType(int mountType) {
		this.mountType = Math.max(0, Math.min(1, mountType));
		markDirty2();
	}

	public boolean isBacklit() {
		return backlit;
	}

	public void setBacklit(boolean backlit) {
		this.backlit = backlit;
		markDirty2();
	}

	public boolean isShowTrainIcon() {
		return showTrainIcon;
	}

	public void setShowTrainIcon(boolean showTrainIcon) {
		this.showTrainIcon = showTrainIcon;
		markDirty2();
	}
}
