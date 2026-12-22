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
	private final String leftMid;
	private final String leftBottom;
	private final String rightTop;
	private final String rightMid;
	private final String rightBottom;
	private final boolean showPole;
	private final boolean autoMtr;
	private final boolean backlit;
	private final long selectedPlatformId;

	public PacketOpenPlatformSignConfigScreen(PacketBufferReceiver receiver) {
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

	public PacketOpenPlatformSignConfigScreen(BlockPos blockPos, int signMode, int wingsMode, String leftTop, String leftMid, String leftBottom, String rightTop, String rightMid, String rightBottom, boolean showPole, boolean autoMtr, boolean backlit, long selectedPlatformId) {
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
	public void runClient() {
		PKPClientPacketHelper.openPlatformSignConfigScreen(blockPos, signMode, wingsMode, leftTop, leftMid, leftBottom, rightTop, rightMid, rightBottom, showPole, autoMtr, backlit, selectedPlatformId);
	}
}
