package pl.szablix.mtrpolishpids.client.screen;

import org.mtr.core.data.Platform;
import org.mtr.mapping.holder.BlockEntity;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.ClickableWidget;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.MinecraftClient;
import org.mtr.mapping.holder.Screen;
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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityPlatformSign;
import pl.szablix.mtrpolishpids.client.MTRPolishPIDSClient;
import pl.szablix.mtrpolishpids.client.render.RenderPlatformSign;
import pl.szablix.mtrpolishpids.packet.PacketUpdatePlatformSign;

import java.util.List;

public class PlatformSignConfigScreen extends ScreenExtension {

	private final BlockPos blockPos;
	private int signMode;
	private int wingsMode;
	private String leftTop;
	private String leftMid;
	private String leftBottom;
	private String rightTop;
	private String rightMid;
	private String rightBottom;
	private boolean showPole;
	private boolean autoMtr;
	private boolean backlit;
	private long selectedPlatformId;

	private final List<Platform> stationPlatforms;
	private int selectedPlatformIndex = -1; // -1 = None (manual)

	private ButtonWidgetExtension buttonMode;
	private ButtonWidgetExtension buttonWings;
	private ButtonWidgetExtension buttonSelectPlatform;
	private ButtonWidgetExtension buttonFetchMtr;
	private final TextFieldWidgetExtension fieldLeftTop;
	private final TextFieldWidgetExtension fieldLeftMid;
	private final TextFieldWidgetExtension fieldLeftBottom;
	private final TextFieldWidgetExtension fieldRightTop;
	private final TextFieldWidgetExtension fieldRightMid;
	private final TextFieldWidgetExtension fieldRightBottom;
	private final CheckboxWidgetExtension checkboxPole;
	private final CheckboxWidgetExtension checkboxAutoMtr;
	private final CheckboxWidgetExtension checkboxBacklit;
	private final ButtonWidgetExtension buttonSave;
	private final ButtonWidgetExtension buttonCancel;

	public PlatformSignConfigScreen(BlockPos blockPos, int signMode, int wingsMode, String leftTop, String leftMid, String leftBottom, String rightTop, String rightMid, String rightBottom, boolean showPole, boolean autoMtr, boolean backlit, long selectedPlatformId) {
		super(TextHelper.translatable("gui.mtr_polish_pack.platform_sign_title"));
		this.blockPos = blockPos;
		this.signMode = Math.max(0, Math.min(6, signMode));
		this.wingsMode = Math.max(0, Math.min(3, wingsMode));
		this.leftTop = leftTop;
		this.leftMid = leftMid;
		this.leftBottom = leftBottom;
		this.rightTop = rightTop;
		this.rightMid = rightMid;
		this.rightBottom = rightBottom;
		this.showPole = showPole;
		this.autoMtr = autoMtr;
		this.backlit = backlit;
		this.selectedPlatformId = selectedPlatformId;

		this.stationPlatforms = RenderPlatformSign.getStationPlatforms(blockPos);
		if (selectedPlatformId != 0L) {
			for (int i = 0; i < stationPlatforms.size(); i++) {
				if (stationPlatforms.get(i).getId() == selectedPlatformId) {
					selectedPlatformIndex = i;
					break;
				}
			}
		}

		fieldLeftTop = new TextFieldWidgetExtension(0, 0, 0, 18, 8, TextCase.DEFAULT, null, null);
		fieldLeftMid = new TextFieldWidgetExtension(0, 0, 0, 18, 8, TextCase.DEFAULT, null, null);
		fieldLeftBottom = new TextFieldWidgetExtension(0, 0, 0, 18, 8, TextCase.DEFAULT, null, null);
		fieldRightTop = new TextFieldWidgetExtension(0, 0, 0, 18, 8, TextCase.DEFAULT, null, null);
		fieldRightMid = new TextFieldWidgetExtension(0, 0, 0, 18, 8, TextCase.DEFAULT, null, null);
		fieldRightBottom = new TextFieldWidgetExtension(0, 0, 0, 18, 8, TextCase.DEFAULT, null, null);

		buttonMode = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getModeKey()), button -> {
			this.signMode = (this.signMode + 1) % 7;
			this.buttonMode.setMessage2(Text.cast(TextHelper.translatable(getModeKey())));
			this.buttonWings.setMessage2(Text.cast(TextHelper.translatable(getWingsKey())));
			applySelectedPlatformToFields();
			updateVisibility();
		});
		buttonWings = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable(getWingsKey()), button -> {
			this.wingsMode = (this.wingsMode + 1) % 4;
			this.buttonWings.setMessage2(Text.cast(TextHelper.translatable(getWingsKey())));
			updateVisibility();
		});
		buttonSelectPlatform = new ButtonWidgetExtension(0, 0, 0, 20, getSelectedPlatformLabel(), button -> {
			// Preserve manual field edits before opening picker
			this.leftTop = fieldLeftTop.getText2();
			this.leftMid = fieldLeftMid.getText2();
			this.leftBottom = fieldLeftBottom.getText2();
			this.rightTop = fieldRightTop.getText2();
			this.rightMid = fieldRightMid.getText2();
			this.rightBottom = fieldRightBottom.getText2();
			MinecraftClient.getInstance().openScreen(new Screen(new PlatformPickerScreen(
					this,
					stationPlatforms,
					this.selectedPlatformId,
					"gui.mtr_polish_pack.mtr_platform_none",
					picked -> {
						if (picked == null) {
							this.selectedPlatformIndex = -1;
							this.selectedPlatformId = 0L;
						} else {
							this.selectedPlatformId = picked.getId();
							this.selectedPlatformIndex = stationPlatforms.indexOf(picked);
							final String[] m = RenderPlatformSign.mapParsedToMode(this.signMode, RenderPlatformSign.parsePlatformTrackSector(picked.getName()));
							this.leftTop = m[0];
							this.leftMid = m[1];
							this.leftBottom = m[2];
							this.rightTop = m[0];
							this.rightMid = m[1];
							this.rightBottom = m[2];
						}
					}
			)));
		});
		buttonFetchMtr = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.mtr_polish_pack.fetch_mtr_tracks"), button -> {
			if (this.wingsMode == BlockEntityPlatformSign.WINGS_WALL) {
				final String[] nearest = RenderPlatformSign.detectSingleNearestPlatform(blockPos);
				if (nearest != null) {
					final String[] m = RenderPlatformSign.mapParsedToMode(this.signMode, nearest);
					fieldLeftTop.setText2(m[0]);
					fieldLeftMid.setText2(m[1]);
					fieldLeftBottom.setText2(m[2]);
				}
			} else {
				final BlockState state = MinecraftClient.getInstance().getWorldMapped().getBlockState(blockPos);
				final Direction facing = IBlock.getStatePropertySafe(state, DirectionHelper.FACING);
				final String[][] detected = RenderPlatformSign.detectNearestPlatforms(blockPos, facing);
				if (detected[0] != null) {
					final String[] m = RenderPlatformSign.mapParsedToMode(this.signMode, detected[0]);
					fieldLeftTop.setText2(m[0]);
					fieldLeftMid.setText2(m[1]);
					fieldLeftBottom.setText2(m[2]);
				}
				if (detected[1] != null) {
					final String[] m = RenderPlatformSign.mapParsedToMode(this.signMode, detected[1]);
					fieldRightTop.setText2(m[0]);
					fieldRightMid.setText2(m[1]);
					fieldRightBottom.setText2(m[2]);
				}
			}
		});

		checkboxPole = new CheckboxWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), showPole, checked -> this.showPole = checked);
		checkboxAutoMtr = new CheckboxWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), autoMtr, checked -> this.autoMtr = checked);
		checkboxBacklit = new CheckboxWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), backlit, checked -> this.backlit = checked);

		buttonSave = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.mtr_polish_pack.save"), button -> {
			final String lt = safeVal(fieldLeftTop.getText2(), "1");
			final String lm = safeVal(fieldLeftMid.getText2(), this.signMode == BlockEntityPlatformSign.MODE_TRACK_SECTOR ? "A" : "1");
			final String lb = safeVal(fieldLeftBottom.getText2(), "A");
			final String rt = safeVal(fieldRightTop.getText2(), "1");
			final String rm = safeVal(fieldRightMid.getText2(), this.signMode == BlockEntityPlatformSign.MODE_TRACK_SECTOR ? "A" : "2");
			final String rb = safeVal(fieldRightBottom.getText2(), "A");
			final boolean pole = checkboxPole.isChecked2();
			final boolean auto = checkboxAutoMtr.isChecked2();
			final boolean bl = checkboxBacklit.isChecked2();

			final BlockEntity entity = MinecraftClient.getInstance().getWorldMapped().getBlockEntity(blockPos);
			if (entity != null && entity.data instanceof BlockEntityPlatformSign) {
				final BlockEntityPlatformSign signEntity = (BlockEntityPlatformSign) entity.data;
				signEntity.setSignMode(this.signMode);
				signEntity.setWingsMode(this.wingsMode);
				signEntity.setLeftTop(lt);
				signEntity.setLeftMid(lm);
				signEntity.setLeftBottom(lb);
				signEntity.setRightTop(rt);
				signEntity.setRightMid(rm);
				signEntity.setRightBottom(rb);
				signEntity.setShowPole(pole);
				signEntity.setAutoMtr(auto);
				signEntity.setBacklit(bl);
				signEntity.setSelectedPlatformId(this.selectedPlatformId);
			}
			MTRPolishPIDSClient.REGISTRY_CLIENT.sendPacketToServer(new PacketUpdatePlatformSign(blockPos, this.signMode, this.wingsMode, lt, lm, lb, rt, rm, rb, pole, auto, bl, this.selectedPlatformId));
			onClose2();
		});
		buttonCancel = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.cancel"), button -> onClose2());
	}

	private void applySelectedPlatformToFields() {
		if (selectedPlatformIndex >= 0 && selectedPlatformIndex < stationPlatforms.size()) {
			final Platform p = stationPlatforms.get(selectedPlatformIndex);
			final String[] m = RenderPlatformSign.mapParsedToMode(this.signMode, RenderPlatformSign.parsePlatformTrackSector(p.getName()));
			fieldLeftTop.setText2(m[0]);
			fieldLeftMid.setText2(m[1]);
			fieldLeftBottom.setText2(m[2]);
			fieldRightTop.setText2(m[0]);
			fieldRightMid.setText2(m[1]);
			fieldRightBottom.setText2(m[2]);
		}
	}

	private org.mtr.mapping.holder.MutableText getSelectedPlatformLabel() {
		if (selectedPlatformIndex >= 0 && selectedPlatformIndex < stationPlatforms.size()) {
			final String name = stationPlatforms.get(selectedPlatformIndex).getName();
			return TextHelper.translatable("gui.mtr_polish_pack.mtr_platform_selected", name == null || name.isEmpty() ? "?" : name);
		}
		return TextHelper.translatable("gui.mtr_polish_pack.mtr_platform_none");
	}

	private static String safeVal(String text, String fallback) {
		final String t = text == null ? "" : text.trim();
		return t.isEmpty() ? fallback : t;
	}

	private String getModeKey() {
		switch (signMode) {
			case BlockEntityPlatformSign.MODE_TRACK_SECTOR:
				return "gui.mtr_polish_pack.mode_track_sector";
			case BlockEntityPlatformSign.MODE_PLATFORM_TRACK_SECTOR:
				return "gui.mtr_polish_pack.mode_platform_track_sector";
			case BlockEntityPlatformSign.MODE_PLATFORM_ONLY:
				return "gui.mtr_polish_pack.mode_platform_only";
			case BlockEntityPlatformSign.MODE_TRACK_ONLY:
				return "gui.mtr_polish_pack.mode_track_only";
			case BlockEntityPlatformSign.MODE_SECTOR_ONLY:
				return "gui.mtr_polish_pack.mode_sector_only";
			case BlockEntityPlatformSign.MODE_WIDE_PNT:
				return "gui.mtr_polish_pack.mode_wide_pnt";
			case BlockEntityPlatformSign.MODE_PLATFORM_TRACK:
			default:
				return "gui.mtr_polish_pack.mode_platform_track";
		}
	}

	private String getWingsKey() {
		if (signMode == BlockEntityPlatformSign.MODE_WIDE_PNT) {
			if (wingsMode == BlockEntityPlatformSign.WINGS_LEFT) {
				return "gui.mtr_polish_pack.wide_mount_suspended";
			} else if (wingsMode == BlockEntityPlatformSign.WINGS_RIGHT) {
				return "gui.mtr_polish_pack.wide_mount_pole";
			} else if (wingsMode == BlockEntityPlatformSign.WINGS_WALL) {
				return "gui.mtr_polish_pack.wings_wall";
			}
			return "gui.mtr_polish_pack.wide_mount_standing";
		}
		switch (wingsMode) {
			case BlockEntityPlatformSign.WINGS_LEFT:
				return "gui.mtr_polish_pack.wings_left";
			case BlockEntityPlatformSign.WINGS_RIGHT:
				return "gui.mtr_polish_pack.wings_right";
			case BlockEntityPlatformSign.WINGS_WALL:
				return "gui.mtr_polish_pack.wings_wall";
			case BlockEntityPlatformSign.WINGS_BOTH:
			default:
				return "gui.mtr_polish_pack.wings_both";
		}
	}

	private boolean isPoleToggleRelevant() {
		if (wingsMode == BlockEntityPlatformSign.WINGS_WALL) {
			return signMode != BlockEntityPlatformSign.MODE_WIDE_PNT;
		}
		if (signMode == BlockEntityPlatformSign.MODE_WIDE_PNT) {
			return wingsMode == BlockEntityPlatformSign.WINGS_RIGHT;
		}
		return wingsMode == BlockEntityPlatformSign.WINGS_LEFT || wingsMode == BlockEntityPlatformSign.WINGS_RIGHT;
	}

	@Override
	protected void init2() {
		super.init2();

		addChild(new ClickableWidget(buttonMode));
		addChild(new ClickableWidget(buttonWings));
		addChild(new ClickableWidget(buttonSelectPlatform));
		addChild(new ClickableWidget(buttonFetchMtr));
		addChild(new ClickableWidget(fieldLeftTop));
		addChild(new ClickableWidget(fieldLeftMid));
		addChild(new ClickableWidget(fieldLeftBottom));
		addChild(new ClickableWidget(fieldRightTop));
		addChild(new ClickableWidget(fieldRightMid));
		addChild(new ClickableWidget(fieldRightBottom));
		addChild(new ClickableWidget(checkboxPole));
		addChild(new ClickableWidget(checkboxAutoMtr));
		addChild(new ClickableWidget(checkboxBacklit));
		addChild(new ClickableWidget(buttonSave));
		addChild(new ClickableWidget(buttonCancel));

		final int centerX = width / 2;
		final int centerY = height / 2;

		IDrawing.setPositionAndWidth(buttonMode, centerX - 135, centerY - 108, 165);
		IDrawing.setPositionAndWidth(buttonWings, centerX + 35, centerY - 108, 100);
		IDrawing.setPositionAndWidth(buttonSelectPlatform, centerX - 135, centerY - 85, 165);
		IDrawing.setPositionAndWidth(buttonFetchMtr, centerX + 35, centerY - 85, 100);

		IDrawing.setPositionAndWidth(fieldLeftTop, centerX - 135, centerY - 46, 120);
		IDrawing.setPositionAndWidth(fieldLeftMid, centerX - 135, centerY - 16, 120);
		IDrawing.setPositionAndWidth(fieldLeftBottom, centerX - 135, centerY + 14, 120);

		IDrawing.setPositionAndWidth(fieldRightTop, centerX + 15, centerY - 46, 120);
		IDrawing.setPositionAndWidth(fieldRightMid, centerX + 15, centerY - 16, 120);
		IDrawing.setPositionAndWidth(fieldRightBottom, centerX + 15, centerY + 14, 120);

		IDrawing.setPositionAndWidth(checkboxPole, centerX - 135, centerY + 42, 20);
		IDrawing.setPositionAndWidth(checkboxAutoMtr, centerX + 15, centerY + 42, 20);
		IDrawing.setPositionAndWidth(checkboxBacklit, centerX - 135, centerY + 66, 20);

		IDrawing.setPositionAndWidth(buttonSave, centerX - 135, centerY + 94, 130);
		IDrawing.setPositionAndWidth(buttonCancel, centerX + 5, centerY + 94, 130);

		buttonMode.setMessage2(Text.cast(TextHelper.translatable(getModeKey())));
		buttonWings.setMessage2(Text.cast(TextHelper.translatable(getWingsKey())));
		buttonSelectPlatform.setMessage2(Text.cast(getSelectedPlatformLabel()));
		checkboxPole.setChecked(showPole);
		checkboxAutoMtr.setChecked(autoMtr);
		checkboxBacklit.setChecked(backlit);

		initField(fieldLeftTop, leftTop);
		initField(fieldLeftMid, leftMid);
		initField(fieldLeftBottom, leftBottom);
		initField(fieldRightTop, rightTop);
		initField(fieldRightMid, rightMid);
		initField(fieldRightBottom, rightBottom);

		updateVisibility();
	}

	private static void initField(TextFieldWidgetExtension field, String value) {
		field.setEditableColor2(0xFFFFFFFF);
		field.setText2(value == null ? "" : value);
		field.setSelectionStart2(0);
		field.setSelectionEnd2(0);
	}

	private int getRowCount() {
		if (signMode == BlockEntityPlatformSign.MODE_PLATFORM_TRACK_SECTOR) {
			return 3;
		}
		if (signMode == BlockEntityPlatformSign.MODE_PLATFORM_TRACK || signMode == BlockEntityPlatformSign.MODE_TRACK_SECTOR || signMode == BlockEntityPlatformSign.MODE_WIDE_PNT) {
			return 2;
		}
		return 1;
	}

	private void updateVisibility() {
		final int rows = getRowCount();
		final boolean isWall = (wingsMode == BlockEntityPlatformSign.WINGS_WALL);
		final boolean hasLeft = (signMode == BlockEntityPlatformSign.MODE_WIDE_PNT) || isWall || (wingsMode == BlockEntityPlatformSign.WINGS_BOTH || wingsMode == BlockEntityPlatformSign.WINGS_LEFT);
		final boolean hasRight = (signMode == BlockEntityPlatformSign.MODE_WIDE_PNT) || (!isWall && (wingsMode == BlockEntityPlatformSign.WINGS_BOTH || wingsMode == BlockEntityPlatformSign.WINGS_RIGHT));

		fieldLeftTop.setVisibleMapped(hasLeft);
		fieldLeftMid.setVisibleMapped(hasLeft && rows >= 2);
		fieldLeftBottom.setVisibleMapped(hasLeft && rows >= 3);
		fieldRightTop.setVisibleMapped(hasRight);
		fieldRightMid.setVisibleMapped(hasRight && rows >= 2);
		fieldRightBottom.setVisibleMapped(hasRight && rows >= 3);
		checkboxPole.visible = isPoleToggleRelevant();
	}

	@Override
	public void tick2() {
		super.tick2();
		fieldLeftTop.tick2();
		fieldLeftMid.tick2();
		fieldLeftBottom.tick2();
		fieldRightTop.tick2();
		fieldRightMid.tick2();
		fieldRightBottom.tick2();
	}

	@Override
	public void render(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float tickDelta) {
		renderBackground(graphicsHolder);

		final int centerX = width / 2;
		final int centerY = height / 2;
		final int rows = getRowCount();
		final boolean isWall = (wingsMode == BlockEntityPlatformSign.WINGS_WALL);
		final boolean hasLeft = (signMode == BlockEntityPlatformSign.MODE_WIDE_PNT) || isWall || (wingsMode == BlockEntityPlatformSign.WINGS_BOTH || wingsMode == BlockEntityPlatformSign.WINGS_LEFT);
		final boolean hasRight = (signMode == BlockEntityPlatformSign.MODE_WIDE_PNT) || (!isWall && (wingsMode == BlockEntityPlatformSign.WINGS_BOTH || wingsMode == BlockEntityPlatformSign.WINGS_RIGHT));

		final String row1Key;
		final String row2Key;
		final String row3Key = "gui.mtr_polish_pack.field_sector";
		if (signMode == BlockEntityPlatformSign.MODE_TRACK_SECTOR) {
			row1Key = "gui.mtr_polish_pack.field_track";
			row2Key = "gui.mtr_polish_pack.field_sector";
		} else if (signMode == BlockEntityPlatformSign.MODE_TRACK_ONLY) {
			row1Key = "gui.mtr_polish_pack.field_track";
			row2Key = "gui.mtr_polish_pack.field_track";
		} else if (signMode == BlockEntityPlatformSign.MODE_SECTOR_ONLY) {
			row1Key = "gui.mtr_polish_pack.field_sector";
			row2Key = "gui.mtr_polish_pack.field_sector";
		} else {
			row1Key = "gui.mtr_polish_pack.field_platform";
			row2Key = "gui.mtr_polish_pack.field_track";
		}

		graphicsHolder.drawCenteredText(TextHelper.translatable("gui.mtr_polish_pack.platform_sign_title"), centerX, centerY - 122, -1);

		if (hasLeft) {
			graphicsHolder.drawText(TextHelper.translatable(isWall ? "gui.mtr_polish_pack.wings_wall" : "gui.mtr_polish_pack.side_left"), centerX - 135, centerY - 62, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());
			graphicsHolder.drawText(TextHelper.translatable(row1Key), centerX - 135, centerY - 54, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
			if (rows >= 2) {
				graphicsHolder.drawText(TextHelper.translatable(row2Key), centerX - 135, centerY - 25, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
			}
			if (rows >= 3) {
				graphicsHolder.drawText(TextHelper.translatable(row3Key), centerX - 135, centerY + 5, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
			}
		}

		if (hasRight) {
			graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.side_right"), centerX + 15, centerY - 62, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());
			graphicsHolder.drawText(TextHelper.translatable(row1Key), centerX + 15, centerY - 54, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
			if (rows >= 2) {
				graphicsHolder.drawText(TextHelper.translatable(row2Key), centerX + 15, centerY - 25, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
			}
			if (rows >= 3) {
				graphicsHolder.drawText(TextHelper.translatable(row3Key), centerX + 15, centerY + 5, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());
			}
		}

		if (isPoleToggleRelevant()) {
			final String poleOrFlipKey = (wingsMode == BlockEntityPlatformSign.WINGS_WALL)
					? "gui.mtr_polish_pack.wall_numbers_right"
					: "gui.mtr_polish_pack.show_pole";
			graphicsHolder.drawText(TextHelper.translatable(poleOrFlipKey), centerX - 112, centerY + 48, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());
		}
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.auto_mtr_tracks"), centerX + 38, centerY + 48, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.backlit_option"), centerX - 112, centerY + 72, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());

		super.render(graphicsHolder, mouseX, mouseY, tickDelta);
	}
}
