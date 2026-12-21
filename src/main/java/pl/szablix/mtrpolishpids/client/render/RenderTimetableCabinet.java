package pl.szablix.mtrpolishpids.client.render;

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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityTimetableCabinet;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders the PKP PLK Ipi-2 Freestanding Timetable Display Cabinet (G+Tn30 / G+I)
 * following the exact 96 x 232 cm elevation from 3503.jpg:
 *  - Two 6 cm RAL 7047 vertical posts (84 cm inner span)
 *  - 77 cm leg clearance
 *  - 84 x 113 cm aluminum-framed showcase with 71 x 100 cm glazed poster window & 2 right-rail locks
 *  - 84 x 42 cm top frieze (station name + logo strip, or information header)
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

		// Collect real MTR routes serving this station (if placed inside an MTR station)
		final List<String> mtrRoutes = collectStationRoutes(blockPos);

		final PKPIpi2TextureManager.DynamicIpi2Texture friezeTex = PKPIpi2TextureManager.getCabinetFriezeTexture(friezeMode, stationName, logoText);
		final PKPIpi2TextureManager.DynamicIpi2Texture posterFrontTex = PKPIpi2TextureManager.getCabinetPosterTexture(posterFront, stationName, mtrRoutes);
		final PKPIpi2TextureManager.DynamicIpi2Texture posterBackTex = twoSided
				? PKPIpi2TextureManager.getCabinetPosterTexture(posterBack, stationName, mtrRoutes)
				: null;

		graphicsHolder.push();
		graphicsHolder.translate(0.5, 0, 0.5);
		graphicsHolder.rotateYDegrees(-facing.asRotation());

		// 1. Structural metalwork: 2 vertical RAL 7047 posts, aluminum frame, back/center core, key locks
		graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(PKPRenderHelper.TEXTURE_WHITE));

		// Left & Right posts: 6 cm wide (-0.48..-0.42 and +0.42..+0.48), 9 cm deep, full height 2.32 m
		PKPRenderHelper.drawBoxShaded(graphicsHolder, -0.48f, 0.0f, -0.045f, -0.42f, 2.32f, 0.045f,
				PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
		PKPRenderHelper.drawBoxShaded(graphicsHolder, 0.42f, 0.0f, -0.045f, 0.48f, 2.32f, 0.045f,
				PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);

		// Small post base flanges on ground
		PKPRenderHelper.drawBox(graphicsHolder, -0.495f, 0.0f, -0.06f, -0.405f, 0.025f, 0.06f, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
		PKPRenderHelper.drawBox(graphicsHolder, 0.405f, 0.0f, -0.06f, 0.495f, 0.025f, 0.06f, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);

		// Top frieze backing box (y = 1.90..2.32, width = 0.84m, depth = 0.08m)
		PKPRenderHelper.drawBoxShaded(graphicsHolder, -0.42f, 1.90f, -0.04f, 0.42f, 2.32f, 0.04f,
				PKPRenderHelper.COLOR_ALUMINUM_LIGHT, PKPRenderHelper.COLOR_ALUMINUM_SIDE, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);

		// Display cabinet box (y = 0.77..1.90, width = 0.84m, depth = 0.12m)
		// Inner recessed backing core (for poster plane)
		PKPRenderHelper.drawBox(graphicsHolder, -0.355f, 0.835f, -0.045f, 0.355f, 1.835f, 0.045f, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);

		// Outer anodized aluminum frame rails (6.5 cm wide, protruding slightly to z = ±0.06)
		// Bottom rail (0.77..0.835)
		PKPRenderHelper.drawBoxShaded(graphicsHolder, -0.42f, 0.77f, -0.06f, 0.42f, 0.835f, 0.06f,
				PKPRenderHelper.COLOR_ALUMINUM_LIGHT, PKPRenderHelper.COLOR_ALUMINUM_SIDE, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
		// Top rail (1.835..1.90)
		PKPRenderHelper.drawBoxShaded(graphicsHolder, -0.42f, 1.835f, -0.06f, 0.42f, 1.90f, 0.06f,
				PKPRenderHelper.COLOR_ALUMINUM_LIGHT, PKPRenderHelper.COLOR_ALUMINUM_SIDE, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
		// Left rail (-0.42..-0.355)
		PKPRenderHelper.drawBoxShaded(graphicsHolder, -0.42f, 0.835f, -0.06f, -0.355f, 1.835f, 0.06f,
				PKPRenderHelper.COLOR_ALUMINUM_LIGHT, PKPRenderHelper.COLOR_ALUMINUM_SIDE, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
		// Right rail (+0.355..+0.42)
		PKPRenderHelper.drawBoxShaded(graphicsHolder, 0.355f, 0.835f, -0.06f, 0.42f, 1.835f, 0.06f,
				PKPRenderHelper.COLOR_ALUMINUM_LIGHT, PKPRenderHelper.COLOR_ALUMINUM_SIDE, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);

		// Two small key locks on the right vertical aluminum rail (front)
		PKPRenderHelper.drawBox(graphicsHolder, 0.375f, 1.02f, 0.058f, 0.400f, 1.065f, 0.064f, PKPRenderHelper.COLOR_LOCK_METAL, light);
		PKPRenderHelper.drawBox(graphicsHolder, 0.375f, 1.60f, 0.058f, 0.400f, 1.645f, 0.064f, PKPRenderHelper.COLOR_LOCK_METAL, light);
		if (twoSided) {
			PKPRenderHelper.drawBox(graphicsHolder, -0.400f, 1.02f, -0.064f, -0.375f, 1.065f, -0.058f, PKPRenderHelper.COLOR_LOCK_METAL, light);
			PKPRenderHelper.drawBox(graphicsHolder, -0.400f, 1.60f, -0.064f, -0.375f, 1.645f, -0.058f, PKPRenderHelper.COLOR_LOCK_METAL, light);
		}

		// 2. Render Frieze (front & optional back)
		if (friezeTex != null) {
			graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(friezeTex.identifier));
			PKPRenderHelper.drawQuadFront(graphicsHolder, -0.42f, 1.90f, 0.42f, 2.32f, 0.042f, 0xFFFFFFFF, light);
			if (twoSided) {
				PKPRenderHelper.drawQuadBack(graphicsHolder, -0.42f, 1.90f, 0.42f, 2.32f, -0.042f, 0xFFFFFFFF, light);
			}
		}

		// 3. Render Front Poster (71 x 100 cm window)
		if (posterFrontTex != null) {
			graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(posterFrontTex.identifier));
			PKPRenderHelper.drawQuadFront(graphicsHolder, -0.355f, 0.835f, 0.355f, 1.835f, 0.048f, 0xFFFFFFFF, light);
		}

		// 4. Render Back Poster (if two-sided)
		if (twoSided && posterBackTex != null) {
			graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(posterBackTex.identifier));
			PKPRenderHelper.drawQuadBack(graphicsHolder, -0.355f, 0.835f, 0.355f, 1.835f, -0.048f, 0xFFFFFFFF, light);
		}

		graphicsHolder.pop();
	}

	private static List<String> collectStationRoutes(BlockPos blockPos) {
		final List<String> result = new ArrayList<>();
		try {
			final Station station = InitClient.findStation(blockPos);
			if (station == null) {
				return result;
			}
			final long stationId = station.getId();
			for (SimplifiedRoute route : MinecraftClientData.getInstance().simplifiedRouteIdMap.values()) {
				if (route == null || route.getPlatforms().isEmpty()) {
					continue;
				}
				for (int i = 0; i < route.getPlatforms().size(); i++) {
					final SimplifiedRoutePlatform srp = route.getPlatforms().get(i);
					if (srp != null && srp.getStationId() == stationId) {
						final String train = route.getName().split("\\|")[0];
						String dest = srp.getDestination().split("\\|")[0];
						if (dest.isEmpty()) {
							final SimplifiedRoutePlatform lastSrp = route.getPlatforms().get(route.getPlatforms().size() - 1);
							if (lastSrp != null) {
								dest = lastSrp.getStationName().split("\\|")[0];
							}
						}
						final org.mtr.core.data.Platform platformObj = MinecraftClientData.getInstance().platformIdMap.get(srp.getPlatformId());
						final String plat = platformObj != null ? PKPTextTextureManager.parsePlatformNumber(platformObj.getName()) : "1";
						if (!dest.isEmpty()) {
							result.add((train.isEmpty() ? "REG" : train.trim()) + "|" + dest.trim() + "|" + (plat.isEmpty() ? "1" : plat));
						}
						break;
					}
				}
				if (result.size() >= 14) {
					break;
				}
			}
		} catch (Throwable ignored) {
		}
		return result;
	}
}
