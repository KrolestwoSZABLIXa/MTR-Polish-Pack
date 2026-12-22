package pl.szablix.mtrpolishpids.client.render;

import org.mtr.core.data.Platform;
import org.mtr.core.data.Position;
import org.mtr.core.data.Station;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.mapper.BlockEntityRenderer;
import org.mtr.mapping.mapper.DirectionHelper;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mod.InitClient;
import org.mtr.mod.block.IBlock;
import org.mtr.mod.client.MinecraftClientData;
import org.mtr.mod.render.MoreRenderLayers;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityPlatformSign;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Renders PKP PLK Ipi-2 platform / track / sector signs:
 *  - Mode 0: Platform + Track (2 rows)
 *  - Mode 1: Track + Sector (2 rows)
 *  - Mode 2: Platform + Track + Sector (3 rows, PNTA-D)
 *  - Mode 3: Platform Only (compact 1 row)
 *  - Mode 4: Track Only (compact 1 row)
 *  - Mode 5: Sector Only (compact 1 row)
 *  - Mode 6: Wide PNT (Tor | Peron | Tor)
 * Supports:
 *  - Selecting a specific MTR platform from the station (1 platform per sign)
 *  - Segment-accurate nearest-track auto-detection ("1 tor 1 (A)")
 *  - Pole-mounted (Both / Left / Right), flush side-mounted without pole (Left / Right), and Wall-mounted variants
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
	 * Returns all MTR platforms belonging to the current station (or within 48 blocks of the platform track segment),
	 * sorted naturally by platform name.
	 */
	public static List<Platform> getStationPlatforms(BlockPos pos) {
		final Map<Long, Platform> byId = new LinkedHashMap<>();
		try {
			Station station = InitClient.findStation(pos);
			if (station == null) {
				double bestDistSq = 96.0 * 96.0;
				for (Station s : MinecraftClientData.getInstance().stations) {
					if (s == null || !s.isValid()) {
						continue;
					}
					final Position c = s.getCenter();
					final double dx = c.getX() - pos.getX();
					final double dz = c.getZ() - pos.getZ();
					final double dSq = dx * dx + dz * dz;
					if (dSq < bestDistSq) {
						bestDistSq = dSq;
						station = s;
					}
				}
			}
			if (station != null) {
				for (Platform p : station.savedRails) {
					if (p != null) {
						byId.put(p.getId(), p);
					}
				}
			}
			if (byId.isEmpty()) {
				for (Platform p : MinecraftClientData.getInstance().platforms) {
					if (p == null) {
						continue;
					}
					final double[] closest = closestPointOnPlatform(p, pos);
					if (Math.abs(closest[1] - pos.getY()) <= 16.0 && closest[3] <= 48.0 * 48.0) {
						byId.put(p.getId(), p);
					}
				}
			}
		} catch (Throwable ignored) {
		}
		final List<Platform> list = new ArrayList<>(byId.values());
		list.sort(Comparator.comparing(p -> p.getName() == null ? "" : p.getName(), String.CASE_INSENSITIVE_ORDER));
		return list;
	}

	/**
	 * Computes the closest point on a platform's track segment [p1, p2] to pos.
	 * Returns [cx, cy, cz, horizDistSq].
	 */
	private static double[] closestPointOnPlatform(Platform p, BlockPos pos) {
		final Position p1 = p.getRandomPosition();
		final Position p2 = p1 != null ? p.getOtherPosition(p1) : null;
		final double px = pos.getX() + 0.5;
		final double pz = pos.getZ() + 0.5;
		if (p1 == null || p2 == null) {
			final Position mid = p.getMidPosition();
			final double dx = mid.getX() - px;
			final double dz = mid.getZ() - pz;
			return new double[]{mid.getX(), mid.getY(), mid.getZ(), dx * dx + dz * dz};
		}
		final double ax = p1.getX() + 0.5;
		final double az = p1.getZ() + 0.5;
		final double bx = p2.getX() + 0.5;
		final double bz = p2.getZ() + 0.5;
		final double abx = bx - ax;
		final double abz = bz - az;
		final double lenSq = abx * abx + abz * abz;
		double t = 0.5;
		if (lenSq > 0.0001) {
			t = ((px - ax) * abx + (pz - az) * abz) / lenSq;
			t = Math.max(0.0, Math.min(1.0, t));
		}
		final double cx = ax + t * abx;
		final double cz = az + t * abz;
		final double cy = p1.getY() + t * (p2.getY() - p1.getY());
		final double dx = cx - px;
		final double dz = cz - pz;
		return new double[]{cx, cy, cz, dx * dx + dz * dz};
	}

	/**
	 * Finds the single closest MTR platform on ANY side (used by wall-mounted platform signs).
	 */
	public static String[] detectSingleNearestPlatform(BlockPos pos) {
		Platform best = null;
		double bestDist = Double.MAX_VALUE;
		try {
			for (Platform p : getStationPlatforms(pos)) {
				if (p == null) {
					continue;
				}
				final double[] closest = closestPointOnPlatform(p, pos);
				if (Math.abs(closest[1] - pos.getY()) > 12.0) {
					continue;
				}
				if (closest[3] <= 36.0 * 36.0 && closest[3] < bestDist) {
					bestDist = closest[3];
					best = p;
				}
			}
		} catch (Throwable ignored) {
		}
		return best != null ? parsePlatformTrackSector(best.getName()) : null;
	}

	/**
	 * Finds nearest left and right MTR platforms relative to sign facing using exact segment distance.
	 * Returns [leftParsed, rightParsed], each being [platform, track, sector] or null if none found.
	 */
	public static String[][] detectNearestPlatforms(BlockPos pos, Direction facing) {
		Platform bestLeft = null;
		double bestLeftDist = Double.MAX_VALUE;
		Platform bestRight = null;
		double bestRightDist = Double.MAX_VALUE;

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
			final List<Platform> candidates = getStationPlatforms(pos);
			for (Platform p : candidates) {
				if (p == null) {
					continue;
				}
				final double[] closest = closestPointOnPlatform(p, pos);
				if (Math.abs(closest[1] - pos.getY()) > 10.0) {
					continue;
				}
				final double distSq = closest[3];
				if (distSq > 36.0 * 36.0) {
					continue;
				}
				final double dx = closest[0] - (pos.getX() + 0.5);
				final double dz = closest[2] - (pos.getZ() + 0.5);
				final double sideDot = dx * rightX + dz * rightZ;
				if (sideDot < -0.25) {
					if (distSq < bestLeftDist) {
						bestLeftDist = distSq;
						bestLeft = p;
					}
				} else if (sideDot > 0.25) {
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
		final boolean backlit = entity.isBacklit();
		final int faceLight = backlit ? GraphicsHolder.getDefaultLight() : light;
		final boolean isWall = (wings == BlockEntityPlatformSign.WINGS_WALL);
		final boolean hasLeft = (wings == BlockEntityPlatformSign.WINGS_BOTH || wings == BlockEntityPlatformSign.WINGS_LEFT);
		final boolean hasRight = (wings == BlockEntityPlatformSign.WINGS_BOTH || wings == BlockEntityPlatformSign.WINGS_RIGHT);

		String l1 = entity.getLeftTop();
		String l2 = entity.getLeftMid();
		String l3 = entity.getLeftBottom();
		String r1 = entity.getRightTop();
		String r2 = entity.getRightMid();
		String r3 = entity.getRightBottom();

		final long selectedPlatId = entity.getSelectedPlatformId();
		if (selectedPlatId != 0L) {
			final Platform selected = MinecraftClientData.getInstance().platformIdMap.get(selectedPlatId);
			if (selected != null && selected.getName() != null && !selected.getName().isEmpty()) {
				final String[] mapped = mapParsedToMode(mode, parsePlatformTrackSector(selected.getName()));
				l1 = mapped[0];
				l2 = mapped[1];
				l3 = mapped[2];
				r1 = mapped[0];
				r2 = mapped[1];
				r3 = mapped[2];
			}
		} else if (entity.isAutoMtr()) {
			if (isWall) {
				final String[] nearest = detectSingleNearestPlatform(blockPos);
				if (nearest != null) {
					final String[] mapped = mapParsedToMode(mode, nearest);
					l1 = mapped[0];
					l2 = mapped[1];
					l3 = mapped[2];
				}
			} else {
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
		}

		// Special full-span Ipi-2 PNT board: [Left Track | Center Platform | Right Track]
		if (mode == BlockEntityPlatformSign.MODE_WIDE_PNT) {
			final float halfW = 1.48f;
			final float panelH = 0.62f;
			final float coreHalfZ = 0.018f;
			final float outerHalfZ = 0.032f;
			final float yBot;
			final float yTop;
			final float zCenter;
			if (wings == BlockEntityPlatformSign.WINGS_BOTH) {
				yBot = 2.40f;
				yTop = yBot + panelH;
				zCenter = 0.0f;
			} else if (wings == BlockEntityPlatformSign.WINGS_LEFT) {
				yTop = 0.72f;
				yBot = yTop - panelH;
				zCenter = 0.0f;
			} else if (wings == BlockEntityPlatformSign.WINGS_WALL) {
				yBot = 0.19f;
				yTop = yBot + panelH;
				zCenter = -0.455f;
			} else {
				yBot = 0.38f;
				yTop = yBot + panelH;
				zCenter = 0.0f;
			}

			graphicsHolder.push();
			graphicsHolder.translate(0.5, 0, 0.5);
			graphicsHolder.rotateYDegrees(-facing.asRotation());
			graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(PKPRenderHelper.TEXTURE_WHITE));

			if (wings == BlockEntityPlatformSign.WINGS_WALL) {
				PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBot, zCenter - outerHalfZ, halfW, yTop, zCenter + coreHalfZ, PKPRenderHelper.COLOR_RAL_9010_WHITE, light);
				PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBot, zCenter + coreHalfZ, halfW, yTop, zCenter + outerHalfZ, PKPRenderHelper.COLOR_RAL_5003_NAVY, light);
				PKPRenderHelper.drawBox(graphicsHolder, -halfW * 0.7f - 0.03f, yBot + 0.08f, -0.50f, -halfW * 0.7f + 0.03f, yTop - 0.08f, zCenter - outerHalfZ, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
				PKPRenderHelper.drawBox(graphicsHolder, halfW * 0.7f - 0.03f, yBot + 0.08f, -0.50f, halfW * 0.7f + 0.03f, yTop - 0.08f, zCenter - outerHalfZ, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
			} else {
				PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBot, -outerHalfZ, halfW, yTop, -coreHalfZ, PKPRenderHelper.COLOR_RAL_5003_NAVY, light);
				PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBot, -coreHalfZ, halfW, yTop, coreHalfZ, PKPRenderHelper.COLOR_RAL_9010_WHITE, light);
				PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBot, coreHalfZ, halfW, yTop, outerHalfZ, PKPRenderHelper.COLOR_RAL_5003_NAVY, light);
			}

			if (wings == BlockEntityPlatformSign.WINGS_BOTH) {
				final float postHalf = 0.055f;
				final float postX = halfW + postHalf;
				PKPRenderHelper.drawBoxShaded(graphicsHolder, -postX - postHalf, 0.0f, -postHalf, -postX + postHalf, yTop + 0.02f, postHalf,
						PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
				PKPRenderHelper.drawBoxShaded(graphicsHolder, postX - postHalf, 0.0f, -postHalf, postX + postHalf, yTop + 0.02f, postHalf,
						PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
				PKPRenderHelper.drawBox(graphicsHolder, -postX - 0.08f, 0.0f, -0.08f, -postX + 0.08f, 0.03f, 0.08f, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
				PKPRenderHelper.drawBox(graphicsHolder, postX - 0.08f, 0.0f, -0.08f, postX + 0.08f, 0.03f, 0.08f, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
			} else if (wings == BlockEntityPlatformSign.WINGS_LEFT) {
				final float strutX = halfW * 0.70f;
				PKPRenderHelper.drawBoxShaded(graphicsHolder, -strutX - 0.03f, yTop, -0.03f, -strutX + 0.03f, 1.0f, 0.03f,
						PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
				PKPRenderHelper.drawBoxShaded(graphicsHolder, strutX - 0.03f, yTop, -0.03f, strutX + 0.03f, 1.0f, 0.03f,
						PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
			} else if (wings == BlockEntityPlatformSign.WINGS_RIGHT && showPole) {
				PKPRenderHelper.drawBoxShaded(graphicsHolder, -0.078f, 0.0f, -0.078f, 0.078f, yBot, 0.078f,
						PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
			}

			final PKPIpi2TextureManager.DynamicIpi2Texture frontTex = PKPIpi2TextureManager.getWidePntTexture(l2, l1, r2);
			if (frontTex != null) {
				graphicsHolder.createVertexConsumer(backlit ? RenderPKPPIDS.getDisplayLayer(frontTex.identifier) : MoreRenderLayers.getExterior(frontTex.identifier));
				PKPRenderHelper.drawQuadFront(graphicsHolder, -halfW, yBot, halfW, yTop, zCenter + outerHalfZ + 0.002f, 0xFFFFFFFF, faceLight);
			}
			if (wings != BlockEntityPlatformSign.WINGS_WALL) {
				final PKPIpi2TextureManager.DynamicIpi2Texture backTex = PKPIpi2TextureManager.getWidePntTexture(r2, l1, l2);
				if (backTex != null) {
					graphicsHolder.createVertexConsumer(backlit ? RenderPKPPIDS.getDisplayLayer(backTex.identifier) : MoreRenderLayers.getExterior(backTex.identifier));
					PKPRenderHelper.drawQuadBack(graphicsHolder, -halfW, yBot, halfW, yTop, -outerHalfZ - 0.002f, 0xFFFFFFFF, faceLight);
				}
			}
			graphicsHolder.pop();
			return;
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
			wingW = 1.08f;
			wingH = 0.40f;
		}

		final float yBottom = 0.50f - wingH / 2.0f;
		final float yTop = 0.50f + wingH / 2.0f;
		final float panelHalfThick = 0.015f;

		graphicsHolder.push();
		graphicsHolder.translate(0.5, 0, 0.5);
		graphicsHolder.rotateYDegrees(-facing.asRotation());

		// Wall-mounted flat variant (single-sided, flush against the back wall)
		if (isWall) {
			final float halfW = wingW / 2.0f;
			final float zCenter = -0.46f;
			graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(PKPRenderHelper.TEXTURE_WHITE));
			PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBottom, zCenter - panelHalfThick, halfW, yTop, zCenter + panelHalfThick, PKPRenderHelper.COLOR_RAL_5003_SIDE, light);
			PKPRenderHelper.drawBox(graphicsHolder, -halfW * 0.65f - 0.025f, yBottom + 0.06f, -0.50f, -halfW * 0.65f + 0.025f, yTop - 0.06f, zCenter - panelHalfThick, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
			PKPRenderHelper.drawBox(graphicsHolder, halfW * 0.65f - 0.025f, yBottom + 0.06f, -0.50f, halfW * 0.65f + 0.025f, yTop - 0.06f, zCenter - panelHalfThick, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);

			// For wall-mounted sign, showPole toggles numbers on the right side (false = left, true = right)
			final PKPIpi2TextureManager.DynamicIpi2Texture wallTex = PKPIpi2TextureManager.getPlatformSignTexture(mode, l1, l2, l3, !showPole);
			if (wallTex != null) {
				graphicsHolder.createVertexConsumer(backlit ? RenderPKPPIDS.getDisplayLayer(wallTex.identifier) : MoreRenderLayers.getExterior(wallTex.identifier));
				PKPRenderHelper.drawQuadFront(graphicsHolder, -halfW, yBottom, halfW, yTop, zCenter + panelHalfThick + 0.002f, 0xFFFFFFFF, faceLight);
			}
			graphicsHolder.pop();
			return;
		}

		final float poleR = 0.078f;
		final float bracketGap = 0.115f;
		final boolean effectivePole = (wings == BlockEntityPlatformSign.WINGS_BOTH) || showPole;

		graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(PKPRenderHelper.TEXTURE_WHITE));

		final float leftX1;
		final float leftX2;
		final float rightX1;
		final float rightX2;

		if (effectivePole) {
			PKPRenderHelper.drawBoxShaded(
					graphicsHolder,
					-poleR, 0.0f, -poleR,
					poleR, 1.0f, poleR,
					PKPRenderHelper.COLOR_RAL_7047_FRONT,
					PKPRenderHelper.COLOR_RAL_7047_SIDE,
					PKPRenderHelper.COLOR_RAL_7047_BACK,
					light
			);

			final float clampR = poleR + 0.014f;
			final float clampInset = Math.min(0.08f, wingH * 0.18f);
			PKPRenderHelper.drawBox(graphicsHolder, -clampR, yBottom + clampInset, -clampR, clampR, yBottom + clampInset + 0.05f, clampR, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
			PKPRenderHelper.drawBox(graphicsHolder, -clampR, yTop - clampInset - 0.05f, -clampR, clampR, yTop - clampInset, clampR, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);

			leftX1 = -bracketGap - wingW;
			leftX2 = -bracketGap;
			rightX1 = bracketGap;
			rightX2 = bracketGap + wingW;

			if (hasLeft) {
				PKPRenderHelper.drawBox(graphicsHolder, -bracketGap, yBottom + 0.025f, -0.026f, -poleR, yTop - 0.025f, 0.026f, PKPRenderHelper.COLOR_ALUMINUM_SIDE, light);
				PKPRenderHelper.drawBox(graphicsHolder, leftX1, yBottom, -panelHalfThick, leftX2, yTop, panelHalfThick, PKPRenderHelper.COLOR_RAL_5003_SIDE, light);
			}
			if (hasRight) {
				PKPRenderHelper.drawBox(graphicsHolder, poleR, yBottom + 0.025f, -0.026f, bracketGap, yTop - 0.025f, 0.026f, PKPRenderHelper.COLOR_ALUMINUM_SIDE, light);
				PKPRenderHelper.drawBox(graphicsHolder, rightX1, yBottom, -panelHalfThick, rightX2, yTop, panelHalfThick, PKPRenderHelper.COLOR_RAL_5003_SIDE, light);
			}
		} else {
			// Side-mounted WITHOUT pole: flush aluminum mounting strip touching the neighboring block/wall edge (±0.50), no protruding clamps!
			final float stripThick = 0.030f;
			leftX2 = 0.50f - stripThick;
			leftX1 = leftX2 - wingW;
			rightX1 = -0.50f + stripThick;
			rightX2 = rightX1 + wingW;

			if (hasLeft) {
				PKPRenderHelper.drawBox(graphicsHolder, leftX2, yBottom + 0.015f, -0.028f, 0.50f, yTop - 0.015f, 0.028f, PKPRenderHelper.COLOR_ALUMINUM_SIDE, light);
				PKPRenderHelper.drawBox(graphicsHolder, leftX1, yBottom, -panelHalfThick, leftX2, yTop, panelHalfThick, PKPRenderHelper.COLOR_RAL_5003_SIDE, light);
			}
			if (hasRight) {
				PKPRenderHelper.drawBox(graphicsHolder, -0.50f, yBottom + 0.015f, -0.028f, rightX1, yTop - 0.015f, 0.028f, PKPRenderHelper.COLOR_ALUMINUM_SIDE, light);
				PKPRenderHelper.drawBox(graphicsHolder, rightX1, yBottom, -panelHalfThick, rightX2, yTop, panelHalfThick, PKPRenderHelper.COLOR_RAL_5003_SIDE, light);
			}
		}

		final float zFront = panelHalfThick + 0.002f;
		final float zBack = -panelHalfThick - 0.002f;

		// Left Wing faces
		if (hasLeft) {
			final PKPIpi2TextureManager.DynamicIpi2Texture leftFrontTex = PKPIpi2TextureManager.getPlatformSignTexture(mode, l1, l2, l3, true);
			if (leftFrontTex != null) {
				graphicsHolder.createVertexConsumer(backlit ? RenderPKPPIDS.getDisplayLayer(leftFrontTex.identifier) : MoreRenderLayers.getExterior(leftFrontTex.identifier));
				PKPRenderHelper.drawQuadFront(graphicsHolder, leftX1, yBottom, leftX2, yTop, zFront, 0xFFFFFFFF, faceLight);
			}
			final PKPIpi2TextureManager.DynamicIpi2Texture leftBackTex = PKPIpi2TextureManager.getPlatformSignTexture(mode, l1, l2, l3, false);
			if (leftBackTex != null) {
				graphicsHolder.createVertexConsumer(backlit ? RenderPKPPIDS.getDisplayLayer(leftBackTex.identifier) : MoreRenderLayers.getExterior(leftBackTex.identifier));
				PKPRenderHelper.drawQuadBack(graphicsHolder, leftX1, yBottom, leftX2, yTop, zBack, 0xFFFFFFFF, faceLight);
			}
		}

		// Right Wing faces
		if (hasRight) {
			final PKPIpi2TextureManager.DynamicIpi2Texture rightFrontTex = PKPIpi2TextureManager.getPlatformSignTexture(mode, r1, r2, r3, false);
			if (rightFrontTex != null) {
				graphicsHolder.createVertexConsumer(backlit ? RenderPKPPIDS.getDisplayLayer(rightFrontTex.identifier) : MoreRenderLayers.getExterior(rightFrontTex.identifier));
				PKPRenderHelper.drawQuadFront(graphicsHolder, rightX1, yBottom, rightX2, yTop, zFront, 0xFFFFFFFF, faceLight);
			}
			final PKPIpi2TextureManager.DynamicIpi2Texture rightBackTex = PKPIpi2TextureManager.getPlatformSignTexture(mode, r1, r2, r3, true);
			if (rightBackTex != null) {
				graphicsHolder.createVertexConsumer(backlit ? RenderPKPPIDS.getDisplayLayer(rightBackTex.identifier) : MoreRenderLayers.getExterior(rightBackTex.identifier));
				PKPRenderHelper.drawQuadBack(graphicsHolder, rightX1, yBottom, rightX2, yTop, zBack, 0xFFFFFFFF, faceLight);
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
