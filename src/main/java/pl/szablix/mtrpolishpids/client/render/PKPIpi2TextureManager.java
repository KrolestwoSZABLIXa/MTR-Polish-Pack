package pl.szablix.mtrpolishpids.client.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import org.mtr.mapping.holder.Identifier;
import pl.szablix.mtrpolishpids.MTRPolishPIDS;

import java.awt.*;
import java.awt.font.GlyphVector;
import java.awt.font.TextAttribute;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dynamic Java2D texture generator compliant with PKP PLK Ipi-2 (2024) specifications.
 * Synthesizes authentic Myriad Pro Semibold weight via GlyphVector fill+stroke so text
 * matches real PKP PLK signage thickness and legibility.
 */
public final class PKPIpi2TextureManager {

	private static final Map<String, DynamicIpi2Texture> CACHE = new ConcurrentHashMap<>();
	private static final Map<String, KioskLiveBuffer> KIOSK_LIVE_BUFFERS = new ConcurrentHashMap<>();

	private static final class KioskLiveBuffer {
		final BufferedImage image;
		final int[] pixels;
		final NativeImage nativeImage;
		final NativeImageBackedTexture texture;
		final Identifier identifier;
		String lastDataKey = "";
		int lastScrollPx = -1;

		KioskLiveBuffer(String slotName, int w, int h) {
			this.image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
			this.pixels = ((java.awt.image.DataBufferInt) image.getRaster().getDataBuffer()).getData();
			this.nativeImage = new NativeImage(w, h, false);
			this.texture = new NativeImageBackedTexture(nativeImage);
			this.texture.setFilter(true, false);
			final net.minecraft.util.Identifier mcId = MinecraftClient.getInstance().getTextureManager()
					.registerDynamicTexture("pkp_kiosk_live_" + slotName, texture);
			this.identifier = new Identifier(mcId.getNamespace(), mcId.getPath());
		}

		void uploadFromImage() {
			final int w = image.getWidth();
			final int h = image.getHeight();
			int idx = 0;
			for (int y = 0; y < h; y++) {
				for (int x = 0; x < w; x++) {
					final int argb = pixels[idx++];
					final int a = (argb >> 24) & 0xFF;
					final int r = (argb >> 16) & 0xFF;
					final int gr = (argb >> 8) & 0xFF;
					final int b = argb & 0xFF;
					nativeImage.setColor(x, y, (a << 24) | (b << 16) | (gr << 8) | r);
				}
			}
			texture.upload();
		}
	}

	// Official PKP PLK Ipi-2 (§ 10) palette
	private static final Color RAL_5003_NAVY = new Color(0, 77, 132);        // #004D84
	private static final Color RAL_9010_WHITE = new Color(255, 255, 255);    // #FFFFFF
	private static final Color POSTER_YELLOW = new Color(246, 217, 76);      // Classic PKP Odjazdy yellow
	private static final Color POSTER_YELLOW_ROW = new Color(238, 206, 62);
	private static final Color POSTER_WHITE = new Color(246, 247, 244);      // Classic PKP Przyjazdy white
	private static final Color POSTER_WHITE_ROW = new Color(233, 236, 240);
	private static final Color POSTER_TEXT_DARK = new Color(18, 24, 34);
	private static final Color ACCENT_RED = new Color(204, 24, 24);
	private static final Color ACCENT_GREEN = new Color(18, 128, 56);

	private static Font FONT_MYRIAD_REGULAR;
	private static Font FONT_MYRIAD_ITALIC;
	private static Font FONT_ROBOTO_MEDIUM;
	private static Font FONT_ROBOTO_REGULAR;
	private static Font FONT_ROBOTO_ITALIC;

	static {
		try {
			FONT_MYRIAD_REGULAR = loadFont("/assets/mtr_polish_pack/font/myriad_pro_regular.ttf");
			FONT_MYRIAD_ITALIC = loadFont("/assets/mtr_polish_pack/font/myriad_pro_italic.ttf");
			FONT_ROBOTO_MEDIUM = loadFont("/assets/mtr_polish_pack/font/roboto_medium.ttf");
			FONT_ROBOTO_REGULAR = loadFont("/assets/mtr_polish_pack/font/roboto_regular.ttf");
			FONT_ROBOTO_ITALIC = loadFont("/assets/mtr_polish_pack/font/roboto_italic.ttf");
		} catch (Exception e) {
			MTRPolishPIDS.LOGGER.error("Failed to load TrueType fonts for PKP Ipi-2 renderer", e);
			FONT_MYRIAD_REGULAR = new Font(Font.SANS_SERIF, Font.BOLD, 64);
			FONT_MYRIAD_ITALIC = new Font(Font.SANS_SERIF, Font.ITALIC, 48);
			FONT_ROBOTO_MEDIUM = new Font(Font.SANS_SERIF, Font.BOLD, 32);
			FONT_ROBOTO_REGULAR = new Font(Font.SANS_SERIF, Font.PLAIN, 28);
			FONT_ROBOTO_ITALIC = new Font(Font.SANS_SERIF, Font.ITALIC, 28);
		}
	}

	private PKPIpi2TextureManager() {
	}

	private static Font loadFont(String path) throws Exception {
		try (InputStream is = PKPIpi2TextureManager.class.getResourceAsStream(path)) {
			if (is == null) {
				throw new IllegalArgumentException("Font resource not found: " + path);
			}
			return Font.createFont(Font.TRUETYPE_FONT, is);
		}
	}

	public static class DynamicIpi2Texture {
		public final Identifier identifier;
		public final NativeImageBackedTexture texture;
		public final int width;
		public final int height;
		private long lastUsedTime;

		public DynamicIpi2Texture(Identifier identifier, NativeImageBackedTexture texture, int width, int height) {
			this.identifier = identifier;
			this.texture = texture;
			this.width = width;
			this.height = height;
			this.lastUsedTime = System.currentTimeMillis();
		}

		public void touch() {
			this.lastUsedTime = System.currentTimeMillis();
		}
	}

	/**
	 * Picks preferred font if it contains all glyphs in text; otherwise switches to full-Unicode Roboto
	 * so Polish Extended-A diacritics (ą ć ę ł ń ś ź ż) NEVER render as crossed-out boxes.
	 */
	private static Font resolveBaseFont(Font preferred, Font fallback, String text) {
		if (text == null || text.isEmpty()) {
			return preferred;
		}
		return preferred.canDisplayUpTo(text) == -1 ? preferred : fallback;
	}

	private static Font deriveTracked(Font base, float size, float tracking) {
		final Map<TextAttribute, Object> attrs = new HashMap<>();
		attrs.put(TextAttribute.SIZE, size);
		attrs.put(TextAttribute.TRACKING, tracking);
		return base.deriveFont(Font.PLAIN, size).deriveFont(attrs);
	}

	/**
	 * Renders authentic Semibold weight using vector outline fill + stroke,
	 * automatically falling back to full-Polish Roboto Medium if any glyph is missing in Myriad Pro.
	 */
	private static void drawSemiboldString(Graphics2D g, Font font, String text, float x, float y, float strokeRatio) {
		if (text == null || text.isEmpty()) {
			return;
		}
		Font useFont = font;
		float useStroke = strokeRatio;
		if (font.canDisplayUpTo(text) != -1) {
			useFont = FONT_ROBOTO_MEDIUM.deriveFont(font.getAttributes());
			useStroke = strokeRatio * 0.45f; // Roboto Medium is already medium weight
		}
		final GlyphVector gv = useFont.createGlyphVector(g.getFontRenderContext(), text);
		final Shape outline = gv.getOutline(x, y);
		final Stroke prevStroke = g.getStroke();
		g.setStroke(new BasicStroke(Math.max(0.8f, useFont.getSize2D() * useStroke), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(outline);
		g.fill(outline);
		g.setStroke(prevStroke);
	}

	private static void drawItalicString(Graphics2D g, float size, String text, float x, float y) {
		if (text == null || text.isEmpty()) {
			return;
		}
		final Font base = resolveBaseFont(FONT_MYRIAD_ITALIC, FONT_ROBOTO_ITALIC, text);
		g.setFont(base.deriveFont(Font.PLAIN, size));
		g.drawString(text, x, y);
	}

	// =========================================================================
	// 1. Station Name Board (Tn30 / Tn70 - edge-to-edge navy, no front border)
	// =========================================================================

	public static DynamicIpi2Texture getStationSignTexture(String rawName, int widthBlocks, boolean autoWidth, float worldW, float worldH, boolean showTrainIcon) {
		final String name = (rawName == null || rawName.trim().isEmpty()) ? "Warszawa Centralna" : rawName.trim();
		final int clampedBlocks = Math.max(2, Math.min(3, widthBlocks));
		// Always preserve EXACT worldW / worldH aspect ratio so long station names NEVER squash or stretch!
		final float aspect = Math.max(1.2f, worldW / Math.max(0.2f, worldH));
		final int maxTexW = 3072;
		int h = 320;
		int w = Math.round(h * aspect);
		if (w > maxTexW) {
			w = maxTexW;
			h = Math.max(128, Math.round(w / aspect));
		} else if (w < 640) {
			w = 640;
			h = Math.max(128, Math.round(w / aspect));
		}
		final float scale = h / 320.0f;
		final String key = "station_v7_" + clampedBlocks + "_" + autoWidth + "_" + showTrainIcon + "_" + w + "x" + h + "_" + name;

		final DynamicIpi2Texture existing = CACHE.get(key);
		if (existing != null) {
			existing.touch();
			return existing;
		}

		final BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = img.createGraphics();
		setupQualityHints(g);

		// Edge-to-edge solid RAL 5003 navy background (no border!)
		g.setColor(RAL_5003_NAVY);
		g.fillRect(0, 0, w, h);

		g.setColor(RAL_9010_WHITE);
		final int sideMargin = Math.round(100 * scale);
		final int iconSize = showTrainIcon ? Math.round(176 * scale) : 0;
		final int iconGap = showTrainIcon ? Math.round(48 * scale) : 0;
		final int textAreaLeft = sideMargin + iconSize + iconGap;
		final int maxTextW = Math.max(200, w - textAreaLeft - sideMargin);
		final Font baseFont = resolveBaseFont(FONT_MYRIAD_REGULAR, FONT_ROBOTO_MEDIUM, name);

		final String[] lines = autoWidth ? new String[]{name} : splitStationName(name, maxTextW, g, 194f * scale);
		if (lines.length == 1) {
			float fontSize = 194f * scale;
			final float minFont = 52f * scale;
			Font font = deriveTracked(baseFont, fontSize, 0.045f);
			FontMetrics fm = g.getFontMetrics(font);
			while (fm.stringWidth(lines[0]) > maxTextW && fontSize > minFont) {
				fontSize -= 4f * scale;
				font = deriveTracked(baseFont, fontSize, 0.035f);
				fm = g.getFontMetrics(font);
			}
			final int textW = fm.stringWidth(lines[0]);
			final int totalGroupW = (showTrainIcon ? (iconSize + iconGap) : 0) + textW;
			final float groupStartX = (w - totalGroupW) / 2.0f;
			if (showTrainIcon) {
				drawTrainPictogram(g, Math.round(groupStartX), (h - iconSize) / 2, iconSize);
			}
			final float tx = groupStartX + (showTrainIcon ? (iconSize + iconGap) : 0);
			final float ty = (h - (fm.getAscent() + fm.getDescent())) / 2.0f + fm.getAscent() - 2f * scale;
			g.setColor(RAL_9010_WHITE);
			drawSemiboldString(g, font, lines[0], tx, ty, 0.038f);
		} else {
			if (showTrainIcon) {
				drawTrainPictogram(g, sideMargin, (h - iconSize) / 2, iconSize);
			}
			float fontSize = 128f * scale;
			final float minFont = 48f * scale;
			Font font = deriveTracked(baseFont, fontSize, 0.04f);
			FontMetrics fm = g.getFontMetrics(font);
			while ((fm.stringWidth(lines[0]) > maxTextW || fm.stringWidth(lines[1]) > maxTextW) && fontSize > minFont) {
				fontSize -= 4f * scale;
				font = deriveTracked(baseFont, fontSize, 0.03f);
				fm = g.getFontMetrics(font);
			}
			final int lineGap = Math.round(12 * scale);
			final int blockH = fm.getAscent() * 2 + fm.getDescent() + lineGap;
			final float y1 = (h - blockH) / 2.0f + fm.getAscent() - 2f * scale;
			final float y2 = y1 + fm.getAscent() + lineGap;
			g.setColor(RAL_9010_WHITE);
			drawSemiboldString(g, font, lines[0], textAreaLeft + (maxTextW - fm.stringWidth(lines[0])) / 2.0f, y1, 0.038f);
			drawSemiboldString(g, font, lines[1], textAreaLeft + (maxTextW - fm.stringWidth(lines[1])) / 2.0f, y2, 0.038f);
		}

		g.dispose();
		return registerTexture(key, img, w, h);
	}

	private static String[] splitStationName(String name, int maxTextW, Graphics2D g, float singleFontSize) {
		final Font testFont = deriveTracked(FONT_MYRIAD_REGULAR, singleFontSize, 0.055f);
		final FontMetrics fm = g.getFontMetrics(testFont);
		if (fm.stringWidth(name) <= maxTextW || !name.contains(" ")) {
			return new String[]{name};
		}
		final int mid = name.length() / 2;
		int bestSplit = -1;
		int bestDist = Integer.MAX_VALUE;
		for (int i = 0; i < name.length(); i++) {
			if (name.charAt(i) == ' ') {
				final int dist = Math.abs(i - mid);
				if (dist < bestDist) {
					bestDist = dist;
					bestSplit = i;
				}
			}
		}
		if (bestSplit <= 0 || bestSplit >= name.length() - 1) {
			return new String[]{name};
		}
		return new String[]{name.substring(0, bestSplit).trim(), name.substring(bestSplit + 1).trim()};
	}

	// =========================================================================
	// 2. Pole-Mounted Platform / Track / Sector Sign
	//    Mode 0: Platform + Track (2 rows)
	//    Mode 1: Track + Sector (2 rows)
	//    Mode 2: Platform + Track + Sector (3 rows - PNTA-D)
	//    Mode 3: Platform Only (compact 1 row)
	//    Mode 4: Track Only (compact 1 row)
	//    Mode 5: Sector Only (compact 1 row)
	// =========================================================================

	public static DynamicIpi2Texture getPlatformSignTexture(int mode, String val1, String val2, String val3, boolean numberOnLeft) {
		final String s1 = (val1 == null || val1.trim().isEmpty()) ? "1" : val1.trim();
		final String s2 = (val2 == null || val2.trim().isEmpty()) ? (mode == 1 ? "A" : "1") : val2.trim();
		final String s3 = (val3 == null || val3.trim().isEmpty()) ? "A" : val3.trim();
		final String key = "plat_v2_" + mode + "_" + (numberOnLeft ? "L" : "R") + "_" + s1 + "_" + s2 + "_" + s3;

		final DynamicIpi2Texture existing = CACHE.get(key);
		if (existing != null) {
			existing.touch();
			return existing;
		}

		final int w;
		final int h;
		if (mode == 2) {
			// 3-row (Peron + Tor + Sektor)
			w = 672;
			h = 540;
		} else if (mode == 0) {
			// 2-row (Peron + Tor)
			w = 672;
			h = 384;
		} else if (mode == 1) {
			// 2-row (Tor + Sektor)
			w = 576;
			h = 384;
		} else {
			// Compact single-row (Tylko Peron / Tylko Tor / Tylko Sektor)
			w = 560;
			h = 204;
		}

		final BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = img.createGraphics();
		setupQualityHints(g);

		g.setColor(RAL_5003_NAVY);
		g.fillRect(0, 0, w, h);
		g.setColor(RAL_9010_WHITE);

		final int padX = 28;
		final int divGap = 24;

		if (mode == 2) {
			// 3 rows: peron / tor / sektor
			final int divX = numberOnLeft ? (int) (w * 0.37f) : (int) (w * 0.63f);
			final int padY = 28;
			g.setStroke(new BasicStroke(6.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
			g.drawLine(divX, padY, divX, h - padY);

			drawPlatformRow(g, s1, "peron", "platform", numberOnLeft, divX, padX, divGap, w, 24, 184, 142f, 76f, 42f);
			drawPlatformRow(g, s2, "tor", "track", numberOnLeft, divX, padX, divGap, w, 190, 350, 134f, 70f, 40f);
			drawPlatformRow(g, s3, "sektor", "sector", numberOnLeft, divX, padX, divGap, w, 356, 516, 134f, 70f, 40f);
		} else if (mode == 0 || mode == 1) {
			// 2 rows
			final String row1Pl = (mode == 0) ? "peron" : "tor";
			final String row1En = (mode == 0) ? "platform" : "track";
			final String row2Pl = (mode == 0) ? "tor" : "sektor";
			final String row2En = (mode == 0) ? "track" : "sector";

			final int divX = numberOnLeft ? (int) (w * 0.37f) : (int) (w * 0.63f);
			final int padY = 30;
			g.setStroke(new BasicStroke(6.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
			g.drawLine(divX, padY, divX, h - padY);

			drawPlatformRow(g, s1, row1Pl, row1En, numberOnLeft, divX, padX, divGap, w, 28, 186, mode == 0 ? 152f : 144f, mode == 0 ? 80f : 76f, mode == 0 ? 44f : 42f);
			drawPlatformRow(g, s2, row2Pl, row2En, numberOnLeft, divX, padX, divGap, w, 198, 356, mode == 0 ? 132f : 138f, mode == 0 ? 70f : 72f, mode == 0 ? 40f : 40f);
		} else {
			// Compact 1-row (mode 3 = peron, mode 4 = tor, mode 5 = sektor)
			final String pl = (mode == 3) ? "peron" : (mode == 4 ? "tor" : "sektor");
			final String en = (mode == 3) ? "platform" : (mode == 4 ? "track" : "sector");
			final int divX = numberOnLeft ? (int) (w * 0.38f) : (int) (w * 0.62f);
			final int padY = 26;
			g.setStroke(new BasicStroke(6.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
			g.drawLine(divX, padY, divX, h - padY);

			drawPlatformRow(g, s1, pl, en, numberOnLeft, divX, padX, divGap, w, 20, 184, 146f, 78f, 44f);
		}

		g.dispose();
		return registerTexture(key, img, w, h);
	}

	private static void drawPlatformRow(
			Graphics2D g,
			String value,
			String polishLabel,
			String englishLabel,
			boolean numberOnLeft,
			int divX,
			int padX,
			int divGap,
			int totalW,
			int rowTop,
			int rowBottom,
			float numSize,
			float plSize,
			float enSize
	) {
		final int rowH = rowBottom - rowTop;
		final int rowCenterY = rowTop + rowH / 2;

		final int numZoneLeft = numberOnLeft ? padX : (divX + divGap);
		final int numZoneRight = numberOnLeft ? (divX - divGap) : (totalW - padX);
		final int numZoneW = Math.max(40, numZoneRight - numZoneLeft);

		float actualNumSize = numSize;
		Font numFont = FONT_MYRIAD_REGULAR.deriveFont(Font.PLAIN, actualNumSize);
		FontMetrics numFm = g.getFontMetrics(numFont);
		while (numFm.stringWidth(value) > numZoneW && actualNumSize > 56f) {
			actualNumSize -= 6f;
			numFont = FONT_MYRIAD_REGULAR.deriveFont(Font.PLAIN, actualNumSize);
			numFm = g.getFontMetrics(numFont);
		}

		final int numW = numFm.stringWidth(value);
		final float numX = numZoneLeft + (numZoneW - numW) / 2.0f;
		final float numY = rowCenterY + (numFm.getAscent() - numFm.getDescent()) / 2.0f - 4f;
		drawSemiboldString(g, numFont, value, numX, numY, 0.044f);

		final Font plFont = FONT_MYRIAD_REGULAR.deriveFont(Font.PLAIN, plSize);
		final Font enFont = FONT_MYRIAD_ITALIC.deriveFont(Font.PLAIN, enSize);
		final FontMetrics plFm = g.getFontMetrics(plFont);
		final FontMetrics enFm = g.getFontMetrics(enFont);

		final int plW = plFm.stringWidth(polishLabel);
		final int enW = enFm.stringWidth(englishLabel);

		final float plX = numberOnLeft ? (divX + divGap) : (divX - divGap - plW);
		final float enX = numberOnLeft ? (divX + divGap) : (divX - divGap - enW);

		final int labelBlockH = plFm.getAscent() + 8 + enFm.getAscent();
		final float plY = rowCenterY - labelBlockH / 2.0f + plFm.getAscent() - 4f;
		final float enY = plY + 12f + enFm.getAscent();

		drawSemiboldString(g, plFont, polishLabel, plX, plY, 0.036f);
		g.setFont(enFont);
		g.drawString(englishLabel, enX, enY);
	}

	// =========================================================================
	// 3. Timetable Display Cabinet Frieze (supports 1, 2, or 3 panels wide)
	//    friezeMode 0: G+Tn30 (Station name navy + clean white bottom strip)
	//    friezeMode 1: G+I (Information "i | informacja / information")
	// =========================================================================

	public static DynamicIpi2Texture getCabinetFriezeTexture(int friezeMode, int panelCount, String rawStationName, String rawLogoText, boolean showTrainIcon) {
		final String stationName = (rawStationName == null || rawStationName.trim().isEmpty()) ? "Bydgoszcz Wsch\u00f3d" : rawStationName.trim();
		final String logoText = rawLogoText == null ? "" : rawLogoText.trim();
		final int panels = Math.max(1, Math.min(3, panelCount));
		final String key = "cab_frieze_v6_" + friezeMode + "_" + panels + "_" + showTrainIcon + "_" + stationName + "_" + logoText;

		final DynamicIpi2Texture existing = CACHE.get(key);
		if (existing != null) {
			existing.touch();
			return existing;
		}

		final int h = 256;
		final int w = 512 * panels;
		final BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = img.createGraphics();
		setupQualityHints(g);

		if (friezeMode == 1) {
			g.setColor(RAL_5003_NAVY);
			g.fillRect(0, 0, w, h);

			final int boxSize = 112;
			final int boxX = 48;
			final int boxY = (h - boxSize) / 2;
			g.setColor(RAL_9010_WHITE);
			g.setStroke(new BasicStroke(6.5f));
			g.drawRect(boxX, boxY, boxSize, boxSize);

			final Font iFont = FONT_MYRIAD_REGULAR.deriveFont(Font.PLAIN, 88f);
			final FontMetrics iFm = g.getFontMetrics(iFont);
			drawSemiboldString(g, iFont, "i", boxX + (boxSize - iFm.stringWidth("i")) / 2.0f, boxY + (boxSize + iFm.getAscent() - iFm.getDescent()) / 2.0f - 4f, 0.042f);

			final Font plFont = FONT_MYRIAD_REGULAR.deriveFont(Font.PLAIN, 64f);
			final Font enFont = FONT_MYRIAD_ITALIC.deriveFont(Font.PLAIN, 36f);
			final int textX = boxX + boxSize + 30;
			drawSemiboldString(g, plFont, "informacja", textX, h / 2.0f + 4f, 0.036f);
			g.setFont(enFont);
			g.drawString("information", textX, h / 2.0f + 48f);
		} else {
			// G+Tn30 Station header: Top 76% RAL 5003 navy, bottom 24% clean RAL 9010 white strip
			final int navyH = 196;
			g.setColor(RAL_5003_NAVY);
			g.fillRect(0, 0, w, navyH);

			g.setColor(RAL_9010_WHITE);
			g.fillRect(0, navyH, w, h - navyH);

			final int sidePad = 56;
			final int iconSize = showTrainIcon ? 112 : 0;
			final int iconGap = showTrainIcon ? 32 : 0;
			final int maxTextW = Math.max(180, w - sidePad * 2 - iconSize - iconGap);
			final float baseSingleSize = panels == 1 ? 94f : 114f;
			final Font baseFont = resolveBaseFont(FONT_MYRIAD_REGULAR, FONT_ROBOTO_MEDIUM, stationName);
			// On 2- and 3-panel cabinets ALWAYS keep station name on 1 single line!
			// On 1-panel cabinets only wrap onto 2 lines if it doesn't fit even at 64f.
			final String[] lines = (panels >= 2) ? new String[]{stationName} : splitStationName(stationName, maxTextW, g, 64f);
			g.setColor(RAL_9010_WHITE);
			if (lines.length == 1) {
				float fontSize = baseSingleSize;
				Font font = deriveTracked(baseFont, fontSize, 0.04f);
				FontMetrics fm = g.getFontMetrics(font);
				while (fm.stringWidth(lines[0]) > maxTextW && fontSize > 38f) {
					fontSize -= 3f;
					font = deriveTracked(baseFont, fontSize, 0.03f);
					fm = g.getFontMetrics(font);
				}
				final int textW = fm.stringWidth(lines[0]);
				final int totalW = (showTrainIcon ? (iconSize + iconGap) : 0) + textW;
				final float startX = (w - totalW) / 2.0f;
				if (showTrainIcon) {
					drawTrainPictogram(g, Math.round(startX), (navyH - iconSize) / 2, iconSize);
				}
				final float ty = (navyH - (fm.getAscent() + fm.getDescent())) / 2.0f + fm.getAscent() - 4f;
				g.setColor(RAL_9010_WHITE);
				drawSemiboldString(g, font, lines[0], startX + (showTrainIcon ? (iconSize + iconGap) : 0), ty, 0.038f);
			} else {
				if (showTrainIcon) {
					drawTrainPictogram(g, sidePad, (navyH - iconSize) / 2, iconSize);
				}
				float fontSize = 70f;
				Font font = deriveTracked(baseFont, fontSize, 0.035f);
				FontMetrics fm = g.getFontMetrics(font);
				while ((fm.stringWidth(lines[0]) > maxTextW || fm.stringWidth(lines[1]) > maxTextW) && fontSize > 30f) {
					fontSize -= 3f;
					font = deriveTracked(baseFont, fontSize, 0.03f);
					fm = g.getFontMetrics(font);
				}
				final int lineGap = 10;
				final int blockH = fm.getAscent() * 2 + fm.getDescent() + lineGap;
				final float y1 = (navyH - blockH) / 2.0f + fm.getAscent() - 4f;
				final float y2 = y1 + fm.getAscent() + lineGap;
				final float textZoneLeft = sidePad + iconSize + iconGap;
				g.setColor(RAL_9010_WHITE);
				drawSemiboldString(g, font, lines[0], textZoneLeft + (maxTextW - fm.stringWidth(lines[0])) / 2.0f, y1, 0.038f);
				drawSemiboldString(g, font, lines[1], textZoneLeft + (maxTextW - fm.stringWidth(lines[1])) / 2.0f, y2, 0.038f);
			}

			// Optional logo text on bottom white strip (empty by default -> clean white strip!)
			if (!logoText.isEmpty()) {
				g.setColor(RAL_5003_NAVY);
				final Font logoFont = FONT_MYRIAD_REGULAR.deriveFont(Font.PLAIN, 30f);
				final FontMetrics lFm = g.getFontMetrics(logoFont);
				drawSemiboldString(g, logoFont, logoText, w - 28f - lFm.stringWidth(logoText), navyH + (h - navyH + lFm.getAscent() - lFm.getDescent()) / 2.0f - 2f, 0.036f);
			}
		}

		g.dispose();
		return registerTexture(key, img, w, h);
	}

	// =========================================================================
	// 4. Timetable Display Cabinet Glazed Poster (71 x 100 cm -> 0.71:1 ratio)
	// =========================================================================

	public static DynamicIpi2Texture getCabinetPosterTexture(int posterMode, String rawStationName, List<String> routeEntries, int pageIndex) {
		final String stationName = (rawStationName == null || rawStationName.trim().isEmpty()) ? "Bydgoszcz Wsch\u00f3d" : rawStationName.trim();
		final StringBuilder routeSig = new StringBuilder();
		if (routeEntries != null) {
			for (int i = 0; i < Math.min(42, routeEntries.size()); i++) {
				routeSig.append(routeEntries.get(i)).append(';');
			}
		}
		final String key = "cab_poster_v2_" + posterMode + "_p" + pageIndex + "_" + stationName + "_" + routeSig.toString().hashCode();

		final DynamicIpi2Texture existing = CACHE.get(key);
		if (existing != null) {
			existing.touch();
			return existing;
		}

		final int w = 426;
		final int h = 600;
		final BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = img.createGraphics();
		setupQualityHints(g);

		if (posterMode == 2) {
			drawInfoPoster(g, w, h, stationName);
		} else {
			drawTimetablePoster(g, w, h, posterMode == 0, stationName, routeEntries, pageIndex);
		}

		g.dispose();
		return registerTexture(key, img, w, h);
	}

	private static void drawTimetablePoster(Graphics2D g, int w, int h, boolean isDepartures, String stationName, List<String> routeEntries, int pageIndex) {
		final Color bg = isDepartures ? POSTER_YELLOW : POSTER_WHITE;
		final Color altRow = isDepartures ? POSTER_YELLOW_ROW : POSTER_WHITE_ROW;

		g.setColor(bg);
		g.fillRect(0, 0, w, h);

		final int bannerH = 82;
		g.setColor(RAL_5003_NAVY);
		g.fillRect(0, 0, w, bannerH);

		g.setColor(RAL_9010_WHITE);
		drawSemiboldString(g, FONT_MYRIAD_REGULAR.deriveFont(Font.PLAIN, 30f), isDepartures ? "ODJAZDY" : "PRZYJAZDY", 18, 36, 0.036f);
		g.setFont(FONT_MYRIAD_ITALIC.deriveFont(Font.PLAIN, 17f));
		g.drawString(isDepartures ? "DEPARTURES" : "ARRIVALS", 18, 56);

		float stSize = 20f;
		Font stFont = FONT_MYRIAD_REGULAR.deriveFont(Font.PLAIN, stSize);
		FontMetrics stFm = g.getFontMetrics(stFont);
		while (stFm.stringWidth(stationName) > 210 && stSize > 12f) {
			stSize -= 1f;
			stFont = FONT_MYRIAD_REGULAR.deriveFont(Font.PLAIN, stSize);
			stFm = g.getFontMetrics(stFont);
		}
		drawSemiboldString(g, stFont, stationName, w - 16f - stFm.stringWidth(stationName), 44, 0.036f);

		g.setColor(POSTER_TEXT_DARK);
		g.setFont(FONT_ROBOTO_MEDIUM.deriveFont(Font.PLAIN, 11f));
		g.drawString("WA\u017bNY OD / VALID FROM: 14 XII - 13 XII", 18, bannerH + 18);

		final int tableTop = bannerH + 26;
		g.setColor(RAL_5003_NAVY);
		g.fillRect(14, tableTop, w - 28, 22);
		g.setColor(RAL_9010_WHITE);
		g.setFont(FONT_ROBOTO_MEDIUM.deriveFont(Font.PLAIN, 11f));
		g.drawString("GODZ.", 22, tableTop + 15);
		g.drawString("POCI\u0104G", 76, tableTop + 15);
		g.drawString(isDepartures ? "KIERUNEK / STACJA DOCELOWA" : "ZE STACJI / RELACJA", 146, tableTop + 15);
		g.drawString("PER.", w - 48, tableTop + 15);

		final List<String[]> rows = buildTimetableRows(routeEntries, pageIndex);

		final int rowH = 31;
		int y = tableTop + 22;
		final int maxRows = 14;
		for (int i = 0; i < Math.min(maxRows, rows.size()); i++) {
			if (i % 2 == 1) {
				g.setColor(altRow);
				g.fillRect(14, y, w - 28, rowH);
			}
			final String[] r = rows.get(i);
			g.setColor(POSTER_TEXT_DARK);
			g.setFont(FONT_ROBOTO_MEDIUM.deriveFont(Font.PLAIN, 14f));
			g.drawString(r[0], 22, y + 20);

			final boolean express = r[1].startsWith("IC") || r[1].startsWith("EIP") || r[1].startsWith("EC");
			g.setColor(express ? ACCENT_RED : RAL_5003_NAVY);
			g.setFont(FONT_ROBOTO_MEDIUM.deriveFont(Font.PLAIN, 12f));
			g.drawString(truncateText(g, r[1], 66), 76, y + 19);

			g.setColor(POSTER_TEXT_DARK);
			g.setFont(FONT_ROBOTO_REGULAR.deriveFont(Font.PLAIN, 12f));
			g.drawString(truncateText(g, r[2], w - 205), 146, y + 19);

			g.setFont(FONT_ROBOTO_MEDIUM.deriveFont(Font.PLAIN, 12f));
			g.drawString(r[3], w - 44, y + 19);

			g.setColor(new Color(0, 0, 0, 35));
			g.drawLine(14, y + rowH - 1, w - 14, y + rowH - 1);
			y += rowH;
		}

		g.setColor(POSTER_TEXT_DARK);
		g.setFont(FONT_ROBOTO_REGULAR.deriveFont(Font.PLAIN, 10f));
		g.drawString("IC / EIP - poci\u0105g dalekobie\u017cny   REG / R - poci\u0105g regionalny", 18, h - 14);
	}

	private static List<String[]> buildTimetableRows(List<String> routeEntries, int pageIndex) {
		final List<String[]> rows = new ArrayList<>();
		final int startHour = 5 + pageIndex * 6;
		if (routeEntries != null && !routeEntries.isEmpty()) {
			int hour = startHour;
			int min = 12;
			int idx = pageIndex * 5;
			while (rows.size() < 14) {
				final String entry = routeEntries.get(idx % routeEntries.size());
				final String[] parts = entry.split("\\|", -1);
				final String train = parts.length > 0 && !parts[0].isEmpty() ? parts[0] : "REG";
				final String dest = parts.length > 1 && !parts[1].isEmpty() ? parts[1] : entry;
				final String plat = parts.length > 2 && !parts[2].isEmpty() ? parts[2] : "1";
				rows.add(new String[]{String.format("%02d:%02d", hour % 24, min % 60), train, dest, plat});
				min += 21 + (idx % 3) * 9;
				if (min >= 60) {
					hour += min / 60;
					min %= 60;
				}
				idx++;
			}
			return rows;
		}

		final String[][] fallback = {
				{"05:42", "REG", "Toru\u0144 G\u0142\u00f3wny", "1"},
				{"06:15", "IC 5310", "Warszawa Centralna", "2"},
				{"06:48", "REG", "Gda\u0144sk G\u0142\u00f3wny", "1"},
				{"07:20", "TLK", "Pozna\u0144 G\u0142\u00f3wny", "2"},
				{"08:05", "EIP", "Krak\u00f3w G\u0142\u00f3wny", "2"},
				{"08:52", "REG", "Inowroc\u0142aw", "1"},
				{"09:30", "IC 1810", "Szczecin G\u0142\u00f3wny", "2"},
				{"10:18", "REG", "Bydgoszcz G\u0142\u00f3wna", "1"},
				{"11:44", "IC 5412", "Wroc\u0142aw G\u0142\u00f3wny", "2"},
				{"12:35", "REG", "Toru\u0144 Wschodni", "1"},
				{"13:50", "IC 3510", "Gdynia G\u0142\u00f3wna", "2"},
				{"15:12", "REG", "Pi\u0142a G\u0142\u00f3wna", "1"},
				{"16:28", "IC 5114", "Warszawa Wschodnia", "2"},
				{"17:45", "REG", "Laskowice Pomorskie", "1"}
		};
		for (int i = 0; i < fallback.length; i++) {
			final String[] base = fallback[(i + pageIndex * 4) % fallback.length];
			rows.add(base);
		}
		return rows;
	}

	private static void drawInfoPoster(Graphics2D g, int w, int h, String stationName) {
		g.setColor(POSTER_WHITE);
		g.fillRect(0, 0, w, h);

		g.setColor(RAL_5003_NAVY);
		g.fillRect(0, 0, w, 96);
		g.setColor(RAL_9010_WHITE);
		drawSemiboldString(g, FONT_MYRIAD_REGULAR.deriveFont(Font.PLAIN, 24f), "Informacje dla podr\u00f3\u017cnych", 20, 40, 0.034f);
		g.setFont(FONT_MYRIAD_ITALIC.deriveFont(Font.PLAIN, 16f));
		g.drawString("Passenger Information", 20, 62);
		drawSemiboldString(g, FONT_MYRIAD_REGULAR.deriveFont(Font.PLAIN, 16f), stationName, 20, 84, 0.034f);

		int y = 128;
		g.setColor(RAL_5003_NAVY);
		drawSemiboldString(g, FONT_MYRIAD_REGULAR.deriveFont(Font.PLAIN, 20f), "Zasady bezpiecze\u0144stwa na peronie", 20, y, 0.034f);
		y += 28;
		g.setColor(POSTER_TEXT_DARK);
		g.setFont(FONT_ROBOTO_REGULAR.deriveFont(Font.PLAIN, 14f));
		final String[] bullets = {
				"\u2022 Prosz\u0119 zachowa\u0107 bezpieczn\u0105 odleg\u0142o\u015b\u0107 od kraw\u0119dzi peronu.",
				"\u2022 Zakaz przechodzenia przez tory w miejscach niedozwolonych.",
				"\u2022 Obowi\u0105zuje zakaz palenia tytoniu na terenie peronu.",
				"\u2022 Zwracaj uwag\u0119 na komunikaty g\u0142osowe i tablice SDIP."
		};
		for (String b : bullets) {
			g.drawString(truncateText(g, b, w - 40), 20, y);
			y += 26;
		}

		y += 24;
		g.setColor(ACCENT_GREEN);
		g.fillRoundRect(20, y, w - 40, 110, 12, 12);
		g.setColor(RAL_9010_WHITE);
		drawSemiboldString(g, FONT_MYRIAD_REGULAR.deriveFont(Font.PLAIN, 20f), "NUMERY ALARMOWE / EMERGENCY", 36, y + 32, 0.034f);
		g.setFont(FONT_ROBOTO_MEDIUM.deriveFont(Font.PLAIN, 18f));
		g.drawString("112  - Numer alarmowy", 36, y + 64);
		g.drawString("SOK  - +48 22 474 00 00", 36, y + 92);

		y += 145;
		g.setColor(RAL_5003_NAVY);
		g.fillRect(20, y, w - 40, 4);
		y += 30;
		drawSemiboldString(g, FONT_MYRIAD_REGULAR.deriveFont(Font.PLAIN, 18f), "Pomoc dla os\u00f3b z niepe\u0142nosprawno\u015bci\u0105 (PRM)", 20, y, 0.034f);
		y += 24;
		g.setColor(POSTER_TEXT_DARK);
		g.setFont(FONT_ROBOTO_REGULAR.deriveFont(Font.PLAIN, 13f));
		g.drawString("Zg\u0142oszenie potrzeby asysty: min. 24h przed podr\u00f3\u017c\u0105.", 20, y);
		g.drawString("Portal Pasa\u017cera: portalpasazera.pl", 20, y + 22);
	}

	private static String truncateText(Graphics2D g, String text, int maxW) {
		final FontMetrics fm = g.getFontMetrics();
		if (fm.stringWidth(text) <= maxW) {
			return text;
		}
		String s = text;
		while (s.length() > 3 && fm.stringWidth(s + "...") > maxW) {
			s = s.substring(0, s.length() - 1);
		}
		return s + "...";
	}

	// =========================================================================
	// 5. Full-Span Wide PNT Board (Ipi-2 § 17: "1 | tor   peron 2   tor | 2")
	// =========================================================================

	public static DynamicIpi2Texture getWidePntTexture(String leftTrack, String platformNum, String rightTrack) {
		final String lt = (leftTrack == null || leftTrack.trim().isEmpty()) ? "1" : leftTrack.trim();
		final String pn = (platformNum == null || platformNum.trim().isEmpty()) ? "2" : platformNum.trim();
		final String rt = (rightTrack == null || rightTrack.trim().isEmpty()) ? "3" : rightTrack.trim();
		final String key = "wide_pnt_v1_" + lt + "_" + pn + "_" + rt;

		final DynamicIpi2Texture existing = CACHE.get(key);
		if (existing != null) {
			existing.touch();
			return existing;
		}

		final int w = 1360;
		final int h = 280;
		final BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = img.createGraphics();
		setupQualityHints(g);

		g.setColor(RAL_5003_NAVY);
		g.fillRect(0, 0, w, h);
		g.setColor(RAL_9010_WHITE);

		// Left block: [lt] | tor / track
		final int leftDivX = 165;
		g.setStroke(new BasicStroke(6.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
		g.drawLine(leftDivX, 42, leftDivX, h - 42);
		drawPlatformRow(g, lt, "tor", "track", true, leftDivX, 24, 22, 420, 32, h - 32, 165f, 84f, 44f);

		// Right block: tor / track | [rt]
		final int rightDivX = w - 165;
		g.drawLine(rightDivX, 42, rightDivX, h - 42);
		drawPlatformRow(g, rt, "tor", "track", false, rightDivX, 24, 22, w, 32, h - 32, 165f, 84f, 44f);

		// Center block: peron / platform + large 1.2a platform numeral (Ipi-2 § 17)
		final Font plFont = FONT_MYRIAD_REGULAR.deriveFont(Font.PLAIN, 96f);
		final Font enFont = FONT_MYRIAD_ITALIC.deriveFont(Font.PLAIN, 48f);
		final Font numFont = FONT_MYRIAD_REGULAR.deriveFont(Font.PLAIN, 200f);
		final FontMetrics plFm = g.getFontMetrics(plFont);
		final FontMetrics enFm = g.getFontMetrics(enFont);
		final FontMetrics numFm = g.getFontMetrics(numFont);

		final int labelW = Math.max(plFm.stringWidth("peron"), enFm.stringWidth("platform"));
		final int numW = numFm.stringWidth(pn);
		final int gap = 32;
		final int totalCenterW = labelW + gap + numW;
		final float startX = (w - totalCenterW) / 2.0f;

		final int labelBlockH = plFm.getAscent() + 10 + enFm.getAscent();
		final float plY = h / 2.0f - labelBlockH / 2.0f + plFm.getAscent() - 6f;
		final float enY = plY + 14f + enFm.getAscent();
		drawSemiboldString(g, plFont, "peron", startX, plY, 0.036f);
		g.setFont(enFont);
		g.drawString("platform", startX, enY);

		final float numY = h / 2.0f + (numFm.getAscent() - numFm.getDescent()) / 2.0f - 6f;
		drawSemiboldString(g, numFont, pn, startX + labelW + gap, numY, 0.044f);

		g.dispose();
		return registerTexture(key, img, w, h);
	}

	// =========================================================================
	// 6. Wall / Underpass Directional Platform Entrance Sign (Ipi-2 § 19-20)
	//    preset: 0=Peron, 1=Perony, 2=Wyjście, 3=Przejście pod torami, 4=Własny
	//    arrowDir: 0=Left, 1=Right, 2=Up, 3=Down, 4=Up-Left, 5=Up-Right, 6=None
	// =========================================================================

	public static DynamicIpi2Texture getDirectionSignTexture(int preset, int arrowDir, String mainText, String subText, boolean showTrainIcon) {
		final String safeMain = (mainText == null || mainText.trim().isEmpty()) ? "1" : mainText.trim();
		final String safeSub = subText == null ? "" : subText.trim();
		final String key = "dir_v3_" + preset + "_" + arrowDir + "_" + showTrainIcon + "_" + safeMain + "_" + safeSub;

		final DynamicIpi2Texture existing = CACHE.get(key);
		if (existing != null) {
			existing.touch();
			return existing;
		}

		final boolean hasWhiteFooter = (preset == 2 && !safeSub.isEmpty());
		final int w = 960;
		final int h = hasWhiteFooter ? 360 : 256;
		final int navyH = 256;

		final BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = img.createGraphics();
		setupQualityHints(g);

		g.setColor(RAL_5003_NAVY);
		g.fillRect(0, 0, w, navyH);

		if (hasWhiteFooter) {
			g.setColor(RAL_9010_WHITE);
			g.fillRect(0, navyH, w, h - navyH);
		}

		g.setColor(RAL_9010_WHITE);

		// Determine arrow placement per Ipi-2 § 15: left arrows on left, right arrows on right
		final boolean hasArrow = arrowDir >= 0 && arrowDir <= 5;
		final boolean arrowOnRight = (arrowDir == 1 || arrowDir == 5);
		final int arrowBox = 136;
		final int padX = 44;
		final int arrowX = arrowOnRight ? (w - padX - arrowBox) : padX;
		final int arrowY = (navyH - arrowBox) / 2;

		if (hasArrow) {
			drawIpi2Arrow(g, arrowDir, arrowX, arrowY, arrowBox, RAL_9010_WHITE);
		}

		// Authentic Ipi-2 We2 / verte We2 layout for Peron / Perony:
		// Left arrow:  [←] [TrainIcon] peron/platform [BIG NUM]
		// Right arrow: peron/platform [BIG NUM] [TrainIcon] [→]
		if (preset == 0 || preset == 1) {
			final String plLabel = (preset == 0) ? "peron" : "perony";
			final String enLabel = (preset == 0) ? "platform" : "platforms";
			final int iconSize = showTrainIcon ? 144 : 0;
			final int gap = 34;

			final Font plFont = FONT_MYRIAD_REGULAR.deriveFont(Font.PLAIN, 84f);
			final Font enFont = FONT_MYRIAD_ITALIC.deriveFont(Font.PLAIN, 42f);
			final Font numBase = resolveBaseFont(FONT_MYRIAD_REGULAR, FONT_ROBOTO_MEDIUM, safeMain);
			float numSize = 180f;
			Font numFont = numBase.deriveFont(Font.PLAIN, numSize);
			FontMetrics plFm = g.getFontMetrics(plFont);
			FontMetrics enFm = g.getFontMetrics(enFont);
			FontMetrics numFm = g.getFontMetrics(numFont);

			final int labelW = Math.max(plFm.stringWidth(plLabel), enFm.stringWidth(enLabel));
			final int maxGroupW = w - padX * 2 - (hasArrow ? (arrowBox + gap) : 0);
			while ((labelW + 26 + numFm.stringWidth(safeMain) + (showTrainIcon ? (iconSize + gap) : 0)) > maxGroupW && numSize > 72f) {
				numSize -= 8f;
				numFont = numBase.deriveFont(Font.PLAIN, numSize);
				numFm = g.getFontMetrics(numFont);
			}
			final int numW = numFm.stringWidth(safeMain);
			final int textBlockW = labelW + 26 + numW;

			final int labelBlockH = plFm.getAscent() + 8 + enFm.getAscent();
			final float plY = navyH / 2.0f - labelBlockH / 2.0f + plFm.getAscent() - 6f;
			final float enY = plY + 12f + enFm.getAscent();
			final float numY = navyH / 2.0f + (numFm.getAscent() - numFm.getDescent()) / 2.0f - 4f;

			if (arrowOnRight) {
				// verte We2: [peron/platform 2] [TrainIcon] [→]
				int cursor = arrowX - gap;
				if (showTrainIcon) {
					cursor -= iconSize;
					drawTrainPictogram(g, cursor, (navyH - iconSize) / 2, iconSize);
					cursor -= gap;
				}
				final float numX = cursor - numW;
				final float lblX = numX - 26f - labelW;
				g.setColor(RAL_9010_WHITE);
				drawSemiboldString(g, plFont, plLabel, lblX, plY, 0.038f);
				g.setFont(enFont);
				g.drawString(enLabel, lblX + (labelW - enFm.stringWidth(enLabel)) / 2.0f, enY);
				drawSemiboldString(g, numFont, safeMain, numX, numY, 0.044f);
			} else {
				// We2: [←] [TrainIcon] [peron/platform 2]
				int cursor = hasArrow ? (arrowX + arrowBox + gap) : ((w - textBlockW - (showTrainIcon ? (iconSize + gap) : 0)) / 2);
				if (showTrainIcon) {
					drawTrainPictogram(g, cursor, (navyH - iconSize) / 2, iconSize);
					cursor += iconSize + gap;
				}
				g.setColor(RAL_9010_WHITE);
				drawSemiboldString(g, plFont, plLabel, cursor, plY, 0.038f);
				g.setFont(enFont);
				g.drawString(enLabel, cursor, enY);
				drawSemiboldString(g, numFont, safeMain, cursor + labelW + 26f, numY, 0.044f);
			}

			g.dispose();
			return registerTexture(key, img, w, h);
		}

		// Standard layout for Exit / Underpass / Custom
		final String plText;
		final String enText;
		if (preset == 2) {
			plText = "wyj\u015bcie";
			enText = "exit";
		} else if (preset == 3) {
			plText = "przej\u015bcie pod torami";
			enText = "underpass";
		} else {
			plText = safeMain;
			enText = safeSub;
		}

		final int iconSize = showTrainIcon ? 136 : 0;
		final int iconGap = showTrainIcon ? 32 : 0;
		final int contentLeft = (hasArrow && !arrowOnRight) ? (padX + arrowBox + 40 + iconSize + iconGap) : (padX + (showTrainIcon && !arrowOnRight ? iconSize + iconGap : 0));
		final int contentRight = (hasArrow && arrowOnRight) ? (w - padX - arrowBox - 40 - iconSize - iconGap) : (w - padX);
		final int maxW = Math.max(200, contentRight - contentLeft);

		if (showTrainIcon) {
			final int ix = arrowOnRight ? (arrowX - 32 - iconSize) : (hasArrow ? (arrowX + arrowBox + 32) : padX);
			drawTrainPictogram(g, ix, (navyH - iconSize) / 2, iconSize);
		}

		final Font plBase = resolveBaseFont(FONT_MYRIAD_REGULAR, FONT_ROBOTO_MEDIUM, plText);
		float plSize = (preset == 2) ? 116f : 90f;
		Font plFont = plBase.deriveFont(Font.PLAIN, plSize);
		FontMetrics plFm = g.getFontMetrics(plFont);
		while (plFm.stringWidth(plText) > maxW && plSize > 42f) {
			plSize -= 4f;
			plFont = plBase.deriveFont(Font.PLAIN, plSize);
			plFm = g.getFontMetrics(plFont);
		}

		final Font enBase = resolveBaseFont(FONT_MYRIAD_ITALIC, FONT_ROBOTO_ITALIC, enText);
		final Font enFont = enBase.deriveFont(Font.PLAIN, Math.max(30f, plSize * 0.48f));
		final FontMetrics enFm = g.getFontMetrics(enFont);

		final int plW = plFm.stringWidth(plText);
		final int enW = enFm.stringWidth(enText);
		final float plX;
		final float enX;
		if (!hasArrow && !showTrainIcon) {
			plX = (w - plW) / 2.0f;
			enX = (w - enW) / 2.0f;
		} else if (arrowOnRight) {
			plX = contentRight - plW;
			enX = contentRight - enW;
		} else {
			plX = contentLeft;
			enX = contentLeft;
		}

		g.setColor(RAL_9010_WHITE);
		if (enText.isEmpty()) {
			final float plY = navyH / 2.0f + (plFm.getAscent() - plFm.getDescent()) / 2.0f - 4f;
			drawSemiboldString(g, plFont, plText, plX, plY, 0.038f);
		} else {
			final int blockH = plFm.getAscent() + 12 + enFm.getAscent();
			final float plY = navyH / 2.0f - blockH / 2.0f + plFm.getAscent() - 4f;
			final float enY = plY + 14f + enFm.getAscent();
			drawSemiboldString(g, plFont, plText, plX, plY, 0.038f);
			g.setFont(enFont);
			g.drawString(enText, enX, enY);
		}

		// Optional white external/city strip below "wyjście / exit" (Ipi-2 § 10 & § 19)
		if (hasWhiteFooter) {
			g.setColor(RAL_5003_NAVY);
			final Font subBase = resolveBaseFont(FONT_MYRIAD_REGULAR, FONT_ROBOTO_MEDIUM, safeSub);
			float subSize = 56f;
			Font subFont = subBase.deriveFont(Font.PLAIN, subSize);
			FontMetrics subFm = g.getFontMetrics(subFont);
			while (subFm.stringWidth(safeSub) > w - 96 && subSize > 28f) {
				subSize -= 3f;
				subFont = subBase.deriveFont(Font.PLAIN, subSize);
				subFm = g.getFontMetrics(subFont);
			}
			final float subX = arrowOnRight ? (w - padX - subFm.stringWidth(safeSub)) : padX;
			final float subY = navyH + (h - navyH + subFm.getAscent() - subFm.getDescent()) / 2.0f - 2f;
			drawSemiboldString(g, subFont, safeSub, subX, subY, 0.036f);
		}

		g.dispose();
		return registerTexture(key, img, w, h);
	}

	// =========================================================================
	// 7. Train Direction Board TK (Ipi-2 § 18):
	//    Top Navy: "kierunek / direction"
	//    Bottom White: "← Left Cities"   |   "Right Cities →"
	// =========================================================================

	public static DynamicIpi2Texture getTkDirectionTexture(String rawLeft, String rawRight) {
		final String left = rawLeft == null ? "" : rawLeft.trim();
		final String right = rawRight == null ? "" : rawRight.trim();
		final String key = "tk_v2_" + left + "|" + right;

		final DynamicIpi2Texture existing = CACHE.get(key);
		if (existing != null) {
			existing.touch();
			return existing;
		}

		final int w = 1360;
		final int h = 420;
		final int navyH = 210;

		final BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = img.createGraphics();
		setupQualityHints(g);

		// Top navy half: "kierunek / direction"
		g.setColor(RAL_5003_NAVY);
		g.fillRect(0, 0, w, navyH);
		// Bottom white half: destinations with arrows
		g.setColor(RAL_9010_WHITE);
		g.fillRect(0, navyH, w, h - navyH);

		// Centered "kierunek" + italic "direction"
		g.setColor(RAL_9010_WHITE);
		final Font kFont = FONT_MYRIAD_REGULAR.deriveFont(Font.PLAIN, 82f);
		final Font dFont = FONT_MYRIAD_ITALIC.deriveFont(Font.PLAIN, 42f);
		final FontMetrics kFm = g.getFontMetrics(kFont);
		final FontMetrics dFm = g.getFontMetrics(dFont);
		final int hdrBlockH = kFm.getAscent() + 8 + dFm.getAscent();
		final float kY = (navyH - hdrBlockH) / 2.0f + kFm.getAscent() - 4f;
		final float dY = kY + 12f + dFm.getAscent();
		drawSemiboldString(g, kFont, "kierunek", (w - kFm.stringWidth("kierunek")) / 2.0f, kY, 0.038f);
		g.setFont(dFont);
		g.drawString("direction", (w - dFm.stringWidth("direction")) / 2.0f, dY);

		// Bottom white strip destinations (Ipi-2 § 18: multiple cities stacked vertically with smaller font)
		final int whiteH = h - navyH;
		final int padX = 48;
		final int arrowSize = 112;
		final int arrowGap = 30;
		final List<String> leftLines = splitTkCities(left);
		final List<String> rightLines = splitTkCities(right);
		final boolean hasLeft = !leftLines.isEmpty();
		final boolean hasRight = !rightLines.isEmpty();
		final int maxHalfW = (hasLeft && hasRight) ? (w / 2 - padX - arrowSize - arrowGap - 36) : (w - padX * 2 - arrowSize - arrowGap);

		if (hasLeft) {
			drawIpi2Arrow(g, 0, padX, navyH + (whiteH - arrowSize) / 2, arrowSize, RAL_5003_NAVY);
			drawTkCityColumn(g, leftLines, padX + arrowSize + arrowGap, maxHalfW, navyH, whiteH, true);
		}

		if (hasRight) {
			final int rArrowX = w - padX - arrowSize;
			drawIpi2Arrow(g, 1, rArrowX, navyH + (whiteH - arrowSize) / 2, arrowSize, RAL_5003_NAVY);
			drawTkCityColumn(g, rightLines, rArrowX - arrowGap, maxHalfW, navyH, whiteH, false);
		}

		g.dispose();
		return registerTexture(key, img, w, h);
	}

	private static List<String> splitTkCities(String raw) {
		final List<String> result = new ArrayList<>();
		if (raw == null || raw.trim().isEmpty()) {
			return result;
		}
		for (String part : raw.split("[,;\\n]+")) {
			final String trimmed = part.trim();
			if (!trimmed.isEmpty()) {
				result.add(trimmed);
				if (result.size() >= 3) {
					break;
				}
			}
		}
		return result;
	}

	private static void drawTkCityColumn(Graphics2D g, List<String> lines, int anchorX, int maxW, int bandY, int bandH, boolean leftAlign) {
		if (lines.isEmpty()) {
			return;
		}
		final String joined = String.join(" ", lines);
		final Font base = resolveBaseFont(FONT_MYRIAD_REGULAR, FONT_ROBOTO_MEDIUM, joined);

		float fontSize;
		final float minSize;
		final int lineGap;
		if (lines.size() == 1) {
			fontSize = 84f;
			minSize = 36f;
			lineGap = 0;
		} else if (lines.size() == 2) {
			fontSize = 62f;
			minSize = 30f;
			lineGap = 10;
		} else {
			fontSize = 46f;
			minSize = 24f;
			lineGap = 6;
		}

		Font font = base.deriveFont(Font.PLAIN, fontSize);
		FontMetrics fm = g.getFontMetrics(font);
		while (fontSize > minSize) {
			int widest = 0;
			for (String line : lines) {
				widest = Math.max(widest, fm.stringWidth(line));
			}
			final int totalH = lines.size() * fm.getAscent() + (lines.size() - 1) * (fm.getDescent() + lineGap);
			if (widest <= maxW && totalH <= bandH - 20) {
				break;
			}
			fontSize -= 3f;
			font = base.deriveFont(Font.PLAIN, fontSize);
			fm = g.getFontMetrics(font);
		}

		g.setColor(RAL_5003_NAVY);
		final int lineStep = fm.getAscent() + fm.getDescent() + lineGap;
		final int blockH = lines.size() * fm.getAscent() + (lines.size() - 1) * (fm.getDescent() + lineGap);
		float curY = bandY + (bandH - blockH) / 2.0f + fm.getAscent() - 2f;

		for (String line : lines) {
			final float x = leftAlign ? anchorX : (anchorX - fm.stringWidth(line));
			drawSemiboldString(g, font, line, x, curY, 0.036f);
			curY += lineStep;
		}
	}

	/**
	 * Draws the official PKP PLK Ipi-2 Annex 1 #34 train/station pictogram:
	 * White square tile containing a dark navy front-3/4 modern train silhouette with twin headlights & rails.
	 */
	private static void drawTrainPictogram(Graphics2D g, int x, int y, int size) {
		final Graphics2D g2 = (Graphics2D) g.create();
		setupQualityHints(g2);

		// White square tile
		g2.setColor(RAL_9010_WHITE);
		g2.fillRect(x, y, size, size);

		final float s = size / 100.0f;
		g2.translate(x, y);
		g2.setColor(RAL_5003_NAVY);

		// Side tapering body (3/4 perspective on left)
		final Polygon sideBody = new Polygon(
				new int[]{Math.round(8 * s), Math.round(44 * s), Math.round(44 * s), Math.round(8 * s)},
				new int[]{Math.round(52 * s), Math.round(24 * s), Math.round(76 * s), Math.round(66 * s)},
				4
		);
		g2.fillPolygon(sideBody);

		// Main front cab rounded body
		g2.fillRoundRect(Math.round(36 * s), Math.round(14 * s), Math.round(52 * s), Math.round(64 * s), Math.round(20 * s), Math.round(20 * s));

		// White windshield on front cab
		g2.setColor(RAL_9010_WHITE);
		g2.fillRoundRect(Math.round(44 * s), Math.round(24 * s), Math.round(36 * s), Math.round(20 * s), Math.round(8 * s), Math.round(8 * s));
		// Center windshield mullion
		g2.setColor(RAL_5003_NAVY);
		g2.fillRect(Math.round(61 * s), Math.round(23 * s), Math.round(2.5f * s), Math.round(22 * s));

		// Side window streak on left tapered body
		g2.setColor(RAL_9010_WHITE);
		final Polygon sideWin = new Polygon(
				new int[]{Math.round(13 * s), Math.round(36 * s), Math.round(36 * s), Math.round(13 * s)},
				new int[]{Math.round(52 * s), Math.round(34 * s), Math.round(44 * s), Math.round(56 * s)},
				4
		);
		g2.fillPolygon(sideWin);

		// Twin white headlights
		final int hl = Math.round(7.5f * s);
		g2.fillOval(Math.round(45 * s), Math.round(56 * s), hl, hl);
		g2.fillOval(Math.round(71 * s), Math.round(56 * s), hl, hl);

		// Rails underneath
		g2.setColor(RAL_5003_NAVY);
		g2.setStroke(new BasicStroke(Math.max(2f, 4.5f * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g2.drawLine(Math.round(48 * s), Math.round(78 * s), Math.round(56 * s), Math.round(92 * s));
		g2.drawLine(Math.round(76 * s), Math.round(78 * s), Math.round(84 * s), Math.round(92 * s));

		g2.dispose();
	}

	private static void drawIpi2Arrow(Graphics2D g, int dir, int x, int y, int size, Color color) {
		final Graphics2D g2 = (Graphics2D) g.create();
		final double cx = x + size / 2.0;
		final double cy = y + size / 2.0;
		final double angleDeg;
		switch (dir) {
			case 1: angleDeg = 0; break;     // Right
			case 2: angleDeg = -90; break;   // Up
			case 3: angleDeg = 90; break;    // Down
			case 4: angleDeg = -135; break;  // Up-Left
			case 5: angleDeg = -45; break;   // Up-Right
			case 0:
			default: angleDeg = 180; break;  // Left
		}
		g2.translate(cx, cy);
		g2.rotate(Math.toRadians(angleDeg));

		final float r = size * 0.44f;
		final float stroke = size * 0.14f;
		g2.setColor(color);
		g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
		g2.drawLine(Math.round(-r), 0, Math.round(r * 0.72f), 0);
		final int tipX = Math.round(r);
		final int wingX = Math.round(r * 0.18f);
		final int wingY = Math.round(r * 0.78f);
		g2.drawPolyline(new int[]{wingX, tipX, wingX}, new int[]{-wingY, 0, wingY}, 3);
		g2.dispose();
	}

	public static Identifier getInfoKioskScreenTexture(boolean isArrivals, List<String[]> rows, String customFooter) {
		final String footer = (customFooter == null || customFooter.trim().isEmpty())
				? "Prosimy o zwracanie uwagi na komunikaty i plakaty z rozk\u0142adem jazdy."
				: customFooter.trim();

		final int count = rows == null ? 0 : Math.min(12, rows.size());
		boolean anyScrolling = false;
		final StringBuilder dataKeyBuilder = new StringBuilder(isArrivals ? "arr_" : "dep_");
		dataKeyBuilder.append(footer.hashCode()).append("_");
		for (int i = 0; i < count; i++) {
			final String[] r = rows.get(i);
			if ((r.length > 3 && r[3] != null && r[3].length() > 18) || (r.length > 1 && r[1] != null && r[1].length() > 11)) {
				anyScrolling = true;
			}
			for (String s : r) {
				dataKeyBuilder.append(s == null ? "" : s).append('|');
			}
		}
		final String dataKey = dataKeyBuilder.toString();

		// Smooth continuous pixel scroll (~30 px/sec updated at ~30 FPS, never resets mid-string!)
		final int scrollPx = anyScrolling ? (int) ((System.currentTimeMillis() / 33L) & 0x3FFFFFFF) : 0;

		final int w = 640;
		final int h = 1040;
		final String slotName = isArrivals ? "arr" : "dep";
		final KioskLiveBuffer buf = KIOSK_LIVE_BUFFERS.computeIfAbsent(slotName, k -> new KioskLiveBuffer(k, w, h));

		if (dataKey.equals(buf.lastDataKey) && scrollPx == buf.lastScrollPx) {
			return buf.identifier;
		}
		buf.lastDataKey = dataKey;
		buf.lastScrollPx = scrollPx;

		final Graphics2D g = buf.image.createGraphics();
		setupQualityHints(g);

		final Color hdrNavy = new Color(0x0B, 0x2D, 0x59);
		final Color colHdrBlue = new Color(0x14, 0x3E, 0x73);
		final Color leftEven = new Color(0x0D, 0x33, 0x66);
		final Color leftOdd = new Color(0x15, 0x42, 0x7D);
		final Color rightEven = new Color(0xE8, 0xF1, 0xF8);
		final Color rightOdd = new Color(0xC9, 0xDD, 0xEF);
		final Color delayRed = new Color(0xCC, 0x1E, 0x24);
		final Color yellowAccent = new Color(0xFF, 0xD5, 0x00);
		final Color darkText = new Color(0x0B, 0x22, 0x40);
		final Color viaTextCol = new Color(0x22, 0x44, 0x6A);

		// Background
		g.setColor(hdrNavy);
		g.fillRect(0, 0, w, h);

		// 1. Top title bar: "ODJAZDY Departures" / "PRZYJAZDY Arrivals"
		g.setColor(hdrNavy);
		g.fillRect(0, 0, w, 74);
		final String titlePl = isArrivals ? "PRZYJAZDY" : "ODJAZDY";
		final String titleEn = isArrivals ? "Arrivals" : "Departures";
		final Font titlePlFont = FONT_ROBOTO_MEDIUM.deriveFont(Font.BOLD, 42f);
		final Font titleEnFont = FONT_MYRIAD_ITALIC.deriveFont(Font.PLAIN, 32f);
		g.setColor(isArrivals ? RAL_9010_WHITE : yellowAccent);
		drawSemiboldString(g, titlePlFont, titlePl, 18, 52, 0.03f);
		final int plTitleW = g.getFontMetrics(titlePlFont).stringWidth(titlePl);
		g.setColor(new Color(0xD5, 0xE3, 0xF2));
		g.setFont(titleEnFont);
		g.drawString(titleEn, 28 + plTitleW, 52);

		// 2. Column headers bar
		g.setColor(colHdrBlue);
		g.fillRect(0, 74, w, 42);
		g.setColor(new Color(0xB8, 0xD0, 0xE8));
		g.setFont(FONT_ROBOTO_REGULAR.deriveFont(Font.BOLD, 14f));
		g.drawString(isArrivals ? "Przyjazd / Poci\u0105g" : "Odjazd / Poci\u0105g", 12, 94);
		g.drawString(isArrivals ? "Ze stacji" : "Stacja docelowa", 164, 94);
		g.drawString("Przez", 386, 94);
		g.drawString("Peron", 576, 94);
		g.setFont(FONT_MYRIAD_ITALIC.deriveFont(Font.PLAIN, 12f));
		g.setColor(new Color(0x8E, 0xB2, 0xD4));
		g.drawString(isArrivals ? "Arrival / Train" : "Departure / Train", 12, 110);
		g.drawString(isArrivals ? "From" : "Destination", 164, 110);
		g.drawString("Via", 386, 110);
		g.drawString("Plat.", 576, 110);

		// 3. Live departure / arrival rows (up to 12)
		final int rowsTop = 116;
		final int rowsBottom = 988;
		final int rowH = (rowsBottom - rowsTop) / 12; // 72px per row
		final int leftColW = 154;
		final int destColX = leftColW + 10;
		final int destMaxW = 214;
		final int viaColX = 386;
		final int viaMaxW = 182;

		if (count == 0) {
			g.setColor(rightEven);
			g.fillRect(0, rowsTop, w, rowsBottom - rowsTop);
			g.setColor(darkText);
			final Font emptyFont = FONT_ROBOTO_MEDIUM.deriveFont(Font.PLAIN, 26f);
			final String emptyPl = isArrivals ? "Brak zaplanowanych przyjazd\u00f3w" : "Brak zaplanowanych odjazd\u00f3w";
			final String emptyEn = isArrivals ? "No scheduled arrivals" : "No scheduled departures";
			final FontMetrics efm = g.getFontMetrics(emptyFont);
			g.setFont(emptyFont);
			g.drawString(emptyPl, (w - efm.stringWidth(emptyPl)) / 2, rowsTop + 260);
			g.setFont(FONT_MYRIAD_ITALIC.deriveFont(Font.PLAIN, 20f));
			final FontMetrics eefm = g.getFontMetrics();
			g.setColor(viaTextCol);
			g.drawString(emptyEn, (w - eefm.stringWidth(emptyEn)) / 2, rowsTop + 294);
		} else {
			final Font timeFont = FONT_ROBOTO_MEDIUM.deriveFont(Font.BOLD, 27f);
			final Font trainFont = FONT_ROBOTO_REGULAR.deriveFont(Font.BOLD, 17f);
			final Font delayFont = FONT_ROBOTO_MEDIUM.deriveFont(Font.BOLD, 14f);
			final Font destSingleFont = FONT_ROBOTO_MEDIUM.deriveFont(Font.BOLD, 23f);
			final Font destTwoLineFont = FONT_ROBOTO_MEDIUM.deriveFont(Font.BOLD, 19f);
			final Font viaFont = FONT_ROBOTO_REGULAR.deriveFont(Font.PLAIN, 16f);
			final Font platFont = FONT_ROBOTO_MEDIUM.deriveFont(Font.BOLD, 26f);

			for (int i = 0; i < 12; i++) {
				final int ry = rowsTop + i * rowH;
				final boolean even = (i % 2 == 0);
				g.setColor(even ? leftEven : leftOdd);
				g.fillRect(0, ry, leftColW, rowH);
				g.setColor(even ? rightEven : rightOdd);
				g.fillRect(leftColW, ry, w - leftColW, rowH);

				// Thin horizontal separator
				g.setColor(new Color(0x98, 0xB4, 0xCE));
				g.drawLine(leftColW, ry + rowH - 1, w, ry + rowH - 1);

				if (i >= count) {
					continue;
				}
				final String[] row = rows.get(i);
				final String time = row.length > 0 && row[0] != null ? row[0] : "--:--";
				final String train = row.length > 1 && row[1] != null ? row[1] : "";
				final String dest = row.length > 2 && row[2] != null ? row[2] : "";
				final String via = row.length > 3 && row[3] != null ? row[3] : "";
				final String plat = row.length > 4 && row[4] != null ? row[4] : "-";
				final String delay = row.length > 5 && row[5] != null ? row[5] : "";

				// Left navy cell:
				// Top line: HH:mm + optional red delay badge next to it
				g.setColor(RAL_9010_WHITE);
				g.setFont(timeFont);
				g.drawString(time, 10, ry + 32);

				if (!delay.isEmpty()) {
					g.setFont(delayFont);
					final int dw = g.getFontMetrics().stringWidth(delay);
					final int badgeW = Math.min(leftColW - 92, dw + 10);
					g.setColor(delayRed);
					g.fillRoundRect(88, ry + 11, badgeW, 22, 6, 6);
					g.setColor(RAL_9010_WHITE);
					g.drawString(truncateText(g, delay, badgeW - 6), 88 + Math.max(3, (badgeW - dw) / 2), ry + 27);
				}

				// Bottom line: train/line number below the time (continuous seamless marquee if wider than cell)
				g.setFont(trainFont);
				g.setColor(new Color(0xC6, 0xDE, 0xF5));
				final int trainMaxW = leftColW - 18;
				final int trainTextW = g.getFontMetrics(trainFont).stringWidth(train);
				if (trainTextW <= trainMaxW) {
					g.drawString(train, 10, ry + 58);
				} else {
					final Shape prevTrainClip = g.getClip();
					g.setClip(10, ry + 36, trainMaxW, 34);
					final int loopGap = 44;
					final int cyclePx = trainTextW + loopGap;
					final int pxOffset = scrollPx % cyclePx;
					g.drawString(train, 10 - pxOffset, ry + 58);
					g.drawString(train, 10 - pxOffset + cyclePx, ry + 58);
					g.setClip(prevTrainClip);
				}

				// Destination column: wrap multi-word long station names cleanly into 2 lines!
				g.setColor(darkText);
				g.setFont(destSingleFont);
				final FontMetrics dfm = g.getFontMetrics(destSingleFont);
				if (dfm.stringWidth(dest) <= destMaxW) {
					g.drawString(dest, destColX, ry + 44);
				} else {
					final String[] wrapped = wrapTwoLines(dest);
					if (wrapped.length == 2) {
						g.setFont(destTwoLineFont);
						g.drawString(truncateText(g, wrapped[0], destMaxW), destColX, ry + 30);
						g.drawString(truncateText(g, wrapped[1], destMaxW), destColX, ry + 54);
					} else {
						g.setFont(destTwoLineFont);
						g.drawString(truncateText(g, dest, destMaxW), destColX, ry + 43);
					}
				}

				// Via column: smooth marquee scrolling when intermediate stops exceed column width!
				if (!via.isEmpty()) {
					g.setColor(viaTextCol);
					g.setFont(viaFont);
					final int viaTextW = g.getFontMetrics(viaFont).stringWidth(via);
					final Shape prevClip = g.getClip();
					g.setClip(viaColX, ry, viaMaxW, rowH);
					if (viaTextW <= viaMaxW) {
						g.drawString(via, viaColX, ry + 43);
					} else {
						final int loopGap = 52;
						final int cyclePx = viaTextW + loopGap;
						final int pxOffset = scrollPx % cyclePx;
						g.drawString(via, viaColX - pxOffset, ry + 43);
						g.drawString(via, viaColX - pxOffset + cyclePx, ry + 43);
					}
					g.setClip(prevClip);
				}

				// Platform column (right-aligned / centered)
				g.setColor(darkText);
				g.setFont(platFont);
				final int pw = g.getFontMetrics().stringWidth(plat);
				g.drawString(plat, 604 - pw / 2, ry + 45);
			}
		}

		// 4. Bottom notice strip
		g.setColor(hdrNavy);
		g.fillRect(0, rowsBottom, w, h - rowsBottom);
		g.setColor(new Color(0xE2, 0xEE, 0xFA));
		g.setFont(FONT_ROBOTO_REGULAR.deriveFont(Font.PLAIN, 17f));
		g.drawString(truncateText(g, footer, w - 28), 14, rowsBottom + 33);

		g.dispose();
		buf.uploadFromImage();
		return buf.identifier;
	}

	private static String[] wrapTwoLines(String text) {
		if (text == null || (!text.contains(" ") && !text.contains("-"))) {
			return new String[]{text == null ? "" : text};
		}
		final int mid = text.length() / 2;
		int bestIdx = -1;
		int bestDist = Integer.MAX_VALUE;
		for (int i = 1; i < text.length() - 1; i++) {
			final char c = text.charAt(i);
			if (c == ' ' || c == '-') {
				final int dist = Math.abs(i - mid);
				if (dist < bestDist) {
					bestDist = dist;
					bestIdx = i;
				}
			}
		}
		if (bestIdx <= 0) {
			return new String[]{text};
		}
		if (text.charAt(bestIdx) == '-') {
			return new String[]{text.substring(0, bestIdx + 1).trim(), text.substring(bestIdx + 1).trim()};
		}
		return new String[]{text.substring(0, bestIdx).trim(), text.substring(bestIdx + 1).trim()};
	}

	// =========================================================================
	// Texture upload & LRU cleanup
	// =========================================================================

	private static void setupQualityHints(Graphics2D g) {
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		g.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
	}

	private static DynamicIpi2Texture registerTexture(String key, BufferedImage img, int width, int height) {
		final NativeImage nativeImage = new NativeImage(width, height, false);
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				final int argb = img.getRGB(x, y);
				final int a = (argb >> 24) & 0xFF;
				if (a == 0) {
					nativeImage.setColor(x, y, 0);
					continue;
				}
				final int r = (argb >> 16) & 0xFF;
				final int gr = (argb >> 8) & 0xFF;
				final int b = argb & 0xFF;
				final int abgr = (a << 24) | (b << 16) | (gr << 8) | r;
				nativeImage.setColor(x, y, abgr);
			}
		}

		final NativeImageBackedTexture texture = new NativeImageBackedTexture(nativeImage);
		texture.upload();
		texture.setFilter(true, false);

		final String safeId = key.toLowerCase().replaceAll("[^a-z0-9_.-]", "_");
		final net.minecraft.util.Identifier mcId = MinecraftClient.getInstance().getTextureManager()
				.registerDynamicTexture("pkp_ipi2_" + safeId, texture);

		final Identifier mtrId = new Identifier(mcId.getNamespace(), mcId.getPath());
		final DynamicIpi2Texture result = new DynamicIpi2Texture(mtrId, texture, width, height);
		CACHE.put(key, result);

		if (CACHE.size() > 100) {
			cleanupCache();
		}
		return result;
	}

	private static void cleanupCache() {
		final long now = System.currentTimeMillis();
		CACHE.entrySet().removeIf(entry -> {
			if (now - entry.getValue().lastUsedTime > 600_000) {
				try {
					final net.minecraft.util.Identifier mcId = new net.minecraft.util.Identifier(
							entry.getValue().identifier.getNamespace(),
							entry.getValue().identifier.getPath()
					);
					MinecraftClient.getInstance().getTextureManager().destroyTexture(mcId);
					entry.getValue().texture.close();
				} catch (Exception ignored) {
				}
				return true;
			}
			return false;
		});
	}
}
