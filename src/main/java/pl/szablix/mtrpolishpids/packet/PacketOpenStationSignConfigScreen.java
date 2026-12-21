package pl.szablix.mtrpolishpids.packet;

import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.registry.PacketHandler;
import org.mtr.mapping.tool.PacketBufferReceiver;
import org.mtr.mapping.tool.PacketBufferSender;
import pl.szablix.mtrpolishpids.client.PKPClientPacketHelper;

public class PacketOpenStationSignConfigScreen extends PacketHandler {

	private final BlockPos blockPos;
	private final String stationName;
	private final int widthBlocks;
	private final int mountType;
	private final boolean backlit;

	public PacketOpenStationSignConfigScreen(PacketBufferReceiver receiver) {
		this.blockPos = BlockPos.fromLong(receiver.readLong());
		this.stationName = receiver.readString();
		this.widthBlocks = receiver.readInt();
		this.mountType = receiver.readInt();
		this.backlit = receiver.readBoolean();
	}

	public PacketOpenStationSignConfigScreen(BlockPos blockPos, String stationName, int widthBlocks, int mountType, boolean backlit) {
		this.blockPos = blockPos;
		this.stationName = stationName;
		this.widthBlocks = widthBlocks;
		this.mountType = mountType;
		this.backlit = backlit;
	}

	@Override
	public void write(PacketBufferSender sender) {
		sender.writeLong(blockPos.asLong());
		sender.writeString(stationName);
		sender.writeInt(widthBlocks);
		sender.writeInt(mountType);
		sender.writeBoolean(backlit);
	}

	@Override
	public void runClient() {
		PKPClientPacketHelper.openStationSignConfigScreen(blockPos, stationName, widthBlocks, mountType, backlit);
	}
}
