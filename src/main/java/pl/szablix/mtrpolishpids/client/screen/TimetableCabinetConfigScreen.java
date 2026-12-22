package pl.szablix.mtrpolishpids.client.screen;

import org.mtr.core.data.Platform;
import org.mtr.core.data.Station;
import org.mtr.mapping.holder.BlockEntity;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.ClickableWidget;
import org.mtr.mapping.holder.MinecraftClient;
import org.mtr.mapping.holder.MutableText;
import org.mtr.mapping.holder.Screen;
import org.mtr.mapping.holder.Text;
import org.mtr.mapping.mapper.ButtonWidgetExtension;
import org.mtr.mapping.mapper.CheckboxWidgetExtension;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mapping.mapper.ScreenExtension;
import org.mtr.mapping.mapper.TextFieldWidgetExtension;
import org.mtr.mapping.mapper.TextHelper;
import org.mtr.mapping.tool.TextCase;
import org.mtr.mod.InitClient;
import org.mtr.mod.client.IDrawing;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityTimetableCabinet;
import pl.szablix.mtrpolishpids.client.MTRPolishPIDSClient;
import pl.szablix.mtrpolishpids.client.render.RenderPlatformSign;
import pl.szablix.mtrpolishpids.packet.PacketUpdateTimetableCabinet;

import java.util.List;

public class TimetableCabinetConfigScreen extends ScreenExtension {

	private final BlockPos blockPos;
	private String stationName;
	private String logoText;
	private int friezeMode;
	private int posterFront;
	private int posterBack;
	private boolean twoSided;
	private int panelCount;
	private String platformFilter;
	private String routeFilter;
	private boolean backlit;
	private boolean showTrainIcon;
	private long routeMapPlatformId;
	private long routeMapPlatformBackId;

	private final List<Platform> stationPlatforms;
	private int routeMapFrontIndex = -1;
	private int routeMapBackIndex = -1;

	private final TextFieldWidgetExtension fieldStationName;
	private final ButtonWidgetExtension buttonFetchMtr;
	private ButtonWidgetExtension buttonFriezeMode;
	private ButtonWidgetExtension buttonPanelCount;
	private final TextFieldWidgetExtension fieldPlatformFilter;
	private final TextFieldWidgetExtension fieldRouteFilter;
	private ButtonWidgetExtension buttonPosterFront;
	private ButtonWidgetExtension buttonPosterBack;
	private ButtonWidgetExtension buttonRouteMapFront;
	private ButtonWidgetExtension buttonRouteMapBack;
	private final CheckboxWidgetExtension checkboxTwoSided;
	private final CheckboxWidgetExtension checkboxBacklit;
	private final CheckboxWidgetExtension checkboxTrainIcon;
	private final ButtonWidgetExtension buttonSave;
	private final ButtonWidgetExtension buttonCancel;

	public TimetableCabinetConfigScreen(BlockPos blockPos, String stationName, String logoText, int friezeMode, int posterFront, int posterBack, boolean twoSided, int panelCount, String platformFilter, String routeFilter, boolean backlit, boolean showTrainIcon, long routeMapPlatformId, long routeMapPlatformBackId) {
		super(TextHelper.translatable("gui.mtr_polish_pack.cabinet_title"));
		this.blockPos = blockPos;
		this.stationName = stationName;
		this.logoText = logoText == null ? "" : logoText;
		this.friezeMode = Math.max(0, Math.min(1, friezeMode));
		this.posterFront = Math.max(0, Math.min(4, posterFront));
		this.posterBack = Math.max(0, Math.min(4, posterBack));
		this.twoSided = twoSided;
		this.panelCount = Math.max(1, Math.min(3, panelCount));
		this.platformFilter = platformFilter == null ? "" : platformFilter;
		this.routeFilter = routeFilter == null ? "" : routeFilter;
		this.backlit = backlit;
		this.showTrainIcon = showTrainIcon;
		this.routeMapPlatformId = routeMapPlatformId;
		this.routeMapPlatformBackId = routeMapPlatformBackId;

		this.stationPlatforms = RenderPlatformSign.getStationPlatforms(blockPos);
		for (int i = 0; i < stationPlatforms.size(); i++) {
			final long id = stationPlatforms.get(i).getId();
			if (routeMapPlatformId != 0L && id == routeMapPlatformId) {
				routeMapFrontIndex = i;
			}
			if (routeMapPlatformBackId != 0L && id == routeMapPlatformBackId) {
				routeMapBackIndex = i;
			}
		}

		fieldStationName = new TextFieldWidgetExtension(0, 0, 0, 18, 60, TextCase.DEFAULT, null, null);
		buttonFetchMtr = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.mtr_polish_pack.fetch_mtr_station"), button -> {
			final Station station = InitClient.findStation(blockPos);
			if (station != null && !station.getName().isEmpty()) {
				final String clean = station.getName().split("\\|")[0].trim();
				if (!clean.isEmpty()) {
					fieldStationName.setText2(clean);
				}
			}
		});

		buttonFriezeMode = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getFriezeKey()), button -> {
			this.friezeMode = (this.friezeMode + 1) % 2;
			this.buttonFriezeMode.setMessage2(Text.cast(TextHelper.translatable(getFriezeKey())));
		});
		buttonPanelCount = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getPanelCountKey()), button -> {
			this.panelCount = (this.panelCount % 3) + 1;
			this.buttonPanelCount.setMessage2(Text.cast(TextHelper.translatable(getPanelCountKey())));
		});

		fieldPlatformFilter = new TextFieldWidgetExtension(0, 0, 0, 18, 40, TextCase.DEFAULT, null, null);
		fieldRouteFilter = new TextFieldWidgetExtension(0, 0, 0, 18, 60, TextCase.DEFAULT, null, null);

		buttonPosterFront = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getPosterKey(true, this.posterFront)), button -> {
			this.posterFront = (this.posterFront + 1) % 5;
			this.buttonPosterFront.setMessage2(Text.cast(TextHelper.translatable(getPosterKey(true, this.posterFront))));
			updateMapButtonVisibility();
		});
		buttonPosterBack = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getPosterKey(false, this.posterBack)), button -> {
			this.posterBack = (this.posterBack + 1) % 5;
			this.buttonPosterBack.setMessage2(Text.cast(TextHelper.translatable(getPosterKey(false, this.posterBack))));
			updateMapButtonVisibility();
		});
		buttonRouteMapFront = new ButtonWidgetExtension(0, 0, 0, 20, getRouteMapLabel(true), button -> {
			saveFieldsToState();
			MinecraftClient.getInstance().openScreen(new Screen(new PlatformPickerScreen(
					this,
					stationPlatforms,
					this.routeMapPlatformId,
					"gui.mtr_polish_pack.route_map_platform_auto",
					picked -> {
						this.routeMapPlatformId = picked == null ? 0L : picked.getId();
						this.routeMapFrontIndex = picked == null ? -1 : stationPlatforms.indexOf(picked);
					}
			)));
		});
		buttonRouteMapBack = new ButtonWidgetExtension(0, 0, 0, 20, getRouteMapLabel(false), button -> {
			saveFieldsToState();
			MinecraftClient.getInstance().openScreen(new Screen(new PlatformPickerScreen(
					this,
					stationPlatforms,
					this.routeMapPlatformBackId,
					"gui.mtr_polish_pack.route_map_platform_auto",
					picked -> {
						this.routeMapPlatformBackId = picked == null ? 0L : picked.getId();
						this.routeMapBackIndex = picked == null ? -1 : stationPlatforms.indexOf(picked);
					}
			)));
		});

		checkboxTwoSided = new CheckboxWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), twoSided, checked -> {
			this.twoSided = checked;
			this.buttonPosterBack.setVisibleMapped(checked);
			updateMapButtonVisibility();
		});
		checkboxBacklit = new CheckboxWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), backlit, checked -> this.backlit = checked);
		checkboxTrainIcon = new CheckboxWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), showTrainIcon, checked -> this.showTrainIcon = checked);

		buttonSave = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.mtr_polish_pack.save"), button -> {
			String name = fieldStationName.getText2().trim();
			if (name.isEmpty()) {
				name = "Bydgoszcz Wsch\u00f3d";
			}
			final String pFilter = fieldPlatformFilter.getText2().trim();
			final String rFilter = fieldRouteFilter.getText2().trim();
			final boolean ts = checkboxTwoSided.isChecked2();
			final boolean bl = checkboxBacklit.isChecked2();
			final boolean icon = checkboxTrainIcon.isChecked2();
			final BlockEntity entity = MinecraftClient.getInstance().getWorldMapped().getBlockEntity(blockPos);
			if (entity != null && entity.data instanceof BlockEntityTimetableCabinet) {
				final BlockEntityTimetableCabinet cab = (BlockEntityTimetableCabinet) entity.data;
				cab.setStationName(name);
				cab.setLogoText(this.logoText);
				cab.setFriezeMode(this.friezeMode);
				cab.setPosterFront(this.posterFront);
				cab.setPosterBack(this.posterBack);
				cab.setTwoSided(ts);
				cab.setPanelCount(this.panelCount);
				cab.setPlatformFilter(pFilter);
				cab.setRouteFilter(rFilter);
				cab.setBacklit(bl);
				cab.setShowTrainIcon(icon);
				cab.setRouteMapPlatformId(this.routeMapPlatformId);
				cab.setRouteMapPlatformBackId(this.routeMapPlatformBackId);
			}
			MTRPolishPIDSClient.REGISTRY_CLIENT.sendPacketToServer(new PacketUpdateTimetableCabinet(blockPos, name, this.logoText, this.friezeMode, this.posterFront, this.posterBack, ts, this.panelCount, pFilter, rFilter, bl, icon, this.routeMapPlatformId, this.routeMapPlatformBackId));
			onClose2();
		});
		buttonCancel = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.cancel"), button -> onClose2());
	}

	private void saveFieldsToState() {
		this.stationName = fieldStationName.getText2();
		this.platformFilter = fieldPlatformFilter.getText2();
		this.routeFilter = fieldRouteFilter.getText2();
	}

	private boolean frontUsesRouteMap() {
		return posterFront == BlockEntityTimetableCabinet.POSTER_ROUTE_MAP || posterFront == BlockEntityTimetableCabinet.POSTER_DEPARTURES_WITH_MAP;
	}

	private boolean backUsesRouteMap() {
		return twoSided && (posterBack == BlockEntityTimetableCabinet.POSTER_ROUTE_MAP || posterBack == BlockEntityTimetableCabinet.POSTER_DEPARTURES_WITH_MAP);
	}

	private void updateMapButtonVisibility() {
		final boolean showFront = frontUsesRouteMap();
		final boolean showBack = backUsesRouteMap();
		final int centerX = width / 2;
		final int centerY = height / 2;
		final int y = centerY + 74;

		if (showFront && showBack) {
			IDrawing.setPositionAndWidth(buttonRouteMapFront, centerX - 130, y, 128);
			IDrawing.setPositionAndWidth(buttonRouteMapBack, centerX + 2, y, 128);
		} else if (showFront) {
			IDrawing.setPositionAndWidth(buttonRouteMapFront, centerX - 130, y, 260);
		} else if (showBack) {
			IDrawing.setPositionAndWidth(buttonRouteMapBack, centerX - 130, y, 260);
		}
		buttonRouteMapFront.visible = showFront;
		buttonRouteMapBack.visible = showBack;
	}

	private MutableText getRouteMapLabel(boolean front) {
		final int idx = front ? routeMapFrontIndex : routeMapBackIndex;
		final String prefixKey = front ? "gui.mtr_polish_pack.route_map_front_" : "gui.mtr_polish_pack.route_map_back_";
		if (idx >= 0 && idx < stationPlatforms.size()) {
			final String name = stationPlatforms.get(idx).getName();
			return TextHelper.translatable(prefixKey + "selected", name == null || name.isEmpty() ? "?" : name);
		}
		return TextHelper.translatable(prefixKey + "auto");
	}

	private String getFriezeKey() {
		return friezeMode == BlockEntityTimetableCabinet.FRIEZE_INFO
				? "gui.mtr_polish_pack.frieze_info"
				: "gui.mtr_polish_pack.frieze_station";
	}

	private String getPanelCountKey() {
		if (panelCount == 2) {
			return "gui.mtr_polish_pack.cabinet_panels_2";
		} else if (panelCount == 3) {
			return "gui.mtr_polish_pack.cabinet_panels_3";
		}
		return "gui.mtr_polish_pack.cabinet_panels_1";
	}

	private static String getPosterKey(boolean front, int mode) {
		final String prefix = front ? "gui.mtr_polish_pack.poster_front_" : "gui.mtr_polish_pack.poster_back_";
		switch (mode) {
			case BlockEntityTimetableCabinet.POSTER_ARRIVALS:
				return prefix + "arrivals";
			case BlockEntityTimetableCabinet.POSTER_INFO:
				return prefix + "info";
			case BlockEntityTimetableCabinet.POSTER_ROUTE_MAP:
				return prefix + "route_map";
			case BlockEntityTimetableCabinet.POSTER_DEPARTURES_WITH_MAP:
				return prefix + "departures_map";
			case BlockEntityTimetableCabinet.POSTER_DEPARTURES:
			default:
				return prefix + "departures";
		}
	}

	@Override
	protected void init2() {
		super.init2();

		addChild(new ClickableWidget(fieldStationName));
		addChild(new ClickableWidget(buttonFetchMtr));
		addChild(new ClickableWidget(buttonFriezeMode));
		addChild(new ClickableWidget(buttonPanelCount));
		addChild(new ClickableWidget(fieldPlatformFilter));
		addChild(new ClickableWidget(fieldRouteFilter));
		addChild(new ClickableWidget(buttonPosterFront));
		addChild(new ClickableWidget(checkboxTwoSided));
		addChild(new ClickableWidget(checkboxBacklit));
		addChild(new ClickableWidget(checkboxTrainIcon));
		addChild(new ClickableWidget(buttonPosterBack));
		addChild(new ClickableWidget(buttonRouteMapFront));
		addChild(new ClickableWidget(buttonRouteMapBack));
		addChild(new ClickableWidget(buttonSave));
		addChild(new ClickableWidget(buttonCancel));

		final int centerX = width / 2;
		final int centerY = height / 2;

		IDrawing.setPositionAndWidth(fieldStationName, centerX - 130, centerY - 104, 190);
		IDrawing.setPositionAndWidth(buttonFetchMtr, centerX + 65, centerY - 105, 65);

		IDrawing.setPositionAndWidth(buttonFriezeMode, centerX - 130, centerY - 80, 130);
		IDrawing.setPositionAndWidth(buttonPanelCount, centerX + 5, centerY - 80, 125);

		IDrawing.setPositionAndWidth(fieldPlatformFilter, centerX - 130, centerY - 44, 125);
		IDrawing.setPositionAndWidth(fieldRouteFilter, centerX + 5, centerY - 44, 125);

		IDrawing.setPositionAndWidth(buttonPosterFront, centerX - 130, centerY - 18, 260);
		IDrawing.setPositionAndWidth(checkboxTwoSided, centerX - 130, centerY + 6, 20);
		IDrawing.setPositionAndWidth(checkboxBacklit, centerX + 5, centerY + 6, 20);
		IDrawing.setPositionAndWidth(checkboxTrainIcon, centerX - 130, centerY + 28, 20);
		IDrawing.setPositionAndWidth(buttonPosterBack, centerX - 130, centerY + 52, 260);

		IDrawing.setPositionAndWidth(buttonSave, centerX - 130, centerY + 100, 125);
		IDrawing.setPositionAndWidth(buttonCancel, centerX + 5, centerY + 100, 125);

		buttonFriezeMode.setMessage2(Text.cast(TextHelper.translatable(getFriezeKey())));
		buttonPanelCount.setMessage2(Text.cast(TextHelper.translatable(getPanelCountKey())));
		buttonPosterFront.setMessage2(Text.cast(TextHelper.translatable(getPosterKey(true, posterFront))));
		buttonPosterBack.setMessage2(Text.cast(TextHelper.translatable(getPosterKey(false, posterBack))));
		buttonRouteMapFront.setMessage2(Text.cast(getRouteMapLabel(true)));
		buttonRouteMapBack.setMessage2(Text.cast(getRouteMapLabel(false)));
		checkboxTwoSided.setChecked(twoSided);
		checkboxBacklit.setChecked(backlit);
		checkboxTrainIcon.setChecked(showTrainIcon);
		buttonPosterBack.setVisibleMapped(twoSided);
		updateMapButtonVisibility();

		initField(fieldStationName, stationName);
		initField(fieldPlatformFilter, platformFilter);
		initField(fieldRouteFilter, routeFilter);
	}

	private static void initField(TextFieldWidgetExtension field, String value) {
		field.setEditableColor2(0xFFFFFFFF);
		field.setText2(value == null ? "" : value);
		field.setSelectionStart2(0);
		field.setSelectionEnd2(0);
	}

	@Override
	public void tick2() {
		super.tick2();
		fieldStationName.tick2();
		fieldPlatformFilter.tick2();
		fieldRouteFilter.tick2();
	}

	@Override
	public void render(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float tickDelta) {
		renderBackground(graphicsHolder);

		final int centerX = width / 2;
		final int centerY = height / 2;
		graphicsHolder.drawCenteredText(TextHelper.translatable("gui.mtr_polish_pack.cabinet_title"), centerX, centerY - 122, -1);
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.station_name"), centerX - 130, centerY - 114, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.platform_filter"), centerX - 130, centerY - 54, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.route_filter"), centerX + 5, centerY - 54, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.cabinet_two_sided"), centerX - 105, centerY + 12, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.cabinet_backlit"), centerX + 28, centerY + 12, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.show_train_icon"), centerX - 105, centerY + 34, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());

		super.render(graphicsHolder, mouseX, mouseY, tickDelta);
	}
}
