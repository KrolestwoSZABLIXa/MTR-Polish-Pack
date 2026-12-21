package pl.szablix.mtrpolishpids.packet;

import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.registry.PacketHandler;
import org.mtr.mapping.tool.PacketBufferReceiver;
import org.mtr.mapping.tool.PacketBufferSender;
import pl.szablix.mtrpolishpids.client.PKPClientPacketHelper;

public class PacketOpenPlatformSignConfigScreen extends PacketHandler {

	private final BlockPos blockPos;
	private final int signMode;
	private final int wingsMode;
	private final String leftTop;
	private final String leftBottom;
	private final String rightTop;
	private final String rightBottom;
	private final boolean showPole;

	public PacketOpenPlatformSignConfigScreen(PacketBufferReceiver receiver) {
		this.blockPos = BlockPos.fromLong(receiver.readLong());
		this.signMode = receiver.readInt();
		this.wingsMode = receiver.readInt();
		this.leftTop = receiver.readString();
		this.leftBottom = receiver.readString();
		this.rightTop = receiver.readString();
		this.rightBottom = receiver.readString();
		this.showPole = receiver.readBoolean();
	}

	public PacketOpenPlatformSignConfigScreen(BlockPos blockPos, int signMode, int wingsMode, String leftTop, String leftBottom, String rightTop, String rightBottom, boolean showPole) {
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
	public void runClient() {
		PKPClientPacketHelper.openPlatformSignConfigScreen(blockPos, signMode, wingsMode, leftTop, leftBottom, rightTop, rightBottom, showPole);
	}
}
