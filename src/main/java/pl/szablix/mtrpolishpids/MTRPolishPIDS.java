package pl.szablix.mtrpolishpids;

import pl.szablix.mtrpolishpids.block.BlockCitySign;
import pl.szablix.mtrpolishpids.block.BlockDirectionSign;
import pl.szablix.mtrpolishpids.block.BlockDirectionTK;
import pl.szablix.mtrpolishpids.block.BlockInfoKiosk;
import pl.szablix.mtrpolishpids.block.BlockPKPPIDS;
import pl.szablix.mtrpolishpids.block.BlockPidsCrossbar;
import pl.szablix.mtrpolishpids.block.BlockPidsMountExtension;
import pl.szablix.mtrpolishpids.block.BlockPlatformSign;
import pl.szablix.mtrpolishpids.block.BlockSignHitboxPart;
import pl.szablix.mtrpolishpids.block.BlockStationSign;
import pl.szablix.mtrpolishpids.block.BlockSupportPole;
import pl.szablix.mtrpolishpids.block.BlockTimetableCabinet;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityCitySign;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityDirectionSign;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityDirectionTK;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityInfoKiosk;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityPKPPIDS;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityPlatformSign;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityStationSign;
import pl.szablix.mtrpolishpids.block.entity.BlockEntityTimetableCabinet;
import net.fabricmc.api.ModInitializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.mtr.mapping.holder.Block;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.holder.ItemStack;
import org.mtr.mapping.registry.BlockEntityTypeRegistryObject;
import org.mtr.mapping.registry.BlockRegistryObject;
import org.mtr.mapping.registry.CreativeModeTabHolder;
import org.mtr.mapping.registry.Registry;

public class MTRPolishPIDS implements ModInitializer {

	public static final String MOD_ID = "mtr_polish_pack";
	public static final Logger LOGGER = LogManager.getLogger("MTR Polish Pack");
	public static final Registry REGISTRY = new Registry();

	private static ItemStack getTabIcon() {
		return new ItemStack(new org.mtr.mapping.holder.ItemConvertible(BLOCK_PKP_PIDS.get().data));
	}

	public static final CreativeModeTabHolder CREATIVE_TAB = REGISTRY.createCreativeModeTabHolder(
			new Identifier(MOD_ID, "creative_tab"),
			MTRPolishPIDS::getTabIcon
	);

	public static final BlockRegistryObject BLOCK_PKP_PIDS = REGISTRY.registerBlockWithBlockItem(
			new Identifier(MOD_ID, "pkp_pids_kzl"),
			() -> new Block(new BlockPKPPIDS()),
			CREATIVE_TAB
	);

	public static final BlockEntityTypeRegistryObject<BlockEntityPKPPIDS> BLOCK_ENTITY_TYPE_PKP_PIDS = REGISTRY.registerBlockEntityType(
			new Identifier(MOD_ID, "pkp_pids_kzl"),
			BlockEntityPKPPIDS::new,
			BLOCK_PKP_PIDS::get
	);

	public static final BlockRegistryObject BLOCK_CITY_SIGN = REGISTRY.registerBlockWithBlockItem(
			new Identifier(MOD_ID, "city_sign"),
			() -> new Block(new BlockCitySign()),
			CREATIVE_TAB
	);

	public static final BlockEntityTypeRegistryObject<BlockEntityCitySign> BLOCK_ENTITY_TYPE_CITY_SIGN = REGISTRY.registerBlockEntityType(
			new Identifier(MOD_ID, "city_sign"),
			BlockEntityCitySign::new,
			BLOCK_CITY_SIGN::get
	);

	public static final BlockRegistryObject BLOCK_STATION_SIGN = REGISTRY.registerBlockWithBlockItem(
			new Identifier(MOD_ID, "pkp_station_sign"),
			() -> new Block(new BlockStationSign()),
			CREATIVE_TAB
	);

	public static final BlockEntityTypeRegistryObject<BlockEntityStationSign> BLOCK_ENTITY_TYPE_STATION_SIGN = REGISTRY.registerBlockEntityType(
			new Identifier(MOD_ID, "pkp_station_sign"),
			BlockEntityStationSign::new,
			BLOCK_STATION_SIGN::get
	);

	public static final BlockRegistryObject BLOCK_PLATFORM_SIGN = REGISTRY.registerBlockWithBlockItem(
			new Identifier(MOD_ID, "pkp_platform_sign"),
			() -> new Block(new BlockPlatformSign()),
			CREATIVE_TAB
	);

	public static final BlockEntityTypeRegistryObject<BlockEntityPlatformSign> BLOCK_ENTITY_TYPE_PLATFORM_SIGN = REGISTRY.registerBlockEntityType(
			new Identifier(MOD_ID, "pkp_platform_sign"),
			BlockEntityPlatformSign::new,
			BLOCK_PLATFORM_SIGN::get
	);

	public static final BlockRegistryObject BLOCK_TIMETABLE_CABINET = REGISTRY.registerBlockWithBlockItem(
			new Identifier(MOD_ID, "pkp_timetable_cabinet"),
			() -> new Block(new BlockTimetableCabinet()),
			CREATIVE_TAB
	);

	public static final BlockEntityTypeRegistryObject<BlockEntityTimetableCabinet> BLOCK_ENTITY_TYPE_TIMETABLE_CABINET = REGISTRY.registerBlockEntityType(
			new Identifier(MOD_ID, "pkp_timetable_cabinet"),
			BlockEntityTimetableCabinet::new,
			BLOCK_TIMETABLE_CABINET::get
	);

	public static final BlockRegistryObject BLOCK_SUPPORT_POLE = REGISTRY.registerBlockWithBlockItem(
			new Identifier(MOD_ID, "pkp_support_pole"),
			() -> new Block(new BlockSupportPole()),
			CREATIVE_TAB
	);

	public static final BlockRegistryObject BLOCK_PIDS_MOUNT_EXTENSION = REGISTRY.registerBlockWithBlockItem(
			new Identifier(MOD_ID, "pkp_pids_mount_extension"),
			() -> new Block(new BlockPidsMountExtension()),
			CREATIVE_TAB
	);

	public static final BlockRegistryObject BLOCK_PIDS_CROSSBAR = REGISTRY.registerBlockWithBlockItem(
			new Identifier(MOD_ID, "pkp_pids_crossbar"),
			() -> new Block(new BlockPidsCrossbar()),
			CREATIVE_TAB
	);

	public static final BlockRegistryObject BLOCK_DIRECTION_SIGN = REGISTRY.registerBlockWithBlockItem(
			new Identifier(MOD_ID, "pkp_direction_sign"),
			() -> new Block(new BlockDirectionSign()),
			CREATIVE_TAB
	);

	public static final BlockEntityTypeRegistryObject<BlockEntityDirectionSign> BLOCK_ENTITY_TYPE_DIRECTION_SIGN = REGISTRY.registerBlockEntityType(
			new Identifier(MOD_ID, "pkp_direction_sign"),
			BlockEntityDirectionSign::new,
			BLOCK_DIRECTION_SIGN::get
	);

	public static final BlockRegistryObject BLOCK_DIRECTION_TK = REGISTRY.registerBlockWithBlockItem(
			new Identifier(MOD_ID, "pkp_direction_tk"),
			() -> new Block(new BlockDirectionTK()),
			CREATIVE_TAB
	);

	public static final BlockEntityTypeRegistryObject<BlockEntityDirectionTK> BLOCK_ENTITY_TYPE_DIRECTION_TK = REGISTRY.registerBlockEntityType(
			new Identifier(MOD_ID, "pkp_direction_tk"),
			BlockEntityDirectionTK::new,
			BLOCK_DIRECTION_TK::get
	);

	public static final BlockRegistryObject BLOCK_INFOKIOSK = REGISTRY.registerBlockWithBlockItem(
			new Identifier(MOD_ID, "pkp_infokiosk"),
			() -> new Block(new BlockInfoKiosk()),
			CREATIVE_TAB
	);

	public static final BlockEntityTypeRegistryObject<BlockEntityInfoKiosk> BLOCK_ENTITY_TYPE_INFOKIOSK = REGISTRY.registerBlockEntityType(
			new Identifier(MOD_ID, "pkp_infokiosk"),
			BlockEntityInfoKiosk::new,
			BLOCK_INFOKIOSK::get
	);

	public static final BlockRegistryObject BLOCK_SIGN_HITBOX_PART = REGISTRY.registerBlock(
			new Identifier(MOD_ID, "pkp_sign_part"),
			() -> new Block(new BlockSignHitboxPart())
	);

	@Override
	public void onInitialize() {
		LOGGER.info("Initializing MTR Polish Pack mod...");
		REGISTRY.setupPackets(new Identifier(MOD_ID, "packet"));
		REGISTRY.registerPacket(pl.szablix.mtrpolishpids.packet.PacketOpenPKPPIDSConfigScreen.class, pl.szablix.mtrpolishpids.packet.PacketOpenPKPPIDSConfigScreen::new);
		REGISTRY.registerPacket(pl.szablix.mtrpolishpids.packet.PacketUpdatePKPPIDSClock.class, pl.szablix.mtrpolishpids.packet.PacketUpdatePKPPIDSClock::new);
		REGISTRY.registerPacket(pl.szablix.mtrpolishpids.packet.PacketOpenCitySignConfigScreen.class, pl.szablix.mtrpolishpids.packet.PacketOpenCitySignConfigScreen::new);
		REGISTRY.registerPacket(pl.szablix.mtrpolishpids.packet.PacketUpdateCitySign.class, pl.szablix.mtrpolishpids.packet.PacketUpdateCitySign::new);
		REGISTRY.registerPacket(pl.szablix.mtrpolishpids.packet.PacketOpenStationSignConfigScreen.class, pl.szablix.mtrpolishpids.packet.PacketOpenStationSignConfigScreen::new);
		REGISTRY.registerPacket(pl.szablix.mtrpolishpids.packet.PacketUpdateStationSign.class, pl.szablix.mtrpolishpids.packet.PacketUpdateStationSign::new);
		REGISTRY.registerPacket(pl.szablix.mtrpolishpids.packet.PacketOpenPlatformSignConfigScreen.class, pl.szablix.mtrpolishpids.packet.PacketOpenPlatformSignConfigScreen::new);
		REGISTRY.registerPacket(pl.szablix.mtrpolishpids.packet.PacketUpdatePlatformSign.class, pl.szablix.mtrpolishpids.packet.PacketUpdatePlatformSign::new);
		REGISTRY.registerPacket(pl.szablix.mtrpolishpids.packet.PacketOpenTimetableCabinetConfigScreen.class, pl.szablix.mtrpolishpids.packet.PacketOpenTimetableCabinetConfigScreen::new);
		REGISTRY.registerPacket(pl.szablix.mtrpolishpids.packet.PacketUpdateTimetableCabinet.class, pl.szablix.mtrpolishpids.packet.PacketUpdateTimetableCabinet::new);
		REGISTRY.registerPacket(pl.szablix.mtrpolishpids.packet.PacketOpenDirectionSignConfigScreen.class, pl.szablix.mtrpolishpids.packet.PacketOpenDirectionSignConfigScreen::new);
		REGISTRY.registerPacket(pl.szablix.mtrpolishpids.packet.PacketUpdateDirectionSign.class, pl.szablix.mtrpolishpids.packet.PacketUpdateDirectionSign::new);
		REGISTRY.registerPacket(pl.szablix.mtrpolishpids.packet.PacketOpenDirectionTKConfigScreen.class, pl.szablix.mtrpolishpids.packet.PacketOpenDirectionTKConfigScreen::new);
		REGISTRY.registerPacket(pl.szablix.mtrpolishpids.packet.PacketUpdateDirectionTK.class, pl.szablix.mtrpolishpids.packet.PacketUpdateDirectionTK::new);
		REGISTRY.registerPacket(pl.szablix.mtrpolishpids.packet.PacketOpenInfoKioskConfigScreen.class, pl.szablix.mtrpolishpids.packet.PacketOpenInfoKioskConfigScreen::new);
		REGISTRY.registerPacket(pl.szablix.mtrpolishpids.packet.PacketUpdateInfoKiosk.class, pl.szablix.mtrpolishpids.packet.PacketUpdateInfoKiosk::new);
		REGISTRY.init();
	}
}
