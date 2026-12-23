package pl.szablix.mtrpolishpids.packet;

import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.registry.PacketHandler;
import org.mtr.mapping.tool.PacketBufferReceiver;
import org.mtr.mapping.tool.PacketBufferSender;
import pl.szablix.mtrpolishpids.client.PKPClientPacketHelper;

public class PacketOpenInfoKioskConfigScreen extends PacketHandler {

	private final BlockPos blockPos;
	private final int modeFront;
	private final int modeBack;
	private final boolean twoSided;
	private final String platformFilter;
	private final String routeFilter;
	private final String footerText;

	public PacketOpenInfoKioskConfigScreen(PacketBufferReceiver receiver) {
		this.blockPos = BlockPos.fromLong(receiver.readLong());
		this.modeFront = receiver.readInt();
		this.modeBack = receiver.readInt();
		this.twoSided = receiver.readBoolean();
		this.platformFilter = receiver.readString();
		this.routeFilter = receiver.readString();
		this.footerText = receiver.readString();
	}

	public PacketOpenInfoKioskConfigScreen(BlockPos blockPos, int modeFront, int modeBack, boolean twoSided, String platformFilter, String routeFilter, String footerText) {
		this.blockPos = blockPos;
		this.modeFront = modeFront;
		this.modeBack = modeBack;
		this.twoSided = twoSided;
		this.platformFilter = platformFilter;
		this.routeFilter = routeFilter;
		this.footerText = footerText;
	}

	@Override
	public void write(PacketBufferSender sender) {
		sender.writeLong(blockPos.asLong());
		sender.writeInt(modeFront);
		sender.writeInt(modeBack);
		sender.writeBoolean(twoSided);
		sender.writeString(platformFilter);
		sender.writeString(routeFilter);
		sender.writeString(footerText);
	}

	@Override
	public void runClient() {
		PKPClientPacketHelper.openInfoKioskConfigScreen(blockPos, modeFront, modeBack, twoSided, platformFilter, routeFilter, footerText);
	}
}
