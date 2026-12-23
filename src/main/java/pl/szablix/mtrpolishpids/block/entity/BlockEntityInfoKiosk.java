package pl.szablix.mtrpolishpids.block.entity;

import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.CompoundTag;
import org.mtr.mapping.mapper.BlockEntityExtension;
import pl.szablix.mtrpolishpids.MTRPolishPIDS;

public class BlockEntityInfoKiosk extends BlockEntityExtension {

	public static final int MODE_DEPARTURES = 0;
	public static final int MODE_ARRIVALS = 1;

	private static final String KEY_MODE_FRONT = "mode_front";
	private static final String KEY_MODE_BACK = "mode_back";
	private static final String KEY_TWO_SIDED = "two_sided";
	private static final String KEY_PLATFORM_FILTER = "platform_filter";
	private static final String KEY_ROUTE_FILTER = "route_filter";
	private static final String KEY_FOOTER_TEXT = "footer_text";

	private int modeFront = MODE_DEPARTURES;
	private int modeBack = MODE_ARRIVALS;
	private boolean twoSided = true;
	private String platformFilter = "";
	private String routeFilter = "";
	private String footerText = "";

	public BlockEntityInfoKiosk(BlockPos pos, BlockState state) {
		super(MTRPolishPIDS.BLOCK_ENTITY_TYPE_INFOKIOSK.get(), pos, state);
	}

	@Override
	public void readCompoundTag(CompoundTag compoundTag) {
		super.readCompoundTag(compoundTag);
		modeFront = compoundTag.contains(KEY_MODE_FRONT) ? Math.max(0, Math.min(1, compoundTag.getInt(KEY_MODE_FRONT))) : MODE_DEPARTURES;
		modeBack = compoundTag.contains(KEY_MODE_BACK) ? Math.max(0, Math.min(1, compoundTag.getInt(KEY_MODE_BACK))) : MODE_ARRIVALS;
		twoSided = !compoundTag.contains(KEY_TWO_SIDED) || compoundTag.getBoolean(KEY_TWO_SIDED);
		platformFilter = compoundTag.contains(KEY_PLATFORM_FILTER) ? compoundTag.getString(KEY_PLATFORM_FILTER) : "";
		routeFilter = compoundTag.contains(KEY_ROUTE_FILTER) ? compoundTag.getString(KEY_ROUTE_FILTER) : "";
		footerText = compoundTag.contains(KEY_FOOTER_TEXT) ? compoundTag.getString(KEY_FOOTER_TEXT) : "";
	}

	@Override
	public void writeCompoundTag(CompoundTag compoundTag) {
		super.writeCompoundTag(compoundTag);
		compoundTag.putInt(KEY_MODE_FRONT, modeFront);
		compoundTag.putInt(KEY_MODE_BACK, modeBack);
		compoundTag.putBoolean(KEY_TWO_SIDED, twoSided);
		compoundTag.putString(KEY_PLATFORM_FILTER, platformFilter);
		compoundTag.putString(KEY_ROUTE_FILTER, routeFilter);
		compoundTag.putString(KEY_FOOTER_TEXT, footerText);
	}

	public int getModeFront() {
		return modeFront;
	}

	public void setModeFront(int modeFront) {
		this.modeFront = Math.max(0, Math.min(1, modeFront));
		markDirty2();
	}

	public int getModeBack() {
		return modeBack;
	}

	public void setModeBack(int modeBack) {
		this.modeBack = Math.max(0, Math.min(1, modeBack));
		markDirty2();
	}

	public boolean isTwoSided() {
		return twoSided;
	}

	public void setTwoSided(boolean twoSided) {
		this.twoSided = twoSided;
		markDirty2();
	}

	public String getPlatformFilter() {
		return platformFilter;
	}

	public void setPlatformFilter(String platformFilter) {
		this.platformFilter = platformFilter == null ? "" : platformFilter.trim();
		markDirty2();
	}

	public String getRouteFilter() {
		return routeFilter;
	}

	public void setRouteFilter(String routeFilter) {
		this.routeFilter = routeFilter == null ? "" : routeFilter.trim();
		markDirty2();
	}

	public String getFooterText() {
		return footerText;
	}

	public void setFooterText(String footerText) {
		this.footerText = footerText == null ? "" : footerText.trim();
		markDirty2();
	}
}
