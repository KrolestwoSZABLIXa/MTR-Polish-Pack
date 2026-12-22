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
	private final int panelCount;
	private final String platformFilter;
	private final String routeFilter;
	private final boolean backlit;
	private final boolean showTrainIcon;
	private final long routeMapPlatformId;
	private final long routeMapPlatformBackId;

	public PacketOpenTimetableCabinetConfigScreen(PacketBufferReceiver receiver) {
		this.blockPos = BlockPos.fromLong(receiver.readLong());
		this.stationName = receiver.readString();
		this.logoText = receiver.readString();
		this.friezeMode = receiver.readInt();
		this.posterFront = receiver.readInt();
		this.posterBack = receiver.readInt();
		this.twoSided = receiver.readBoolean();
		this.panelCount = receiver.readInt();
		this.platformFilter = receiver.readString();
		this.routeFilter = receiver.readString();
		this.backlit = receiver.readBoolean();
		this.showTrainIcon = receiver.readBoolean();
		this.routeMapPlatformId = receiver.readLong();
		this.routeMapPlatformBackId = receiver.readLong();
	}

	public PacketOpenTimetableCabinetConfigScreen(BlockPos blockPos, String stationName, String logoText, int friezeMode, int posterFront, int posterBack, boolean twoSided, int panelCount, String platformFilter, String routeFilter, boolean backlit, boolean showTrainIcon, long routeMapPlatformId, long routeMapPlatformBackId) {
		this.blockPos = blockPos;
		this.stationName = stationName;
		this.logoText = logoText;
		this.friezeMode = friezeMode;
		this.posterFront = posterFront;
		this.posterBack = posterBack;
		this.twoSided = twoSided;
		this.panelCount = panelCount;
		this.platformFilter = platformFilter;
		this.routeFilter = routeFilter;
		this.backlit = backlit;
		this.showTrainIcon = showTrainIcon;
		this.routeMapPlatformId = routeMapPlatformId;
		this.routeMapPlatformBackId = routeMapPlatformBackId;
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
		sender.writeInt(panelCount);
		sender.writeString(platformFilter);
		sender.writeString(routeFilter);
		sender.writeBoolean(backlit);
		sender.writeBoolean(showTrainIcon);
		sender.writeLong(routeMapPlatformId);
		sender.writeLong(routeMapPlatformBackId);
	}

	@Override
	public void runClient() {
		PKPClientPacketHelper.openTimetableCabinetConfigScreen(blockPos, stationName, logoText, friezeMode, posterFront, posterBack, twoSided, panelCount, platformFilter, routeFilter, backlit, showTrainIcon, routeMapPlatformId, routeMapPlatformBackId);
	}
}
