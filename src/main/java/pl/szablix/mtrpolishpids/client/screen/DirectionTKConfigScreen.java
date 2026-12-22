package pl.szablix.mtrpolishpids.client.screen;

import org.mtr.mapping.holder.BlockEntity;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.ClickableWidget;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.MinecraftClient;
import org.mtr.mapping.holder.Text;
import org.mtr.mapping.mapper.ButtonWidgetExtension;
import org.mtr.mapping.mapper.CheckboxWidgetExtension;
import org.mtr.mapping.mapper.DirectionHelper;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mapping.mapper.ScreenExtension;
import org.mtr.mapping.mapper.TextFieldWidgetExtension;
import org.mtr.mapping.mapper.TextHelper;
import org.mtr.mapping.tool.TextCase;
import org.mtr.mod.block.IBlock;
import org.mtr.mod.client.IDrawing;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityDirectionTK;
import pl.szablix.mtrpolishpids.client.MTRPolishPIDSClient;
import pl.szablix.mtrpolishpids.client.render.RenderDirectionTK;
import pl.szablix.mtrpolishpids.packet.PacketUpdateDirectionTK;

public class DirectionTKConfigScreen extends ScreenExtension {

	private final BlockPos blockPos;
	private String leftCities;
	private String rightCities;
	private int mountType;
	private boolean backlit;

	private final TextFieldWidgetExtension fieldLeft;
	private final TextFieldWidgetExtension fieldRight;
	private final ButtonWidgetExtension buttonFetchMtr;
	private ButtonWidgetExtension buttonMount;
	private final CheckboxWidgetExtension checkboxBacklit;
	private final ButtonWidgetExtension buttonSave;
	private final ButtonWidgetExtension buttonCancel;

	public DirectionTKConfigScreen(BlockPos blockPos, String leftCities, String rightCities, int mountType, boolean backlit) {
		super(TextHelper.translatable("gui.mtr_polish_pack.tk_title"));
		this.blockPos = blockPos;
		this.leftCities = leftCities == null ? "" : leftCities;
		this.rightCities = rightCities == null ? "" : rightCities;
		this.mountType = Math.max(0, Math.min(2, mountType));
		this.backlit = backlit;

		fieldLeft = new TextFieldWidgetExtension(0, 0, 0, 20, 120, TextCase.DEFAULT, null, null);
		fieldRight = new TextFieldWidgetExtension(0, 0, 0, 20, 120, TextCase.DEFAULT, null, null);

		buttonFetchMtr = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.mtr_polish_pack.tk_fetch_mtr"), button -> {
			final BlockState state = MinecraftClient.getInstance().getWorldMapped().getBlockState(blockPos);
			final Direction facing = IBlock.getStatePropertySafe(state, DirectionHelper.FACING);
			RenderDirectionTK.requestMtrDirectionsAsync(blockPos, facing, dirs -> {
				if (!dirs[0].isEmpty() || !dirs[1].isEmpty()) {
					fieldLeft.setText2(dirs[0]);
					fieldRight.setText2(dirs[1]);
				}
			});
		});
		buttonMount = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getMountKey()), button -> {
			this.mountType = (this.mountType + 1) % 3;
			this.buttonMount.setMessage2(Text.cast(TextHelper.translatable(getMountKey())));
		});
		checkboxBacklit = new CheckboxWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), backlit, checked -> this.backlit = checked);

		buttonSave = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.mtr_polish_pack.save"), button -> {
			final String l = fieldLeft.getText2().trim();
			final String r = fieldRight.getText2().trim();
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
		RenderDirectionTK.prefetchMtrMapData();

		addChild(new ClickableWidget(buttonFetchMtr));
		addChild(new ClickableWidget(fieldLeft));
		addChild(new ClickableWidget(fieldRight));
		addChild(new ClickableWidget(buttonMount));
		addChild(new ClickableWidget(checkboxBacklit));
		addChild(new ClickableWidget(buttonSave));
		addChild(new ClickableWidget(buttonCancel));

		final int centerX = width / 2;
		final int centerY = height / 2;

		IDrawing.setPositionAndWidth(buttonFetchMtr, centerX - 125, centerY - 78, 250);
		IDrawing.setPositionAndWidth(fieldLeft, centerX - 125, centerY - 40, 250);
		IDrawing.setPositionAndWidth(fieldRight, centerX - 125, centerY - 4, 250);
		IDrawing.setPositionAndWidth(buttonMount, centerX - 125, centerY + 24, 250);
		IDrawing.setPositionAndWidth(checkboxBacklit, centerX - 125, centerY + 50, 20);
		IDrawing.setPositionAndWidth(buttonSave, centerX - 125, centerY + 78, 120);
		IDrawing.setPositionAndWidth(buttonCancel, centerX + 5, centerY + 78, 120);

		buttonMount.setMessage2(Text.cast(TextHelper.translatable(getMountKey())));
		checkboxBacklit.setChecked(backlit);

		fieldLeft.setEditableColor2(0xFFFFFFFF);
		fieldLeft.setText2(leftCities);
		fieldLeft.setSelectionStart2(0);
		fieldLeft.setSelectionEnd2(0);

		fieldRight.setEditableColor2(0xFFFFFFFF);
		fieldRight.setText2(rightCities);
		fieldRight.setSelectionStart2(0);
		fieldRight.setSelectionEnd2(0);
	}

	@Override
	public void tick2() {
		super.tick2();
		fieldLeft.tick2();
		fieldRight.tick2();
	}

	@Override
	public void render(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float tickDelta) {
		renderBackground(graphicsHolder);

		final int centerX = width / 2;
		final int centerY = height / 2;
		graphicsHolder.drawCenteredText(TextHelper.translatable("gui.mtr_polish_pack.tk_title"), centerX, centerY - 102, -1);
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.tk_left_cities"), centerX - 125, centerY - 52, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.tk_right_cities"), centerX - 125, centerY - 16, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.backlit_option"), centerX - 100, centerY + 56, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());

		super.render(graphicsHolder, mouseX, mouseY, tickDelta);
	}
}
