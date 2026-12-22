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
import org.mtr.mapping.holder.World;
import org.mtr.mapping.mapper.BlockEntityRenderer;
import org.mtr.mapping.mapper.DirectionHelper;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mod.InitClient;
import org.mtr.mod.block.IBlock;
import org.mtr.mod.client.DynamicTextureCache;
import org.mtr.mod.client.MinecraftClientData;
import org.mtr.mod.data.ArrivalsCacheClient;
import org.mtr.mod.data.IGui;
import org.mtr.mod.render.MoreRenderLayers;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityTimetableCabinet;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Renders the PKP PLK Ipi-2 Freestanding Timetable Display Cabinet (G+Tn30 / G+I):
 *  - Supports 1-, 2-, or 3-panel wide configurations (Ipi-2 § 31)
 *  - Scaled slightly larger for crisp Minecraft readability (2.54 m tall, 0.92 m per panel)
 *  - Supports platform & route filters pulling live MTR station routes
 */
public class RenderTimetableCabinet extends BlockEntityRenderer<BlockEntityTimetableCabinet> {

	public RenderTimetableCabinet(Argument dispatcher) {
		super(dispatcher);
	}

	@Override
	public void render(BlockEntityTimetableCabinet entity, float tickDelta, GraphicsHolder graphicsHolder, int light, int overlay) {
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
		final String stationName = entity.getStationName();
		final String logoText = entity.getLogoText();
		final int friezeMode = entity.getFriezeMode();
		final int posterFront = entity.getPosterFront();
		final int posterBack = entity.getPosterBack();
		final boolean twoSided = entity.isTwoSided();
		final int panelCount = entity.getPanelCount();
		final boolean backlit = entity.isBacklit();
		final int posterLight = backlit ? GraphicsHolder.getDefaultLight() : light;

		final List<String> mtrRoutes = collectStationRoutes(blockPos, entity.getPlatformFilter(), entity.getRouteFilter());
		final PKPIpi2TextureManager.DynamicIpi2Texture friezeTex = PKPIpi2TextureManager.getCabinetFriezeTexture(friezeMode, panelCount, stationName, logoText, entity.isShowTrainIcon());

		// Enhanced proportions (Ipi-2 § 31):
		// Each panel = 0.92m wide (0.78m glazed window + 0.07m aluminum rails), total height = 2.54m
		final float panelW = 0.92f;
		final float innerSpan = panelW * panelCount;
		final float halfSpan = innerSpan / 2.0f;
		final float postW = 0.07f;
		final float yBoxBot = 0.82f;
		final float yBoxTop = 2.06f;
		final float yFriezeTop = 2.54f;
		final float rail = 0.07f;

		graphicsHolder.push();
		graphicsHolder.translate(0.5, 0, 0.5);
		graphicsHolder.rotateYDegrees(-facing.asRotation());

		// 1. Structural metalwork: 2 vertical RAL 7047 posts, aluminum frame, dividers, locks
		graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(PKPRenderHelper.TEXTURE_WHITE));

		// Outer Left & Right RAL 7047 posts
		PKPRenderHelper.drawBoxShaded(graphicsHolder, -halfSpan - postW, 0.0f, -0.05f, -halfSpan, yFriezeTop, 0.05f,
				PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
		PKPRenderHelper.drawBoxShaded(graphicsHolder, halfSpan, 0.0f, -0.05f, halfSpan + postW, yFriezeTop, 0.05f,
				PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);

		// Ground base flanges
		PKPRenderHelper.drawBox(graphicsHolder, -halfSpan - postW - 0.015f, 0.0f, -0.065f, -halfSpan + 0.015f, 0.025f, 0.065f, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
		PKPRenderHelper.drawBox(graphicsHolder, halfSpan - 0.015f, 0.0f, -0.065f, halfSpan + postW + 0.015f, 0.025f, 0.065f, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);

		// Top frieze backing box
		PKPRenderHelper.drawBoxShaded(graphicsHolder, -halfSpan, yBoxTop, -0.045f, halfSpan, yFriezeTop, 0.045f,
				PKPRenderHelper.COLOR_ALUMINUM_LIGHT, PKPRenderHelper.COLOR_ALUMINUM_SIDE, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);

		// Cabinet inner backing core
		PKPRenderHelper.drawBox(graphicsHolder, -halfSpan + rail, yBoxBot + rail, -0.048f, halfSpan - rail, yBoxTop - rail, 0.048f, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);

		// Top & Bottom aluminum rails across full span
		PKPRenderHelper.drawBoxShaded(graphicsHolder, -halfSpan, yBoxBot, -0.065f, halfSpan, yBoxBot + rail, 0.065f,
				PKPRenderHelper.COLOR_ALUMINUM_LIGHT, PKPRenderHelper.COLOR_ALUMINUM_SIDE, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
		PKPRenderHelper.drawBoxShaded(graphicsHolder, -halfSpan, yBoxTop - rail, -0.065f, halfSpan, yBoxTop, 0.065f,
				PKPRenderHelper.COLOR_ALUMINUM_LIGHT, PKPRenderHelper.COLOR_ALUMINUM_SIDE, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);

		// Outer left & right vertical rails
		PKPRenderHelper.drawBoxShaded(graphicsHolder, -halfSpan, yBoxBot + rail, -0.065f, -halfSpan + rail, yBoxTop - rail, 0.065f,
				PKPRenderHelper.COLOR_ALUMINUM_LIGHT, PKPRenderHelper.COLOR_ALUMINUM_SIDE, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
		PKPRenderHelper.drawBoxShaded(graphicsHolder, halfSpan - rail, yBoxBot + rail, -0.065f, halfSpan, yBoxTop - rail, 0.065f,
				PKPRenderHelper.COLOR_ALUMINUM_LIGHT, PKPRenderHelper.COLOR_ALUMINUM_SIDE, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);

		// Vertical divider mullions between panels for 2- and 3-panel cabinets
		for (int p = 1; p < panelCount; p++) {
			final float divX = -halfSpan + p * panelW;
			PKPRenderHelper.drawBoxShaded(graphicsHolder, divX - 0.035f, yBoxBot + rail, -0.065f, divX + 0.035f, yBoxTop - rail, 0.065f,
					PKPRenderHelper.COLOR_ALUMINUM_LIGHT, PKPRenderHelper.COLOR_ALUMINUM_SIDE, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
		}

		// Key locks on right rail of each panel
		for (int p = 0; p < panelCount; p++) {
			final float lockRight = -halfSpan + (p + 1) * panelW - (p == panelCount - 1 ? 0.02f : 0.005f);
			PKPRenderHelper.drawBox(graphicsHolder, lockRight - 0.025f, yBoxBot + 0.28f, 0.063f, lockRight, yBoxBot + 0.33f, 0.070f, PKPRenderHelper.COLOR_LOCK_METAL, light);
			PKPRenderHelper.drawBox(graphicsHolder, lockRight - 0.025f, yBoxTop - 0.33f, 0.063f, lockRight, yBoxTop - 0.28f, 0.070f, PKPRenderHelper.COLOR_LOCK_METAL, light);
		}

		// 2. Render Frieze (front & optional back)
		if (friezeTex != null) {
			graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(friezeTex.identifier));
			PKPRenderHelper.drawQuadFront(graphicsHolder, -halfSpan, yBoxTop, halfSpan, yFriezeTop, 0.048f, 0xFFFFFFFF, light);
			if (twoSided) {
				PKPRenderHelper.drawQuadBack(graphicsHolder, -halfSpan, yBoxTop, halfSpan, yFriezeTop, -0.048f, 0xFFFFFFFF, light);
			}
		}

		// 3. Render Glazed Poster(s) per panel (only interior sheets are backlit when enabled!)
		final long resolvedMapPlatformId = resolveRouteMapPlatformId(blockPos, entity.getRouteMapPlatformId());
		for (int p = 0; p < panelCount; p++) {
			final float pLeft = -halfSpan + p * panelW + (p == 0 ? rail : 0.035f);
			final float pRight = -halfSpan + (p + 1) * panelW - (p == panelCount - 1 ? rail : 0.035f);

			final boolean frontIsMap = (posterFront == BlockEntityTimetableCabinet.POSTER_ROUTE_MAP)
					|| (posterFront == BlockEntityTimetableCabinet.POSTER_DEPARTURES_WITH_MAP && p == panelCount - 1);
			if (frontIsMap && resolvedMapPlatformId != 0L) {
				renderRouteMapInPanel(graphicsHolder, pLeft, yBoxBot + rail, pRight, yBoxTop - rail, 0.052f, true, resolvedMapPlatformId, backlit, posterLight);
			} else {
				final int effFront = (posterFront == BlockEntityTimetableCabinet.POSTER_DEPARTURES_WITH_MAP || posterFront == BlockEntityTimetableCabinet.POSTER_ROUTE_MAP)
						? BlockEntityTimetableCabinet.POSTER_DEPARTURES : posterFront;
				final PKPIpi2TextureManager.DynamicIpi2Texture frontTex = PKPIpi2TextureManager.getCabinetPosterTexture(effFront, stationName, mtrRoutes, p);
				if (frontTex != null) {
					graphicsHolder.createVertexConsumer(backlit ? RenderPKPPIDS.getDisplayLayer(frontTex.identifier) : MoreRenderLayers.getExterior(frontTex.identifier));
					PKPRenderHelper.drawQuadFront(graphicsHolder, pLeft, yBoxBot + rail, pRight, yBoxTop - rail, 0.052f, 0xFFFFFFFF, posterLight);
				}
			}

			if (twoSided) {
				// Mirror page index on the back face so left-to-right reading is 1, 2, 3 (not 3, 2, 1)!
				final int backPage = (panelCount - 1) - p;
				final boolean backIsMap = (posterBack == BlockEntityTimetableCabinet.POSTER_ROUTE_MAP)
						|| (posterBack == BlockEntityTimetableCabinet.POSTER_DEPARTURES_WITH_MAP && backPage == panelCount - 1);
				if (backIsMap && resolvedMapPlatformId != 0L) {
					renderRouteMapInPanel(graphicsHolder, pLeft, yBoxBot + rail, pRight, yBoxTop - rail, -0.052f, false, resolvedMapPlatformId, backlit, posterLight);
				} else {
					final int effBack = (posterBack == BlockEntityTimetableCabinet.POSTER_DEPARTURES_WITH_MAP || posterBack == BlockEntityTimetableCabinet.POSTER_ROUTE_MAP)
							? BlockEntityTimetableCabinet.POSTER_DEPARTURES : posterBack;
					final PKPIpi2TextureManager.DynamicIpi2Texture backTex = PKPIpi2TextureManager.getCabinetPosterTexture(effBack, stationName, mtrRoutes, backPage);
					if (backTex != null) {
						graphicsHolder.createVertexConsumer(backlit ? RenderPKPPIDS.getDisplayLayer(backTex.identifier) : MoreRenderLayers.getExterior(backTex.identifier));
						PKPRenderHelper.drawQuadBack(graphicsHolder, pLeft, yBoxBot + rail, pRight, yBoxTop - rail, -0.052f, 0xFFFFFFFF, posterLight);
					}
				}
			}
		}

		graphicsHolder.pop();
	}

	private static long resolveRouteMapPlatformId(BlockPos blockPos, long configuredPlatformId) {
		if (configuredPlatformId != 0L && MinecraftClientData.getInstance().platformIdMap.containsKey(configuredPlatformId)) {
			return configuredPlatformId;
		}
		final List<Platform> platforms = RenderPlatformSign.getStationPlatforms(blockPos);
		if (!platforms.isEmpty()) {
			return platforms.get(0).getId();
		}
		return 0L;
	}

	/**
	 * Renders MTR's official route_sign_wall header + vertical line diagram inside a cabinet window.
	 */
	private static void renderRouteMapInPanel(GraphicsHolder graphicsHolder, float x1, float yBot, float x2, float yTop, float z, boolean front, long platformId, boolean backlit, int posterLight) {
		final float w = x2 - x1;
		final float h = yTop - yBot;
		final float headerH = h * 0.16f;
		final float ySplit = yTop - headerH;
		final float headerAspect = Math.max(1.0f, w / Math.max(0.05f, headerH));
		// MTR's vertical route map texture is generated rotated 90° (width = vertical span, height = horizontal span)
		final float mapAspect = Math.max(0.5f, (ySplit - yBot) / Math.max(0.05f, w));

		try {
			final DynamicTextureCache.DynamicResource headerRes = DynamicTextureCache.instance.getDirectionArrow(
					platformId, false, false, IGui.HorizontalAlignment.CENTER, true, 0.2f, headerAspect, 0xFF000000, 0xFFFFFFFF, 0
			);
			if (headerRes != null && headerRes.identifier != null) {
				graphicsHolder.createVertexConsumer(backlit ? RenderPKPPIDS.getDisplayLayer(headerRes.identifier) : MoreRenderLayers.getExterior(headerRes.identifier));
				if (front) {
					PKPRenderHelper.drawQuadFront(graphicsHolder, x1, ySplit, x2, yTop, z, 0xFFFFFFFF, posterLight);
				} else {
					PKPRenderHelper.drawQuadBack(graphicsHolder, x1, ySplit, x2, yTop, z, 0xFFFFFFFF, posterLight);
				}
			}

			final DynamicTextureCache.DynamicResource mapRes = DynamicTextureCache.instance.getRouteMap(
					platformId, true, false, mapAspect, false
			);
			if (mapRes != null && mapRes.identifier != null) {
				graphicsHolder.createVertexConsumer(backlit ? RenderPKPPIDS.getDisplayLayer(mapRes.identifier) : MoreRenderLayers.getExterior(mapRes.identifier));
				if (front) {
					// Rotate quad UVs 90° CW so colored route lines point UP and grey previous stops point DOWN (like mtr:route_sign_wall)
					graphicsHolder.drawTextureInWorld(
							x2, yBot, z,
							x2, yTop, z,
							x1, yTop, z,
							x1, yBot, z,
							1f, 1f, 0f, 0f,
							Direction.SOUTH, 0xFFFFFFFF, posterLight
					);
				} else {
					graphicsHolder.drawTextureInWorld(
							x1, yBot, z,
							x1, yTop, z,
							x2, yTop, z,
							x2, yBot, z,
							1f, 1f, 0f, 0f,
							Direction.NORTH, 0xFFFFFFFF, posterLight
					);
				}
			}
		} catch (Throwable ignored) {
		}
	}

	private static List<String> collectStationRoutes(BlockPos blockPos, String platformFilter, String routeFilter) {
		final List<String> result = new ArrayList<>();
		final Set<String> platTokens = parseFilterTokens(platformFilter);
		final Set<String> routeTokens = parseFilterTokens(routeFilter);

		try {
			final Station station = InitClient.findStation(blockPos);
			if (station == null) {
				return result;
			}
			final long stationId = station.getId();

			// Build routeId -> routeNumber map from live MTR arrivals (gives exact "PKM6", "IC 5310", etc. instead of carrier name!)
			final Map<Long, String> liveRouteNumbers = new HashMap<>();
			final LongArrayList stationPlatIds = new LongArrayList();
			for (Platform p : station.savedRails) {
				if (p != null) {
					stationPlatIds.add(p.getId());
				}
			}
			if (!stationPlatIds.isEmpty()) {
				final ObjectArrayList<ArrivalResponse> arrivals = ArrivalsCacheClient.INSTANCE.requestArrivals(stationPlatIds);
				for (ArrivalResponse ar : arrivals) {
					if (ar != null && !ar.getRouteNumber().isEmpty()) {
						liveRouteNumbers.putIfAbsent(ar.getRouteId(), ar.getRouteNumber().trim());
					}
				}
			}

			for (SimplifiedRoute route : MinecraftClientData.getInstance().simplifiedRouteIdMap.values()) {
				if (route == null || route.getPlatforms().isEmpty()) {
					continue;
				}
				for (int i = 0; i < route.getPlatforms().size(); i++) {
					final SimplifiedRoutePlatform srp = route.getPlatforms().get(i);
					if (srp != null && srp.getStationId() == stationId) {
						// Priority: 1) Route.getRouteNumber(), 2) live ArrivalResponse.getRouteNumber(), 3) route name fallback
						String train = "";
						final Route fullRoute = MinecraftClientData.getInstance().routeIdMap.get(route.getId());
						if (fullRoute != null && !fullRoute.getRouteNumber().isEmpty()) {
							train = fullRoute.getRouteNumber().trim();
						}
						if (train.isEmpty()) {
							train = liveRouteNumbers.getOrDefault(route.getId(), "");
						}
						if (train.isEmpty()) {
							// If route name has "Carrier|Line" or "Carrier||Line", prefer the line/number part
							final String rawName = route.getName();
							final String[] parts = rawName.split("\\|");
							train = parts.length > 1 && !parts[1].trim().isEmpty() ? parts[1].trim() : parts[0].trim();
						}
						String dest = srp.getDestination().split("\\|")[0].trim();
						if (dest.isEmpty()) {
							final SimplifiedRoutePlatform lastSrp = route.getPlatforms().get(route.getPlatforms().size() - 1);
							if (lastSrp != null) {
								dest = lastSrp.getStationName().split("\\|")[0].trim();
							}
						}
						final Platform platformObj = MinecraftClientData.getInstance().platformIdMap.get(srp.getPlatformId());
						final String rawPlatName = platformObj != null ? platformObj.getName() : "";
						final String plat = PKPTextTextureManager.parsePlatformNumber(rawPlatName);
						final String cleanPlat = plat.isEmpty() ? "1" : plat;

						// Apply platform filter (if set)
						if (!platTokens.isEmpty()) {
							boolean matchedPlat = platTokens.contains(cleanPlat.toLowerCase(Locale.ROOT))
									|| platTokens.contains(rawPlatName.trim().toLowerCase(Locale.ROOT));
							if (!matchedPlat) {
								break;
							}
						}

						// Apply route filter (if set)
						if (!routeTokens.isEmpty()) {
							final String hay = (train + " " + dest).toLowerCase(Locale.ROOT);
							boolean matchedRoute = false;
							for (String tok : routeTokens) {
								if (hay.contains(tok)) {
									matchedRoute = true;
									break;
								}
							}
							if (!matchedRoute) {
								break;
							}
						}

						if (!dest.isEmpty()) {
							result.add((train.isEmpty() ? "REG" : train) + "|" + dest + "|" + cleanPlat);
						}
						break;
					}
				}
				if (result.size() >= 42) {
					break;
				}
			}
		} catch (Throwable ignored) {
		}
		return result;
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
