package pl.szablix.mtrpolishpids.client.render;

import org.mtr.core.data.Platform;
import org.mtr.core.data.Position;
import org.mtr.core.data.SimplifiedRoute;
import org.mtr.core.data.SimplifiedRoutePlatform;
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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityDirectionTK;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Renders the PKP PLK Ipi-2 (§ 18) Train Direction Board (TK):
 *  - Top navy band: "kierunek / direction"
 *  - Bottom white band: "← Left Cities" | "Right Cities →"
 *  - Auto-mirrors left/right destinations on the back face so arrows always point toward the real tracks!
 *  - Includes smart MTR world-vector direction auto-detection.
 */
public class RenderDirectionTK extends BlockEntityRenderer<BlockEntityDirectionTK> {

	public RenderDirectionTK(Argument dispatcher) {
		super(dispatcher);
	}

	/**
	 * Inspects MTR routes serving the current station and projects the vector to each route's
	 * next station onto the sign's local LEFT/RIGHT axis.
	 * Returns [leftCitiesCsv, rightCitiesCsv].
	 */
	public static String[] detectMtrDirections(BlockPos pos, Direction facing) {
		final Set<String> leftSet = new LinkedHashSet<>();
		final Set<String> rightSet = new LinkedHashSet<>();

		// Local right vector when viewing the front (+Z) of the sign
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
			Station station = InitClient.findStation(pos);
			// Fallback: if placed just outside the station zone, find nearest station within 64 blocks
			if (station == null) {
				double bestDistSq = 64.0 * 64.0;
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
				final long stationId = station.getId();
				final String currentName = station.getName().split("\\|")[0].trim();
				final Position curCenter = station.getCenter();

				for (SimplifiedRoute route : MinecraftClientData.getInstance().simplifiedRouteIdMap.values()) {
					if (route == null || route.getPlatforms().size() < 2) {
						continue;
					}
					for (int i = 0; i < route.getPlatforms().size() - 1; i++) {
						final SimplifiedRoutePlatform cur = route.getPlatforms().get(i);
						if (cur != null && cur.getStationId() == stationId) {
							final SimplifiedRoutePlatform next = route.getPlatforms().get(i + 1);
							final SimplifiedRoutePlatform last = route.getPlatforms().get(route.getPlatforms().size() - 1);
							if (next == null || last == null) {
								break;
							}
							// Always use stationIdMap.getCenter() — synced for ALL stations even far away in unloaded chunks!
							final Station nextSt = MinecraftClientData.getInstance().stationIdMap.get(next.getStationId());
							final Station lastSt = MinecraftClientData.getInstance().stationIdMap.get(last.getStationId());
							Position targetPos = null;
							if (nextSt != null && nextSt.isValid()) {
								targetPos = nextSt.getCenter();
							} else if (lastSt != null && lastSt.isValid()) {
								targetPos = lastSt.getCenter();
							} else {
								final Platform nextPlat = MinecraftClientData.getInstance().platformIdMap.get(next.getPlatformId());
								if (nextPlat != null) {
									targetPos = nextPlat.getMidPosition();
								}
							}
							if (targetPos == null) {
								break;
							}

							final double dx = targetPos.getX() - curCenter.getX();
							final double dz = targetPos.getZ() - curCenter.getZ();
							final double dot = dx * rightX + dz * rightZ;

							String dest = last.getStationName().split("\\|")[0].trim();
							if (dest.isEmpty() || dest.equalsIgnoreCase(currentName)) {
								dest = next.getStationName().split("\\|")[0].trim();
							}
							if (!dest.isEmpty() && !dest.equalsIgnoreCase(currentName)) {
								if (dot < 0) {
									if (leftSet.size() < 3) {
										leftSet.add(dest);
									}
								} else {
									if (rightSet.size() < 3) {
										rightSet.add(dest);
									}
								}
							}
							break;
						}
					}
				}
			}
		} catch (Throwable ignored) {
		}

		return new String[]{String.join(", ", leftSet), String.join(", ", rightSet)};
	}

	@Override
	public void render(BlockEntityDirectionTK entity, float tickDelta, GraphicsHolder graphicsHolder, int light, int overlay) {
		final World world = entity.getWorld2();
		if (world == null) {
			return;
		}

		final BlockPos blockPos = entity.getPos2();
		final BlockState state = world.getBlockState(blockPos);
		final Direction facing = IBlock.getStatePropertySafe(state, DirectionHelper.FACING);

		final String left = entity.getLeftCities();
		final String right = entity.getRightCities();
		final int mountType = entity.getMountType();
		final boolean backlit = entity.isBacklit();

		final PKPIpi2TextureManager.DynamicIpi2Texture frontTex = PKPIpi2TextureManager.getTkDirectionTexture(left, right);
		if (frontTex == null) {
			return;
		}

		final float halfW = 1.50f;
		final float panelH = 0.88f;
		final float coreHalfZ = 0.020f;
		final float outerHalfZ = 0.036f;

		final float yBottom;
		final float yTop;
		final float zCenter;
		if (mountType == BlockEntityDirectionTK.MOUNT_WALL) {
			yBottom = 0.06f;
			yTop = yBottom + panelH;
			zCenter = -0.455f;
		} else if (mountType == BlockEntityDirectionTK.MOUNT_FREESTANDING) {
			yBottom = 2.40f;
			yTop = yBottom + panelH;
			zCenter = 0.0f;
		} else {
			yTop = 0.76f;
			yBottom = yTop - panelH;
			zCenter = 0.0f;
		}

		graphicsHolder.push();
		graphicsHolder.translate(0.5, 0, 0.5);
		graphicsHolder.rotateYDegrees(-facing.asRotation());

		graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(PKPRenderHelper.TEXTURE_WHITE));

		// Sandwich body
		if (mountType == BlockEntityDirectionTK.MOUNT_WALL) {
			PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBottom, zCenter - outerHalfZ, halfW, yTop, zCenter + coreHalfZ, PKPRenderHelper.COLOR_RAL_9010_WHITE, light);
			PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBottom, zCenter + coreHalfZ, halfW, yTop, zCenter + outerHalfZ, PKPRenderHelper.COLOR_RAL_5003_NAVY, light);
		} else {
			PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBottom, -outerHalfZ, halfW, yTop, -coreHalfZ, PKPRenderHelper.COLOR_RAL_5003_NAVY, light);
			PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBottom, -coreHalfZ, halfW, yTop, coreHalfZ, PKPRenderHelper.COLOR_RAL_9010_WHITE, light);
			PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBottom, coreHalfZ, halfW, yTop, outerHalfZ, PKPRenderHelper.COLOR_RAL_5003_NAVY, light);
		}

		if (mountType == BlockEntityDirectionTK.MOUNT_SUSPENDED) {
			final float strutX = halfW * 0.70f;
			PKPRenderHelper.drawBoxShaded(graphicsHolder, -strutX - 0.03f, yTop, -0.03f, -strutX + 0.03f, 1.0f, 0.03f,
					PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
			PKPRenderHelper.drawBoxShaded(graphicsHolder, strutX - 0.03f, yTop, -0.03f, strutX + 0.03f, 1.0f, 0.03f,
					PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
			PKPRenderHelper.drawBox(graphicsHolder, -strutX - 0.075f, 0.975f, -0.075f, -strutX + 0.075f, 1.0f, 0.075f, PKPRenderHelper.COLOR_ALUMINUM_SIDE, light);
			PKPRenderHelper.drawBox(graphicsHolder, strutX - 0.075f, 0.975f, -0.075f, strutX + 0.075f, 1.0f, 0.075f, PKPRenderHelper.COLOR_ALUMINUM_SIDE, light);
		} else if (mountType == BlockEntityDirectionTK.MOUNT_FREESTANDING) {
			final float postHalf = 0.055f;
			final float postX = halfW + postHalf;
			PKPRenderHelper.drawBoxShaded(graphicsHolder, -postX - postHalf, 0.0f, -postHalf, -postX + postHalf, yTop + 0.02f, postHalf,
					PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
			PKPRenderHelper.drawBoxShaded(graphicsHolder, postX - postHalf, 0.0f, -postHalf, postX + postHalf, yTop + 0.02f, postHalf,
					PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
			PKPRenderHelper.drawBox(graphicsHolder, -postX - postHalf - 0.005f, yTop + 0.02f, -postHalf - 0.005f, -postX + postHalf + 0.005f, yTop + 0.045f, postHalf + 0.005f, PKPRenderHelper.COLOR_BRACKET_DARK, light);
			PKPRenderHelper.drawBox(graphicsHolder, postX - postHalf - 0.005f, yTop + 0.02f, -postHalf - 0.005f, postX + postHalf + 0.005f, yTop + 0.045f, postHalf + 0.005f, PKPRenderHelper.COLOR_BRACKET_DARK, light);
			PKPRenderHelper.drawBox(graphicsHolder, -postX - 0.08f, 0.0f, -0.08f, -postX + 0.08f, 0.03f, 0.08f, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
			PKPRenderHelper.drawBox(graphicsHolder, postX - 0.08f, 0.0f, -0.08f, postX + 0.08f, 0.03f, 0.08f, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
		}

		final int faceLight = backlit ? GraphicsHolder.getDefaultLight() : light;
		graphicsHolder.createVertexConsumer(backlit ? RenderPKPPIDS.getDisplayLayer(frontTex.identifier) : MoreRenderLayers.getExterior(frontTex.identifier));
		PKPRenderHelper.drawQuadFront(graphicsHolder, -halfW, yBottom, halfW, yTop, zCenter + outerHalfZ + 0.002f, 0xFFFFFFFF, faceLight);

		if (mountType != BlockEntityDirectionTK.MOUNT_WALL) {
			// Mirror left & right destinations on back face so arrows always point toward the actual physical directions!
			final PKPIpi2TextureManager.DynamicIpi2Texture backTex = PKPIpi2TextureManager.getTkDirectionTexture(right, left);
			if (backTex != null) {
				graphicsHolder.createVertexConsumer(backlit ? RenderPKPPIDS.getDisplayLayer(backTex.identifier) : MoreRenderLayers.getExterior(backTex.identifier));
				PKPRenderHelper.drawQuadBack(graphicsHolder, -halfW, yBottom, halfW, yTop, zCenter - outerHalfZ - 0.002f, 0xFFFFFFFF, faceLight);
			}
		}

		graphicsHolder.pop();
	}
}
