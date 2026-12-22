package pl.szablix.mtrpolishpids.client.screen;

import org.mtr.core.data.Platform;
import org.mtr.mapping.holder.ClickableWidget;
import org.mtr.mapping.holder.MinecraftClient;
import org.mtr.mapping.holder.Screen;
import org.mtr.mapping.holder.Text;
import org.mtr.mapping.mapper.ButtonWidgetExtension;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mapping.mapper.ScreenExtension;
import org.mtr.mapping.mapper.TextFieldWidgetExtension;
import org.mtr.mapping.mapper.TextHelper;
import org.mtr.mapping.tool.TextCase;
import org.mtr.mod.client.IDrawing;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Scrollable, searchable platform picker screen for selecting 1 MTR platform from the current station.
 */
public class PlatformPickerScreen extends ScreenExtension {

	private static final int VISIBLE_ROWS = 7;

	private final ScreenExtension parentScreen;
	private final List<Platform> allPlatforms;
	private final long currentSelectedId;
	private final String noneLabelKey;
	private final Consumer<Platform> onSelect;

	private final List<Platform> filteredEntries = new ArrayList<>(); // index 0 is null (= None/Auto)
	private int scrollOffset = 0;
	private String lastQuery = "";

	private final TextFieldWidgetExtension searchField;
	private final ButtonWidgetExtension[] rowButtons = new ButtonWidgetExtension[VISIBLE_ROWS];
	private final ButtonWidgetExtension buttonUp;
	private final ButtonWidgetExtension buttonDown;
	private final ButtonWidgetExtension buttonCancel;

	public PlatformPickerScreen(ScreenExtension parentScreen, List<Platform> platforms, long currentSelectedId, String noneLabelKey, Consumer<Platform> onSelect) {
		super(TextHelper.translatable("gui.mtr_polish_pack.platform_picker_title"));
		this.parentScreen = parentScreen;
		this.allPlatforms = platforms != null ? platforms : new ArrayList<>();
		this.currentSelectedId = currentSelectedId;
		this.noneLabelKey = noneLabelKey;
		this.onSelect = onSelect;

		searchField = new TextFieldWidgetExtension(0, 0, 0, 18, 48, TextCase.DEFAULT, null, null);
		for (int i = 0; i < VISIBLE_ROWS; i++) {
			final int row = i;
			rowButtons[i] = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.literal(""), button -> {
				final int idx = scrollOffset + row;
				if (idx >= 0 && idx < filteredEntries.size()) {
					onSelect.accept(filteredEntries.get(idx));
					MinecraftClient.getInstance().openScreen(new Screen(parentScreen));
				}
			});
		}
		buttonUp = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.literal("\u25B2"), button -> scrollBy(-1));
		buttonDown = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.literal("\u25BC"), button -> scrollBy(1));
		buttonCancel = new ButtonWidgetExtension(0, 0, 0, 20, TextHelper.translatable("gui.cancel"), button ->
				MinecraftClient.getInstance().openScreen(new Screen(parentScreen)));

		rebuildFilter("");
	}

	private void rebuildFilter(String query) {
		final String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		filteredEntries.clear();
		if (q.isEmpty()) {
			filteredEntries.add(null); // None / Auto entry at top
		}
		for (Platform p : allPlatforms) {
			if (p == null) {
				continue;
			}
			final String name = p.getName() == null ? "" : p.getName().trim();
			if (q.isEmpty() || name.toLowerCase(Locale.ROOT).contains(q)) {
				filteredEntries.add(p);
			}
		}
		scrollOffset = 0;
		refreshRowButtons();
	}

	private void scrollBy(int delta) {
		final int maxOffset = Math.max(0, filteredEntries.size() - VISIBLE_ROWS);
		scrollOffset = Math.max(0, Math.min(maxOffset, scrollOffset + delta));
		refreshRowButtons();
	}

	private void refreshRowButtons() {
		final int maxOffset = Math.max(0, filteredEntries.size() - VISIBLE_ROWS);
		scrollOffset = Math.max(0, Math.min(maxOffset, scrollOffset));
		for (int i = 0; i < VISIBLE_ROWS; i++) {
			final int idx = scrollOffset + i;
			if (idx < filteredEntries.size()) {
				final Platform p = filteredEntries.get(idx);
				final boolean isSelected = (p == null && currentSelectedId == 0L) || (p != null && p.getId() == currentSelectedId);
				final String label;
				if (p == null) {
					label = TextHelper.translatable(noneLabelKey).getString();
				} else {
					final String n = p.getName();
					label = (n == null || n.trim().isEmpty()) ? ("#" + p.getId()) : n.trim();
				}
				rowButtons[i].setMessage2(Text.cast(TextHelper.literal(isSelected ? ("> " + label + " <") : label)));
				rowButtons[i].visible = true;
			} else {
				rowButtons[i].visible = false;
			}
		}
		buttonUp.active = scrollOffset > 0;
		buttonDown.active = scrollOffset < maxOffset;
	}

	@Override
	protected void init2() {
		super.init2();

		addChild(new ClickableWidget(searchField));
		for (int i = 0; i < VISIBLE_ROWS; i++) {
			addChild(new ClickableWidget(rowButtons[i]));
		}
		addChild(new ClickableWidget(buttonUp));
		addChild(new ClickableWidget(buttonDown));
		addChild(new ClickableWidget(buttonCancel));

		final int centerX = width / 2;
		final int centerY = height / 2;
		final int listLeft = centerX - 125;

		IDrawing.setPositionAndWidth(searchField, listLeft, centerY - 94, 250);
		searchField.setEditableColor2(0xFFFFFFFF);
		searchField.setText2(lastQuery);

		for (int i = 0; i < VISIBLE_ROWS; i++) {
			IDrawing.setPositionAndWidth(rowButtons[i], listLeft, centerY - 68 + i * 22, 224);
		}
		IDrawing.setPositionAndWidth(buttonUp, listLeft + 228, centerY - 68, 22);
		IDrawing.setPositionAndWidth(buttonDown, listLeft + 228, centerY - 68 + (VISIBLE_ROWS - 1) * 22, 22);
		IDrawing.setPositionAndWidth(buttonCancel, centerX - 60, centerY + 92, 120);

		refreshRowButtons();
	}

	@Override
	public void tick2() {
		super.tick2();
		searchField.tick2();
		final String cur = searchField.getText2();
		if (!cur.equals(lastQuery)) {
			lastQuery = cur;
			rebuildFilter(cur);
		}
	}

	@Override
	public boolean mouseScrolled2(double mouseX, double mouseY, double amount) {
		if (amount > 0) {
			scrollBy(-1);
			return true;
		} else if (amount < 0) {
			scrollBy(1);
			return true;
		}
		return super.mouseScrolled2(mouseX, mouseY, amount);
	}

	@Override
	public void render(GraphicsHolder graphicsHolder, int mouseX, int mouseY, float tickDelta) {
		renderBackground(graphicsHolder);

		final int centerX = width / 2;
		final int centerY = height / 2;
		graphicsHolder.drawCenteredText(TextHelper.translatable("gui.mtr_polish_pack.platform_picker_title"), centerX, centerY - 116, -1);
		graphicsHolder.drawText(TextHelper.translatable("gui.mtr_polish_pack.platform_picker_search"), centerX - 125, centerY - 104, 0xFFA0A0A0, false, GraphicsHolder.getDefaultLight());

		super.render(graphicsHolder, mouseX, mouseY, tickDelta);
	}
}
