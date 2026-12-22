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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityStationSign;
import pl.szablix.mtrpolishpids.client.MTRPolishPIDSClient;
import pl.szablix.mtrpolishpids.packet.PacketUpdateStationSign;

public class StationSignConfigScreen extends ScreenExtension {

	private final BlockPos blockPos;
	private String stationName;
	private int widthBlocks;
	private int mountType;
	private boolean backlit;
	private boolean autoWidth;
	private boolean showTrainIcon;

	private final TextFieldWidgetExtension textFieldStationName;
	private final ButtonWidgetExtension buttonFetchMtr;
	private ButtonWidgetExtension buttonMountType;
	private ButtonWidgetExtension buttonWidth;
	private final CheckboxWidgetExtension checkboxAutoWidth;
	private final CheckboxWidgetExtension checkboxBacklit;
	private final CheckboxWidgetExtension checkboxTrainIcon;
	private final ButtonWidgetExtension buttonSave;
	private final ButtonWidgetExtension buttonCancel;

	public StationSignConfigScreen(BlockPos blockPos, String stationName, int widthBlocks, int mountType, boolean backlit, boolean autoWidth, boolean showTrainIcon) {
		super(TextHelper.translatable("gui.mtr_polish_pack.station_sign_title"));
		this.blockPos = blockPos;
		this.stationName = (stationName == null || stationName.trim().isEmpty()) ? "Warszawa Centralna" : stationName.trim();
		this.widthBlocks = Math.max(2, Math.min(3, widthBlocks));
		this.mountType = Math.max(0, Math.min(2, mountType));
		this.backlit = backlit;
		this.autoWidth = autoWidth;
		this.showTrainIcon = showTrainIcon;

		textFieldStationName = new TextFieldWidgetExtension(0, 0, 0, 20, 60, TextCase.DEFAULT, null, null);
		buttonFetchMtr = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.mtr_polish_pack.fetch_mtr_station"), button -> {
			final Station station = InitClient.findStation(blockPos);
			if (station != null && !station.getName().isEmpty()) {
				final String clean = station.getName().split("\\|")[0].trim();
				if (!clean.isEmpty()) {
					textFieldStationName.setText2(clean);
				}
			}
		});
		buttonMountType = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getMountTypeKey()), button -> {
			this.mountType = (this.mountType + 1) % 3;
			this.buttonMountType.setMessage2(Text.cast(TextHelper.translatable(getMountTypeKey())));
		});
		buttonWidth = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getWidthKey()), button -> {
			this.widthBlocks = (this.widthBlocks == 2) ? 3 : 2;
			this.buttonWidth.setMessage2(Text.cast(TextHelper.translatable(getWidthKey())));
		});
		checkboxAutoWidth = new CheckboxWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), autoWidth, checked -> {
			this.autoWidth = checked;
			this.buttonWidth.setVisibleMapped(!checked);
		});
		checkboxBacklit = new CheckboxWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), backlit, checked -> this.backlit = checked);
		checkboxTrainIcon = new CheckboxWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), showTrainIcon, checked -> this.showTrainIcon = checked);

		buttonSave = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.mtr_polish_pack.save"), button -> {
			String updatedName = textFieldStationName.getText2().trim();
			if (updatedName.isEmpty()) {
				updatedName = "Warszawa Centralna";
			}
			final boolean updatedBacklit = checkboxBacklit.isChecked2();
			final boolean updatedAuto = checkboxAutoWidth.isChecked2();
			final boolean updatedIcon = checkboxTrainIcon.isChecked2();
			final BlockEntity entity = MinecraftClient.getInstance().getWorldMapped().getBlockEntity(blockPos);
			if (entity != null && entity.data instanceof BlockEntityStationSign) {
				final BlockEntityStationSign signEntity = (BlockEntityStationSign) entity.data;
				signEntity.setStationName(updatedName);
				signEntity.setWidthBlocks(this.widthBlocks);
				signEntity.setMountType(this.mountType);
				signEntity.setBacklit(updatedBacklit);
				signEntity.setAutoWidth(updatedAuto);
				signEntity.setShowTrainIcon(updatedIcon);
			}
			MTRPolishPIDSClient.REGISTRY_CLIENT.sendPacketToServer(new PacketUpdateStationSign(blockPos, updatedName, this.widthBlocks, this.mountType, updatedBacklit, updatedAuto, updatedIcon));
			onClose2();
		});
		buttonCancel = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.cancel"), button -> onClose2());
	}

	private String getMountTypeKey() {
		switch (mountType) {
			case BlockEntityStationSign.MOUNT_WALL:
				return "gui.mtr_polish_pack.mount_wall";
			case BlockEntityStationSign.MOUNT_FREESTANDING:
				return "gui.mtr_polish_pack.mount_freestanding";
			case BlockEntityStationSign.MOUNT_SUSPENDED:
			default:
				return "gui.mtr_polish_pack.mount_suspended";
		}
	}

	private String getWidthKey() {
		return widthBlocks == 3 ? "gui.mtr_polish_pack.width_3" : "gui.mtr_polish_pack.width_2";
	}

	@Override
	protected void init2() {
		super.init2();

		addChild(new ClickableWidget(textFieldStationName));
		addChild(new ClickableWidget(buttonFetchMtr));
		addChild(new ClickableWidget(buttonMountType));
		addChild(new ClickableWidget(buttonWidth));
		addChild(new ClickableWidget(checkboxAutoWidth));
		addChild(new ClickableWidget(checkboxBacklit));
		addChild(new ClickableWidget(checkboxTrainIcon));
		addChild(new ClickableWidget(buttonSave));
		addChild(new ClickableWidget(buttonCancel));

		final int centerX = width / 2;
		final int centerY = height / 2;

		IDrawing.setPositionAndWidth(textFieldStationName, centerX - 115, centerY - 82, 160);
		IDrawing.setPositionAndWidth(buttonFetchMtr, centerX + 50, centerY - 82, 65);
		IDrawing.setPositionAndWidth(buttonMountType, centerX - 115, centerY - 52, 135);
		IDrawing.setPositionAndWidth(buttonWidth, centerX + 25, centerY - 52, 90);
		IDrawing.setPositionAndWidth(checkboxAutoWidth, centerX - 115, centerY - 24, 20);
		IDrawing.setPositionAndWidth(checkboxBacklit, centerX - 115, centerY + 2, 20);
		IDrawing.setPositionAndWidth(checkboxTrainIcon, centerX - 115, centerY + 28, 20);
		IDrawing.setPositionAndWidth(buttonSave, centerX - 115, centerY + 60, 110);
		IDrawing.setPositionAndWidth(buttonCancel, centerX + 5, centerY + 60, 110);

		checkboxAutoWidth.setChecked(autoWidth);
		checkboxBacklit.setChecked(backlit);
		checkboxTrainIcon.setChecked(showTrainIcon);
		buttonWidth.setVisibleMapped(!autoWidth);
		buttonMountType.setMessage2(Text.cast(TextHelper.translatable(getMountTypeKey())));
		buttonWidth.setMessage2(Text.cast(TextHelper.translatable(getWidthKey())));

		textFieldStationName.setEditableColor2(0xFFFFFFFF);
		textFieldStationName.setText2(stationName);
		textFieldStationName.setSelectionStart2(0);
		textFieldStationName.setSelectionEnd2(0);
	}

	@Override
	public void tick2() {
		super.tick2();
		textFieldStationName.tick2();
	}

	@Override
	public void render(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float tickDelta) {
		renderBackground(graphicsHolder);

		final int centerX = width / 2;
		final int centerY = height / 2;
		graphicsHolder.drawCenteredText(TextHelper.translatable("gui.mtr_polish_pack.station_sign_title"), centerX, centerY - 108, -1);
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.station_name"), centerX - 115, centerY - 94, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.auto_width"), centerX - 90, centerY - 18, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.backlit_option"), centerX - 90, centerY + 8, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.show_train_icon"), centerX - 90, centerY + 34, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());

		super.render(graphicsHolder, mouseX, mouseY, tickDelta);
	}
}
