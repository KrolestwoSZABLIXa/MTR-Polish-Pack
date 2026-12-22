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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityDirectionTK;
import pl.szablix.mtrpolishpids.client.MTRPolishPIDSClient;
import pl.szablix.mtrpolishpids.packet.PacketUpdateDirectionTK;

import java.util.ArrayList;
import java.util.List;

public class DirectionTKConfigScreen extends ScreenExtension {

	private static final int MAX_CITIES = 3;

	private final BlockPos blockPos;
	private boolean leftEnabled;
	private boolean rightEnabled;
	private int leftCount;
	private int rightCount;
	private final String[] leftValues = new String[]{"", "", ""};
	private final String[] rightValues = new String[]{"", "", ""};
	private int mountType;
	private boolean backlit;

	private final CheckboxWidgetExtension checkboxLeftEnabled;
	private final CheckboxWidgetExtension checkboxRightEnabled;
	private final TextFieldWidgetExtension[] leftFields = new TextFieldWidgetExtension[MAX_CITIES];
	private final TextFieldWidgetExtension[] rightFields = new TextFieldWidgetExtension[MAX_CITIES];
	private final ButtonWidgetExtension buttonLeftAdd;
	private final ButtonWidgetExtension buttonLeftRemove;
	private final ButtonWidgetExtension buttonRightAdd;
	private final ButtonWidgetExtension buttonRightRemove;
	private ButtonWidgetExtension buttonMount;
	private final CheckboxWidgetExtension checkboxBacklit;
	private final ButtonWidgetExtension buttonSave;
	private final ButtonWidgetExtension buttonCancel;

	public DirectionTKConfigScreen(BlockPos blockPos, String leftCities, String rightCities, int mountType, boolean backlit) {
		super(TextHelper.translatable("gui.mtr_polish_pack.tk_title"));
		this.blockPos = blockPos;
		this.mountType = Math.max(0, Math.min(2, mountType));
		this.backlit = backlit;

		final List<String> parsedLeft = splitCities(leftCities);
		final List<String> parsedRight = splitCities(rightCities);

		// If both sides are empty (brand new sign), enable both with 1 empty row each
		if (parsedLeft.isEmpty() && parsedRight.isEmpty()) {
			this.leftEnabled = true;
			this.rightEnabled = true;
			this.leftCount = 1;
			this.rightCount = 1;
		} else {
			this.leftEnabled = !parsedLeft.isEmpty();
			this.rightEnabled = !parsedRight.isEmpty();
			this.leftCount = Math.max(1, parsedLeft.size());
			this.rightCount = Math.max(1, parsedRight.size());
			for (int i = 0; i < parsedLeft.size(); i++) {
				this.leftValues[i] = parsedLeft.get(i);
			}
			for (int i = 0; i < parsedRight.size(); i++) {
				this.rightValues[i] = parsedRight.get(i);
			}
		}

		for (int i = 0; i < MAX_CITIES; i++) {
			leftFields[i] = new TextFieldWidgetExtension(0, 0, 0, 20, 48, TextCase.DEFAULT, null, null);
			rightFields[i] = new TextFieldWidgetExtension(0, 0, 0, 20, 48, TextCase.DEFAULT, null, null);
		}

		checkboxLeftEnabled = new CheckboxWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), leftEnabled, checked -> {
			this.leftEnabled = checked;
			updateLayoutAndVisibility();
		});
		checkboxRightEnabled = new CheckboxWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), rightEnabled, checked -> {
			this.rightEnabled = checked;
			updateLayoutAndVisibility();
		});

		buttonLeftAdd = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.literal("+"), button -> {
			if (leftCount < MAX_CITIES) {
				leftCount++;
				updateLayoutAndVisibility();
			}
		});
		buttonLeftRemove = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.literal("-"), button -> {
			if (leftCount > 1) {
				leftFields[leftCount - 1].setText2("");
				leftCount--;
				updateLayoutAndVisibility();
			}
		});
		buttonRightAdd = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.literal("+"), button -> {
			if (rightCount < MAX_CITIES) {
				rightCount++;
				updateLayoutAndVisibility();
			}
		});
		buttonRightRemove = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.literal("-"), button -> {
			if (rightCount > 1) {
				rightFields[rightCount - 1].setText2("");
				rightCount--;
				updateLayoutAndVisibility();
			}
		});

		buttonMount = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getMountKey()), button -> {
			this.mountType = (this.mountType + 1) % 3;
			this.buttonMount.setMessage2(Text.cast(TextHelper.translatable(getMountKey())));
		});
		checkboxBacklit = new CheckboxWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), backlit, checked -> this.backlit = checked);

		buttonSave = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.mtr_polish_pack.save"), button -> {
			final String l = leftEnabled ? joinCities(leftFields, leftCount) : "";
			final String r = rightEnabled ? joinCities(rightFields, rightCount) : "";
			final boolean bl = checkboxBacklit.isChecked2();
			final BlockEntity entity = MinecraftClient.getInstance().getWorldMapped().getBlockEntity(blockPos);
			if (entity != null && entity.data instanceof BlockEntityDirectionTK) {
				final BlockEntityDirectionTK tk = (BlockEntityDirectionTK) entity.data;
				tk.setLeftCities(l);
				tk.setRightCities(r);
				tk.setMountType(this.mountType);
				tk.setBacklit(bl);
			}
			MTRPolishPIDSClient.REGISTRY_CLIENT.sendPacketToServer(new PacketUpdateDirectionTK(blockPos, l, r, this.mountType, bl));
			onClose2();
		});
		buttonCancel = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.cancel"), button -> onClose2());
	}

	private static List<String> splitCities(String raw) {
		final List<String> out = new ArrayList<>();
		if (raw == null || raw.trim().isEmpty()) {
			return out;
		}
		for (String part : raw.split("[,;\\n]+")) {
			final String t = part.trim();
			if (!t.isEmpty()) {
				out.add(t);
				if (out.size() >= MAX_CITIES) {
					break;
				}
			}
		}
		return out;
	}

	private static String joinCities(TextFieldWidgetExtension[] fields, int count) {
		final List<String> parts = new ArrayList<>();
		for (int i = 0; i < count && i < fields.length; i++) {
			final String t = fields[i].getText2().trim();
			if (!t.isEmpty()) {
				parts.add(t);
			}
		}
		return String.join(", ", parts);
	}

	private String getMountKey() {
		switch (mountType) {
			case BlockEntityDirectionTK.MOUNT_FREESTANDING:
				return "gui.mtr_polish_pack.mount_freestanding";
			case BlockEntityDirectionTK.MOUNT_WALL:
				return "gui.mtr_polish_pack.mount_wall";
			case BlockEntityDirectionTK.MOUNT_SUSPENDED:
			default:
				return "gui.mtr_polish_pack.mount_suspended";
		}
	}

	@Override
	protected void init2() {
		super.init2();

		addChild(new ClickableWidget(checkboxLeftEnabled));
		addChild(new ClickableWidget(checkboxRightEnabled));
		for (int i = 0; i < MAX_CITIES; i++) {
			addChild(new ClickableWidget(leftFields[i]));
			addChild(new ClickableWidget(rightFields[i]));
		}
		addChild(new ClickableWidget(buttonLeftAdd));
		addChild(new ClickableWidget(buttonLeftRemove));
		addChild(new ClickableWidget(buttonRightAdd));
		addChild(new ClickableWidget(buttonRightRemove));
		addChild(new ClickableWidget(buttonMount));
		addChild(new ClickableWidget(checkboxBacklit));
		addChild(new ClickableWidget(buttonSave));
		addChild(new ClickableWidget(buttonCancel));

		final int centerX = width / 2;
		final int centerY = height / 2;
		final int leftX = centerX - 158;
		final int rightX = centerX + 8;
		final int colW = 150;

		IDrawing.setPositionAndWidth(checkboxLeftEnabled, leftX, centerY - 82, 20);
		IDrawing.setPositionAndWidth(checkboxRightEnabled, rightX, centerY - 82, 20);

		for (int i = 0; i < MAX_CITIES; i++) {
			final int rowY = centerY - 56 + i * 24;
			IDrawing.setPositionAndWidth(leftFields[i], leftX, rowY, colW);
			IDrawing.setPositionAndWidth(rightFields[i], rightX, rowY, colW);

			leftFields[i].setEditableColor2(0xFFFFFFFF);
			leftFields[i].setText2(leftValues[i]);
			leftFields[i].setSelectionStart2(0);
			leftFields[i].setSelectionEnd2(0);

			rightFields[i].setEditableColor2(0xFFFFFFFF);
			rightFields[i].setText2(rightValues[i]);
			rightFields[i].setSelectionStart2(0);
			rightFields[i].setSelectionEnd2(0);
		}

		IDrawing.setPositionAndWidth(buttonMount, centerX - 125, centerY + 46, 250);
		IDrawing.setPositionAndWidth(checkboxBacklit, centerX - 125, centerY + 72, 20);
		IDrawing.setPositionAndWidth(buttonSave, centerX - 125, centerY + 98, 120);
		IDrawing.setPositionAndWidth(buttonCancel, centerX + 5, centerY + 98, 120);

		checkboxLeftEnabled.setChecked(leftEnabled);
		checkboxRightEnabled.setChecked(rightEnabled);
		buttonMount.setMessage2(Text.cast(TextHelper.translatable(getMountKey())));
		checkboxBacklit.setChecked(backlit);

		updateLayoutAndVisibility();
	}

	private void updateLayoutAndVisibility() {
		final int centerX = width / 2;
		final int centerY = height / 2;
		final int leftX = centerX - 158;
		final int rightX = centerX + 8;

		for (int i = 0; i < MAX_CITIES; i++) {
			leftFields[i].setVisibleMapped(leftEnabled && i < leftCount);
			rightFields[i].setVisibleMapped(rightEnabled && i < rightCount);
		}

		final int leftBtnY = centerY - 56 + leftCount * 24;
		final boolean showLeftAdd = leftEnabled && leftCount < MAX_CITIES;
		final boolean showLeftRem = leftEnabled && leftCount > 1;
		IDrawing.setPositionAndWidth(buttonLeftAdd, leftX, leftBtnY, 24);
		IDrawing.setPositionAndWidth(buttonLeftRemove, showLeftAdd ? (leftX + 28) : leftX, leftBtnY, 24);
		buttonLeftAdd.visible = showLeftAdd;
		buttonLeftRemove.visible = showLeftRem;

		final int rightBtnY = centerY - 56 + rightCount * 24;
		final boolean showRightAdd = rightEnabled && rightCount < MAX_CITIES;
		final boolean showRightRem = rightEnabled && rightCount > 1;
		IDrawing.setPositionAndWidth(buttonRightAdd, rightX, rightBtnY, 24);
		IDrawing.setPositionAndWidth(buttonRightRemove, showRightAdd ? (rightX + 28) : rightX, rightBtnY, 24);
		buttonRightAdd.visible = showRightAdd;
		buttonRightRemove.visible = showRightRem;
	}

	@Override
	public void tick2() {
		super.tick2();
		for (int i = 0; i < MAX_CITIES; i++) {
			leftFields[i].tick2();
			rightFields[i].tick2();
		}
	}

	@Override
	public void render(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float tickDelta) {
		renderBackground(graphicsHolder);

		final int centerX = width / 2;
		final int centerY = height / 2;
		final int leftX = centerX - 158;
		final int rightX = centerX + 8;

		graphicsHolder.drawCenteredText(TextHelper.translatable("gui.mtr_polish_pack.tk_title"), centerX, centerY - 104, -1);
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.tk_left_cities"), leftX + 24, centerY - 76, leftEnabled ? 0xFFFFFFFF : 0xFF808080, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.tk_right_cities"), rightX + 24, centerY - 76, rightEnabled ? 0xFFFFFFFF : 0xFF808080, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.backlit_option"), centerX - 100, centerY + 78, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());

		super.render(graphicsHolder, mouseX, mouseY, tickDelta);
	}
}
