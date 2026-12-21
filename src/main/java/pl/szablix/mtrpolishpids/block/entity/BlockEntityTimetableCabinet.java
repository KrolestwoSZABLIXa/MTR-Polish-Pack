package pl.szablix.mtrpolishpids.block.entity;

import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.CompoundTag;
import org.mtr.mapping.mapper.BlockEntityExtension;
import pl.szablix.mtrpolishpids.MTRPolishPIDS;

public class BlockEntityTimetableCabinet extends BlockEntityExtension {

	public static final int FRIEZE_STATION = 0; // G+Tn30
	public static final int FRIEZE_INFO = 1;    // G+I

	public static final int POSTER_DEPARTURES = 0; // Yellow Odjazdy
	public static final int POSTER_ARRIVALS = 1;   // White Przyjazdy
	public static final int POSTER_INFO = 2;       // Passenger Info

	private static final String KEY_STATION_NAME = "station_name";
	private static final String KEY_LOGO_TEXT = "logo_text";
	private static final String KEY_FRIEZE_MODE = "frieze_mode";
	private static final String KEY_POSTER_FRONT = "poster_front";
	private static final String KEY_POSTER_BACK = "poster_back";
	private static final String KEY_TWO_SIDED = "two_sided";

	private String stationName = "Bydgoszcz Wsch\u00f3d";
	private String logoText = "PKP PLK";
	private int friezeMode = FRIEZE_STATION;
	private int posterFront = POSTER_DEPARTURES;
	private int posterBack = POSTER_ARRIVALS;
	private boolean twoSided = true;

	public BlockEntityTimetableCabinet(BlockPos pos, BlockState state) {
		super(MTRPolishPIDS.BLOCK_ENTITY_TYPE_TIMETABLE_CABINET.get(), pos, state);
	}

	@Override
	public void readCompoundTag(CompoundTag compoundTag) {
		super.readCompoundTag(compoundTag);
		stationName = compoundTag.contains(KEY_STATION_NAME) ? compoundTag.getString(KEY_STATION_NAME) : "Bydgoszcz Wsch\u00f3d";
		logoText = compoundTag.contains(KEY_LOGO_TEXT) ? compoundTag.getString(KEY_LOGO_TEXT) : "PKP PLK";
		friezeMode = compoundTag.contains(KEY_FRIEZE_MODE) ? Math.max(0, Math.min(1, compoundTag.getInt(KEY_FRIEZE_MODE))) : FRIEZE_STATION;
		posterFront = compoundTag.contains(KEY_POSTER_FRONT) ? Math.max(0, Math.min(2, compoundTag.getInt(KEY_POSTER_FRONT))) : POSTER_DEPARTURES;
		posterBack = compoundTag.contains(KEY_POSTER_BACK) ? Math.max(0, Math.min(2, compoundTag.getInt(KEY_POSTER_BACK))) : POSTER_ARRIVALS;
		twoSided = !compoundTag.contains(KEY_TWO_SIDED) || compoundTag.getBoolean(KEY_TWO_SIDED);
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
		this.logoText = (logoText == null || logoText.trim().isEmpty()) ? "PKP PLK" : logoText.trim();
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
		this.posterFront = Math.max(0, Math.min(2, posterFront));
		markDirty2();
	}

	public int getPosterBack() {
		return posterBack;
	}

	public void setPosterBack(int posterBack) {
		this.posterBack = Math.max(0, Math.min(2, posterBack));
		markDirty2();
	}

	public boolean isTwoSided() {
		return twoSided;
	}

	public void setTwoSided(boolean twoSided) {
		this.twoSided = twoSided;
		markDirty2();
	}
}
