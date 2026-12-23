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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityInfoKiosk;

public class PacketUpdateInfoKiosk extends PacketHandler {

	private final BlockPos blockPos;
	private final int modeFront;
	private final int modeBack;
	private final boolean twoSided;
	private final String platformFilter;
	private final String routeFilter;
	private final String footerText;

	public PacketUpdateInfoKiosk(PacketBufferReceiver receiver) {
		this.blockPos = BlockPos.fromLong(receiver.readLong());
		this.modeFront = receiver.readInt();
		this.modeBack = receiver.readInt();
		this.twoSided = receiver.readBoolean();
		this.platformFilter = receiver.readString();
		this.routeFilter = receiver.readString();
		this.footerText = receiver.readString();
	}

	public PacketUpdateInfoKiosk(BlockPos blockPos, int modeFront, int modeBack, boolean twoSided, String platformFilter, String routeFilter, String footerText) {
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
	public void runServer(MinecraftServer server, ServerPlayerEntity player) {
		final World world = player.getEntityWorld();
		if (world == null || !Init.isChunkLoaded(world, blockPos)) {
			return;
		}
		final BlockEntity entity = world.getBlockEntity(blockPos);
		if (entity != null && entity.data instanceof BlockEntityInfoKiosk) {
			final BlockEntityInfoKiosk kiosk = (BlockEntityInfoKiosk) entity.data;
			kiosk.setModeFront(modeFront);
			kiosk.setModeBack(modeBack);
			kiosk.setTwoSided(twoSided);
			kiosk.setPlatformFilter(platformFilter);
			kiosk.setRouteFilter(routeFilter);
			kiosk.setFooterText(footerText);
			world.updateListeners(blockPos, world.getBlockState(blockPos), world.getBlockState(blockPos), 3);
			world.updateListeners(blockPos.up(), world.getBlockState(blockPos.up()), world.getBlockState(blockPos.up()), 3);
			world.updateListeners(blockPos.up(2), world.getBlockState(blockPos.up(2)), world.getBlockState(blockPos.up(2)), 3);
		}
	}
}
