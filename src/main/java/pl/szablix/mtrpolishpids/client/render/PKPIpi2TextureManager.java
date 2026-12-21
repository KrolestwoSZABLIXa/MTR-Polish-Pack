package pl.szablix.mtrpolishpids.client.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import org.mtr.mapping.holder.Identifier;
import pl.szablix.mtrpolishpids.MTRPolishPIDS;

import java.awt.*;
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
 * Generates crisp, cached textures for:
 *  - Station name boards (Tn30 / Tn70)
 *  - Pole-mounted platform/track/sector signs (PNT, tor+sektor, PN, SR)
 *  - Timetable display cabinet friezes (G+Tn30, G+I) and posters (Departures, Arrivals, Info)
 */
public final class PKPIpi2TextureManager {

	private static final Map<String, DynamicIpi2Texture> CACHE = new ConcurrentHashMap<>();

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

	static {
		try {
			FONT_MYRIAD_REGULAR = loadFont("/assets/mtr_polish_pack/font/myriad_pro_regular.ttf");
			FONT_MYRIAD_ITALIC = loadFont("/assets/mtr_polish_pack/font/myriad_pro_italic.ttf");
			FONT_ROBOTO_MEDIUM = loadFont("/assets/mtr_polish_pack/font/roboto_medium.ttf");
			FONT_ROBOTO_REGULAR = loadFont("/assets/mtr_polish_pack/font/roboto_regular.ttf");
		} catch (Exception e) {
			MTRPolishPIDS.LOGGER.error("Failed to load TrueType fonts for PKP Ipi-2 renderer", e);
			FONT_MYRIAD_REGULAR = new Font(Font.SANS_SERIF, Font.BOLD, 64);
			FONT_MYRIAD_ITALIC = new Font(Font.SANS_SERIF, Font.ITALIC, 48);
			FONT_ROBOTO_MEDIUM = new Font(Font.SANS_SERIF, Font.BOLD, 32);
			FONT_ROBOTO_REGULAR = new Font(Font.SANS_SERIF, Font.PLAIN, 28);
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

	private static Font deriveTrackedBold(Font base, float size, float tracking) {
		final Map<TextAttribute, Object> attrs = new HashMap<>();
		attrs.put(TextAttribute.SIZE, size);
		attrs.put(TextAttribute.WEIGHT, TextAttribute.WEIGHT_SEMIBOLD);
		attrs.put(TextAttribute.TRACKING, tracking);
		return base.deriveFont(Font.BOLD, size).deriveFont(attrs);
	}

	// =========================================================================
	// 1. Station Name Board (Tn30 / Tn70 - "Solec Kujawski" style)
	// =========================================================================

	public static DynamicIpi2Texture getStationSignTexture(String rawName, int widthBlocks) {
		final String name = (rawName == null || rawName.trim().isEmpty()) ? "Warszawa Centralna" : rawName.trim();
		final int clampedBlocks = Math.max(2, Math.min(3, widthBlocks));
		final String key = "station_v1_" + clampedBlocks + "_" + name;

		final DynamicIpi2Texture existing = CACHE.get(key);
		if (existing != null) {
			existing.touch();
			return existing;
		}

		// Panel aspect ratio: 2 blocks -> 3.4:1 (880x256), 3 blocks -> 4.6:1 (1180x256)
		final int h = 256;
		final int w = clampedBlocks == 3 ? 1180 : 880;

		final BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = img.createGraphics();
		setupQualityHints(g);

		// Solid RAL 5003 navy background
		g.setColor(RAL_5003_NAVY);
		g.fillRect(0, 0, w, h);

		// Subtle metallic edge highlight (1px) matching real anodized trim
		g.setColor(new Color(0, 62, 108));
		g.drawRect(0, 0, w - 1, h - 1);

		g.setColor(RAL_9010_WHITE);
		final int sideMargin = 68;
		final int maxTextW = w - sideMargin * 2;

		// Ipi-2 § 16: +25% tracking on station names, auto-split into 2 lines for long names
		final String[] lines = splitStationName(name, maxTextW, g, 118f);
		if (lines.length == 1) {
			float fontSize = 118f;
			Font font = deriveTrackedBold(FONT_MYRIAD_REGULAR, fontSize, 0.055f);
			FontMetrics fm = g.getFontMetrics(font);
			while (fm.stringWidth(lines[0]) > maxTextW && fontSize > 48f) {
				fontSize -= 3f;
				font = deriveTrackedBold(FONT_MYRIAD_REGULAR, fontSize, 0.045f);
				fm = g.getFontMetrics(font);
			}
			g.setFont(font);
			final int tx = (w - fm.stringWidth(lines[0])) / 2;
			final int ty = (h - fm.getHeight()) / 2 + fm.getAscent() - 4;
			g.drawString(lines[0], tx, ty);
		} else {
			float fontSize = 88f;
			Font font = deriveTrackedBold(FONT_MYRIAD_REGULAR, fontSize, 0.045f);
			FontMetrics fm = g.getFontMetrics(font);
			while ((fm.stringWidth(lines[0]) > maxTextW || fm.stringWidth(lines[1]) > maxTextW) && fontSize > 42f) {
				fontSize -= 3f;
				font = deriveTrackedBold(FONT_MYRIAD_REGULAR, fontSize, 0.04f);
				fm = g.getFontMetrics(font);
			}
			g.setFont(font);
			final int lineGap = 12;
			final int blockH = fm.getAscent() * 2 + lineGap;
			final int y1 = (h - blockH) / 2 + fm.getAscent() - 6;
			final int y2 = y1 + fm.getAscent() + lineGap;
			g.drawString(lines[0], (w - fm.stringWidth(lines[0])) / 2, y1);
			g.drawString(lines[1], (w - fm.stringWidth(lines[1])) / 2, y2);
		}

		g.dispose();
		return registerTexture(key, img, w, h);
	}

	private static String[] splitStationName(String name, int maxTextW, Graphics2D g, float singleFontSize) {
		final Font testFont = deriveTrackedBold(FONT_MYRIAD_REGULAR, singleFontSize, 0.055f);
		final FontMetrics fm = g.getFontMetrics(testFont);
		if (fm.stringWidth(name) <= maxTextW || !name.contains(" ")) {
			return new String[]{name};
		}
		// Split at the space closest to the middle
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
	// 2. Pole-Mounted Platform / Track / Sector Sign (PNT, tor+sektor, PN, SR)
	//    Mode 0: Platform + Track ("peron / platform" + "tor / track")
	//    Mode 1: Track + Sector ("tor / track" + "sektor / sector")
	//    Mode 2: Platform Only ("peron / platform")
	//    Mode 3: Sector Only ("sektor / sector")
	// =========================================================================

	public static DynamicIpi2Texture getPlatformSignTexture(int mode, String topVal, String bottomVal, boolean numberOnLeft) {
		final String safeTop = (topVal == null || topVal.trim().isEmpty()) ? "1" : topVal.trim();
		final String safeBot = (bottomVal == null || bottomVal.trim().isEmpty()) ? (mode == 1 ? "A" : "2") : bottomVal.trim();
		final String key = "plat_v1_" + mode + "_" + (numberOnLeft ? "L" : "R") + "_" + safeTop + "_" + safeBot;

		final DynamicIpi2Texture existing = CACHE.get(key);
		if (existing != null) {
			existing.touch();
			return existing;
		}

		final boolean twoRow = (mode == 0 || mode == 1);
		final int h = 384;
		final int w = (mode == 0) ? 672 : (mode == 1 ? 560 : 544);

		final BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = img.createGraphics();
		setupQualityHints(g);

		// Solid RAL 5003 navy background
		g.setColor(RAL_5003_NAVY);
		g.fillRect(0, 0, w, h);

		g.setColor(RAL_9010_WHITE);

		if (twoRow) {
			final String row1Pl = (mode == 0) ? "peron" : "tor";
			final String row1En = (mode == 0) ? "platform" : "track";
			final String row2Pl = (mode == 0) ? "tor" : "sektor";
			final String row2En = (mode == 0) ? "track" : "sector";

			// Divider X position: outer number column ~38% width, inner label column ~62% width
			final int divX = numberOnLeft ? (int) (w * 0.37f) : (int) (w * 0.63f);
			final int padY = 34;
			final int padX = 28;
			final int divGap = 24;

			// Thin vertical white divider line spanning top of row 1 to bottom of row 2
			g.setStroke(new BasicStroke(5.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
			g.drawLine(divX, padY, divX, h - padY);

			// Row 1 (top half) & Row 2 (bottom half)
			drawPlatformRow(g, safeTop, row1Pl, row1En, numberOnLeft, divX, padX, divGap, w, 34, 184, mode == 0 ? 150f : 142f, mode == 0 ? 78f : 74f, mode == 0 ? 44f : 42f);
			drawPlatformRow(g, safeBot, row2Pl, row2En, numberOnLeft, divX, padX, divGap, w, 200, 350, mode == 0 ? 128f : 136f, mode == 0 ? 68f : 70f, mode == 0 ? 40f : 40f);
		} else {
			// Single-row mode (PN: peron / platform, SR: sektor / sector)
			final String pl = (mode == 2) ? "peron" : "sektor";
			final String en = (mode == 2) ? "platform" : "sector";
			final int divX = numberOnLeft ? (int) (w * 0.40f) : (int) (w * 0.60f);
			final int padY = 56;
			final int padX = 32;
			final int divGap = 26;

			g.setStroke(new BasicStroke(6.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
			g.drawLine(divX, padY, divX, h - padY);

			drawPlatformRow(g, safeTop, pl, en, numberOnLeft, divX, padX, divGap, w, 72, 312, 210f, 94f, 52f);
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

		// Available width for value column
		final int numZoneLeft = numberOnLeft ? padX : (divX + divGap);
		final int numZoneRight = numberOnLeft ? (divX - divGap) : (totalW - padX);
		final int numZoneW = Math.max(40, numZoneRight - numZoneLeft);

		float actualNumSize = numSize;
		Font numFont = FONT_MYRIAD_REGULAR.deriveFont(Font.BOLD, actualNumSize);
		FontMetrics numFm = g.getFontMetrics(numFont);
		while (numFm.stringWidth(value) > numZoneW && actualNumSize > 56f) {
			actualNumSize -= 6f;
			numFont = FONT_MYRIAD_REGULAR.deriveFont(Font.BOLD, actualNumSize);
			numFm = g.getFontMetrics(numFont);
		}

		g.setFont(numFont);
		final int numW = numFm.stringWidth(value);
		// Center value inside its column, vertically centered in row
		final int numX = numZoneLeft + (numZoneW - numW) / 2;
		final int numY = rowCenterY + (numFm.getAscent() - numFm.getDescent()) / 2 - 4;
		g.drawString(value, numX, numY);

		// Labels column (Polish bold upright + English italic below)
		final Font plFont = FONT_MYRIAD_REGULAR.deriveFont(Font.BOLD, plSize);
		final Font enFont = FONT_MYRIAD_ITALIC.deriveFont(Font.PLAIN, enSize);
		final FontMetrics plFm = g.getFontMetrics(plFont);
		final FontMetrics enFm = g.getFontMetrics(enFont);

		final int plW = plFm.stringWidth(polishLabel);
		final int enW = enFm.stringWidth(englishLabel);

		// If numberOnLeft -> labels are to the right of divider, left-aligned to divider
		// If !numberOnLeft -> labels are to the left of divider, right-aligned to divider
		final int plX = numberOnLeft ? (divX + divGap) : (divX - divGap - plW);
		final int enX = numberOnLeft ? (divX + divGap) : (divX - divGap - enW);

		final int labelBlockH = plFm.getAscent() + 8 + enFm.getAscent();
		final int plY = rowCenterY - labelBlockH / 2 + plFm.getAscent() - 4;
		final int enY = plY + 12 + enFm.getAscent();

		g.setFont(plFont);
		g.drawString(polishLabel, plX, plY);
		g.setFont(enFont);
		g.drawString(englishLabel, enX, enY);
	}

	// =========================================================================
	// 3. Timetable Display Cabinet Frieze (3503.jpg: 84 x 42 cm -> 2:1 ratio)
	//    friezeMode 0: G+Tn30 (Station name navy + white bottom strip with logo)
	//    friezeMode 1: G+I (Information "i | informacja / information")
	// =========================================================================

	public static DynamicIpi2Texture getCabinetFriezeTexture(int friezeMode, String rawStationName, String rawLogoText) {
		final String stationName = (rawStationName == null || rawStationName.trim().isEmpty()) ? "Bydgoszcz Wsch\u00f3d" : rawStationName.trim();
		final String logoText = (rawLogoText == null || rawLogoText.trim().isEmpty()) ? "PKP PLK" : rawLogoText.trim();
		final String key = "cab_frieze_v1_" + friezeMode + "_" + stationName + "_" + logoText;

		final DynamicIpi2Texture existing = CACHE.get(key);
		if (existing != null) {
			existing.touch();
			return existing;
		}

		final int w = 512;
		final int h = 256;
		final BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		final Graphics2D g = img.createGraphics();
		setupQualityHints(g);

		if (friezeMode == 1) {
			// G+I Information frieze: full RAL 5003 navy
			g.setColor(RAL_5003_NAVY);
			g.fillRect(0, 0, w, h);

			// Framed white 'i' square pictogram on the left
			final int boxSize = 112;
			final int boxX = 44;
			final int boxY = (h - boxSize) / 2;
			g.setColor(RAL_9010_WHITE);
			g.setStroke(new BasicStroke(6f));
			g.drawRect(boxX, boxY, boxSize, boxSize);

			final Font iFont = FONT_MYRIAD_REGULAR.deriveFont(Font.BOLD, 88f);
			g.setFont(iFont);
			final FontMetrics iFm = g.getFontMetrics();
			g.drawString("i", boxX + (boxSize - iFm.stringWidth("i")) / 2, boxY + (boxSize + iFm.getAscent() - iFm.getDescent()) / 2 - 4);

			// "informacja" / "information"
			final Font plFont = FONT_MYRIAD_REGULAR.deriveFont(Font.BOLD, 62f);
			final Font enFont = FONT_MYRIAD_ITALIC.deriveFont(Font.PLAIN, 36f);
			final int textX = boxX + boxSize + 28;
			g.setFont(plFont);
			g.drawString("informacja", textX, h / 2 + 4);
			g.setFont(enFont);
			g.drawString("information", textX, h / 2 + 48);
		} else {
			// G+Tn30 Station header matching 3503.jpg:
			// Top 76% RAL 5003 navy, bottom 24% RAL 9010 white strip with right-aligned logo
			final int navyH = 196;
			g.setColor(RAL_5003_NAVY);
			g.fillRect(0, 0, w, navyH);

			g.setColor(RAL_9010_WHITE);
			g.fillRect(0, navyH, w, h - navyH);

			// Station name (1 or 2 lines) inside navy area
			final int maxTextW = w - 48;
			final String[] lines = splitStationName(stationName, maxTextW, g, 74f);
			g.setColor(RAL_9010_WHITE);
			if (lines.length == 1) {
				float fontSize = 72f;
				Font font = deriveTrackedBold(FONT_MYRIAD_REGULAR, fontSize, 0.04f);
				FontMetrics fm = g.getFontMetrics(font);
				while (fm.stringWidth(lines[0]) > maxTextW && fontSize > 34f) {
					fontSize -= 3f;
					font = deriveTrackedBold(FONT_MYRIAD_REGULAR, fontSize, 0.03f);
					fm = g.getFontMetrics(font);
				}
				g.setFont(font);
				g.drawString(lines[0], (w - fm.stringWidth(lines[0])) / 2, (navyH + fm.getAscent() - fm.getDescent()) / 2 - 2);
			} else {
				float fontSize = 62f;
				Font font = deriveTrackedBold(FONT_MYRIAD_REGULAR, fontSize, 0.035f);
				FontMetrics fm = g.getFontMetrics(font);
				while ((fm.stringWidth(lines[0]) > maxTextW || fm.stringWidth(lines[1]) > maxTextW) && fontSize > 30f) {
					fontSize -= 3f;
					font = deriveTrackedBold(FONT_MYRIAD_REGULAR, fontSize, 0.03f);
					fm = g.getFontMetrics(font);
				}
				g.setFont(font);
				final int lineGap = 8;
				final int blockH = fm.getAscent() * 2 + lineGap;
				final int y1 = (navyH - blockH) / 2 + fm.getAscent() - 4;
				final int y2 = y1 + fm.getAscent() + lineGap;
				g.drawString(lines[0], (w - fm.stringWidth(lines[0])) / 2, y1);
				g.drawString(lines[1], (w - fm.stringWidth(lines[1])) / 2, y2);
			}

			// Bottom white strip: right-aligned PKP PLK logo/text
			g.setColor(RAL_5003_NAVY);
			final Font logoFont = FONT_MYRIAD_REGULAR.deriveFont(Font.BOLD, 30f);
			g.setFont(logoFont);
			final FontMetrics lFm = g.getFontMetrics();
			g.drawString(logoText, w - 24 - lFm.stringWidth(logoText), navyH + (h - navyH + lFm.getAscent() - lFm.getDescent()) / 2 - 2);
		}

		g.dispose();
		return registerTexture(key, img, w, h);
	}

	// =========================================================================
	// 4. Timetable Display Cabinet Glazed Poster (71 x 100 cm -> 0.71:1 ratio)
	//    posterMode 0: Yellow Departures ("ODJAZDY / DEPARTURES")
	//    posterMode 1: White Arrivals ("PRZYJAZDY / ARRIVALS")
	//    posterMode 2: Passenger Info ("INFORMACJE DLA PODRÓŻNYCH")
	// =========================================================================

	public static DynamicIpi2Texture getCabinetPosterTexture(int posterMode, String rawStationName, List<String> routeEntries) {
		final String stationName = (rawStationName == null || rawStationName.trim().isEmpty()) ? "Bydgoszcz Wsch\u00f3d" : rawStationName.trim();
		final StringBuilder routeSig = new StringBuilder();
		if (routeEntries != null) {
			for (int i = 0; i < Math.min(12, routeEntries.size()); i++) {
				routeSig.append(routeEntries.get(i)).append(';');
			}
		}
		final String key = "cab_poster_v1_" + posterMode + "_" + stationName + "_" + routeSig.toString().hashCode();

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
			drawTimetablePoster(g, w, h, posterMode == 0, stationName, routeEntries);
		}

		g.dispose();
		return registerTexture(key, img, w, h);
	}

	private static void drawTimetablePoster(Graphics2D g, int w, int h, boolean isDepartures, String stationName, List<String> routeEntries) {
		final Color bg = isDepartures ? POSTER_YELLOW : POSTER_WHITE;
		final Color altRow = isDepartures ? POSTER_YELLOW_ROW : POSTER_WHITE_ROW;

		// Paper sheet background
		g.setColor(bg);
		g.fillRect(0, 0, w, h);

		// Top dark navy banner
		final int bannerH = 82;
		g.setColor(RAL_5003_NAVY);
		g.fillRect(0, 0, w, bannerH);

		g.setColor(RAL_9010_WHITE);
		g.setFont(FONT_MYRIAD_REGULAR.deriveFont(Font.BOLD, 30f));
		g.drawString(isDepartures ? "ODJAZDY" : "PRZYJAZDY", 18, 36);
		g.setFont(FONT_MYRIAD_ITALIC.deriveFont(Font.PLAIN, 17f));
		g.drawString(isDepartures ? "DEPARTURES" : "ARRIVALS", 18, 56);

		// Station name right-aligned in banner
		float stSize = 20f;
		Font stFont = FONT_MYRIAD_REGULAR.deriveFont(Font.BOLD, stSize);
		FontMetrics stFm = g.getFontMetrics(stFont);
		while (stFm.stringWidth(stationName) > 210 && stSize > 12f) {
			stSize -= 1f;
			stFont = FONT_MYRIAD_REGULAR.deriveFont(Font.BOLD, stSize);
			stFm = g.getFontMetrics(stFont);
		}
		g.setFont(stFont);
		g.drawString(stationName, w - 16 - stFm.stringWidth(stationName), 44);

		// Sub-header validity strip
		g.setColor(POSTER_TEXT_DARK);
		g.setFont(FONT_ROBOTO_MEDIUM.deriveFont(Font.PLAIN, 11f));
		g.drawString("WA\u017bNY OD / VALID FROM: 14 XII - 13 XII", 18, bannerH + 18);

		// Column header bar
		final int tableTop = bannerH + 26;
		g.setColor(RAL_5003_NAVY);
		g.fillRect(14, tableTop, w - 28, 22);
		g.setColor(RAL_9010_WHITE);
		g.setFont(FONT_ROBOTO_MEDIUM.deriveFont(Font.PLAIN, 11f));
		g.drawString("GODZ.", 22, tableTop + 15);
		g.drawString("POCI\u0104G", 76, tableTop + 15);
		g.drawString(isDepartures ? "KIERUNEK / STACJA DOCELOWA" : "ZE STACJI / RELACJA", 146, tableTop + 15);
		g.drawString("PER.", w - 48, tableTop + 15);

		// Build rows (real MTR routes if present, otherwise realistic PKP schedule)
		final List<String[]> rows = buildTimetableRows(routeEntries);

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

			// Highlight IC / EIP in red, regional in dark navy
			final boolean express = r[1].startsWith("IC") || r[1].startsWith("EIP") || r[1].startsWith("EC");
			g.setColor(express ? ACCENT_RED : RAL_5003_NAVY);
			g.setFont(FONT_ROBOTO_MEDIUM.deriveFont(Font.PLAIN, 12f));
			g.drawString(r[1], 76, y + 19);

			g.setColor(POSTER_TEXT_DARK);
			g.setFont(FONT_ROBOTO_REGULAR.deriveFont(Font.PLAIN, 12f));
			final String dest = truncateText(g, r[2], w - 205);
			g.drawString(dest, 146, y + 19);

			g.setFont(FONT_ROBOTO_MEDIUM.deriveFont(Font.PLAIN, 12f));
			g.drawString(r[3], w - 44, y + 19);

			// Thin row separator
			g.setColor(new Color(0, 0, 0, 35));
			g.drawLine(14, y + rowH - 1, w - 14, y + rowH - 1);
			y += rowH;
		}

		// Footer legend
		g.setColor(POSTER_TEXT_DARK);
		g.setFont(FONT_ROBOTO_REGULAR.deriveFont(Font.PLAIN, 10f));
		g.drawString("IC / EIP - poci\u0105g dalekobie\u017cny   REG / R - poci\u0105g regionalny", 18, h - 14);
	}

	private static List<String[]> buildTimetableRows(List<String> routeEntries) {
		final List<String[]> rows = new ArrayList<>();
		if (routeEntries != null && !routeEntries.isEmpty()) {
			int hour = 6;
			int min = 12;
			int idx = 0;
			while (rows.size() < 14) {
				final String entry = routeEntries.get(idx % routeEntries.size());
				final String[] parts = entry.split("\\|", -1);
				final String train = parts.length > 0 && !parts[0].isEmpty() ? parts[0] : "REG";
				final String dest = parts.length > 1 && !parts[1].isEmpty() ? parts[1] : entry;
				final String plat = parts.length > 2 && !parts[2].isEmpty() ? parts[2] : "1";
				rows.add(new String[]{String.format("%02d:%02d", hour % 24, min % 60), train, dest, plat});
				min += 23 + (idx % 3) * 11;
				if (min >= 60) {
					hour += min / 60;
					min %= 60;
				}
				idx++;
			}
			return rows;
		}

		// Realistic Polish fallback schedule
		rows.add(new String[]{"05:42", "REG", "Toru\u0144 G\u0142\u00f3wny", "1"});
		rows.add(new String[]{"06:15", "IC 5310", "Warszawa Centralna", "2"});
		rows.add(new String[]{"06:48", "REG", "Gda\u0144sk G\u0142\u00f3wny", "1"});
		rows.add(new String[]{"07:20", "TLK", "Pozna\u0144 G\u0142\u00f3wny", "2"});
		rows.add(new String[]{"08:05", "EIP", "Krak\u00f3w G\u0142\u00f3wny", "2"});
		rows.add(new String[]{"08:52", "REG", "Inowroc\u0142aw", "1"});
		rows.add(new String[]{"09:30", "IC 1810", "Szczecin G\u0142\u00f3wny", "2"});
		rows.add(new String[]{"10:18", "REG", "Bydgoszcz G\u0142\u00f3wna", "1"});
		rows.add(new String[]{"11:44", "IC 5412", "Wroc\u0142aw G\u0142\u00f3wny", "2"});
		rows.add(new String[]{"12:35", "REG", "Toru\u0144 Wschodni", "1"});
		rows.add(new String[]{"13:50", "IC 3510", "Gdynia G\u0142\u00f3wna", "2"});
		rows.add(new String[]{"15:12", "REG", "Pi\u0142a G\u0142\u00f3wna", "1"});
		rows.add(new String[]{"16:28", "IC 5114", "Warszawa Wschodnia", "2"});
		rows.add(new String[]{"17:45", "REG", "Laskowice Pomorskie", "1"});
		return rows;
	}

	private static void drawInfoPoster(Graphics2D g, int w, int h, String stationName) {
		g.setColor(POSTER_WHITE);
		g.fillRect(0, 0, w, h);

		// Navy header
		g.setColor(RAL_5003_NAVY);
		g.fillRect(0, 0, w, 96);
		g.setColor(RAL_9010_WHITE);
		g.setFont(FONT_MYRIAD_REGULAR.deriveFont(Font.BOLD, 24f));
		g.drawString("Informacje dla podr\u00f3\u017cnych", 20, 40);
		g.setFont(FONT_MYRIAD_ITALIC.deriveFont(Font.PLAIN, 16f));
		g.drawString("Passenger Information", 20, 62);
		g.setFont(FONT_MYRIAD_REGULAR.deriveFont(Font.BOLD, 16f));
		g.drawString(stationName, 20, 84);

		// Safety & emergency block
		int y = 128;
		g.setColor(RAL_5003_NAVY);
		g.setFont(FONT_MYRIAD_REGULAR.deriveFont(Font.BOLD, 20f));
		g.drawString("Zasady bezpiecze\u0144stwa na peronie", 20, y);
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

		// Emergency numbers box (SOS green accent per Ipi-2)
		y += 24;
		g.setColor(ACCENT_GREEN);
		g.fillRoundRect(20, y, w - 40, 110, 12, 12);
		g.setColor(RAL_9010_WHITE);
		g.setFont(FONT_MYRIAD_REGULAR.deriveFont(Font.BOLD, 22f));
		g.drawString("NUMERY ALARMOWE / EMERGENCY", 36, y + 32);
		g.setFont(FONT_ROBOTO_MEDIUM.deriveFont(Font.PLAIN, 18f));
		g.drawString("112  - Numer alarmowy", 36, y + 64);
		g.drawString("SOK  - +48 22 474 00 00", 36, y + 92);

		// PRM assistance section
		y += 145;
		g.setColor(RAL_5003_NAVY);
		g.fillRect(20, y, w - 40, 4);
		y += 30;
		g.setFont(FONT_MYRIAD_REGULAR.deriveFont(Font.BOLD, 18f));
		g.drawString("Pomoc dla os\u00f3b z niepe\u0142nosprawno\u015bci\u0105 (PRM)", 20, y);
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

		if (CACHE.size() > 80) {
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
