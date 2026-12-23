package pl.szablix.mtrpolishpids.client.render;

import org.mtr.core.data.Platform;
import org.mtr.core.data.Route;
import org.mtr.core.data.SimplifiedRoute;
import org.mtr.core.data.SimplifiedRoutePlatform;
import org.mtr.core.data.Station;
import org.mtr.core.operation.ArrivalResponse;
import org.mtr.libraries.it.unimi.dsi.fastutil.longs.LongArrayList;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.mapper.BlockEntityRenderer;
import org.mtr.mapping.mapper.DirectionHelper;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mod.InitClient;
import org.mtr.mod.block.IBlock;
import org.mtr.mod.client.MinecraftClientData;
import org.mtr.mod.data.ArrivalsCacheClient;
import org.mtr.mod.render.MoreRenderLayers;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityInfoKiosk;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Renders the PKP PLK Platform Info Kiosk (DYSTEN style):
 *  - Taller than the timetable cabinet (~2.82m tall, 1.22m wide, 0.36m deep)
 *  - Dark graphite frame + light aluminum RAL 7047 front/back panels + service door
 *  - Working live analog station clock (same engine as PIDS)
 *  - Live MTR station-wide Departures / Arrivals LCD display with real-time delays
 */
public class RenderInfoKiosk extends BlockEntityRenderer<BlockEntityInfoKiosk> {

	private static final int COLOR_FRAME_FRONT = 0xFF3E464F;
	private static final int COLOR_FRAME_SIDE = 0xFF323940;
	private static final int COLOR_FRAME_BACK = 0xFF282E34;
	private static final int COLOR_PANEL_LIGHT = 0xFFD8DCDF;
	private static final int COLOR_PANEL_SEAM = 0xFF8C949C;
	private static final int COLOR_SCREEN_BEZEL = 0xFF12161D;
	private static final int COLOR_CLOCK_RIM = 0xFF2B323A;

	public RenderInfoKiosk(Argument dispatcher) {
		super(dispatcher);
	}

	@Override
	public void render(BlockEntityInfoKiosk entity, float tickDelta, GraphicsHolder graphicsHolder, int light, int overlay) {
		final World world = entity.getWorld2();
		if (world == null) {
			return;
		}

		final BlockPos blockPos = entity.getPos2();
		final BlockState state = world.getBlockState(blockPos);
		final IBlock.EnumThird third = IBlock.getStatePropertySafe(state, IBlock.THIRD);
		if (third != IBlock.EnumThird.LOWER) {
			return;
		}

		final Direction facing = IBlock.getStatePropertySafe(state, DirectionHelper.FACING);
		final boolean twoSided = entity.isTwoSided();
		final int modeFront = entity.getModeFront();
		final int modeBack = entity.getModeBack();

		// Kiosk dimensions (taller than 2.54m cabinet: 2.82m tall, 1.22m wide, 0.36m deep)
		final float halfW = 0.61f;
		final float halfD = 0.18f;
		final float totalH = 2.82f;
		final float plinthH = 0.05f;
		final float inset = 0.045f;

		final float bezelHalfW = 0.45f;
		final float bezelBot = 0.86f;
		final float bezelTop = 2.34f;
		final float lcdHalfW = 0.415f;
		final float lcdBot = 0.91f;
		final float lcdTop = 2.30f;

		final float clockR = 0.155f;
		final float clockCY = 2.57f;

		graphicsHolder.push();
		graphicsHolder.translate(0.5, 0, 0.5);
		graphicsHolder.rotateYDegrees(-facing.asRotation());

		// 1. 3D Kiosk housing
		graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(PKPRenderHelper.TEXTURE_WHITE));

		// Plinth base
		PKPRenderHelper.drawBox(graphicsHolder, -halfW + 0.01f, 0.0f, -halfD + 0.01f, halfW - 0.01f, plinthH, halfD - 0.01f, COLOR_FRAME_BACK, light);

		// Main graphite outer shell
		PKPRenderHelper.drawBoxShaded(graphicsHolder, -halfW, plinthH, -halfD, halfW, totalH, halfD,
				COLOR_FRAME_FRONT, COLOR_FRAME_SIDE, COLOR_FRAME_BACK, light);

		// Upper side ventilation grilles (dark recesses on left & right sides)
		PKPRenderHelper.drawBox(graphicsHolder, -halfW - 0.002f, 2.40f, -0.06f, -halfW, 2.62f, 0.06f, COLOR_SCREEN_BEZEL, light);
		PKPRenderHelper.drawBox(graphicsHolder, halfW, 2.40f, -0.06f, halfW + 0.002f, 2.62f, 0.06f, COLOR_SCREEN_BEZEL, light);

		// Front light-aluminum cladding panel + lower service door seam + lock + LCD bezel + clock rim
		renderFaceCladding(graphicsHolder, halfW, halfD, totalH, plinthH, inset, bezelHalfW, bezelBot, bezelTop, clockR, clockCY, true, light);
		if (twoSided) {
			renderFaceCladding(graphicsHolder, halfW, halfD, totalH, plinthH, inset, bezelHalfW, bezelBot, bezelTop, clockR, clockCY, false, light);
		} else {
			// Clean solid back cladding plate
			PKPRenderHelper.drawBox(graphicsHolder, -halfW + inset, plinthH + 0.02f, -halfD - 0.006f, halfW - inset, totalH - inset, -halfD, COLOR_PANEL_LIGHT, light);
		}

		// 2. Working live analog clock (same clock texture as PIDS, safe on shaders & vanilla)
		final Identifier clockTex = PKPTextTextureManager.getClockTexture();
		final int displayLight = GraphicsHolder.getDefaultLight();
		graphicsHolder.createVertexConsumer(RenderPKPPIDS.getDisplayLayer(clockTex));
		PKPRenderHelper.drawQuadFront(graphicsHolder, -clockR, clockCY - clockR, clockR, clockCY + clockR, halfD + 0.018f, 0xFFFFFFFF, displayLight);
		if (twoSided) {
			PKPRenderHelper.drawQuadBack(graphicsHolder, -clockR, clockCY - clockR, clockR, clockCY + clockR, -halfD - 0.018f, 0xFFFFFFFF, displayLight);
		}

		// 3. Live MTR Departures / Arrivals LCD screen(s)
		final boolean frontArrivals = (modeFront == BlockEntityInfoKiosk.MODE_ARRIVALS);
		final List<String[]> frontRows = collectLiveStationRows(blockPos, frontArrivals, entity.getPlatformFilter(), entity.getRouteFilter());
		final PKPIpi2TextureManager.DynamicIpi2Texture frontLcd = PKPIpi2TextureManager.getInfoKioskScreenTexture(frontArrivals, frontRows, entity.getFooterText());
		if (frontLcd != null) {
			graphicsHolder.createVertexConsumer(RenderPKPPIDS.getDisplayLayer(frontLcd.identifier));
			PKPRenderHelper.drawQuadFront(graphicsHolder, -lcdHalfW, lcdBot, lcdHalfW, lcdTop, halfD + 0.015f, 0xFFFFFFFF, displayLight);
		}

		if (twoSided) {
			final boolean backArrivals = (modeBack == BlockEntityInfoKiosk.MODE_ARRIVALS);
			final List<String[]> backRows = (backArrivals == frontArrivals)
					? frontRows
					: collectLiveStationRows(blockPos, backArrivals, entity.getPlatformFilter(), entity.getRouteFilter());
			final PKPIpi2TextureManager.DynamicIpi2Texture backLcd = PKPIpi2TextureManager.getInfoKioskScreenTexture(backArrivals, backRows, entity.getFooterText());
			if (backLcd != null) {
				graphicsHolder.createVertexConsumer(RenderPKPPIDS.getDisplayLayer(backLcd.identifier));
				PKPRenderHelper.drawQuadBack(graphicsHolder, -lcdHalfW, lcdBot, lcdHalfW, lcdTop, -halfD - 0.015f, 0xFFFFFFFF, displayLight);
			}
		}

		graphicsHolder.pop();
	}

	private static void renderFaceCladding(GraphicsHolder gh, float halfW, float halfD, float totalH, float plinthH,
			float inset, float bezelHalfW, float bezelBot, float bezelTop, float clockR, float clockCY, boolean front, int light) {
		final float zIn = front ? halfD : (-halfD - 0.008f);
		final float zOut = front ? (halfD + 0.008f) : -halfD;
		final float zBezel1 = front ? (halfD + 0.008f) : (-halfD - 0.013f);
		final float zBezel2 = front ? (halfD + 0.013f) : (-halfD - 0.008f);
		final float zRim1 = front ? (halfD + 0.008f) : (-halfD - 0.016f);
		final float zRim2 = front ? (halfD + 0.016f) : (-halfD - 0.008f);

		// Main light aluminum front plate
		PKPRenderHelper.drawBox(gh, -halfW + inset, plinthH + 0.02f, zIn, halfW - inset, totalH - inset, zOut, COLOR_PANEL_LIGHT, light);
		// Horizontal service door seam at y = 0.74m
		PKPRenderHelper.drawBox(gh, -halfW + inset, 0.735f, zBezel1, halfW - inset, 0.745f, zBezel2, COLOR_PANEL_SEAM, light);
		// Small key lock on lower service door
		final float lockX = front ? (halfW - inset - 0.07f) : (-halfW + inset + 0.05f);
		PKPRenderHelper.drawBox(gh, lockX, 0.65f, zBezel1, lockX + 0.025f, 0.68f, zBezel2, PKPRenderHelper.COLOR_LOCK_METAL, light);
		// Black LCD bezel
		PKPRenderHelper.drawBox(gh, -bezelHalfW, bezelBot, zBezel1, bezelHalfW, bezelTop, zBezel2, COLOR_SCREEN_BEZEL, light);
		// Clock outer bezel ring
		final float rimR = clockR + 0.014f;
		PKPRenderHelper.drawBox(gh, -rimR, clockCY - rimR, zRim1, rimR, clockCY + rimR, zRim2, COLOR_CLOCK_RIM, light);
	}

	/**
	 * Queries live MTR ArrivalsCacheClient for all platforms in the station, applies optional
	 * platform/route filters, and formats [HH:mm, trainNum, stationName, via, platform, delayStr].
	 */
	private static List<String[]> collectLiveStationRows(BlockPos blockPos, boolean isArrivals, String platformFilter, String routeFilter) {
		final List<String[]> rows = new ArrayList<>();
		final Set<String> platTokens = parseFilterTokens(platformFilter);
		final Set<String> routeTokens = parseFilterTokens(routeFilter);

		try {
			final List<Platform> stationPlatforms = RenderPlatformSign.getStationPlatforms(blockPos);
			if (stationPlatforms.isEmpty()) {
				return rows;
			}

			final Station station = InitClient.findStation(blockPos);
			final long currentStationId = station != null ? station.getId() : 0L;
			final String currentStationName = station != null ? station.getName().split("\\|")[0].trim() : "";

			final LongArrayList platformIds = new LongArrayList();
			for (Platform p : stationPlatforms) {
				if (p != null) {
					platformIds.add(p.getId());
				}
			}
			if (platformIds.isEmpty()) {
				return rows;
			}

			final ObjectArrayList<ArrivalResponse> rawArrivals = ArrivalsCacheClient.INSTANCE.requestArrivals(platformIds);
			if (rawArrivals.isEmpty()) {
				return rows;
			}

			final List<ArrivalResponse> sorted = new ArrayList<>(rawArrivals);
			sorted.sort(Comparator.comparingLong(a -> isArrivals ? a.getArrival() : (a.getDeparture() > 0 ? a.getDeparture() : a.getArrival())));

			for (ArrivalResponse arrival : sorted) {
				if (arrival == null) {
					continue;
				}
				final long epoch = isArrivals ? arrival.getArrival() : (arrival.getDeparture() > 0 ? arrival.getDeparture() : arrival.getArrival());
				if (epoch <= 0) {
					continue;
				}

				final String rawPlatName = arrival.getPlatformName() == null ? "" : arrival.getPlatformName().trim();
				final String parsedPlat = PKPTextTextureManager.parsePlatformNumber(rawPlatName);
				final String platDisplay = parsedPlat.isEmpty() ? (rawPlatName.isEmpty() ? "-" : rawPlatName) : parsedPlat;

				if (!platTokens.isEmpty()) {
					final boolean matched = platTokens.contains(platDisplay.toLowerCase(Locale.ROOT))
							|| platTokens.contains(rawPlatName.toLowerCase(Locale.ROOT));
					if (!matched) {
						continue;
					}
				}

				// Train / line code
				String train = arrival.getRouteNumber() == null ? "" : arrival.getRouteNumber().trim();
				if (train.isEmpty()) {
					final Route fullRoute = MinecraftClientData.getInstance().routeIdMap.get(arrival.getRouteId());
					if (fullRoute != null && !fullRoute.getRouteNumber().isEmpty()) {
						train = fullRoute.getRouteNumber().trim();
					}
				}
				if (train.isEmpty()) {
					final String rn = arrival.getRouteName() == null ? "" : arrival.getRouteName();
					final String[] parts = rn.split("\\|");
					train = parts.length > 1 && !parts[1].trim().isEmpty() ? parts[1].trim() : parts[0].trim();
				}

				// Destination (for departures) or Origin (for arrivals) + Via stops
				String primaryStation = arrival.getDestination() == null ? "" : arrival.getDestination().split("\\|")[0].trim();
				String viaStr = "";

				final SimplifiedRoute sRoute = MinecraftClientData.getInstance().simplifiedRouteIdMap.get(arrival.getRouteId());
				if (sRoute != null && !sRoute.getPlatforms().isEmpty()) {
					final ObjectArrayList<SimplifiedRoutePlatform> stops = sRoute.getPlatforms();
					final int curIdx = findStopIndex(stops, arrival.getPlatformId(), currentStationId);
					if (isArrivals) {
						final SimplifiedRoutePlatform first = stops.get(0);
						if (first != null && !first.getStationName().isEmpty()) {
							primaryStation = first.getStationName().split("\\|")[0].trim();
						}
						if (curIdx > 1) {
							viaStr = collectViaNames(stops, 1, curIdx, currentStationName, primaryStation);
						}
					} else {
						if (primaryStation.isEmpty()) {
							final SimplifiedRoutePlatform last = stops.get(stops.size() - 1);
							if (last != null) {
								primaryStation = last.getStationName().split("\\|")[0].trim();
							}
						}
						if (curIdx >= 0 && curIdx + 1 < stops.size() - 1) {
							viaStr = collectViaNames(stops, curIdx + 1, stops.size() - 1, currentStationName, primaryStation);
						}
					}
				}

				if (primaryStation.isEmpty() || primaryStation.equalsIgnoreCase(currentStationName)) {
					continue;
				}

				if (!routeTokens.isEmpty()) {
					final String hay = (train + " " + primaryStation + " " + viaStr).toLowerCase(Locale.ROOT);
					boolean matched = false;
					for (String tok : routeTokens) {
						if (hay.contains(tok)) {
							matched = true;
							break;
						}
					}
					if (!matched) {
						continue;
					}
				}

				// Scheduled time (HH:mm) + live delay minutes (identical to RenderPKPPIDS)
				final long deviation = arrival.getDeviation();
				final long scheduledEpoch = epoch - deviation;
				final long localMillis = scheduledEpoch - ArrivalsCacheClient.INSTANCE.getMillisOffset();
				final LocalTime timeObj = Instant.ofEpochMilli(localMillis).atZone(ZoneId.systemDefault()).toLocalTime();
				final String timeStr = String.format("%02d:%02d", timeObj.getHour(), timeObj.getMinute());

				final long delayMin = deviation > 0 ? (deviation + 30000L) / 60000L : 0L;
				final String delayStr = delayMin > 0 ? ("+" + delayMin + " min") : "";

				rows.add(new String[]{timeStr, train, primaryStation, viaStr, platDisplay, delayStr});
				if (rows.size() >= 12) {
					break;
				}
			}
		} catch (Throwable ignored) {
		}

		return rows;
	}

	private static int findStopIndex(ObjectArrayList<SimplifiedRoutePlatform> stops, long platformId, long stationId) {
		for (int i = 0; i < stops.size(); i++) {
			final SimplifiedRoutePlatform srp = stops.get(i);
			if (srp != null && srp.getPlatformId() == platformId) {
				return i;
			}
		}
		if (stationId != 0L) {
			for (int i = 0; i < stops.size(); i++) {
				final SimplifiedRoutePlatform srp = stops.get(i);
				if (srp != null && srp.getStationId() == stationId) {
					return i;
				}
			}
		}
		return -1;
	}

	private static String collectViaNames(ObjectArrayList<SimplifiedRoutePlatform> stops, int startIdx, int endExclusive, String exclude1, String exclude2) {
		final List<String> names = new ArrayList<>();
		for (int i = startIdx; i < endExclusive && names.size() < 3; i++) {
			final SimplifiedRoutePlatform srp = stops.get(i);
			if (srp == null) {
				continue;
			}
			final String n = srp.getStationName().split("\\|")[0].trim();
			if (!n.isEmpty() && !n.equalsIgnoreCase(exclude1) && !n.equalsIgnoreCase(exclude2) && !names.contains(n)) {
				names.add(n);
			}
		}
		return String.join(", ", names);
	}

	private static Set<String> parseFilterTokens(String raw) {
		final Set<String> set = new HashSet<>();
		if (raw == null || raw.trim().isEmpty()) {
			return set;
		}
		for (String part : raw.split("[,;]")) {
			final String trimmed = part.trim().toLowerCase(Locale.ROOT);
			if (!trimmed.isEmpty()) {
				set.add(trimmed);
			}
		}
		return set;
	}
}
