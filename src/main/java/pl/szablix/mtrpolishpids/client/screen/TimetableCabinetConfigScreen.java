package pl.szablix.mtrpolishpids.client.screen;

import org.mtr.core.data.Station;
import org.mtr.mapping.holder.BlockEntity;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.ClickableWidget;
import org.mtr.mapping.holder.MinecraftClient;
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
import pl.szablix.mtrpolishpids.packet.PacketUpdateTimetableCabinet;

public class TimetableCabinetConfigScreen extends ScreenExtension {

	private final BlockPos blockPos;
	private String stationName;
	private String logoText;
	private int friezeMode;
	private int posterFront;
	private int posterBack;
	private boolean twoSided;

	private final TextFieldWidgetExtension fieldStationName;
	private final ButtonWidgetExtension buttonFetchMtr;
	private final TextFieldWidgetExtension fieldLogoText;
	private ButtonWidgetExtension buttonFriezeMode;
	private ButtonWidgetExtension buttonPosterFront;
	private ButtonWidgetExtension buttonPosterBack;
	private final CheckboxWidgetExtension checkboxTwoSided;
	private final ButtonWidgetExtension buttonSave;
	private final ButtonWidgetExtension buttonCancel;

	public TimetableCabinetConfigScreen(BlockPos blockPos, String stationName, String logoText, int friezeMode, int posterFront, int posterBack, boolean twoSided) {
		super(TextHelper.translatable("gui.mtr_polish_pack.cabinet_title"));
		this.blockPos = blockPos;
		this.stationName = stationName;
		this.logoText = logoText;
		this.friezeMode = Math.max(0, Math.min(1, friezeMode));
		this.posterFront = Math.max(0, Math.min(2, posterFront));
		this.posterBack = Math.max(0, Math.min(2, posterBack));
		this.twoSided = twoSided;

		fieldStationName = new TextFieldWidgetExtension(0, 0, 0, 20, 60, TextCase.DEFAULT, null, null);
		buttonFetchMtr = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.mtr_polish_pack.fetch_mtr_station"), button -> {
			final Station station = InitClient.findStation(blockPos);
			if (station != null && !station.getName().isEmpty()) {
				final String clean = station.getName().split("\\|")[0].trim();
				if (!clean.isEmpty()) {
					fieldStationName.setText2(clean);
				}
			}
		});
		fieldLogoText = new TextFieldWidgetExtension(0, 0, 0, 20, 24, TextCase.DEFAULT, null, null);

		buttonFriezeMode = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getFriezeKey()), button -> {
			this.friezeMode = (this.friezeMode + 1) % 2;
			this.buttonFriezeMode.setMessage2(Text.cast(TextHelper.translatable(getFriezeKey())));
		});
		buttonPosterFront = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getPosterKey(true, this.posterFront)), button -> {
			this.posterFront = (this.posterFront + 1) % 3;
			this.buttonPosterFront.setMessage2(Text.cast(TextHelper.translatable(getPosterKey(true, this.posterFront))));
		});
		buttonPosterBack = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getPosterKey(false, this.posterBack)), button -> {
			this.posterBack = (this.posterBack + 1) % 3;
			this.buttonPosterBack.setMessage2(Text.cast(TextHelper.translatable(getPosterKey(false, this.posterBack))));
		});
		checkboxTwoSided = new CheckboxWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), twoSided, checked -> {
			this.twoSided = checked;
			buttonPosterBack.setVisibleMapped(checked);
		});

		buttonSave = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.mtr_polish_pack.save"), button -> {
			String name = fieldStationName.getText2().trim();
			if (name.isEmpty()) {
				name = "Bydgoszcz Wsch\u00f3d";
			}
			String logo = fieldLogoText.getText2().trim();
			if (logo.isEmpty()) {
				logo = "PKP PLK";
			}
			final boolean ts = checkboxTwoSided.isChecked2();
			final BlockEntity entity = MinecraftClient.getInstance().getWorldMapped().getBlockEntity(blockPos);
			if (entity != null && entity.data instanceof BlockEntityTimetableCabinet) {
				final BlockEntityTimetableCabinet cab = (BlockEntityTimetableCabinet) entity.data;
				cab.setStationName(name);
				cab.setLogoText(logo);
				cab.setFriezeMode(this.friezeMode);
				cab.setPosterFront(this.posterFront);
				cab.setPosterBack(this.posterBack);
				cab.setTwoSided(ts);
			}
			MTRPolishPIDSClient.REGISTRY_CLIENT.sendPacketToServer(new PacketUpdateTimetableCabinet(blockPos, name, logo, this.friezeMode, this.posterFront, this.posterBack, ts));
			onClose2();
		});
		buttonCancel = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.cancel"), button -> onClose2());
	}

	private String getFriezeKey() {
		return friezeMode == BlockEntityTimetableCabinet.FRIEZE_INFO
				? "gui.mtr_polish_pack.frieze_info"
				: "gui.mtr_polish_pack.frieze_station";
	}

	private static String getPosterKey(boolean front, int mode) {
		final String prefix = front ? "gui.mtr_polish_pack.poster_front_" : "gui.mtr_polish_pack.poster_back_";
		switch (mode) {
			case BlockEntityTimetableCabinet.POSTER_ARRIVALS:
				return prefix + "arrivals";
			case BlockEntityTimetableCabinet.POSTER_INFO:
				return prefix + "info";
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
		addChild(new ClickableWidget(fieldLogoText));
		addChild(new ClickableWidget(buttonFriezeMode));
		addChild(new ClickableWidget(buttonPosterFront));
		addChild(new ClickableWidget(buttonPosterBack));
		addChild(new ClickableWidget(checkboxTwoSided));
		addChild(new ClickableWidget(buttonSave));
		addChild(new ClickableWidget(buttonCancel));

		final int centerX = width / 2;
		final int centerY = height / 2;

		IDrawing.setPositionAndWidth(fieldStationName, centerX - 115, centerY - 82, 160);
		IDrawing.setPositionAndWidth(buttonFetchMtr, centerX + 50, centerY - 82, 65);
		IDrawing.setPositionAndWidth(fieldLogoText, centerX - 115, centerY - 46, 110);
		IDrawing.setPositionAndWidth(buttonFriezeMode, centerX + 2, centerY - 46, 113);

		IDrawing.setPositionAndWidth(buttonPosterFront, centerX - 115, centerY - 14, 230);
		IDrawing.setPositionAndWidth(checkboxTwoSided, centerX - 115, centerY + 14, 20);
		IDrawing.setPositionAndWidth(buttonPosterBack, centerX - 115, centerY + 40, 230);

		IDrawing.setPositionAndWidth(buttonSave, centerX - 115, centerY + 72, 110);
		IDrawing.setPositionAndWidth(buttonCancel, centerX + 5, centerY + 72, 110);

		buttonFriezeMode.setMessage2(Text.cast(TextHelper.translatable(getFriezeKey())));
		buttonPosterFront.setMessage2(Text.cast(TextHelper.translatable(getPosterKey(true, posterFront))));
		buttonPosterBack.setMessage2(Text.cast(TextHelper.translatable(getPosterKey(false, posterBack))));
		checkboxTwoSided.setChecked(twoSided);
		buttonPosterBack.setVisibleMapped(twoSided);

		fieldStationName.setEditableColor2(0xFFFFFFFF);
		fieldStationName.setText2(stationName == null ? "" : stationName);
		fieldStationName.setSelectionStart2(0);
		fieldStationName.setSelectionEnd2(0);

		fieldLogoText.setEditableColor2(0xFFFFFFFF);
		fieldLogoText.setText2(logoText == null ? "PKP PLK" : logoText);
		fieldLogoText.setSelectionStart2(0);
		fieldLogoText.setSelectionEnd2(0);
	}

	@Override
	public void tick2() {
		super.tick2();
		fieldStationName.tick2();
		fieldLogoText.tick2();
	}

	@Override
	public void render(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float tickDelta) {
		renderBackground(graphicsHolder);

		final int centerX = width / 2;
		final int centerY = height / 2;
		graphicsHolder.drawCenteredText(TextHelper.translatable("gui.mtr_polish_pack.cabinet_title"), centerX, centerY - 106, -1);
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.station_name"), centerX - 115, centerY - 94, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.logo_text"), centerX - 115, centerY - 58, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.cabinet_two_sided"), centerX - 90, centerY + 20, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());

		super.render(graphicsHolder, mouseX, mouseY, tickDelta);
	}
}
