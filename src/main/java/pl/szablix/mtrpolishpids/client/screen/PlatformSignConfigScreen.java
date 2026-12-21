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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityPlatformSign;
import pl.szablix.mtrpolishpids.client.MTRPolishPIDSClient;
import pl.szablix.mtrpolishpids.packet.PacketUpdatePlatformSign;

public class PlatformSignConfigScreen extends ScreenExtension {

	private final BlockPos blockPos;
	private int signMode;
	private int wingsMode;
	private String leftTop;
	private String leftBottom;
	private String rightTop;
	private String rightBottom;
	private boolean showPole;

	private ButtonWidgetExtension buttonMode;
	private ButtonWidgetExtension buttonWings;
	private final TextFieldWidgetExtension fieldLeftTop;
	private final TextFieldWidgetExtension fieldLeftBottom;
	private final TextFieldWidgetExtension fieldRightTop;
	private final TextFieldWidgetExtension fieldRightBottom;
	private final CheckboxWidgetExtension checkboxPole;
	private final ButtonWidgetExtension buttonSave;
	private final ButtonWidgetExtension buttonCancel;

	public PlatformSignConfigScreen(BlockPos blockPos, int signMode, int wingsMode, String leftTop, String leftBottom, String rightTop, String rightBottom, boolean showPole) {
		super(TextHelper.translatable("gui.mtr_polish_pack.platform_sign_title"));
		this.blockPos = blockPos;
		this.signMode = Math.max(0, Math.min(3, signMode));
		this.wingsMode = Math.max(0, Math.min(2, wingsMode));
		this.leftTop = leftTop;
		this.leftBottom = leftBottom;
		this.rightTop = rightTop;
		this.rightBottom = rightBottom;
		this.showPole = showPole;

		buttonMode = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getModeKey()), button -> {
			this.signMode = (this.signMode + 1) % 4;
			this.buttonMode.setMessage2(Text.cast(TextHelper.translatable(getModeKey())));
			updateVisibility();
		});
		buttonWings = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getWingsKey()), button -> {
			this.wingsMode = (this.wingsMode + 1) % 3;
			this.buttonWings.setMessage2(Text.cast(TextHelper.translatable(getWingsKey())));
			updateVisibility();
		});

		fieldLeftTop = new TextFieldWidgetExtension(0, 0, 0, 20, 8, TextCase.DEFAULT, null, null);
		fieldLeftBottom = new TextFieldWidgetExtension(0, 0, 0, 20, 8, TextCase.DEFAULT, null, null);
		fieldRightTop = new TextFieldWidgetExtension(0, 0, 0, 20, 8, TextCase.DEFAULT, null, null);
		fieldRightBottom = new TextFieldWidgetExtension(0, 0, 0, 20, 8, TextCase.DEFAULT, null, null);
		checkboxPole = new CheckboxWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), showPole, checked -> this.showPole = checked);

		buttonSave = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.mtr_polish_pack.save"), button -> {
			final String lt = safeVal(fieldLeftTop.getText2(), "1");
			final String lb = safeVal(fieldLeftBottom.getText2(), this.signMode == BlockEntityPlatformSign.MODE_TRACK_SECTOR ? "A" : "1");
			final String rt = safeVal(fieldRightTop.getText2(), "1");
			final String rb = safeVal(fieldRightBottom.getText2(), this.signMode == BlockEntityPlatformSign.MODE_TRACK_SECTOR ? "A" : "2");
			final boolean pole = checkboxPole.isChecked2();

			final BlockEntity entity = MinecraftClient.getInstance().getWorldMapped().getBlockEntity(blockPos);
			if (entity != null && entity.data instanceof BlockEntityPlatformSign) {
				final BlockEntityPlatformSign signEntity = (BlockEntityPlatformSign) entity.data;
				signEntity.setSignMode(this.signMode);
				signEntity.setWingsMode(this.wingsMode);
				signEntity.setLeftTop(lt);
				signEntity.setLeftBottom(lb);
				signEntity.setRightTop(rt);
				signEntity.setRightBottom(rb);
				signEntity.setShowPole(pole);
			}
			MTRPolishPIDSClient.REGISTRY_CLIENT.sendPacketToServer(new PacketUpdatePlatformSign(blockPos, this.signMode, this.wingsMode, lt, lb, rt, rb, pole));
			onClose2();
		});
		buttonCancel = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.cancel"), button -> onClose2());
	}

	private static String safeVal(String text, String fallback) {
		final String t = text == null ? "" : text.trim();
		return t.isEmpty() ? fallback : t;
	}

	private String getModeKey() {
		switch (signMode) {
			case BlockEntityPlatformSign.MODE_TRACK_SECTOR:
				return "gui.mtr_polish_pack.mode_track_sector";
			case BlockEntityPlatformSign.MODE_PLATFORM_ONLY:
				return "gui.mtr_polish_pack.mode_platform_only";
			case BlockEntityPlatformSign.MODE_SECTOR_ONLY:
				return "gui.mtr_polish_pack.mode_sector_only";
			case BlockEntityPlatformSign.MODE_PLATFORM_TRACK:
			default:
				return "gui.mtr_polish_pack.mode_platform_track";
		}
	}

	private String getWingsKey() {
		switch (wingsMode) {
			case BlockEntityPlatformSign.WINGS_LEFT:
				return "gui.mtr_polish_pack.wings_left";
			case BlockEntityPlatformSign.WINGS_RIGHT:
				return "gui.mtr_polish_pack.wings_right";
			case BlockEntityPlatformSign.WINGS_BOTH:
			default:
				return "gui.mtr_polish_pack.wings_both";
		}
	}

	@Override
	protected void init2() {
		super.init2();

		addChild(new ClickableWidget(buttonMode));
		addChild(new ClickableWidget(buttonWings));
		addChild(new ClickableWidget(fieldLeftTop));
		addChild(new ClickableWidget(fieldLeftBottom));
		addChild(new ClickableWidget(fieldRightTop));
		addChild(new ClickableWidget(fieldRightBottom));
		addChild(new ClickableWidget(checkboxPole));
		addChild(new ClickableWidget(buttonSave));
		addChild(new ClickableWidget(buttonCancel));

		final int centerX = width / 2;
		final int centerY = height / 2;

		IDrawing.setPositionAndWidth(buttonMode, centerX - 115, centerY - 78, 130);
		IDrawing.setPositionAndWidth(buttonWings, centerX + 20, centerY - 78, 95);

		IDrawing.setPositionAndWidth(fieldLeftTop, centerX - 115, centerY - 34, 100);
		IDrawing.setPositionAndWidth(fieldLeftBottom, centerX - 115, centerY + 6, 100);
		IDrawing.setPositionAndWidth(fieldRightTop, centerX + 15, centerY - 34, 100);
		IDrawing.setPositionAndWidth(fieldRightBottom, centerX + 15, centerY + 6, 100);

		IDrawing.setPositionAndWidth(checkboxPole, centerX - 115, centerY + 38, 20);
		IDrawing.setPositionAndWidth(buttonSave, centerX - 115, centerY + 68, 110);
		IDrawing.setPositionAndWidth(buttonCancel, centerX + 5, centerY + 68, 110);

		buttonMode.setMessage2(Text.cast(TextHelper.translatable(getModeKey())));
		buttonWings.setMessage2(Text.cast(TextHelper.translatable(getWingsKey())));
		checkboxPole.setChecked(showPole);

		initField(fieldLeftTop, leftTop);
		initField(fieldLeftBottom, leftBottom);
		initField(fieldRightTop, rightTop);
		initField(fieldRightBottom, rightBottom);

		updateVisibility();
	}

	private static void initField(TextFieldWidgetExtension field, String value) {
		field.setEditableColor2(0xFFFFFFFF);
		field.setText2(value == null ? "" : value);
		field.setSelectionStart2(0);
		field.setSelectionEnd2(0);
	}

	private void updateVisibility() {
		final boolean twoRows = (signMode == BlockEntityPlatformSign.MODE_PLATFORM_TRACK || signMode == BlockEntityPlatformSign.MODE_TRACK_SECTOR);
		final boolean hasLeft = (wingsMode == BlockEntityPlatformSign.WINGS_BOTH || wingsMode == BlockEntityPlatformSign.WINGS_LEFT);
		final boolean hasRight = (wingsMode == BlockEntityPlatformSign.WINGS_BOTH || wingsMode == BlockEntityPlatformSign.WINGS_RIGHT);

		fieldLeftTop.setVisibleMapped(hasLeft);
		fieldLeftBottom.setVisibleMapped(hasLeft && twoRows);
		fieldRightTop.setVisibleMapped(hasRight);
		fieldRightBottom.setVisibleMapped(hasRight && twoRows);
	}

	@Override
	public void tick2() {
		super.tick2();
		fieldLeftTop.tick2();
		fieldLeftBottom.tick2();
		fieldRightTop.tick2();
		fieldRightBottom.tick2();
	}

	@Override
	public void render(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float tickDelta) {
		renderBackground(graphicsHolder);

		final int centerX = width / 2;
		final int centerY = height / 2;
		final boolean twoRows = (signMode == BlockEntityPlatformSign.MODE_PLATFORM_TRACK || signMode == BlockEntityPlatformSign.MODE_TRACK_SECTOR);
		final boolean hasLeft = (wingsMode == BlockEntityPlatformSign.WINGS_BOTH || wingsMode == BlockEntityPlatformSign.WINGS_LEFT);
		final boolean hasRight = (wingsMode == BlockEntityPlatformSign.WINGS_BOTH || wingsMode == BlockEntityPlatformSign.WINGS_RIGHT);

		graphicsHolder.drawCenteredText(TextHelper.translatable("gui.mtr_polish_pack.platform_sign_title"), centerX, centerY - 102, -1);

		final String topLabelKey;
		final String botLabelKey;
		if (signMode == BlockEntityPlatformSign.MODE_PLATFORM_TRACK) {
			topLabelKey = "gui.mtr_polish_pack.field_platform";
			botLabelKey = "gui.mtr_polish_pack.field_track";
		} else if (signMode == BlockEntityPlatformSign.MODE_TRACK_SECTOR) {
			topLabelKey = "gui.mtr_polish_pack.field_track";
			botLabelKey = "gui.mtr_polish_pack.field_sector";
		} else if (signMode == BlockEntityPlatformSign.MODE_PLATFORM_ONLY) {
			topLabelKey = "gui.mtr_polish_pack.field_platform";
			botLabelKey = "gui.mtr_polish_pack.field_track";
		} else {
			topLabelKey = "gui.mtr_polish_pack.field_sector";
			botLabelKey = "gui.mtr_polish_pack.field_sector";
		}

		if (hasLeft) {
			graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.side_left"), centerX - 115, centerY - 54, 0xFF77BBFF, false, GraphicsHolder.getDefaultLight());
			graphicsHolder.drawText(TextHelper.translatable(topLabelKey), centerX - 115, centerY - 44, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
			if (twoRows) {
				graphicsHolder.drawText(TextHelper.translatable(botLabelKey), centerX - 115, centerY - 4, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
			}
		}
		if (hasRight) {
			graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.side_right"), centerX + 15, centerY - 54, 0xFF77BBFF, false, GraphicsHolder.getDefaultLight());
			graphicsHolder.drawText(TextHelper.translatable(topLabelKey), centerX + 15, centerY - 44, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
			if (twoRows) {
				graphicsHolder.drawText(TextHelper.translatable(botLabelKey), centerX + 15, centerY - 4, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
			}
		}

		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.show_pole"), centerX - 90, centerY + 44, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());

		super.render(graphicsHolder, mouseX, mouseY, tickDelta);
	}
}
