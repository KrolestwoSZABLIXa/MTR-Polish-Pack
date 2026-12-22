package pl.szablix.mtrpolishpids.block.entity;

import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.CompoundTag;
import org.mtr.mapping.mapper.BlockEntityExtension;
import pl.szablix.mtrpolishpids.MTRPolishPIDS;

public class BlockEntityTimetableCabinet extends BlockEntityExtension {

	public static final int FRIEZE_STATION = 0; // G+Tn30
	public static final int FRIEZE_INFO = 1;    // G+I

	public static final int POSTER_DEPARTURES = 0;           // Yellow Odjazdy
	public static final int POSTER_ARRIVALS = 1;             // White Przyjazdy
	public static final int POSTER_INFO = 2;                 // Passenger Info
	public static final int POSTER_ROUTE_MAP = 3;            // MTR Route Map (route_sign_wall style)
	public static final int POSTER_DEPARTURES_WITH_MAP = 4;  // Yellow Odjazdy + 1 panel MTR Route Map

	private static final String KEY_STATION_NAME = "station_name";
	private static final String KEY_LOGO_TEXT = "logo_text";
	private static final String KEY_FRIEZE_MODE = "frieze_mode";
	private static final String KEY_POSTER_FRONT = "poster_front";
	private static final String KEY_POSTER_BACK = "poster_back";
	private static final String KEY_TWO_SIDED = "two_sided";
	private static final String KEY_PANEL_COUNT = "panel_count";
	private static final String KEY_PLATFORM_FILTER = "platform_filter";
	private static final String KEY_ROUTE_FILTER = "route_filter";
	private static final String KEY_BACKLIT = "backlit";
	private static final String KEY_SHOW_TRAIN_ICON = "show_train_icon";
	private static final String KEY_ROUTE_MAP_PLATFORM_ID = "route_map_platform_id";
	private static final String KEY_ROUTE_MAP_PLATFORM_BACK_ID = "route_map_platform_back_id";

	private String stationName = "Bydgoszcz Wsch\u00f3d";
	private String logoText = "";
	private int friezeMode = FRIEZE_STATION;
	private int posterFront = POSTER_DEPARTURES;
	private int posterBack = POSTER_ARRIVALS;
	private boolean twoSided = true;
	private int panelCount = 1; // 1, 2, or 3 panels
	private String platformFilter = "";
	private String routeFilter = "";
	private boolean backlit = false;
	private boolean showTrainIcon = false;
	private long routeMapPlatformId = 0L;
	private long routeMapPlatformBackId = 0L;

	public BlockEntityTimetableCabinet(BlockPos pos, BlockState state) {
		super(MTRPolishPIDS.BLOCK_ENTITY_TYPE_TIMETABLE_CABINET.get(), pos, state);
	}

	@Override
	public void readCompoundTag(CompoundTag compoundTag) {
		super.readCompoundTag(compoundTag);
		stationName = compoundTag.contains(KEY_STATION_NAME) ? compoundTag.getString(KEY_STATION_NAME) : "Bydgoszcz Wsch\u00f3d";
		logoText = compoundTag.contains(KEY_LOGO_TEXT) ? compoundTag.getString(KEY_LOGO_TEXT) : "";
		friezeMode = compoundTag.contains(KEY_FRIEZE_MODE) ? Math.max(0, Math.min(1, compoundTag.getInt(KEY_FRIEZE_MODE))) : FRIEZE_STATION;
		posterFront = compoundTag.contains(KEY_POSTER_FRONT) ? Math.max(0, Math.min(4, compoundTag.getInt(KEY_POSTER_FRONT))) : POSTER_DEPARTURES;
		posterBack = compoundTag.contains(KEY_POSTER_BACK) ? Math.max(0, Math.min(4, compoundTag.getInt(KEY_POSTER_BACK))) : POSTER_ARRIVALS;
		twoSided = !compoundTag.contains(KEY_TWO_SIDED) || compoundTag.getBoolean(KEY_TWO_SIDED);
		panelCount = compoundTag.contains(KEY_PANEL_COUNT) ? Math.max(1, Math.min(3, compoundTag.getInt(KEY_PANEL_COUNT))) : 1;
		platformFilter = compoundTag.contains(KEY_PLATFORM_FILTER) ? compoundTag.getString(KEY_PLATFORM_FILTER) : "";
		routeFilter = compoundTag.contains(KEY_ROUTE_FILTER) ? compoundTag.getString(KEY_ROUTE_FILTER) : "";
		backlit = compoundTag.contains(KEY_BACKLIT) && compoundTag.getBoolean(KEY_BACKLIT);
		showTrainIcon = compoundTag.contains(KEY_SHOW_TRAIN_ICON) && compoundTag.getBoolean(KEY_SHOW_TRAIN_ICON);
		routeMapPlatformId = compoundTag.contains(KEY_ROUTE_MAP_PLATFORM_ID) ? compoundTag.getLong(KEY_ROUTE_MAP_PLATFORM_ID) : 0L;
		routeMapPlatformBackId = compoundTag.contains(KEY_ROUTE_MAP_PLATFORM_BACK_ID) ? compoundTag.getLong(KEY_ROUTE_MAP_PLATFORM_BACK_ID) : 0L;
	}

	@Override
	public void writeCompoundTag(CompoundTag compoundTag) {
		super.writeCompoundTag(compoundTag);
		compoundTag.putString(KEY_STATION_NAME, stationName);
		compoundTag.putString(KEY_LOGO_TEXT, logoText);
		compoundTag.putInt(KEY_FRIEZE_MODE, friezeMode);
		compoundTag.putInt(KEY_POSTER_FRONT, posterFront);
		compoundTag.putInt(KEY_POSTER_BACK, posterBack);
		compoundTag.putBoolean(KEY_TWO_SIDED, twoSided);
		compoundTag.putInt(KEY_PANEL_COUNT, panelCount);
		compoundTag.putString(KEY_PLATFORM_FILTER, platformFilter);
		compoundTag.putString(KEY_ROUTE_FILTER, routeFilter);
		compoundTag.putBoolean(KEY_BACKLIT, backlit);
		compoundTag.putBoolean(KEY_SHOW_TRAIN_ICON, showTrainIcon);
		compoundTag.putLong(KEY_ROUTE_MAP_PLATFORM_ID, routeMapPlatformId);
		compoundTag.putLong(KEY_ROUTE_MAP_PLATFORM_BACK_ID, routeMapPlatformBackId);
	}

	public String getStationName() {
		return stationName;
	}

	public void setStationName(String stationName) {
		this.stationName = (stationName == null || stationName.trim().isEmpty()) ? "Bydgoszcz Wsch\u00f3d" : stationName.trim();
		markDirty2();
	}

	public String getLogoText() {
		return logoText;
	}

	public void setLogoText(String logoText) {
		this.logoText = logoText == null ? "" : logoText.trim();
		markDirty2();
	}

	public int getFriezeMode() {
		return friezeMode;
	}

	public void setFriezeMode(int friezeMode) {
		this.friezeMode = Math.max(0, Math.min(1, friezeMode));
		markDirty2();
	}

	public int getPosterFront() {
		return posterFront;
	}

	public void setPosterFront(int posterFront) {
		this.posterFront = Math.max(0, Math.min(4, posterFront));
		markDirty2();
	}

	public int getPosterBack() {
		return posterBack;
	}

	public void setPosterBack(int posterBack) {
		this.posterBack = Math.max(0, Math.min(4, posterBack));
		markDirty2();
	}

	public boolean isTwoSided() {
		return twoSided;
	}

	public void setTwoSided(boolean twoSided) {
		this.twoSided = twoSided;
		markDirty2();
	}

	public int getPanelCount() {
		return panelCount;
	}

	public void setPanelCount(int panelCount) {
		this.panelCount = Math.max(1, Math.min(3, panelCount));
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

	public long getRouteMapPlatformId() {
		return routeMapPlatformId;
	}

	public void setRouteMapPlatformId(long routeMapPlatformId) {
		this.routeMapPlatformId = routeMapPlatformId;
		markDirty2();
	}

	public long getRouteMapPlatformBackId() {
		return routeMapPlatformBackId;
	}

	public void setRouteMapPlatformBackId(long routeMapPlatformBackId) {
		this.routeMapPlatformBackId = routeMapPlatformBackId;
		markDirty2();
	}
}
