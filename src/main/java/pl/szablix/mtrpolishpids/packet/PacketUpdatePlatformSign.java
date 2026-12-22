package pl.szablix.mtrpolishpids.packet;

import org.mtr.mapping.holder.BlockEntity;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.MinecraftServer;
import org.mtr.mapping.holder.ServerPlayerEntity;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.registry.PacketHandler;
import org.mtr.mapping.tool.PacketBufferReceiver;
import org.mtr.mapping.tool.PacketBufferSender;
import org.mtr.mod.Init;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityPlatformSign;

public class PacketUpdatePlatformSign extends PacketHandler {

	private final BlockPos blockPos;
	private final int signMode;
	private final int wingsMode;
	private final String leftTop;
	private final String leftMid;
	private final String leftBottom;
	private final String rightTop;
	private final String rightMid;
	private final String rightBottom;
	private final boolean showPole;
	private final boolean autoMtr;
	private final boolean backlit;
	private final long selectedPlatformId;

	public PacketUpdatePlatformSign(PacketBufferReceiver receiver) {
		this.blockPos = BlockPos.fromLong(receiver.readLong());
		this.signMode = receiver.readInt();
		this.wingsMode = receiver.readInt();
		this.leftTop = receiver.readString();
		this.leftMid = receiver.readString();
		this.leftBottom = receiver.readString();
		this.rightTop = receiver.readString();
		this.rightMid = receiver.readString();
		this.rightBottom = receiver.readString();
		this.showPole = receiver.readBoolean();
		this.autoMtr = receiver.readBoolean();
		this.backlit = receiver.readBoolean();
		this.selectedPlatformId = receiver.readLong();
	}

	public PacketUpdatePlatformSign(BlockPos blockPos, int signMode, int wingsMode, String leftTop, String leftMid, String leftBottom, String rightTop, String rightMid, String rightBottom, boolean showPole, boolean autoMtr, boolean backlit, long selectedPlatformId) {
		this.blockPos = blockPos;
		this.signMode = signMode;
		this.wingsMode = wingsMode;
		this.leftTop = leftTop;
		this.leftMid = leftMid;
		this.leftBottom = leftBottom;
		this.rightTop = rightTop;
		this.rightMid = rightMid;
		this.rightBottom = rightBottom;
		this.showPole = showPole;
		this.autoMtr = autoMtr;
		this.backlit = backlit;
		this.selectedPlatformId = selectedPlatformId;
	}

	@Override
	public void write(PacketBufferSender sender) {
		sender.writeLong(blockPos.asLong());
		sender.writeInt(signMode);
		sender.writeInt(wingsMode);
		sender.writeString(leftTop);
		sender.writeString(leftMid);
		sender.writeString(leftBottom);
		sender.writeString(rightTop);
		sender.writeString(rightMid);
		sender.writeString(rightBottom);
		sender.writeBoolean(showPole);
		sender.writeBoolean(autoMtr);
		sender.writeBoolean(backlit);
		sender.writeLong(selectedPlatformId);
	}

	@Override
	public void runServer(MinecraftServer server, ServerPlayerEntity player) {
		final World world = player.getEntityWorld();
		if (world == null || !Init.isChunkLoaded(world, blockPos)) {
			return;
		}
		final BlockEntity entity = world.getBlockEntity(blockPos);
		if (entity != null && entity.data instanceof BlockEntityPlatformSign) {
			final BlockEntityPlatformSign signEntity = (BlockEntityPlatformSign) entity.data;
			signEntity.setSignMode(signMode);
			signEntity.setWingsMode(wingsMode);
			signEntity.setLeftTop(leftTop);
			signEntity.setLeftMid(leftMid);
			signEntity.setLeftBottom(leftBottom);
			signEntity.setRightTop(rightTop);
			signEntity.setRightMid(rightMid);
			signEntity.setRightBottom(rightBottom);
			signEntity.setShowPole(showPole);
			signEntity.setAutoMtr(autoMtr);
			signEntity.setBacklit(backlit);
			signEntity.setSelectedPlatformId(selectedPlatformId);
			final org.mtr.mapping.holder.BlockState state = world.getBlockState(blockPos);
			final org.mtr.mapping.holder.Direction facing = org.mtr.mod.block.IBlock.getStatePropertySafe(state, org.mtr.mapping.mapper.DirectionHelper.FACING);
			final boolean isStandingWide = (signMode == BlockEntityPlatformSign.MODE_WIDE_PNT && wingsMode == BlockEntityPlatformSign.WINGS_BOTH);
			pl.szablix.mtrpolishpids.block.BlockSignHitboxPart.syncUpperHitboxes(world, blockPos, facing, isStandingWide);
			world.updateListeners(blockPos, state, state, 3);
		}
	}
}
