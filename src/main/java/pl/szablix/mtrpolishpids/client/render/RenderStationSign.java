package pl.szablix.mtrpolishpids.client.render;

import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.mapper.BlockEntityRenderer;
import org.mtr.mapping.mapper.DirectionHelper;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mod.block.IBlock;
import org.mtr.mod.render.MoreRenderLayers;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityStationSign;

/**
 * Renders the PKP PLK Ipi-2 Station Name Board (Tn30 / Tn70):
 * - Suspended on 2 aluminum hanger struts with ceiling flange plates (dsc_7375_0 style)
 * - Wall-mounted flush on a station wall
 * - Freestanding on 2 RAL 7047 steel posts
 */
public class RenderStationSign extends BlockEntityRenderer<BlockEntityStationSign> {

	public RenderStationSign(Argument dispatcher) {
		super(dispatcher);
	}

	@Override
	public void render(BlockEntityStationSign entity, float tickDelta, GraphicsHolder graphicsHolder, int light, int overlay) {
		final World world = entity.getWorld2();
		if (world == null) {
			return;
		}

		final BlockPos blockPos = entity.getPos2();
		final BlockState state = world.getBlockState(blockPos);
		final Direction facing = IBlock.getStatePropertySafe(state, DirectionHelper.FACING);

		final String stationName = entity.getStationName();
		final int widthBlocks = entity.getWidthBlocks();
		final int mountType = entity.getMountType();
		final boolean backlit = entity.isBacklit();

		final PKPIpi2TextureManager.DynamicIpi2Texture tex = PKPIpi2TextureManager.getStationSignTexture(stationName, widthBlocks);
		if (tex == null) {
			return;
		}

		final float halfW = (widthBlocks == 3) ? 1.40f : 1.05f;
		final float panelH = 0.60f;
		final float halfThick = 0.032f;

		final float yBottom;
		final float yTop;
		final float zCenter;
		if (mountType == BlockEntityStationSign.MOUNT_WALL) {
			yBottom = 0.20f;
			yTop = yBottom + panelH;
			zCenter = -0.455f;
		} else if (mountType == BlockEntityStationSign.MOUNT_FREESTANDING) {
			yBottom = 2.05f;
			yTop = yBottom + panelH;
			zCenter = 0.0f;
		} else {
			// Suspended from canopy/ceiling (y = 1.0)
			yBottom = 0.04f;
			yTop = yBottom + panelH;
			zCenter = 0.0f;
		}

		graphicsHolder.push();
		graphicsHolder.translate(0.5, 0, 0.5);
		graphicsHolder.rotateYDegrees(-facing.asRotation());

		// 1. Render casing, frame, and mounting hardware
		graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(PKPRenderHelper.TEXTURE_WHITE));

		// Slim aluminum edge casing around the panel
		PKPRenderHelper.drawBoxShaded(
				graphicsHolder,
				-halfW - 0.015f, yBottom - 0.015f, zCenter - halfThick,
				halfW + 0.015f, yTop + 0.015f, zCenter + halfThick,
				PKPRenderHelper.COLOR_ALUMINUM_LIGHT,
				PKPRenderHelper.COLOR_ALUMINUM_SIDE,
				PKPRenderHelper.COLOR_ALUMINUM_DARK,
				light
		);

		final float strutOffset = halfW * 0.68f;
		if (mountType == BlockEntityStationSign.MOUNT_SUSPENDED) {
			final float strutHalfW = 0.024f;
			final float flangeHalfW = 0.065f;
			// Left & Right vertical aluminum hanger struts
			PKPRenderHelper.drawBoxShaded(graphicsHolder, -strutOffset - strutHalfW, yTop + 0.015f, -strutHalfW, -strutOffset + strutHalfW, 1.0f, strutHalfW,
					PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
			PKPRenderHelper.drawBoxShaded(graphicsHolder, strutOffset - strutHalfW, yTop + 0.015f, -strutHalfW, strutOffset + strutHalfW, 1.0f, strutHalfW,
					PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
			// Top ceiling flange plates
			PKPRenderHelper.drawBox(graphicsHolder, -strutOffset - flangeHalfW, 0.98f, -flangeHalfW, -strutOffset + flangeHalfW, 1.0f, flangeHalfW, PKPRenderHelper.COLOR_ALUMINUM_SIDE, light);
			PKPRenderHelper.drawBox(graphicsHolder, strutOffset - flangeHalfW, 0.98f, -flangeHalfW, strutOffset + flangeHalfW, 1.0f, flangeHalfW, PKPRenderHelper.COLOR_ALUMINUM_SIDE, light);
		} else if (mountType == BlockEntityStationSign.MOUNT_FREESTANDING) {
			final float postHalf = 0.04f; // 80x80 mm RAL 7047 posts per Ipi-2 § 30
			PKPRenderHelper.drawBoxShaded(graphicsHolder, -strutOffset - postHalf, 0.0f, -postHalf, -strutOffset + postHalf, yTop + 0.02f, postHalf,
					PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
			PKPRenderHelper.drawBoxShaded(graphicsHolder, strutOffset - postHalf, 0.0f, -postHalf, strutOffset + postHalf, yTop + 0.02f, postHalf,
					PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
		} else {
			// Wall brackets behind panel
			PKPRenderHelper.drawBox(graphicsHolder, -strutOffset - 0.03f, yBottom + 0.08f, -0.50f, -strutOffset + 0.03f, yTop - 0.08f, zCenter - halfThick, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
			PKPRenderHelper.drawBox(graphicsHolder, strutOffset - 0.03f, yBottom + 0.08f, -0.50f, strutOffset + 0.03f, yTop - 0.08f, zCenter - halfThick, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
		}

		// 2. Render navy station name face(s)
		final int faceLight = backlit ? GraphicsHolder.getDefaultLight() : light;
		if (backlit) {
			graphicsHolder.createVertexConsumer(RenderPKPPIDS.getDisplayLayer(tex.identifier));
		} else {
			graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(tex.identifier));
		}

		final float faceZFront = zCenter + halfThick + 0.002f;
		PKPRenderHelper.drawQuadFront(graphicsHolder, -halfW, yBottom, halfW, yTop, faceZFront, 0xFFFFFFFF, faceLight);

		if (mountType != BlockEntityStationSign.MOUNT_WALL) {
			final float faceZBack = zCenter - halfThick - 0.002f;
			PKPRenderHelper.drawQuadBack(graphicsHolder, -halfW, yBottom, halfW, yTop, faceZBack, 0xFFFFFFFF, faceLight);
		}

		graphicsHolder.pop();
	}
}
