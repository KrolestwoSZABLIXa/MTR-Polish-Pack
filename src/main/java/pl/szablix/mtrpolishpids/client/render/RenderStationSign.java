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
 *  - Dynamic width expansion (like Polish City Sign) or fixed 2/3-block width
 *  - Authentic blue-white-blue sandwich profile (no white border on front/back faces)
 *  - Suspended, wall-mounted, or freestanding on 2 RAL 7047 posts (2.40m clearance)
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
		final boolean autoWidth = entity.isAutoWidth();
		final boolean showTrainIcon = entity.isShowTrainIcon();

		final float halfW = entity.computeHalfWidth();
		final float panelH = 0.68f;

		final PKPIpi2TextureManager.DynamicIpi2Texture tex = PKPIpi2TextureManager.getStationSignTexture(stationName, widthBlocks, autoWidth, halfW * 2.0f, panelH, showTrainIcon);
		if (tex == null) {
			return;
		}

		// Blue - White - Blue sandwich layers (total thickness = 8 cm)
		final float coreHalfZ = 0.022f;
		final float outerHalfZ = 0.040f;

		final float yBottom;
		final float yTop;
		final float zCenter;
		if (mountType == BlockEntityStationSign.MOUNT_WALL) {
			yBottom = 0.19f;
			yTop = yBottom + panelH;
			zCenter = -0.455f;
		} else if (mountType == BlockEntityStationSign.MOUNT_FREESTANDING) {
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

		// 1. Render blue-white-blue sandwich casing and mounting hardware
		graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(PKPRenderHelper.TEXTURE_WHITE));

		if (mountType == BlockEntityStationSign.MOUNT_WALL) {
			PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBottom, zCenter - outerHalfZ, halfW, yTop, zCenter + coreHalfZ, PKPRenderHelper.COLOR_RAL_9010_WHITE, light);
			PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBottom, zCenter + coreHalfZ, halfW, yTop, zCenter + outerHalfZ, PKPRenderHelper.COLOR_RAL_5003_NAVY, light);
		} else {
			PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBottom, zCenter - outerHalfZ, halfW, yTop, zCenter - coreHalfZ, PKPRenderHelper.COLOR_RAL_5003_NAVY, light);
			PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBottom, zCenter - coreHalfZ, halfW, yTop, zCenter + coreHalfZ, PKPRenderHelper.COLOR_RAL_9010_WHITE, light);
			PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBottom, zCenter + coreHalfZ, halfW, yTop, zCenter + outerHalfZ, PKPRenderHelper.COLOR_RAL_5003_NAVY, light);
		}

		final float strutOffset = halfW * 0.70f;
		if (mountType == BlockEntityStationSign.MOUNT_SUSPENDED) {
			final float strutHalfW = 0.032f;
			final float flangeHalfW = 0.08f;
			PKPRenderHelper.drawBoxShaded(graphicsHolder, -strutOffset - strutHalfW, yTop, -strutHalfW, -strutOffset + strutHalfW, 1.0f, strutHalfW,
					PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
			PKPRenderHelper.drawBoxShaded(graphicsHolder, strutOffset - strutHalfW, yTop, -strutHalfW, strutOffset + strutHalfW, 1.0f, strutHalfW,
					PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
			PKPRenderHelper.drawBox(graphicsHolder, -strutOffset - flangeHalfW, 0.975f, -flangeHalfW, -strutOffset + flangeHalfW, 1.0f, flangeHalfW, PKPRenderHelper.COLOR_ALUMINUM_SIDE, light);
			PKPRenderHelper.drawBox(graphicsHolder, strutOffset - flangeHalfW, 0.975f, -flangeHalfW, strutOffset + flangeHalfW, 1.0f, flangeHalfW, PKPRenderHelper.COLOR_ALUMINUM_SIDE, light);
		} else if (mountType == BlockEntityStationSign.MOUNT_FREESTANDING) {
			// Restored authentic flush outer posts with top caps (Ipi-2 § 30)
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
		} else {
			PKPRenderHelper.drawBox(graphicsHolder, -strutOffset - 0.035f, yBottom + 0.10f, -0.50f, -strutOffset + 0.035f, yTop - 0.10f, zCenter - outerHalfZ, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
			PKPRenderHelper.drawBox(graphicsHolder, strutOffset - 0.035f, yBottom + 0.10f, -0.50f, strutOffset + 0.035f, yTop - 0.10f, zCenter - outerHalfZ, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
		}

		// 2. Render edge-to-edge navy station name face(s)
		final int faceLight = backlit ? GraphicsHolder.getDefaultLight() : light;
		if (backlit) {
			graphicsHolder.createVertexConsumer(RenderPKPPIDS.getDisplayLayer(tex.identifier));
		} else {
			graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(tex.identifier));
		}

		final float faceZFront = zCenter + outerHalfZ + 0.002f;
		PKPRenderHelper.drawQuadFront(graphicsHolder, -halfW, yBottom, halfW, yTop, faceZFront, 0xFFFFFFFF, faceLight);

		if (mountType != BlockEntityStationSign.MOUNT_WALL) {
			final float faceZBack = zCenter - outerHalfZ - 0.002f;
			PKPRenderHelper.drawQuadBack(graphicsHolder, -halfW, yBottom, halfW, yTop, faceZBack, 0xFFFFFFFF, faceLight);
		}

		graphicsHolder.pop();
	}
}
