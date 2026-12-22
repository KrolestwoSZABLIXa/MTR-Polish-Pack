package pl.szablix.mtrpolishpids.client;

import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.MinecraftClient;
import org.mtr.mapping.holder.Screen;
import pl.szablix.mtrpolishpids.client.screen.CitySignConfigScreen;
import pl.szablix.mtrpolishpids.client.screen.DirectionSignConfigScreen;
import pl.szablix.mtrpolishpids.client.screen.DirectionTKConfigScreen;
import pl.szablix.mtrpolishpids.client.screen.PKPPIDSConfigScreen;
import pl.szablix.mtrpolishpids.client.screen.PlatformSignConfigScreen;
import pl.szablix.mtrpolishpids.client.screen.StationSignConfigScreen;
import pl.szablix.mtrpolishpids.client.screen.TimetableCabinetConfigScreen;

public final class PKPClientPacketHelper {

	private PKPClientPacketHelper() {
	}

	public static void openPKPPIDSConfigScreen(BlockPos blockPos, int maxArrivals, boolean clockOnRight) {
		MinecraftClient.getInstance().openScreen(new Screen(new PKPPIDSConfigScreen(blockPos, maxArrivals, clockOnRight)));
	}

	public static void openCitySignConfigScreen(BlockPos blockPos, String cityName, boolean endOfTown, boolean twoSided, String cityNameBack, boolean endOfTownBack) {
		MinecraftClient.getInstance().openScreen(new Screen(new CitySignConfigScreen(blockPos, cityName, endOfTown, twoSided, cityNameBack, endOfTownBack)));
	}

	public static void openStationSignConfigScreen(BlockPos blockPos, String stationName, int widthBlocks, int mountType, boolean backlit, boolean autoWidth, boolean showTrainIcon) {
		MinecraftClient.getInstance().openScreen(new Screen(new StationSignConfigScreen(blockPos, stationName, widthBlocks, mountType, backlit, autoWidth, showTrainIcon)));
	}

	public static void openPlatformSignConfigScreen(BlockPos blockPos, int signMode, int wingsMode, String leftTop, String leftMid, String leftBottom, String rightTop, String rightMid, String rightBottom, boolean showPole, boolean autoMtr, boolean backlit) {
		MinecraftClient.getInstance().openScreen(new Screen(new PlatformSignConfigScreen(blockPos, signMode, wingsMode, leftTop, leftMid, leftBottom, rightTop, rightMid, rightBottom, showPole, autoMtr, backlit)));
	}

	public static void openTimetableCabinetConfigScreen(BlockPos blockPos, String stationName, String logoText, int friezeMode, int posterFront, int posterBack, boolean twoSided, int panelCount, String platformFilter, String routeFilter, boolean backlit, boolean showTrainIcon) {
		MinecraftClient.getInstance().openScreen(new Screen(new TimetableCabinetConfigScreen(blockPos, stationName, logoText, friezeMode, posterFront, posterBack, twoSided, panelCount, platformFilter, routeFilter, backlit, showTrainIcon)));
	}

	public static void openDirectionSignConfigScreen(BlockPos blockPos, int preset, int arrowDir, String mainText, String subText, int mountType, boolean backlit, boolean showTrainIcon) {
		MinecraftClient.getInstance().openScreen(new Screen(new DirectionSignConfigScreen(blockPos, preset, arrowDir, mainText, subText, mountType, backlit, showTrainIcon)));
	}

	public static void openDirectionTKConfigScreen(BlockPos blockPos, String leftCities, String rightCities, int mountType, boolean backlit) {
		MinecraftClient.getInstance().openScreen(new Screen(new DirectionTKConfigScreen(blockPos, leftCities, rightCities, mountType, backlit)));
	}
}
