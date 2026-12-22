package pl.szablix.mtrpolishpids.packet;

import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.registry.PacketHandler;
import org.mtr.mapping.tool.PacketBufferReceiver;
import org.mtr.mapping.tool.PacketBufferSender;
import pl.szablix.mtrpolishpids.client.PKPClientPacketHelper;

public class PacketOpenDirectionTKConfigScreen extends PacketHandler {

	private final BlockPos blockPos;
	private final String leftCities;
	private final String rightCities;
	private final int mountType;
	private final boolean backlit;

	public PacketOpenDirectionTKConfigScreen(PacketBufferReceiver receiver) {
		this.blockPos = BlockPos.fromLong(receiver.readLong());
		this.leftCities = receiver.readString();
		this.rightCities = receiver.readString();
		this.mountType = receiver.readInt();
		this.backlit = receiver.readBoolean();
	}

	public PacketOpenDirectionTKConfigScreen(BlockPos blockPos, String leftCities, String rightCities, int mountType, boolean backlit) {
		this.blockPos = blockPos;
		this.leftCities = leftCities;
		this.rightCities = rightCities;
		this.mountType = mountType;
		this.backlit = backlit;
	}

	@Override
	public void write(PacketBufferSender sender) {
		sender.writeLong(blockPos.asLong());
		sender.writeString(leftCities);
		sender.writeString(rightCities);
		sender.writeInt(mountType);
		sender.writeBoolean(backlit);
	}

	@Override
	public void runClient() {
		PKPClientPacketHelper.openDirectionTKConfigScreen(blockPos, leftCities, rightCities, mountType, backlit);
	}
}
