package pl.szablix.mtrpolishpids.client;

import pl.szablix.mtrpolishpids.MTRPolishPIDS;
import pl.szablix.mtrpolishpids.client.render.RenderCitySign;
import pl.szablix.mtrpolishpids.client.render.RenderDirectionSign;
import pl.szablix.mtrpolishpids.client.render.RenderDirectionTK;
import pl.szablix.mtrpolishpids.client.render.RenderInfoKiosk;
import pl.szablix.mtrpolishpids.client.render.RenderPKPPIDS;
import pl.szablix.mtrpolishpids.client.render.RenderPlatformSign;
import pl.szablix.mtrpolishpids.client.render.RenderStationSign;
import pl.szablix.mtrpolishpids.client.render.RenderTimetableCabinet;
import net.fabricmc.api.ClientModInitializer;
import org.mtr.mapping.registry.RegistryClient;

public class MTRPolishPIDSClient implements ClientModInitializer {

	public static final RegistryClient REGISTRY_CLIENT = new RegistryClient(MTRPolishPIDS.REGISTRY);

	@Override
	public void onInitializeClient() {
		REGISTRY_CLIENT.setupPackets(new org.mtr.mapping.holder.Identifier(MTRPolishPIDS.MOD_ID, "packet"));
		REGISTRY_CLIENT.registerBlockEntityRenderer(MTRPolishPIDS.BLOCK_ENTITY_TYPE_PKP_PIDS, RenderPKPPIDS::new);
		REGISTRY_CLIENT.registerBlockEntityRenderer(MTRPolishPIDS.BLOCK_ENTITY_TYPE_CITY_SIGN, RenderCitySign::new);
		REGISTRY_CLIENT.registerBlockEntityRenderer(MTRPolishPIDS.BLOCK_ENTITY_TYPE_STATION_SIGN, RenderStationSign::new);
		REGISTRY_CLIENT.registerBlockEntityRenderer(MTRPolishPIDS.BLOCK_ENTITY_TYPE_PLATFORM_SIGN, RenderPlatformSign::new);
		REGISTRY_CLIENT.registerBlockEntityRenderer(MTRPolishPIDS.BLOCK_ENTITY_TYPE_TIMETABLE_CABINET, RenderTimetableCabinet::new);
		REGISTRY_CLIENT.registerBlockEntityRenderer(MTRPolishPIDS.BLOCK_ENTITY_TYPE_DIRECTION_SIGN, RenderDirectionSign::new);
		REGISTRY_CLIENT.registerBlockEntityRenderer(MTRPolishPIDS.BLOCK_ENTITY_TYPE_DIRECTION_TK, RenderDirectionTK::new);
		REGISTRY_CLIENT.registerBlockEntityRenderer(MTRPolishPIDS.BLOCK_ENTITY_TYPE_INFOKIOSK, RenderInfoKiosk::new);
		REGISTRY_CLIENT.init();
	}
}
