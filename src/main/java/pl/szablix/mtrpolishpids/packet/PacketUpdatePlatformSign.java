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
	private final String leftBottom;
	private final String rightTop;
	private final String rightBottom;
	private final boolean showPole;

	public PacketUpdatePlatformSign(PacketBufferReceiver receiver) {
		this.blockPos = BlockPos.fromLong(receiver.readLong());
		this.signMode = receiver.readInt();
		this.wingsMode = receiver.readInt();
		this.leftTop = receiver.readString();
		this.leftBottom = receiver.readString();
		this.rightTop = receiver.readString();
		this.rightBottom = receiver.readString();
		this.showPole = receiver.readBoolean();
	}

	public PacketUpdatePlatformSign(BlockPos blockPos, int signMode, int wingsMode, String leftTop, String leftBottom, String rightTop, String rightBottom, boolean showPole) {
		this.blockPos = blockPos;
		this.signMode = signMode;
		this.wingsMode = wingsMode;
		this.leftTop = leftTop;
		this.leftBottom = leftBottom;
		this.rightTop = rightTop;
		this.rightBottom = rightBottom;
		this.showPole = showPole;
	}

	@Override
	public void write(PacketBufferSender sender) {
		sender.writeLong(blockPos.asLong());
		sender.writeInt(signMode);
		sender.writeInt(wingsMode);
		sender.writeString(leftTop);
		sender.writeString(leftBottom);
		sender.writeString(rightTop);
		sender.writeString(rightBottom);
		sender.writeBoolean(showPole);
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
			signEntity.setLeftBottom(leftBottom);
			signEntity.setRightTop(rightTop);
			signEntity.setRightBottom(rightBottom);
			signEntity.setShowPole(showPole);
			world.updateListeners(blockPos, world.getBlockState(blockPos), world.getBlockState(blockPos), 3);
		}
	}
}
