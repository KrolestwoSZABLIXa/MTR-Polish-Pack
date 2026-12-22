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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityTimetableCabinet;

public class PacketUpdateTimetableCabinet extends PacketHandler {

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

	public PacketUpdateTimetableCabinet(PacketBufferReceiver receiver) {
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

	public PacketUpdateTimetableCabinet(BlockPos blockPos, String stationName, String logoText, int friezeMode, int posterFront, int posterBack, boolean twoSided, int panelCount, String platformFilter, String routeFilter, boolean backlit, boolean showTrainIcon, long routeMapPlatformId, long routeMapPlatformBackId) {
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
	public void runServer(MinecraftServer server, ServerPlayerEntity player) {
		final World world = player.getEntityWorld();
		if (world == null || !Init.isChunkLoaded(world, blockPos)) {
			return;
		}
		final BlockEntity entity = world.getBlockEntity(blockPos);
		if (entity != null && entity.data instanceof BlockEntityTimetableCabinet) {
			final BlockEntityTimetableCabinet cab = (BlockEntityTimetableCabinet) entity.data;
			cab.setStationName(stationName);
			cab.setLogoText(logoText);
			cab.setFriezeMode(friezeMode);
			cab.setPosterFront(posterFront);
			cab.setPosterBack(posterBack);
			cab.setTwoSided(twoSided);
			cab.setPanelCount(panelCount);
			cab.setPlatformFilter(platformFilter);
			cab.setRouteFilter(routeFilter);
			cab.setBacklit(backlit);
			cab.setShowTrainIcon(showTrainIcon);
			cab.setRouteMapPlatformId(routeMapPlatformId);
			cab.setRouteMapPlatformBackId(routeMapPlatformBackId);
			world.updateListeners(blockPos, world.getBlockState(blockPos), world.getBlockState(blockPos), 3);
			world.updateListeners(blockPos.up(), world.getBlockState(blockPos.up()), world.getBlockState(blockPos.up()), 3);
			world.updateListeners(blockPos.up(2), world.getBlockState(blockPos.up(2)), world.getBlockState(blockPos.up(2)), 3);
		}
	}
}
