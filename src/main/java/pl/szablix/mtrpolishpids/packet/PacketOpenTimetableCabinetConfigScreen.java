package pl.szablix.mtrpolishpids.packet;

import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.registry.PacketHandler;
import org.mtr.mapping.tool.PacketBufferReceiver;
import org.mtr.mapping.tool.PacketBufferSender;
import pl.szablix.mtrpolishpids.client.PKPClientPacketHelper;

public class PacketOpenTimetableCabinetConfigScreen extends PacketHandler {

	private final BlockPos blockPos;
	private final String stationName;
	private final String logoText;
	private final int friezeMode;
	private final int posterFront;
	private final int posterBack;
	private final boolean twoSided;

	public PacketOpenTimetableCabinetConfigScreen(PacketBufferReceiver receiver) {
		this.blockPos = BlockPos.fromLong(receiver.readLong());
		this.stationName = receiver.readString();
		this.logoText = receiver.readString();
		this.friezeMode = receiver.readInt();
		this.posterFront = receiver.readInt();
		this.posterBack = receiver.readInt();
		this.twoSided = receiver.readBoolean();
	}

	public PacketOpenTimetableCabinetConfigScreen(BlockPos blockPos, String stationName, String logoText, int friezeMode, int posterFront, int posterBack, boolean twoSided) {
		this.blockPos = blockPos;
		this.stationName = stationName;
		this.logoText = logoText;
		this.friezeMode = friezeMode;
		this.posterFront = posterFront;
		this.posterBack = posterBack;
		this.twoSided = twoSided;
	}

	@Override
	public void write(PacketBufferSender sender) {
		sender.writeLong(blockPos.asLong());
		sender.writeString(stationName);
		sender.writeString(logoText);
		sender.writeInt(friezeMode);
		sender.writeInt(posterFront);
		sender.writeInt(posterBack);
		sender.writeBoolean(twoSided);
	}

	@Override
	public void runClient() {
		PKPClientPacketHelper.openTimetableCabinetConfigScreen(blockPos, stationName, logoText, friezeMode, posterFront, posterBack, twoSided);
	}
}
