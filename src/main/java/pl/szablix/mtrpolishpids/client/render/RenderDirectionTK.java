package pl.szablix.mtrpolishpids.client.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.mtr.core.data.Platform;
import org.mtr.core.data.Position;
import org.mtr.core.data.Rail;
import org.mtr.core.data.SimplifiedRoute;
import org.mtr.core.data.SimplifiedRoutePlatform;
import org.mtr.core.data.Station;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.MinecraftClient;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.mapper.BlockEntityRenderer;
import org.mtr.mapping.mapper.DirectionHelper;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mod.InitClient;
import org.mtr.mod.block.IBlock;
import org.mtr.mod.client.MinecraftClientData;
import org.mtr.mod.packet.PacketForwardClientRequest;
import org.mtr.mod.render.MoreRenderLayers;
import pl.szablix.mtrpolishpids.MTRPolishPIDS;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityDirectionTK;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Renders the PKP PLK Ipi-2 (§ 18) Train Direction Board (TK):
 *  - Top navy band: "kierunek / direction"
 *  - Bottom white band: "← Left Cities" | "Right Cities →"
 *  - Auto-mirrors left/right destinations on the back face so arrows always point toward the real tracks!
 *  - Includes smart MTR world-vector direction auto-detection.
 */
public class RenderDirectionTK extends BlockEntityRenderer<BlockEntityDirectionTK> {

	private static volatile String cachedMapJson = null;
	private static volatile long cachedMapTimestamp = 0L;
	private static volatile boolean mapRequestInFlight = false;

	public RenderDirectionTK(Argument dispatcher) {
		super(dispatcher);
	}

	/**
	 * Warms up the full-world MTR station & route coordinates cache using MTR's built-in
	 * PacketForwardClientRequest ("/mtr/api/map/stations-and-routes") so distant stations
	 * outside the client render radius have exact (x, z) coordinates.
	 */
	public static void prefetchMtrMapData() {
		final long now = System.currentTimeMillis();
		if (cachedMapJson != null && (now - cachedMapTimestamp) < 30_000L) {
			return;
		}
		if (mapRequestInFlight) {
			return;
		}
		try {
			mapRequestInFlight = true;
			InitClient.REGISTRY_CLIENT.sendPacketToServer(new PacketForwardClientRequest("/mtr/api/map/stations-and-routes", "", (content, path) -> {
				mapRequestInFlight = false;
				if (content != null && !content.isEmpty()) {
					cachedMapJson = content;
					cachedMapTimestamp = System.currentTimeMillis();
				}
			}));
		} catch (Throwable t) {
			mapRequestInFlight = false;
		}
	}

	/**
	 * Detects MTR departure directions for a TK board. Immediately invokes callback if
	 * cached or local data yields results, and also fetches fresh full-world map data
	 * from the MTR server when needed so distant stations are always resolved accurately.
	 */
	public static void requestMtrDirectionsAsync(BlockPos pos, Direction facing, Consumer<String[]> onResult) {
		final String[] immediate = detectMtrDirections(pos, facing);
		final long age = System.currentTimeMillis() - cachedMapTimestamp;
		if ((!immediate[0].isEmpty() || !immediate[1].isEmpty()) && cachedMapJson != null && age < 30_000L) {
			onResult.accept(immediate);
			return;
		}
		if (!immediate[0].isEmpty() || !immediate[1].isEmpty()) {
			onResult.accept(immediate);
		}
		try {
			mapRequestInFlight = true;
			InitClient.REGISTRY_CLIENT.sendPacketToServer(new PacketForwardClientRequest("/mtr/api/map/stations-and-routes", "", (content, path) -> {
				mapRequestInFlight = false;
				if (content != null && !content.isEmpty()) {
					cachedMapJson = content;
					cachedMapTimestamp = System.currentTimeMillis();
					final String[] fresh = detectMtrDirections(pos, facing);
					if (!fresh[0].isEmpty() || !fresh[1].isEmpty()) {
						MinecraftClient.getInstance().execute(() -> onResult.accept(fresh));
					}
				}
			}));
		} catch (Throwable t) {
			mapRequestInFlight = false;
		}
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
			if (station == null) {
				station = findNearestStation(MinecraftClientData.getInstance(), pos, 96.0);
			}
			if (station == null) {
				station = findNearestStation(MinecraftClientData.getDashboardInstance(), pos, 96.0);
			}

			final long stationId = station != null ? station.getId() : 0L;
			final String currentName = station != null ? cleanStationName(station.getName()) : "";

			// 1. Primary source: full-world MTR System Map JSON (has exact x,z for EVERY station & route)
			if (cachedMapJson != null && !cachedMapJson.isEmpty()) {
				detectFromSystemMapJson(cachedMapJson, pos, stationId, currentName, rightX, rightZ, leftSet, rightSet);
			}

			// 2. Secondary source: ClientData + DashboardInstance + local one-way platform rail fallback
			if (leftSet.isEmpty() && rightSet.isEmpty() && station != null) {
				final Position curCenter = station.getCenter();
				final MinecraftClientData liveData = MinecraftClientData.getInstance();
				final MinecraftClientData dashData = MinecraftClientData.getDashboardInstance();

				for (SimplifiedRoute route : liveData.simplifiedRouteIdMap.values()) {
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

							double dx = 0;
							double dz = 0;
							boolean hasVector = false;

							// Try DashboardInstance (full world) and liveData (nearby) for next/last station coords
							Position targetPos = findStationOrPlatformPos(dashData, next.getStationId(), next.getPlatformId());
							if (targetPos == null) {
								targetPos = findStationOrPlatformPos(liveData, next.getStationId(), next.getPlatformId());
							}
							if (targetPos == null) {
								targetPos = findStationOrPlatformPos(dashData, last.getStationId(), last.getPlatformId());
							}
							if (targetPos == null) {
								targetPos = findStationOrPlatformPos(liveData, last.getStationId(), last.getPlatformId());
							}

							if (targetPos != null) {
								dx = targetPos.getX() - curCenter.getX();
								dz = targetPos.getZ() - curCenter.getZ();
								hasVector = (dx * dx + dz * dz) > 1.0;
							}

							// Fallback: inspect local one-way platform rail direction at cur.getPlatformId()
							if (!hasVector) {
								final double[] railVec = getOneWayPlatformVector(liveData, cur.getPlatformId());
								if (railVec != null) {
									dx = railVec[0];
									dz = railVec[1];
									hasVector = true;
								}
							}

							if (!hasVector) {
								break;
							}

							final double dot = dx * rightX + dz * rightZ;
							String dest = cleanStationName(last.getStationName());
							if (dest.isEmpty() || dest.equalsIgnoreCase(currentName)) {
								dest = cleanStationName(next.getStationName());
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

			MTRPolishPIDS.LOGGER.info("[PKP TK] pos={} facing={} station='{}' (id={}) mapCached={} -> left=[{}] right=[{}]",
					pos.toShortString(), facing.getName(), currentName, stationId,
					cachedMapJson != null, String.join(", ", leftSet), String.join(", ", rightSet));
		} catch (Throwable t) {
			MTRPolishPIDS.LOGGER.warn("[PKP TK] Direction detection error: {}", t.getMessage());
		}

		return new String[]{String.join(", ", leftSet), String.join(", ", rightSet)};
	}

	private static void detectFromSystemMapJson(String json, BlockPos pos, long stationId, String currentName,
			double rightX, double rightZ, Set<String> leftSet, Set<String> rightSet) {
		try {
			final JsonElement parsed = JsonParser.parseString(json);
			if (!parsed.isJsonObject()) {
				return;
			}
			JsonObject root = parsed.getAsJsonObject();
			if (root.has("data") && root.get("data").isJsonObject()) {
				root = root.getAsJsonObject("data");
			}
			if (!root.has("routes") || !root.get("routes").isJsonArray()) {
				return;
			}

			final String idDec = stationId != 0L ? String.valueOf(stationId) : "";
			final String idHex = stationId != 0L ? Long.toHexString(stationId) : "";
			final JsonArray routes = root.getAsJsonArray("routes");

			for (JsonElement routeEl : routes) {
				if (!routeEl.isJsonObject()) {
					continue;
				}
				final JsonObject routeObj = routeEl.getAsJsonObject();
				if (routeObj.has("hidden") && routeObj.get("hidden").getAsBoolean()) {
					continue;
				}
				if (!routeObj.has("stations") || !routeObj.get("stations").isJsonArray()) {
					continue;
				}
				final JsonArray stops = routeObj.getAsJsonArray("stations");
				if (stops.size() < 2) {
					continue;
				}

				for (int i = 0; i < stops.size() - 1; i++) {
					final JsonObject cur = stops.get(i).getAsJsonObject();
					if (!matchesCurrentStop(cur, pos, idDec, idHex, currentName)) {
						continue;
					}

					final double curX = cur.has("x") ? cur.get("x").getAsDouble() : pos.getX();
					final double curZ = cur.has("z") ? cur.get("z").getAsDouble() : pos.getZ();

					// Find first subsequent stop with meaningful displacement from cur
					double dx = 0;
					double dz = 0;
					boolean foundVec = false;
					for (int j = i + 1; j < stops.size(); j++) {
						final JsonObject nxt = stops.get(j).getAsJsonObject();
						if (nxt.has("x") && nxt.has("z")) {
							final double tdx = nxt.get("x").getAsDouble() - curX;
							final double tdz = nxt.get("z").getAsDouble() - curZ;
							if (tdx * tdx + tdz * tdz > 4.0) {
								dx = tdx;
								dz = tdz;
								foundVec = true;
								break;
							}
						}
					}
					if (!foundVec) {
						break;
					}

					final JsonObject last = stops.get(stops.size() - 1).getAsJsonObject();
					final JsonObject next = stops.get(i + 1).getAsJsonObject();
					String dest = last.has("name") ? cleanStationName(last.get("name").getAsString()) : "";
					final String curStopName = cur.has("name") ? cleanStationName(cur.get("name").getAsString()) : currentName;
					if (dest.isEmpty() || dest.equalsIgnoreCase(curStopName)) {
						dest = next.has("name") ? cleanStationName(next.get("name").getAsString()) : "";
					}
					if (!dest.isEmpty() && !dest.equalsIgnoreCase(curStopName)) {
						final double dot = dx * rightX + dz * rightZ;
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
		} catch (Throwable ignored) {
		}
	}

	private static boolean matchesCurrentStop(JsonObject stop, BlockPos pos, String idDec, String idHex, String currentName) {
		if (stop.has("id") && !idDec.isEmpty()) {
			final String sid = stop.get("id").getAsString().trim();
			if (sid.equals(idDec) || sid.equalsIgnoreCase(idHex)) {
				return true;
			}
		}
		if (stop.has("name") && !currentName.isEmpty()) {
			final String sname = cleanStationName(stop.get("name").getAsString());
			if (sname.equalsIgnoreCase(currentName)) {
				return true;
			}
		}
		if (idDec.isEmpty() && currentName.isEmpty() && stop.has("x") && stop.has("z")) {
			final double dx = stop.get("x").getAsDouble() - pos.getX();
			final double dz = stop.get("z").getAsDouble() - pos.getZ();
			return (dx * dx + dz * dz) < (64.0 * 64.0);
		}
		return false;
	}

	private static Station findNearestStation(MinecraftClientData data, BlockPos pos, double maxDist) {
		if (data == null) {
			return null;
		}
		Station best = null;
		double bestDistSq = maxDist * maxDist;
		for (Station s : data.stations) {
			if (s == null || !s.isValid()) {
				continue;
			}
			final Position c = s.getCenter();
			final double dx = c.getX() - pos.getX();
			final double dz = c.getZ() - pos.getZ();
			final double dSq = dx * dx + dz * dz;
			if (dSq < bestDistSq) {
				bestDistSq = dSq;
				best = s;
			}
		}
		return best;
	}

	private static Position findStationOrPlatformPos(MinecraftClientData data, long stId, long platId) {
		if (data == null) {
			return null;
		}
		final Station st = data.stationIdMap.get(stId);
		if (st != null && st.isValid()) {
			return st.getCenter();
		}
		final Platform plat = data.platformIdMap.get(platId);
		if (plat != null) {
			return plat.getMidPosition();
		}
		return data.platformIdToPosition.get(platId);
	}

	private static double[] getOneWayPlatformVector(MinecraftClientData data, long platformId) {
		final Platform plat = data.platformIdMap.get(platformId);
		if (plat == null) {
			return null;
		}
		final Position p1 = plat.getRandomPosition();
		final Position p2 = plat.getOtherPosition(p1);
		if (p1 == null || p2 == null) {
			return null;
		}
		final Object2ObjectOpenHashMap<Position, Rail> map1 = data.positionsToRail.get(p1);
		final Rail platRail = map1 != null ? map1.get(p2) : null;
		if (platRail != null) {
			final boolean canGo1to2 = platRail.getSpeedLimitMetersPerMillisecond(p1) > 0;
			final boolean canGo2to1 = platRail.getSpeedLimitMetersPerMillisecond(p2) > 0;
			if (canGo1to2 && !canGo2to1) {
				return new double[]{p2.getX() - p1.getX(), p2.getZ() - p1.getZ()};
			}
			if (canGo2to1 && !canGo1to2) {
				return new double[]{p1.getX() - p2.getX(), p1.getZ() - p2.getZ()};
			}
		}
		// Check adjacent exit rails at p1 and p2 for one-way departure
		final boolean exitFromP2 = hasOutgoingOneWayRail(data, p2, p1);
		final boolean exitFromP1 = hasOutgoingOneWayRail(data, p1, p2);
		if (exitFromP2 && !exitFromP1) {
			return new double[]{p2.getX() - p1.getX(), p2.getZ() - p1.getZ()};
		}
		if (exitFromP1 && !exitFromP2) {
			return new double[]{p1.getX() - p2.getX(), p1.getZ() - p2.getZ()};
		}
		return null;
	}

	private static boolean hasOutgoingOneWayRail(MinecraftClientData data, Position end, Position ignoreOther) {
		final Object2ObjectOpenHashMap<Position, Rail> adj = data.positionsToRail.get(end);
		if (adj == null) {
			return false;
		}
		for (Position nextPos : adj.keySet()) {
			if (nextPos.equals(ignoreOther)) {
				continue;
			}
			final Rail r = adj.get(nextPos);
			if (r != null && r.getSpeedLimitMetersPerMillisecond(end) > 0 && r.getSpeedLimitMetersPerMillisecond(nextPos) <= 0) {
				return true;
			}
		}
		return false;
	}

	private static String cleanStationName(String raw) {
		if (raw == null) {
			return "";
		}
		return raw.split("\\|")[0].trim();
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
