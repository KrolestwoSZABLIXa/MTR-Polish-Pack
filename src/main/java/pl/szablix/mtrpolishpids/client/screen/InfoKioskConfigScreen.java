package pl.szablix.mtrpolishpids.client.screen;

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
import org.mtr.mod.client.IDrawing;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityInfoKiosk;
import pl.szablix.mtrpolishpids.client.MTRPolishPIDSClient;
import pl.szablix.mtrpolishpids.packet.PacketUpdateInfoKiosk;

public class InfoKioskConfigScreen extends ScreenExtension {

	private final BlockPos blockPos;
	private int modeFront;
	private int modeBack;
	private boolean twoSided;
	private String platformFilter;
	private String routeFilter;
	private String footerText;

	private ButtonWidgetExtension buttonModeFront;
	private final CheckboxWidgetExtension checkboxTwoSided;
	private ButtonWidgetExtension buttonModeBack;
	private final TextFieldWidgetExtension fieldPlatformFilter;
	private final TextFieldWidgetExtension fieldRouteFilter;
	private final TextFieldWidgetExtension fieldFooterText;
	private final ButtonWidgetExtension buttonSave;
	private final ButtonWidgetExtension buttonCancel;

	public InfoKioskConfigScreen(BlockPos blockPos, int modeFront, int modeBack, boolean twoSided, String platformFilter, String routeFilter, String footerText) {
		super(TextHelper.translatable("gui.mtr_polish_pack.infokiosk_title"));
		this.blockPos = blockPos;
		this.modeFront = Math.max(0, Math.min(1, modeFront));
		this.modeBack = Math.max(0, Math.min(1, modeBack));
		this.twoSided = twoSided;
		this.platformFilter = platformFilter == null ? "" : platformFilter;
		this.routeFilter = routeFilter == null ? "" : routeFilter;
		this.footerText = footerText == null ? "" : footerText;

		buttonModeFront = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getModeKey(true, this.modeFront)), button -> {
			this.modeFront = (this.modeFront + 1) % 2;
			this.buttonModeFront.setMessage2(Text.cast(TextHelper.translatable(getModeKey(true, this.modeFront))));
		});
		checkboxTwoSided = new CheckboxWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), twoSided, checked -> {
			this.twoSided = checked;
			this.buttonModeBack.visible = checked;
		});
		buttonModeBack = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getModeKey(false, this.modeBack)), button -> {
			this.modeBack = (this.modeBack + 1) % 2;
			this.buttonModeBack.setMessage2(Text.cast(TextHelper.translatable(getModeKey(false, this.modeBack))));
		});

		fieldPlatformFilter = new TextFieldWidgetExtension(0, 0, 0, 18, 40, TextCase.DEFAULT, null, null);
		fieldRouteFilter = new TextFieldWidgetExtension(0, 0, 0, 18, 60, TextCase.DEFAULT, null, null);
		fieldFooterText = new TextFieldWidgetExtension(0, 0, 0, 18, 120, TextCase.DEFAULT, null, null);

		buttonSave = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.mtr_polish_pack.save"), button -> {
			final boolean ts = checkboxTwoSided.isChecked2();
			final String pf = fieldPlatformFilter.getText2().trim();
			final String rf = fieldRouteFilter.getText2().trim();
			final String ft = fieldFooterText.getText2().trim();

			final BlockEntity entity = MinecraftClient.getInstance().getWorldMapped().getBlockEntity(blockPos);
			if (entity != null && entity.data instanceof BlockEntityInfoKiosk) {
				final BlockEntityInfoKiosk kiosk = (BlockEntityInfoKiosk) entity.data;
				kiosk.setModeFront(this.modeFront);
				kiosk.setModeBack(this.modeBack);
				kiosk.setTwoSided(ts);
				kiosk.setPlatformFilter(pf);
				kiosk.setRouteFilter(rf);
				kiosk.setFooterText(ft);
			}
			MTRPolishPIDSClient.REGISTRY_CLIENT.sendPacketToServer(new PacketUpdateInfoKiosk(blockPos, this.modeFront, this.modeBack, ts, pf, rf, ft));
			onClose2();
		});
		buttonCancel = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.cancel"), button -> onClose2());
	}

	private static String getModeKey(boolean front, int mode) {
		final String prefix = front ? "gui.mtr_polish_pack.infokiosk_front_" : "gui.mtr_polish_pack.infokiosk_back_";
		return (mode == BlockEntityInfoKiosk.MODE_ARRIVALS) ? (prefix + "arrivals") : (prefix + "departures");
	}

	@Override
	protected void init2() {
		super.init2();

		addChild(new ClickableWidget(buttonModeFront));
		addChild(new ClickableWidget(checkboxTwoSided));
		addChild(new ClickableWidget(buttonModeBack));
		addChild(new ClickableWidget(fieldPlatformFilter));
		addChild(new ClickableWidget(fieldRouteFilter));
		addChild(new ClickableWidget(fieldFooterText));
		addChild(new ClickableWidget(buttonSave));
		addChild(new ClickableWidget(buttonCancel));

		final int centerX = width / 2;
		final int centerY = height / 2;

		IDrawing.setPositionAndWidth(buttonModeFront, centerX - 130, centerY - 88, 260);
		IDrawing.setPositionAndWidth(checkboxTwoSided, centerX - 130, centerY - 62, 20);
		IDrawing.setPositionAndWidth(buttonModeBack, centerX - 130, centerY - 36, 260);

		IDrawing.setPositionAndWidth(fieldPlatformFilter, centerX - 130, centerY + 2, 125);
		IDrawing.setPositionAndWidth(fieldRouteFilter, centerX + 5, centerY + 2, 125);
		IDrawing.setPositionAndWidth(fieldFooterText, centerX - 130, centerY + 38, 260);

		IDrawing.setPositionAndWidth(buttonSave, centerX - 130, centerY + 72, 125);
		IDrawing.setPositionAndWidth(buttonCancel, centerX + 5, centerY + 72, 125);

		buttonModeFront.setMessage2(Text.cast(TextHelper.translatable(getModeKey(true, modeFront))));
		buttonModeBack.setMessage2(Text.cast(TextHelper.translatable(getModeKey(false, modeBack))));
		checkboxTwoSided.setChecked(twoSided);
		buttonModeBack.visible = twoSided;

		initField(fieldPlatformFilter, platformFilter);
		initField(fieldRouteFilter, routeFilter);
		initField(fieldFooterText, footerText);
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
		fieldPlatformFilter.tick2();
		fieldRouteFilter.tick2();
		fieldFooterText.tick2();
	}

	@Override
	public void render(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float tickDelta) {
		renderBackground(graphicsHolder);

		final int centerX = width / 2;
		final int centerY = height / 2;
		graphicsHolder.drawCenteredText(TextHelper.translatable("gui.mtr_polish_pack.infokiosk_title"), centerX, centerY - 110, -1);
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.infokiosk_two_sided"), centerX - 105, centerY - 56, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.platform_filter"), centerX - 130, centerY - 9, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.route_filter"), centerX + 5, centerY - 9, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.infokiosk_footer"), centerX - 130, centerY + 27, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());

		super.render(graphicsHolder, mouseX, mouseY, tickDelta);
	}
}
