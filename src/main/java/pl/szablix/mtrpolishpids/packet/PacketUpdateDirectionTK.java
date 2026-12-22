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
import pl.szablix.mtrpolishpids.block.entity.BlockEntityDirectionTK;

public class PacketUpdateDirectionTK extends PacketHandler {

	private final BlockPos blockPos;
	private final String leftCities;
	private final String rightCities;
	private final int mountType;
	private final boolean backlit;

	public PacketUpdateDirectionTK(PacketBufferReceiver receiver) {
		this.blockPos = BlockPos.fromLong(receiver.readLong());
		this.leftCities = receiver.readString();
		this.rightCities = receiver.readString();
		this.mountType = receiver.readInt();
		this.backlit = receiver.readBoolean();
	}

	public PacketUpdateDirectionTK(BlockPos blockPos, String leftCities, String rightCities, int mountType, boolean backlit) {
		this.blockPos = blockPos;
		this.leftCities = leftCities;
		this.rightCities = rightCities;
		this.mountType = mountType;
		this.backlit = backlit;
	}

	@Override
	public void write(PacketBufferSender sender) {
		sender.writeLong(blockPos.asLong());
		sender.writeString(leftCities);
		sender.writeString(rightCities);
		sender.writeInt(mountType);
		sender.writeBoolean(backlit);
	}

	@Override
	public void runServer(MinecraftServer server, ServerPlayerEntity player) {
		final World world = player.getEntityWorld();
		if (world == null || !Init.isChunkLoaded(world, blockPos)) {
			return;
		}
		final BlockEntity entity = world.getBlockEntity(blockPos);
		if (entity != null && entity.data instanceof BlockEntityDirectionTK) {
			final BlockEntityDirectionTK tk = (BlockEntityDirectionTK) entity.data;
			tk.setLeftCities(leftCities);
			tk.setRightCities(rightCities);
			tk.setMountType(mountType);
			tk.setBacklit(backlit);
			final org.mtr.mapping.holder.BlockState state = world.getBlockState(blockPos);
			final org.mtr.mapping.holder.Direction facing = org.mtr.mod.block.IBlock.getStatePropertySafe(state, org.mtr.mapping.mapper.DirectionHelper.FACING);
			pl.szablix.mtrpolishpids.block.BlockSignHitboxPart.syncUpperHitboxes(world, blockPos, facing, mountType == BlockEntityDirectionTK.MOUNT_FREESTANDING);
			world.updateListeners(blockPos, state, state, 3);
		}
	}
}
