package com.gamerforea.ic2;

import com.gamerforea.ic2.config.ItemBlockList;
import cpw.mods.fml.common.Loader;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.common.config.Configuration;

import java.io.File;
import java.util.Arrays;

import static net.minecraftforge.common.config.Configuration.CATEGORY_SPLITTER;

/**
 * Client flavour of the IC2 event/gameplay config.
 * <p>
 * Field names, defaults, categories and the config file
 * ({@code config/Events/IC2.cfg}) intentionally mirror the server flavour
 * ({@code src/server/java/.../EventConfig.java}, read through EventHelper
 * annotations), so the same config file works with both jars. The client
 * reads it with plain Forge {@link Configuration} instead, hence this jar
 * needs neither EventHelper nor Bukkit.
 * <p>
 * The only defaults that intentionally differ from the server flavour are
 * {@link #plasmaEnabled}, {@link #radiationEnabled} and
 * {@link #explosionEnabled}: they default to {@code true} here to restore
 * vanilla IndustrialCraft 2 behaviour in singleplayer (on a server they are
 * opt-in because EventHelper/Bukkit handle those effects). Everything else
 * keeps the server defaults.
 */
public final class EventConfig
{
	private static final String CATEGORY_EVENTS = "events";
	private static final String CATEGORY_OTHER = "other";
	private static final String CATEGORY_PERFORMANCE = "performance";
	private static final String CATEGORY_ENERGY = "energy";
	private static final String CATEGORY_LASER = "laser";
	private static final String CATEGORY_LASER_ENERGY = CATEGORY_LASER + CATEGORY_SPLITTER + CATEGORY_ENERGY;
	private static final String CATEGORY_WIND_ROTORS = "windRotors";
	private static final String CATEGORY_BLACKLISTS = "blacklists";

	private static final String[] DEFAULT_BLACKLIST = { "minecraft:bedrock", "modid:block_name@meta" };

	public static final ItemBlockList tradeOMatBlackList = new ItemBlockList(true);

	public static final ItemBlockList scannerBlackList = new ItemBlockList(true);

	public static final ItemBlockList minerPlaceBlackList = new ItemBlockList(true);

	public static final ItemBlockList minerBreakBlackList = new ItemBlockList(true);

	public static boolean terraRegionOnly = true;

	public static boolean terraEvent = true;

	public static boolean pumpEvent = true;

	public static boolean minerEvent = true;

	public static boolean advminerEvent = true;

	public static boolean teslaEvent = true;

	public static boolean sprayerEvent = true;

	public static boolean laserEvent = true;

	public static boolean plasmaEvent = true;

	public static boolean explosionRegionOnly = false;

	public static boolean explosionEvent = true;

	// Client default differs from the server flavour (false): vanilla behaviour.
	public static boolean plasmaEnabled = true;

	// Client default differs from the server flavour (false): vanilla behaviour.
	public static boolean radiationEnabled = true;

	// Client default differs from the server flavour (false): vanilla behaviour.
	public static boolean explosionEnabled = true;

	public static boolean boozeCombineEffectEnabled = false;

	public static boolean scrapboxDropEnabled = true;

	public static boolean minerPlacingEnabled = false;

	public static boolean autoTradeOMatPrivateEnabled = true;

	public static boolean tradeOMatOnePlayer = true;

	public static String safeAccessPermission = "ic2.accesssafe";

	public static boolean liquidChecks = true;

	public static int maxOverclockerCount = 0;

	public static boolean fixPersonalDrop = false;

	public static int windRotorDamage = 1;

	public static int additionalWindRotorRadius = 0;

	public static float minerEnergyMultiplier = 1;

	public static float advMinerEnergyMultiplier = 1;

	public static float reactorEnergyMultiplier = 1;

	public static boolean skipTicks = false;

	public static int skipTicksAmount = 1;

	public static int skipWindGeneratorTicksAmount = 0;

	public static boolean optimizeWindGenerator = false;

	public static boolean optimizeWindGeneratorByHeight = false;

	public static int laserMining = 1250;

	public static int laserLowFocus = 100;

	public static int laserLongRange = 5000;

	public static int laserHorizontal = 3000;

	public static int laserSuperHeat = 2500;

	public static int laserScatter = 10000;

	public static int laserExplosive = 5000;

	public static boolean laserBreakBlock = true;

	public static int laserMaxBreakY = 255;

	public static boolean laserScatterEnabled = true;

	public static String laserMaxBreakYWarnMsg = EnumChatFormatting.RED + "Шахтёрский лазер нельзя использовать на высоте выше %d";

	/**
	 * (Re)reads {@code config/Events/IC2.cfg} (the same file EventHelper
	 * writes for the server flavour). Called from the static initializer and
	 * again from IC2 pre-init. Any failure keeps the compiled-in defaults:
	 * a broken config must never crash the client.
	 */
	public static void load()
	{
		Configuration cfg = new Configuration(new File(Loader.instance().getConfigDir(), "Events" + File.separator + "IC2.cfg"));
		try
		{
			cfg.load();

			tradeOMatBlackList.clear();
			tradeOMatBlackList.addRaw(Arrays.asList(cfg.getStringList("tradeOMat", CATEGORY_BLACKLISTS, DEFAULT_BLACKLIST, "Чёрный список предметов для Обменного аппарата")));
			scannerBlackList.clear();
			scannerBlackList.addRaw(Arrays.asList(cfg.getStringList("scanner", CATEGORY_BLACKLISTS, DEFAULT_BLACKLIST, "Чёрный список предметов для Сканера")));
			minerPlaceBlackList.clear();
			minerPlaceBlackList.addRaw(Arrays.asList(cfg.getStringList("minerPlace", CATEGORY_BLACKLISTS, DEFAULT_BLACKLIST, "Чёрный список устанавливаемых блоков для Буровой установки")));
			minerBreakBlackList.clear();
			minerBreakBlackList.addRaw(Arrays.asList(cfg.getStringList("minerBreak", CATEGORY_BLACKLISTS, DEFAULT_BLACKLIST, "Чёрный список разрушаемых блоков для Буровой установки")));

			terraRegionOnly = cfg.getBoolean("terraRegionOnly", CATEGORY_EVENTS, terraRegionOnly, "Терраформер (работа только в привате)");
			terraEvent = cfg.getBoolean("terraEvent", CATEGORY_EVENTS, terraEvent, "Терраформер (замена/установка блоков)");
			pumpEvent = cfg.getBoolean("pumpEvent", CATEGORY_EVENTS, pumpEvent, "Помпа (выкачивание жидкости)");
			minerEvent = cfg.getBoolean("minerEvent", CATEGORY_EVENTS, minerEvent, "Буровая установка (разрушение блоков)");
			advminerEvent = cfg.getBoolean("advminerEvent", CATEGORY_EVENTS, advminerEvent, "Продвинутая буровая установка (разрушение блоков)");
			teslaEvent = cfg.getBoolean("teslaEvent", CATEGORY_EVENTS, teslaEvent, "Катушка Теслы (урон по мобам)");
			sprayerEvent = cfg.getBoolean("sprayerEvent", CATEGORY_EVENTS, sprayerEvent, "Пульверизатор (установка блоков)");
			laserEvent = cfg.getBoolean("laserEvent", CATEGORY_EVENTS, laserEvent, "Шахтёрский лазер (разрушение блоков и урон по мобам)");
			plasmaEvent = cfg.getBoolean("plasmaEvent", CATEGORY_EVENTS, plasmaEvent, "Плазменная пушка (взрыв)");
			explosionRegionOnly = cfg.getBoolean("explosionRegionOnly", CATEGORY_EVENTS, explosionRegionOnly, "Взрывы (разрушение блоков только в привате)");
			explosionEvent = cfg.getBoolean("explosionEvent", CATEGORY_EVENTS, explosionEvent, "Взрывы (разрушение блоков)");

			plasmaEnabled = cfg.getBoolean("plasmaEnabled", CATEGORY_OTHER, plasmaEnabled, "Плазменная пушка");
			radiationEnabled = cfg.getBoolean("radiationEnabled", CATEGORY_OTHER, radiationEnabled, "Радиация");
			explosionEnabled = cfg.getBoolean("explosionEnabled", CATEGORY_OTHER, explosionEnabled, "Взрывы");
			boozeCombineEffectEnabled = cfg.getBoolean("boozeCombineEffectEnabled", CATEGORY_OTHER, boozeCombineEffectEnabled, "Комбинирование эффектов от выпивки");
			scrapboxDropEnabled = cfg.getBoolean("scrapboxDropEnabled", CATEGORY_OTHER, scrapboxDropEnabled, "Дроп предметов из Утильсырья");
			minerPlacingEnabled = cfg.getBoolean("minerPlacingEnabled", CATEGORY_OTHER, minerPlacingEnabled, "Установка блоков Буровой установкой");
			autoTradeOMatPrivateEnabled = cfg.getBoolean("autoTradeOMatPrivateEnabled", CATEGORY_OTHER, autoTradeOMatPrivateEnabled, "Автоматическая привязка Торгового аппарата к владельцу");
			tradeOMatOnePlayer = cfg.getBoolean("tradeOMatOnePlayer", CATEGORY_OTHER, tradeOMatOnePlayer, "Возможность пользоваться Торговым аппаратом одновременно лишь одним человеком");
			safeAccessPermission = cfg.getString("safeAccessPermission", CATEGORY_OTHER, safeAccessPermission, "Permission для доступа к персональным блокам (сейфам, торговым аппаратам и пр.)");
			liquidChecks = cfg.getBoolean("liquidChecks", CATEGORY_OTHER, liquidChecks, "Проверки корректности выполнения операций при работе с жидкостямии (может вызывать краши)");
			maxOverclockerCount = cfg.getInt("maxOverclockerCount", CATEGORY_OTHER, maxOverclockerCount, 0, Integer.MAX_VALUE, "Максимальное количество Ускорителей в механизме (0 - без ограничений)");
			fixPersonalDrop = cfg.getBoolean("fixPersonalDrop", CATEGORY_OTHER, fixPersonalDrop, "Фикс дропа персональных блоков (Торговые аппараты, Сейфы и т.д.)");

			windRotorDamage = cfg.getInt("windRotorDamage", CATEGORY_WIND_ROTORS, windRotorDamage, 0, Integer.MAX_VALUE, "Урон ветровым роторам в тик");
			additionalWindRotorRadius = cfg.getInt("additionalWindRotorRadius", CATEGORY_WIND_ROTORS, additionalWindRotorRadius, 0, Integer.MAX_VALUE, "Минимальное расстояние в блоках между лопастями роторов");

			minerEnergyMultiplier = cfg.getFloat("minerEnergyMultiplier", CATEGORY_ENERGY, minerEnergyMultiplier, 0.0F, Float.MAX_VALUE, "Множитель энергии Буровой установки");
			advMinerEnergyMultiplier = cfg.getFloat("advMinerEnergyMultiplier", CATEGORY_ENERGY, advMinerEnergyMultiplier, 0.0F, Float.MAX_VALUE, "Множитель энергии Продвинутой буровой установки");
			reactorEnergyMultiplier = cfg.getFloat("reactorEnergyMultiplier", CATEGORY_ENERGY, reactorEnergyMultiplier, 0.0F, Float.MAX_VALUE, "Множитель энергии Реактора");

			skipTicks = cfg.getBoolean("skipTicks", CATEGORY_PERFORMANCE, skipTicks, "Пропускать тики при обработки энергосетей");
			skipTicksAmount = cfg.getInt("skipTicksAmount", CATEGORY_PERFORMANCE, skipTicksAmount, 1, Integer.MAX_VALUE, "Количество пропускаемых тиков");
			skipWindGeneratorTicksAmount = cfg.getInt("skipWindGeneratorTicksAmount", CATEGORY_PERFORMANCE, skipWindGeneratorTicksAmount, 0, Integer.MAX_VALUE, "Количество пропускаемых Ветрогенератором тиков");
			optimizeWindGenerator = cfg.getBoolean("optimizeWindGenerator", CATEGORY_PERFORMANCE, optimizeWindGenerator, "Оптимизация Ветрогенератора");
			optimizeWindGeneratorByHeight = cfg.getBoolean("optimizeWindGeneratorByHeight", CATEGORY_PERFORMANCE, optimizeWindGeneratorByHeight, "Оптимизация Ветрогенератора (проверка высоты блоков)");

			laserMining = cfg.getInt("mining", CATEGORY_LASER_ENERGY, laserMining, 1, Integer.MAX_VALUE, "Энергия для режима 'Добыча'");
			laserLowFocus = cfg.getInt("focus", CATEGORY_LASER_ENERGY, laserLowFocus, 1, Integer.MAX_VALUE, "Энергия для режима 'Короткого фокуса'");
			laserLongRange = cfg.getInt("longRange", CATEGORY_LASER_ENERGY, laserLongRange, 1, Integer.MAX_VALUE, "Энергия для режима 'Дальнего действия'");
			laserHorizontal = cfg.getInt("horizontal", CATEGORY_LASER_ENERGY, laserHorizontal, 1, Integer.MAX_VALUE, "Энергия для режима 'Горизонтальный'");
			laserSuperHeat = cfg.getInt("superHeat", CATEGORY_LASER_ENERGY, laserSuperHeat, 1, Integer.MAX_VALUE, "Энергия для режима 'Перегревающий'");
			laserScatter = cfg.getInt("scatter", CATEGORY_LASER_ENERGY, laserScatter, 1, Integer.MAX_VALUE, "Энергия для режима 'Разброс'");
			laserExplosive = cfg.getInt("explosive", CATEGORY_LASER_ENERGY, laserExplosive, 1, Integer.MAX_VALUE, "Энергия для режима 'Взрывоопасный'");

			laserBreakBlock = cfg.getBoolean("breakBlock", CATEGORY_LASER, laserBreakBlock, "Разрушение блоков Шахтёрским лазером");
			laserMaxBreakY = cfg.getInt("maxBreakY", CATEGORY_LASER, laserMaxBreakY, 1, Integer.MAX_VALUE, "Максимальная высота, на которой может работать Шахтёрский лазер");
			laserScatterEnabled = cfg.getBoolean("scatterEnabled", CATEGORY_LASER, laserScatterEnabled, "Шахтёрский лазер (режим 'Разброс')");
			laserMaxBreakYWarnMsg = cfg.getString("maxBreakYWarnMsg", CATEGORY_LASER, laserMaxBreakYWarnMsg, "Предупреждение, отправляемое игроку при попытке использовать Шахтёрский лазер выше максимальной высоты");

			cfg.save();
		}
		catch (Throwable throwable)
		{
			// Keep the compiled-in defaults already assigned above.
		}
	}

	static
	{
		load();
	}
}
