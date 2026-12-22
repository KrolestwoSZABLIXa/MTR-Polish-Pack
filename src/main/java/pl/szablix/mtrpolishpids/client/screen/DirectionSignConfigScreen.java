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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityDirectionSign;
import pl.szablix.mtrpolishpids.client.MTRPolishPIDSClient;
import pl.szablix.mtrpolishpids.packet.PacketUpdateDirectionSign;

public class DirectionSignConfigScreen extends ScreenExtension {

	private final BlockPos blockPos;
	private int preset;
	private int arrowDir;
	private String mainText;
	private String subText;
	private int mountType;
	private boolean backlit;
	private boolean showTrainIcon;

	private ButtonWidgetExtension buttonPreset;
	private ButtonWidgetExtension buttonArrow;
	private ButtonWidgetExtension buttonMount;
	private final TextFieldWidgetExtension fieldMainText;
	private final TextFieldWidgetExtension fieldSubText;
	private final CheckboxWidgetExtension checkboxBacklit;
	private final CheckboxWidgetExtension checkboxTrainIcon;
	private final ButtonWidgetExtension buttonSave;
	private final ButtonWidgetExtension buttonCancel;

	public DirectionSignConfigScreen(BlockPos blockPos, int preset, int arrowDir, String mainText, String subText, int mountType, boolean backlit, boolean showTrainIcon) {
		super(TextHelper.translatable("gui.mtr_polish_pack.dir_sign_title"));
		this.blockPos = blockPos;
		this.preset = Math.max(0, Math.min(4, preset));
		this.arrowDir = Math.max(0, Math.min(6, arrowDir));
		this.mainText = mainText == null ? "1" : mainText;
		this.subText = subText == null ? "" : subText;
		this.mountType = Math.max(0, Math.min(1, mountType));
		this.backlit = backlit;
		this.showTrainIcon = showTrainIcon;

		fieldMainText = new TextFieldWidgetExtension(0, 0, 0, 20, 48, TextCase.DEFAULT, null, null);
		fieldSubText = new TextFieldWidgetExtension(0, 0, 0, 20, 48, TextCase.DEFAULT, null, null);

		buttonPreset = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getPresetKey()), button -> {
			this.preset = (this.preset + 1) % 5;
			this.buttonPreset.setMessage2(Text.cast(TextHelper.translatable(getPresetKey())));
			updateVisibility();
		});
		buttonArrow = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getArrowKey()), button -> {
			this.arrowDir = (this.arrowDir + 1) % 7;
			this.buttonArrow.setMessage2(Text.cast(TextHelper.translatable(getArrowKey())));
		});
		buttonMount = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getMountKey()), button -> {
			this.mountType = (this.mountType + 1) % 2;
			this.buttonMount.setMessage2(Text.cast(TextHelper.translatable(getMountKey())));
		});
		checkboxBacklit = new CheckboxWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), backlit, checked -> this.backlit = checked);
		checkboxTrainIcon = new CheckboxWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), showTrainIcon, checked -> this.showTrainIcon = checked);

		buttonSave = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.mtr_polish_pack.save"), button -> {
			final String mt = fieldMainText.getText2().trim();
			final String st = fieldSubText.getText2().trim();
			final boolean bl = checkboxBacklit.isChecked2();
			final boolean icon = checkboxTrainIcon.isChecked2();
			final BlockEntity entity = MinecraftClient.getInstance().getWorldMapped().getBlockEntity(blockPos);
			if (entity != null && entity.data instanceof BlockEntityDirectionSign) {
				final BlockEntityDirectionSign sign = (BlockEntityDirectionSign) entity.data;
				sign.setPreset(this.preset);
				sign.setArrowDir(this.arrowDir);
				sign.setMainText(mt);
				sign.setSubText(st);
				sign.setMountType(this.mountType);
				sign.setBacklit(bl);
				sign.setShowTrainIcon(icon);
			}
			MTRPolishPIDSClient.REGISTRY_CLIENT.sendPacketToServer(new PacketUpdateDirectionSign(blockPos, this.preset, this.arrowDir, mt, st, this.mountType, bl, icon));
			onClose2();
		});
		buttonCancel = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.cancel"), button -> onClose2());
	}

	private String getPresetKey() {
		switch (preset) {
			case BlockEntityDirectionSign.PRESET_PLATFORMS: return "gui.mtr_polish_pack.dir_preset_platforms";
			case BlockEntityDirectionSign.PRESET_EXIT: return "gui.mtr_polish_pack.dir_preset_exit";
			case BlockEntityDirectionSign.PRESET_UNDERPASS: return "gui.mtr_polish_pack.dir_preset_underpass";
			case BlockEntityDirectionSign.PRESET_CUSTOM: return "gui.mtr_polish_pack.dir_preset_custom";
			case BlockEntityDirectionSign.PRESET_PLATFORM:
			default: return "gui.mtr_polish_pack.dir_preset_platform";
		}
	}

	private String getArrowKey() {
		switch (arrowDir) {
			case BlockEntityDirectionSign.ARROW_RIGHT: return "gui.mtr_polish_pack.arrow_right";
			case BlockEntityDirectionSign.ARROW_UP: return "gui.mtr_polish_pack.arrow_up";
			case BlockEntityDirectionSign.ARROW_DOWN: return "gui.mtr_polish_pack.arrow_down";
			case BlockEntityDirectionSign.ARROW_UP_LEFT: return "gui.mtr_polish_pack.arrow_up_left";
			case BlockEntityDirectionSign.ARROW_UP_RIGHT: return "gui.mtr_polish_pack.arrow_up_right";
			case BlockEntityDirectionSign.ARROW_NONE: return "gui.mtr_polish_pack.arrow_none";
			case BlockEntityDirectionSign.ARROW_LEFT:
			default: return "gui.mtr_polish_pack.arrow_left";
		}
	}

	private String getMountKey() {
		return mountType == BlockEntityDirectionSign.MOUNT_SUSPENDED
				? "gui.mtr_polish_pack.mount_suspended"
				: "gui.mtr_polish_pack.mount_wall";
	}

	@Override
	protected void init2() {
		super.init2();

		addChild(new ClickableWidget(buttonPreset));
		addChild(new ClickableWidget(buttonArrow));
		addChild(new ClickableWidget(buttonMount));
		addChild(new ClickableWidget(fieldMainText));
		addChild(new ClickableWidget(fieldSubText));
		addChild(new ClickableWidget(checkboxBacklit));
		addChild(new ClickableWidget(checkboxTrainIcon));
		addChild(new ClickableWidget(buttonSave));
		addChild(new ClickableWidget(buttonCancel));

		final int centerX = width / 2;
		final int centerY = height / 2;

		IDrawing.setPositionAndWidth(buttonPreset, centerX - 120, centerY - 88, 130);
		IDrawing.setPositionAndWidth(buttonArrow, centerX + 15, centerY - 88, 105);
		IDrawing.setPositionAndWidth(buttonMount, centerX - 120, centerY - 62, 240);
		IDrawing.setPositionAndWidth(fieldMainText, centerX - 120, centerY - 24, 240);
		IDrawing.setPositionAndWidth(fieldSubText, centerX - 120, centerY + 12, 240);
		IDrawing.setPositionAndWidth(checkboxBacklit, centerX - 120, centerY + 40, 20);
		IDrawing.setPositionAndWidth(checkboxTrainIcon, centerX - 120, centerY + 64, 20);
		IDrawing.setPositionAndWidth(buttonSave, centerX - 120, centerY + 92, 115);
		IDrawing.setPositionAndWidth(buttonCancel, centerX + 5, centerY + 92, 115);

		buttonPreset.setMessage2(Text.cast(TextHelper.translatable(getPresetKey())));
		buttonArrow.setMessage2(Text.cast(TextHelper.translatable(getArrowKey())));
		buttonMount.setMessage2(Text.cast(TextHelper.translatable(getMountKey())));
		checkboxBacklit.setChecked(backlit);
		checkboxTrainIcon.setChecked(showTrainIcon);

		fieldMainText.setEditableColor2(0xFFFFFFFF);
		fieldMainText.setText2(mainText);
		fieldMainText.setSelectionStart2(0);
		fieldMainText.setSelectionEnd2(0);

		fieldSubText.setEditableColor2(0xFFFFFFFF);
		fieldSubText.setText2(subText);
		fieldSubText.setSelectionStart2(0);
		fieldSubText.setSelectionEnd2(0);

		updateVisibility();
	}

	private void updateVisibility() {
		final boolean showMain = (preset == BlockEntityDirectionSign.PRESET_PLATFORM || preset == BlockEntityDirectionSign.PRESET_PLATFORMS || preset == BlockEntityDirectionSign.PRESET_CUSTOM);
		final boolean showSub = (preset == BlockEntityDirectionSign.PRESET_EXIT || preset == BlockEntityDirectionSign.PRESET_CUSTOM);
		fieldMainText.setVisibleMapped(showMain);
		fieldSubText.setVisibleMapped(showSub);
	}

	@Override
	public void tick2() {
		super.tick2();
		fieldMainText.tick2();
		fieldSubText.tick2();
	}

	@Override
	public void render(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float tickDelta) {
		renderBackground(graphicsHolder);

		final int centerX = width / 2;
		final int centerY = height / 2;
		graphicsHolder.drawCenteredText(TextHelper.translatable("gui.mtr_polish_pack.dir_sign_title"), centerX, centerY - 108, -1);

		if (preset == BlockEntityDirectionSign.PRESET_PLATFORM || preset == BlockEntityDirectionSign.PRESET_PLATFORMS) {
			graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.dir_main_platform"), centerX - 120, centerY - 36, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
		} else if (preset == BlockEntityDirectionSign.PRESET_CUSTOM) {
			graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.dir_main_custom"), centerX - 120, centerY - 36, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
		}

		if (preset == BlockEntityDirectionSign.PRESET_EXIT) {
			graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.dir_sub_exit"), centerX - 120, centerY, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
		} else if (preset == BlockEntityDirectionSign.PRESET_CUSTOM) {
			graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.dir_sub_custom"), centerX - 120, centerY, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
		}

		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.backlit_option"), centerX - 95, centerY + 46, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.show_train_icon"), centerX - 95, centerY + 70, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());

		super.render(graphicsHolder, mouseX, mouseY, tickDelta);
	}
}
