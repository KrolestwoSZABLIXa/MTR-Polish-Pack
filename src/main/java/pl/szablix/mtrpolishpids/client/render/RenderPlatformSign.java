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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityPlatformSign;

/**
 * Renders PKP PLK Ipi-2 pole-mounted wing signs:
 * - Platform + Track (PNT, DSC_0502 style)
 * - Track + Sector (tor/sektor, Tablice-kolejowe style)
 * - Platform Only (PN) / Sector Only (SR)
 * Automatically mirrors numerals/letters so they always face the outer track edge on both sides.
 */
public class RenderPlatformSign extends BlockEntityRenderer<BlockEntityPlatformSign> {

	public RenderPlatformSign(Argument dispatcher) {
		super(dispatcher);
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

		// Proportions matched to DSC_0502 (~85x48 cm) and Tablice-kolejowe (~60x42 cm)
		final float wingW = (mode == BlockEntityPlatformSign.MODE_PLATFORM_TRACK) ? 0.86f : 0.62f;
		final float wingH = (mode == BlockEntityPlatformSign.MODE_PLATFORM_TRACK) ? 0.48f : 0.42f;
		final float yBottom = 0.50f - wingH / 2.0f;
		final float yTop = 0.50f + wingH / 2.0f;
		final float poleR = 0.055f;
		final float bracketGap = 0.085f; // distance from pole center to inner wing edge
		final float panelHalfThick = 0.012f;

		graphicsHolder.push();
		graphicsHolder.translate(0.5, 0, 0.5);
		graphicsHolder.rotateYDegrees(-facing.asRotation());

		// 1. Render pole, mounting bands, C-channel brackets, and panel cores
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

		// Top & bottom stainless steel clamp bands hugging the pole
		final float clampR = poleR + 0.012f;
		PKPRenderHelper.drawBox(graphicsHolder, -clampR, yBottom + 0.04f, -clampR, clampR, yBottom + 0.085f, clampR, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);
		PKPRenderHelper.drawBox(graphicsHolder, -clampR, yTop - 0.085f, -clampR, clampR, yTop - 0.04f, clampR, PKPRenderHelper.COLOR_ALUMINUM_DARK, light);

		if (hasLeft) {
			// C-channel vertical bracket on left side of pole
			PKPRenderHelper.drawBox(graphicsHolder, -bracketGap, yBottom + 0.02f, -0.022f, -poleR, yTop - 0.02f, 0.022f, PKPRenderHelper.COLOR_ALUMINUM_SIDE, light);
			// Metal panel backing core
			PKPRenderHelper.drawBox(graphicsHolder, -bracketGap - wingW, yBottom, -panelHalfThick, -bracketGap, yTop, panelHalfThick, PKPRenderHelper.COLOR_RAL_5003_SIDE, light);
		}

		if (hasRight) {
			// C-channel vertical bracket on right side of pole
			PKPRenderHelper.drawBox(graphicsHolder, poleR, yBottom + 0.02f, -0.022f, bracketGap, yTop - 0.02f, 0.022f, PKPRenderHelper.COLOR_ALUMINUM_SIDE, light);
			// Metal panel backing core
			PKPRenderHelper.drawBox(graphicsHolder, bracketGap, yBottom, -panelHalfThick, bracketGap + wingW, yTop, panelHalfThick, PKPRenderHelper.COLOR_RAL_5003_SIDE, light);
		}

		final float zFront = panelHalfThick + 0.002f;
		final float zBack = -panelHalfThick - 0.002f;

		// 2. Render Left Wing faces (-X side)
		if (hasLeft) {
			// Front view: -X is on the viewer's left -> number on left (outer track edge)
			final PKPIpi2TextureManager.DynamicIpi2Texture leftFrontTex = PKPIpi2TextureManager.getPlatformSignTexture(mode, entity.getLeftTop(), entity.getLeftBottom(), true);
			if (leftFrontTex != null) {
				graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(leftFrontTex.identifier));
				PKPRenderHelper.drawQuadFront(graphicsHolder, -bracketGap - wingW, yBottom, -bracketGap, yTop, zFront, 0xFFFFFFFF, light);
			}
			// Back view: -X is on the viewer's right -> number on right (outer track edge)
			final PKPIpi2TextureManager.DynamicIpi2Texture leftBackTex = PKPIpi2TextureManager.getPlatformSignTexture(mode, entity.getLeftTop(), entity.getLeftBottom(), false);
			if (leftBackTex != null) {
				graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(leftBackTex.identifier));
				PKPRenderHelper.drawQuadBack(graphicsHolder, -bracketGap - wingW, yBottom, -bracketGap, yTop, zBack, 0xFFFFFFFF, light);
			}
		}

		// 3. Render Right Wing faces (+X side)
		if (hasRight) {
			// Front view: +X is on the viewer's right -> number on right (outer track edge)
			final PKPIpi2TextureManager.DynamicIpi2Texture rightFrontTex = PKPIpi2TextureManager.getPlatformSignTexture(mode, entity.getRightTop(), entity.getRightBottom(), false);
			if (rightFrontTex != null) {
				graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(rightFrontTex.identifier));
				PKPRenderHelper.drawQuadFront(graphicsHolder, bracketGap, yBottom, bracketGap + wingW, yTop, zFront, 0xFFFFFFFF, light);
			}
			// Back view: +X is on the viewer's left -> number on left (outer track edge)
			final PKPIpi2TextureManager.DynamicIpi2Texture rightBackTex = PKPIpi2TextureManager.getPlatformSignTexture(mode, entity.getRightTop(), entity.getRightBottom(), true);
			if (rightBackTex != null) {
				graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(rightBackTex.identifier));
				PKPRenderHelper.drawQuadBack(graphicsHolder, bracketGap, yBottom, bracketGap + wingW, yTop, zBack, 0xFFFFFFFF, light);
			}
		}

		graphicsHolder.pop();
	}
}
