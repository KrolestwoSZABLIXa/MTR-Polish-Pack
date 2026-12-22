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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityDirectionTK;

/**
 * Renders the PKP PLK Ipi-2 (§ 18) Train Direction Board (TK):
 *  - Top navy band: "kierunek / direction"
 *  - Bottom white band: "← Left Cities" | "Right Cities →"
 *  - Auto-mirrors left/right destinations on the back face so arrows always point toward the real tracks!
 */
public class RenderDirectionTK extends BlockEntityRenderer<BlockEntityDirectionTK> {

	public RenderDirectionTK(Argument dispatcher) {
		super(dispatcher);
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
