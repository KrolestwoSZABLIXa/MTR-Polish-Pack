package pl.szablix.mtrpolishpids.client.render;

import org.mtr.core.data.Platform;
import org.mtr.core.data.Position;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.mapper.BlockEntityRenderer;
import org.mtr.mapping.mapper.DirectionHelper;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mod.block.IBlock;
import org.mtr.mod.client.MinecraftClientData;
import org.mtr.mod.render.MoreRenderLayers;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityPlatformSign;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Renders PKP PLK Ipi-2 pole-mounted wing signs:
 *  - Mode 0: Platform + Track (2 rows)
 *  - Mode 1: Track + Sector (2 rows)
 *  - Mode 2: Platform + Track + Sector (3 rows, PNTA-D)
 *  - Mode 3: Platform Only (compact 1 row)
 *  - Mode 4: Track Only (compact 1 row)
 *  - Mode 5: Sector Only (compact 1 row)
 * Supports optional automatic MTR platform parsing using pattern "1 tor 1 (A)".
 */
public class RenderPlatformSign extends BlockEntityRenderer<BlockEntityPlatformSign> {

	private static final Pattern TRACK_PATTERN = Pattern.compile("(?i)(?:tor|t)\\s*(\\d+[a-zA-Z]?)");
	private static final Pattern SECTOR_PATTERN = Pattern.compile("\\(([^)]+)\\)");
	private static final Pattern FIRST_NUM_PATTERN = Pattern.compile("^\\s*(\\d+[a-zA-Z]?)");

	public RenderPlatformSign(Argument dispatcher) {
		super(dispatcher);
	}

	/**
	 * Parses MTR platform name of form "1 tor 1 (A)" -> [platform, track, sector].
	 */
	public static String[] parsePlatformTrackSector(String raw) {
		final String s = raw == null ? "" : raw.trim();
		String platform = "1";
		String track = "1";
		String sector = "A";

		final Matcher mPlat = FIRST_NUM_PATTERN.matcher(s);
		if (mPlat.find()) {
			platform = mPlat.group(1);
		}
		final Matcher mTrack = TRACK_PATTERN.matcher(s);
		if (mTrack.find()) {
			track = mTrack.group(1);
		} else {
			track = platform;
		}
		final Matcher mSec = SECTOR_PATTERN.matcher(s);
		if (mSec.find()) {
			sector = mSec.group(1).trim().toUpperCase();
		}
		return new String[]{platform, track, sector};
	}

	/**
	 * Finds nearest left and right MTR platforms relative to sign facing.
	 * Returns [leftParsed, rightParsed], each being [platform, track, sector] or null if none found.
	 */
	public static String[][] detectNearestPlatforms(BlockPos pos, Direction facing) {
		Platform bestLeft = null;
		double bestLeftDist = Double.MAX_VALUE;
		Platform bestRight = null;
		double bestRightDist = Double.MAX_VALUE;

		// Local right vector when facing the front (+Z) of the sign
		final double rightX;
		final double rightZ;
		if (facing == Direction.NORTH) {
			rightX = -1;
			rightZ = 0;
		} else if (facing == Direction.SOUTH) {
			rightX = 1;
			rightZ = 0;
		} else if (facing == Direction.EAST) {
			rightX = 0;
			rightZ = -1;
		} else {
			rightX = 0;
			rightZ = 1;
		}

		try {
			for (Platform p : MinecraftClientData.getInstance().platforms) {
				if (p == null) {
					continue;
				}
				final Position mid = p.getMidPosition();
				final double dx = mid.getX() - pos.getX();
				final double dy = mid.getY() - pos.getY();
				final double dz = mid.getZ() - pos.getZ();
				if (Math.abs(dy) > 8.0) {
					continue;
				}
				final double distSq = dx * dx + dz * dz;
				if (distSq > 26.0 * 26.0) {
					continue;
				}
				final double sideDot = dx * rightX + dz * rightZ;
				if (sideDot < -0.5) {
					if (distSq < bestLeftDist) {
						bestLeftDist = distSq;
						bestLeft = p;
					}
				} else if (sideDot > 0.5) {
					if (distSq < bestRightDist) {
						bestRightDist = distSq;
						bestRight = p;
					}
				}
			}
		} catch (Throwable ignored) {
		}

		return new String[][]{
				bestLeft != null ? parsePlatformTrackSector(bestLeft.getName()) : null,
				bestRight != null ? parsePlatformTrackSector(bestRight.getName()) : null
		};
	}

	@Override
	public void render(BlockEntityPlatformSign entity, float tickDelta, GraphicsHolder graphicsHolder, int light, int overlay) {
		final World world = entity.getWorld2();
		if (world == null) {
			return;
		}

		final BlockPos blockPos = entity.getPos2();
		final BlockState state = world.getBlockState(blockPos);
		final Direction facing = IBlock.getStatePropertySafe(state, DirectionHelper.FACING);

		final int mode = entity.getSignMode();
		final int wings = entity.getWingsMode();
		final boolean showPole = entity.isShowPole();
		final boolean hasLeft = (wings == BlockEntityPlatformSign.WINGS_BOTH || wings == BlockEntityPlatformSign.WINGS_LEFT);
		final boolean hasRight = (wings == BlockEntityPlatformSign.WINGS_BOTH || wings == BlockEntityPlatformSign.WINGS_RIGHT);

		String l1 = entity.getLeftTop();
		String l2 = entity.getLeftMid();
		String l3 = entity.getLeftBottom();
		String r1 = entity.getRightTop();
		String r2 = entity.getRightMid();
		String r3 = entity.getRightBottom();

		if (entity.isAutoMtr()) {
			final String[][] detected = detectNearestPlatforms(blockPos, facing);
			if (detected[0] != null) {
				final String[] mapped = mapParsedToMode(mode, detected[0]);
				l1 = mapped[0];
				l2 = mapped[1];
				l3 = mapped[2];
			}
			if (detected[1] != null) {
				final String[] mapped = mapParsedToMode(mode, detected[1]);
				r1 = mapped[0];
				r2 = mapped[1];
				r3 = mapped[2];
			}
		}

		// Generous, properly scaled dimensions proportional to PIDS
		final float wingW;
		final float wingH;
		if (mode == BlockEntityPlatformSign.MODE_PLATFORM_TRACK_SECTOR) {
			wingW = 1.36f;
			wingH = 1.08f; // 3 rows
		} else if (mode == BlockEntityPlatformSign.MODE_PLATFORM_TRACK) {
			wingW = 1.36f;
			wingH = 0.78f; // 2 rows
		} else if (mode == BlockEntityPlatformSign.MODE_TRACK_SECTOR) {
			wingW = 1.12f;
			wingH = 0.74f; // 2 rows
		} else {
			// Single-row compact height (Tylko Peron / Tylko Tor / Tylko Sektor)
			wingW = 1.08f;
			wingH = 0.40f;
		}

		final float yBottom = 0.50f - wingH / 2.0f;
		final float yTop = 0.50f + wingH / 2.0f;
		final float poleR = 0.078f;       // Matches BlockSupportPole (2.5 px = 15.6 cm)
		final float bracketGap = 0.115f;
		final float panelHalfThick = 0.015f;

		graphicsHolder.push();
		graphicsHolder.translate(0.5, 0, 0.5);
		graphicsHolder.rotateYDegrees(-facing.asRotation());

		// 1. Render pole, clamps, brackets, and panel cores
		graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(PKPRenderHelper.TEXTURE_WHITE));

		if (showPole) {
			PKPRenderHelper.drawBoxShaded(
					graphicsHolder,
					-poleR, 0.0f, -poleR,
					poleR, 1.0f, poleR,
					PKPRenderHelper.COLOR_RAL_7047_FRONT,
					PKPRenderHelper.COLOR_RAL_7047_SIDE,
					PKPRenderHelper.COLOR_RAL_7047_BACK,
					light
			);
		}

		// Clamp bands hugging the pole
		final float clampR = poleR + 0.014f;
		final float clampInset = Math.min(0.08f, wingH * 0.18f);
		PKPRenderHelper.drawBox(graphicsHolder, -clampR, yBottom + clampInset, -clampR, clampR, yBottom + clampInset + 0.05f, clampR, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
		PKPRenderHelper.drawBox(graphicsHolder, -clampR, yTop - clampInset - 0.05f, -clampR, clampR, yTop - clampInset, clampR, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);

		if (hasLeft) {
			PKPRenderHelper.drawBox(graphicsHolder, -bracketGap, yBottom + 0.025f, -0.026f, -poleR, yTop - 0.025f, 0.026f, PKPRenderHelper.COLOR_ALUMINUM_SIDE, light);
			PKPRenderHelper.drawBox(graphicsHolder, -bracketGap - wingW, yBottom, -panelHalfThick, -bracketGap, yTop, panelHalfThick, PKPRenderHelper.COLOR_RAL_5003_SIDE, light);
		}

		if (hasRight) {
			PKPRenderHelper.drawBox(graphicsHolder, poleR, yBottom + 0.025f, -0.026f, bracketGap, yTop - 0.025f, 0.026f, PKPRenderHelper.COLOR_ALUMINUM_SIDE, light);
			PKPRenderHelper.drawBox(graphicsHolder, bracketGap, yBottom, -panelHalfThick, bracketGap + wingW, yTop, panelHalfThick, PKPRenderHelper.COLOR_RAL_5003_SIDE, light);
		}

		final float zFront = panelHalfThick + 0.002f;
		final float zBack = -panelHalfThick - 0.002f;

		// 2. Left Wing faces (-X side)
		if (hasLeft) {
			final PKPIpi2TextureManager.DynamicIpi2Texture leftFrontTex = PKPIpi2TextureManager.getPlatformSignTexture(mode, l1, l2, l3, true);
			if (leftFrontTex != null) {
				graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(leftFrontTex.identifier));
				PKPRenderHelper.drawQuadFront(graphicsHolder, -bracketGap - wingW, yBottom, -bracketGap, yTop, zFront, 0xFFFFFFFF, light);
			}
			final PKPIpi2TextureManager.DynamicIpi2Texture leftBackTex = PKPIpi2TextureManager.getPlatformSignTexture(mode, l1, l2, l3, false);
			if (leftBackTex != null) {
				graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(leftBackTex.identifier));
				PKPRenderHelper.drawQuadBack(graphicsHolder, -bracketGap - wingW, yBottom, -bracketGap, yTop, zBack, 0xFFFFFFFF, light);
			}
		}

		// 3. Right Wing faces (+X side)
		if (hasRight) {
			final PKPIpi2TextureManager.DynamicIpi2Texture rightFrontTex = PKPIpi2TextureManager.getPlatformSignTexture(mode, r1, r2, r3, false);
			if (rightFrontTex != null) {
				graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(rightFrontTex.identifier));
				PKPRenderHelper.drawQuadFront(graphicsHolder, bracketGap, yBottom, bracketGap + wingW, yTop, zFront, 0xFFFFFFFF, light);
			}
			final PKPIpi2TextureManager.DynamicIpi2Texture rightBackTex = PKPIpi2TextureManager.getPlatformSignTexture(mode, r1, r2, r3, true);
			if (rightBackTex != null) {
				graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(rightBackTex.identifier));
				PKPRenderHelper.drawQuadBack(graphicsHolder, bracketGap, yBottom, bracketGap + wingW, yTop, zBack, 0xFFFFFFFF, light);
			}
		}

		graphicsHolder.pop();
	}

	public static String[] mapParsedToMode(int mode, String[] parsed) {
		final String plat = parsed[0];
		final String track = parsed[1];
		final String sec = parsed[2];
		switch (mode) {
			case BlockEntityPlatformSign.MODE_TRACK_SECTOR:
				return new String[]{track, sec, sec};
			case BlockEntityPlatformSign.MODE_PLATFORM_TRACK_SECTOR:
				return new String[]{plat, track, sec};
			case BlockEntityPlatformSign.MODE_PLATFORM_ONLY:
				return new String[]{plat, track, sec};
			case BlockEntityPlatformSign.MODE_TRACK_ONLY:
				return new String[]{track, track, sec};
			case BlockEntityPlatformSign.MODE_SECTOR_ONLY:
				return new String[]{sec, sec, sec};
			case BlockEntityPlatformSign.MODE_PLATFORM_TRACK:
			default:
				return new String[]{plat, track, sec};
		}
	}
}
