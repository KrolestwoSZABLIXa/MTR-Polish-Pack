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

	public PacketUpdateTimetableCabinet(PacketBufferReceiver receiver) {
		this.blockPos = BlockPos.fromLong(receiver.readLong());
		this.stationName = receiver.readString();
		this.logoText = receiver.readString();
		this.friezeMode = receiver.readInt();
		this.posterFront = receiver.readInt();
		this.posterBack = receiver.readInt();
		this.twoSided = receiver.readBoolean();
	}

	public PacketUpdateTimetableCabinet(BlockPos blockPos, String stationName, String logoText, int friezeMode, int posterFront, int posterBack, boolean twoSided) {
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
			world.updateListeners(blockPos, world.getBlockState(blockPos), world.getBlockState(blockPos), 3);
			world.updateListeners(blockPos.up(), world.getBlockState(blockPos.up()), world.getBlockState(blockPos.up()), 3);
			world.updateListeners(blockPos.up(2), world.getBlockState(blockPos.up(2)), world.getBlockState(blockPos.up(2)), 3);
		}
	}
}
