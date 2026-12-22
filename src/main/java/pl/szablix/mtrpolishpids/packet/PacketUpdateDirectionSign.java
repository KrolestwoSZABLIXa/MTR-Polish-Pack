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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityDirectionSign;

public class PacketUpdateDirectionSign extends PacketHandler {

	private final BlockPos blockPos;
	private final int preset;
	private final int arrowDir;
	private final String mainText;
	private final String subText;
	private final int mountType;
	private final boolean backlit;
	private final boolean showTrainIcon;

	public PacketUpdateDirectionSign(PacketBufferReceiver receiver) {
		this.blockPos = BlockPos.fromLong(receiver.readLong());
		this.preset = receiver.readInt();
		this.arrowDir = receiver.readInt();
		this.mainText = receiver.readString();
		this.subText = receiver.readString();
		this.mountType = receiver.readInt();
		this.backlit = receiver.readBoolean();
		this.showTrainIcon = receiver.readBoolean();
	}

	public PacketUpdateDirectionSign(BlockPos blockPos, int preset, int arrowDir, String mainText, String subText, int mountType, boolean backlit, boolean showTrainIcon) {
		this.blockPos = blockPos;
		this.preset = preset;
		this.arrowDir = arrowDir;
		this.mainText = mainText;
		this.subText = subText;
		this.mountType = mountType;
		this.backlit = backlit;
		this.showTrainIcon = showTrainIcon;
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
		sender.writeBoolean(showTrainIcon);
	}

	@Override
	public void runServer(MinecraftServer server, ServerPlayerEntity player) {
		final World world = player.getEntityWorld();
		if (world == null || !Init.isChunkLoaded(world, blockPos)) {
			return;
		}
		final BlockEntity entity = world.getBlockEntity(blockPos);
		if (entity != null && entity.data instanceof BlockEntityDirectionSign) {
			final BlockEntityDirectionSign sign = (BlockEntityDirectionSign) entity.data;
			sign.setPreset(preset);
			sign.setArrowDir(arrowDir);
			sign.setMainText(mainText);
			sign.setSubText(subText);
			sign.setMountType(mountType);
			sign.setBacklit(backlit);
			sign.setShowTrainIcon(showTrainIcon);
			world.updateListeners(blockPos, world.getBlockState(blockPos), world.getBlockState(blockPos), 3);
		}
	}
}
