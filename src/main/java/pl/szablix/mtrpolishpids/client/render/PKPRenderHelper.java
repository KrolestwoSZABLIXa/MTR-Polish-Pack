package pl.szablix.mtrpolishpids.client.render;

import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.mapper.GraphicsHolder;

/**
 * Shared 3D geometry and PKP PLK Ipi-2 color constants for static and backlit railway signage.
 */
public final class PKPRenderHelper {

	public static final Identifier TEXTURE_WHITE = new Identifier("mtr", "textures/block/white.png");

	// Official PKP PLK Ipi-2 (§ 10) colors
	public static final int COLOR_RAL_5003_NAVY = 0xFF004D84;    // Primary railway navy
	public static final int COLOR_RAL_5003_SIDE = 0xFF003B66;    // Shaded edge of navy panel
	public static final int COLOR_RAL_9010_WHITE = 0xFFFFFFFF;   // Pure white
	public static final int COLOR_RAL_7047_FRONT = 0xFFD9DADA;   // Support gray (poles, frames)
	public static final int COLOR_RAL_7047_SIDE = 0xFFC2C4C6;
	public static final int COLOR_RAL_7047_BACK = 0xFFACAEB0;
	public static final int COLOR_ALUMINUM_LIGHT = 0xFFCDD1D4;   // Anodized aluminum cabinet frame
	public static final int COLOR_ALUMINUM_SIDE = 0xFFB4B9BD;
	public static final int COLOR_ALUMINUM_DARK = 0xFF8E9398;
	public static final int COLOR_BRACKET_DARK = 0xFF6E7378;
	public static final int COLOR_LOCK_METAL = 0xFF42464A;

	private PKPRenderHelper() {
	}

	public static void drawBox(GraphicsHolder gh, float x1, float y1, float z1, float x2, float y2, float z2, int color, int light) {
		// Front (+Z)
		gh.drawTextureInWorld(x2, y2, z2, x1, y2, z2, x1, y1, z2, x2, y1, z2, 0f, 0f, 1f, 1f, Direction.SOUTH, color, light);
		// Back (-Z)
		gh.drawTextureInWorld(x1, y2, z1, x2, y2, z1, x2, y1, z1, x1, y1, z1, 0f, 0f, 1f, 1f, Direction.NORTH, color, light);
		// Left (-X)
		gh.drawTextureInWorld(x1, y2, z2, x1, y2, z1, x1, y1, z1, x1, y1, z2, 0f, 0f, 1f, 1f, Direction.WEST, color, light);
		// Right (+X)
		gh.drawTextureInWorld(x2, y2, z1, x2, y2, z2, x2, y1, z2, x2, y1, z1, 0f, 0f, 1f, 1f, Direction.EAST, color, light);
		// Top (+Y)
		gh.drawTextureInWorld(x2, y2, z1, x1, y2, z1, x1, y2, z2, x2, y2, z2, 0f, 0f, 1f, 1f, Direction.UP, color, light);
		// Bottom (-Y)
		gh.drawTextureInWorld(x2, y1, z2, x1, y1, z2, x1, y1, z1, x2, y1, z1, 0f, 0f, 1f, 1f, Direction.DOWN, color, light);
	}

	public static void drawBoxShaded(GraphicsHolder gh, float x1, float y1, float z1, float x2, float y2, float z2, int frontColor, int sideColor, int backColor, int light) {
		gh.drawTextureInWorld(x2, y2, z2, x1, y2, z2, x1, y1, z2, x2, y1, z2, 0f, 0f, 1f, 1f, Direction.SOUTH, frontColor, light);
		gh.drawTextureInWorld(x1, y2, z1, x2, y2, z1, x2, y1, z1, x1, y1, z1, 0f, 0f, 1f, 1f, Direction.NORTH, backColor, light);
		gh.drawTextureInWorld(x1, y2, z2, x1, y2, z1, x1, y1, z1, x1, y1, z2, 0f, 0f, 1f, 1f, Direction.WEST, sideColor, light);
		gh.drawTextureInWorld(x2, y2, z1, x2, y2, z2, x2, y1, z2, x2, y1, z1, 0f, 0f, 1f, 1f, Direction.EAST, sideColor, light);
		gh.drawTextureInWorld(x2, y2, z1, x1, y2, z1, x1, y2, z2, x2, y2, z2, 0f, 0f, 1f, 1f, Direction.UP, frontColor, light);
		gh.drawTextureInWorld(x2, y1, z2, x1, y1, z2, x1, y1, z1, x2, y1, z1, 0f, 0f, 1f, 1f, Direction.DOWN, backColor, light);
	}

	public static void drawQuadFront(GraphicsHolder gh, float x1, float y1, float x2, float y2, float z, int color, int light) {
		gh.drawTextureInWorld(
				x2, y2, z,
				x1, y2, z,
				x1, y1, z,
				x2, y1, z,
				1f, 1f, 0f, 0f,
				Direction.SOUTH, color, light
		);
	}

	public static void drawQuadBack(GraphicsHolder gh, float x1, float y1, float x2, float y2, float z, int color, int light) {
		gh.drawTextureInWorld(
				x1, y2, z,
				x2, y2, z,
				x2, y1, z,
				x1, y1, z,
				1f, 1f, 0f, 0f,
				Direction.NORTH, color, light
		);
	}
}
