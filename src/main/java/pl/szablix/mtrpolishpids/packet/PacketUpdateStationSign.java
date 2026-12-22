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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityStationSign;

public class PacketUpdateStationSign extends PacketHandler {

	private final BlockPos blockPos;
	private final String stationName;
	private final int widthBlocks;
	private final int mountType;
	private final boolean backlit;
	private final boolean autoWidth;
	private final boolean showTrainIcon;

	public PacketUpdateStationSign(PacketBufferReceiver receiver) {
		this.blockPos = BlockPos.fromLong(receiver.readLong());
		this.stationName = receiver.readString();
		this.widthBlocks = receiver.readInt();
		this.mountType = receiver.readInt();
		this.backlit = receiver.readBoolean();
		this.autoWidth = receiver.readBoolean();
		this.showTrainIcon = receiver.readBoolean();
	}

	public PacketUpdateStationSign(BlockPos blockPos, String stationName, int widthBlocks, int mountType, boolean backlit, boolean autoWidth, boolean showTrainIcon) {
		this.blockPos = blockPos;
		this.stationName = stationName;
		this.widthBlocks = widthBlocks;
		this.mountType = mountType;
		this.backlit = backlit;
		this.autoWidth = autoWidth;
		this.showTrainIcon = showTrainIcon;
	}

	@Override
	public void write(PacketBufferSender sender) {
		sender.writeLong(blockPos.asLong());
		sender.writeString(stationName);
		sender.writeInt(widthBlocks);
		sender.writeInt(mountType);
		sender.writeBoolean(backlit);
		sender.writeBoolean(autoWidth);
		sender.writeBoolean(showTrainIcon);
	}

	@Override
	public void runServer(MinecraftServer server, ServerPlayerEntity player) {
		final World world = player.getEntityWorld();
		if (world == null || !Init.isChunkLoaded(world, blockPos)) {
			return;
		}
		final BlockEntity entity = world.getBlockEntity(blockPos);
		if (entity != null && entity.data instanceof BlockEntityStationSign) {
			final BlockEntityStationSign signEntity = (BlockEntityStationSign) entity.data;
			signEntity.setStationName(stationName);
			signEntity.setWidthBlocks(widthBlocks);
			signEntity.setMountType(mountType);
			signEntity.setBacklit(backlit);
			signEntity.setAutoWidth(autoWidth);
			signEntity.setShowTrainIcon(showTrainIcon);
			final org.mtr.mapping.holder.BlockState state = world.getBlockState(blockPos);
			final org.mtr.mapping.holder.Direction facing = org.mtr.mod.block.IBlock.getStatePropertySafe(state, org.mtr.mapping.mapper.DirectionHelper.FACING);
			pl.szablix.mtrpolishpids.block.BlockSignHitboxPart.syncUpperHitboxes(world, blockPos, facing, mountType == BlockEntityStationSign.MOUNT_FREESTANDING);
			world.updateListeners(blockPos, state, state, 3);
		}
	}
}
