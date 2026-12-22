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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityDirectionSign;

/**
 * Renders the PKP PLK Ipi-2 (§ 19-20) Wall / Suspended Platform Entrance & Directional Sign.
 */
public class RenderDirectionSign extends BlockEntityRenderer<BlockEntityDirectionSign> {

	public RenderDirectionSign(Argument dispatcher) {
		super(dispatcher);
	}

	private static int mirrorArrow(int arrowDir) {
		switch (arrowDir) {
			case BlockEntityDirectionSign.ARROW_LEFT:
				return BlockEntityDirectionSign.ARROW_RIGHT;
			case BlockEntityDirectionSign.ARROW_RIGHT:
				return BlockEntityDirectionSign.ARROW_LEFT;
			case BlockEntityDirectionSign.ARROW_UP_LEFT:
				return BlockEntityDirectionSign.ARROW_UP_RIGHT;
			case BlockEntityDirectionSign.ARROW_UP_RIGHT:
				return BlockEntityDirectionSign.ARROW_UP_LEFT;
			default:
				return arrowDir;
		}
	}

	@Override
	public void render(BlockEntityDirectionSign entity, float tickDelta, GraphicsHolder graphicsHolder, int light, int overlay) {
		final World world = entity.getWorld2();
		if (world == null) {
			return;
		}

		final BlockPos blockPos = entity.getPos2();
		final BlockState state = world.getBlockState(blockPos);
		final Direction facing = IBlock.getStatePropertySafe(state, DirectionHelper.FACING);

		final int preset = entity.getPreset();
		final int arrowDir = entity.getArrowDir();
		final String mainText = entity.getMainText();
		final String subText = entity.getSubText();
		final int mountType = entity.getMountType();
		final boolean backlit = entity.isBacklit();
		final boolean showTrainIcon = entity.isShowTrainIcon();

		final PKPIpi2TextureManager.DynamicIpi2Texture frontTex = PKPIpi2TextureManager.getDirectionSignTexture(preset, arrowDir, mainText, subText, showTrainIcon);
		if (frontTex == null) {
			return;
		}

		final boolean hasFooter = (preset == BlockEntityDirectionSign.PRESET_EXIT && !subText.isEmpty());
		final float halfW = 0.96f;
		final float panelH = hasFooter ? 0.72f : 0.52f;
		final float coreHalfZ = 0.015f;
		final float outerHalfZ = 0.028f;

		final float yBottom;
		final float yTop;
		final float zCenter;
		if (mountType == BlockEntityDirectionSign.MOUNT_SUSPENDED) {
			yTop = 0.78f;
			yBottom = yTop - panelH;
			zCenter = 0.0f;
		} else {
			yBottom = 0.50f - panelH / 2.0f;
			yTop = 0.50f + panelH / 2.0f;
			zCenter = -0.47f;
		}

		graphicsHolder.push();
		graphicsHolder.translate(0.5, 0, 0.5);
		graphicsHolder.rotateYDegrees(-facing.asRotation());

		graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(PKPRenderHelper.TEXTURE_WHITE));

		if (mountType == BlockEntityDirectionSign.MOUNT_WALL) {
			PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBottom, zCenter - outerHalfZ, halfW, yTop, zCenter + coreHalfZ, PKPRenderHelper.COLOR_RAL_9010_WHITE, light);
			PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBottom, zCenter + coreHalfZ, halfW, yTop, zCenter + outerHalfZ, PKPRenderHelper.COLOR_RAL_5003_NAVY, light);
		} else {
			PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBottom, -outerHalfZ, halfW, yTop, -coreHalfZ, PKPRenderHelper.COLOR_RAL_5003_NAVY, light);
			PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBottom, -coreHalfZ, halfW, yTop, coreHalfZ, PKPRenderHelper.COLOR_RAL_9010_WHITE, light);
			PKPRenderHelper.drawBox(graphicsHolder, -halfW, yBottom, coreHalfZ, halfW, yTop, outerHalfZ, PKPRenderHelper.COLOR_RAL_5003_NAVY, light);
			final float strutX = halfW * 0.72f;
			PKPRenderHelper.drawBoxShaded(graphicsHolder, -strutX - 0.025f, yTop, -0.025f, -strutX + 0.025f, 1.0f, 0.025f,
					PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
			PKPRenderHelper.drawBoxShaded(graphicsHolder, strutX - 0.025f, yTop, -0.025f, strutX + 0.025f, 1.0f, 0.025f,
					PKPRenderHelper.COLOR_RAL_7047_FRONT, PKPRenderHelper.COLOR_RAL_7047_SIDE, PKPRenderHelper.COLOR_RAL_7047_BACK, light);
		}

		final int faceLight = backlit ? GraphicsHolder.getDefaultLight() : light;
		if (backlit) {
			graphicsHolder.createVertexConsumer(RenderPKPPIDS.getDisplayLayer(frontTex.identifier));
		} else {
			graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(frontTex.identifier));
		}
		PKPRenderHelper.drawQuadFront(graphicsHolder, -halfW, yBottom, halfW, yTop, zCenter + outerHalfZ + 0.002f, 0xFFFFFFFF, faceLight);

		if (mountType == BlockEntityDirectionSign.MOUNT_SUSPENDED) {
			final PKPIpi2TextureManager.DynamicIpi2Texture backTex = PKPIpi2TextureManager.getDirectionSignTexture(preset, mirrorArrow(arrowDir), mainText, subText, showTrainIcon);
			if (backTex != null) {
				if (backlit) {
					graphicsHolder.createVertexConsumer(RenderPKPPIDS.getDisplayLayer(backTex.identifier));
				} else {
					graphicsHolder.createVertexConsumer(MoreRenderLayers.getExterior(backTex.identifier));
				}
				PKPRenderHelper.drawQuadBack(graphicsHolder, -halfW, yBottom, halfW, yTop, zCenter - outerHalfZ - 0.002f, 0xFFFFFFFF, faceLight);
			}
		}

		graphicsHolder.pop();
	}
}
