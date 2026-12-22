package pl.szablix.mtrpolishpids.packet;

import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.registry.PacketHandler;
import org.mtr.mapping.tool.PacketBufferReceiver;
import org.mtr.mapping.tool.PacketBufferSender;
import pl.szablix.mtrpolishpids.client.PKPClientPacketHelper;

public class PacketOpenDirectionSignConfigScreen extends PacketHandler {

	private final BlockPos blockPos;
	private final int preset;
	private final int arrowDir;
	private final String mainText;
	private final String subText;
	private final int mountType;
	private final boolean backlit;

	public PacketOpenDirectionSignConfigScreen(PacketBufferReceiver receiver) {
		this.blockPos = BlockPos.fromLong(receiver.readLong());
		this.preset = receiver.readInt();
		this.arrowDir = receiver.readInt();
		this.mainText = receiver.readString();
		this.subText = receiver.readString();
		this.mountType = receiver.readInt();
		this.backlit = receiver.readBoolean();
	}

	public PacketOpenDirectionSignConfigScreen(BlockPos blockPos, int preset, int arrowDir, String mainText, String subText, int mountType, boolean backlit) {
		this.blockPos = blockPos;
		this.preset = preset;
		this.arrowDir = arrowDir;
		this.mainText = mainText;
		this.subText = subText;
		this.mountType = mountType;
		this.backlit = backlit;
	}

	@Override
	public void write(PacketBufferSender sender) {
		sender.writeLong(blockPos.asLong());
		sender.writeInt(preset);
		sender.writeInt(arrowDir);
		sender.writeString(mainText);
		sender.writeString(subText);
		sender.writeInt(mountType);
		sender.writeBoolean(backlit);
	}

	@Override
	public void runClient() {
		PKPClientPacketHelper.openDirectionSignConfigScreen(blockPos, preset, arrowDir, mainText, subText, mountType, backlit);
	}
}
