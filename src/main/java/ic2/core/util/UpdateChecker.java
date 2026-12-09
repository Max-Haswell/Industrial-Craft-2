package ic2.core.util;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.event.ClickEvent;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;

import ic2.core.IC2;
import ic2.core.init.MainConfig;

// One-shot background update check against this fork's GitHub releases.
//
// Runs on a daemon thread started from post-init, so it never delays
// loading; any failure (offline, rate limit, unparsable answer) is logged
// at debug level and forgotten. When a newer release exists, the result is
// logged once at warn level and every player logging in afterwards gets a
// chat message with a clickable link. Disable with misc/checkForUpdates =
// false in IC2.ini.
public final class UpdateChecker
{
	private static final String LATEST_RELEASE_URL = "https://api.github.com/repos/Max-Haswell/Industrial-Craft-2/releases/latest";

	private static boolean started;
	private static volatile String latestTag;
	private static volatile String releaseUrl;

	private UpdateChecker()
	{
	}

	public static void start()
	{
		if (started)
		{
			return;
		}

		started = true;
		boolean enabled = true;
		try
		{
			enabled = ConfigUtil.getBool(MainConfig.get(), "misc/checkForUpdates");
		}
		catch (RuntimeException ignored)
		{
			// Key unreadable: keep the default (on). The default is also
			// materialized into IC2.ini during pre-init.
		}

		if (!enabled)
		{
			IC2.log.info(LogCategory.General, "Update check disabled (misc/checkForUpdates = false).");
			return;
		}

		FMLCommonHandler.instance().bus().register(LoginHandler.INSTANCE);
		Thread thread = new Thread(new Runnable()
		{
			@Override
			public void run()
			{
				check();
			}
		}, "IC2 update check");
		thread.setDaemon(true);
		thread.start();
	}

	private static void check()
	{
		HttpURLConnection connection = null;
		try
		{
			connection = (HttpURLConnection) new URL(LATEST_RELEASE_URL).openConnection();
			connection.setRequestMethod("GET");
			connection.setConnectTimeout(5000);
			connection.setReadTimeout(5000);
			connection.setRequestProperty("Accept", "application/vnd.github+json");
			connection.setRequestProperty("User-Agent", "IndustrialCraft2-Fork/" + IC2.VERSION);
			if (connection.getResponseCode() != 200)
			{
				IC2.log.debug(LogCategory.General, "Update check failed: HTTP %d.", connection.getResponseCode());
				return;
			}

			StringBuilder body = new StringBuilder();
			BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), "UTF-8"));
			try
			{
				char[] buffer = new char[4096];
				int read;
				while ((read = reader.read(buffer)) != -1 && body.length() < 65536)
				{
					body.append(buffer, 0, read);
				}
			}
			finally
			{
				reader.close();
			}

			String json = body.toString();
			String tag = extractJsonString(json, "tag_name");
			if (tag == null)
			{
				IC2.log.debug(LogCategory.General, "Update check failed: no tag_name in the GitHub answer.");
				return;
			}

			if (compareVersions(tag, IC2.VERSION) <= 0)
			{
				IC2.log.debug(LogCategory.General, "IC2 is up to date (latest release: %s, installed: v%s).", tag, IC2.VERSION);
				return;
			}

			String url = extractJsonString(json, "html_url");
			latestTag = tag;
			releaseUrl = url != null ? url : "https://github.com/Max-Haswell/Industrial-Craft-2/releases";
			IC2.log.warn(LogCategory.General, "A new IndustrialCraft 2 version is available: %s (installed: v%s). Download: %s", latestTag, IC2.VERSION, releaseUrl);
		}
		catch (Exception e)
		{
			IC2.log.debug(LogCategory.General, "Update check failed: %s", e);
		}
		finally
		{
			if (connection != null)
			{
				connection.disconnect();
			}
		}
	}

	// Minimal "key": "value" extraction; the releases answer is flat enough
	// at the top level (tag_name / html_url of the release itself come
	// before any nested object that could repeat those keys).
	private static String extractJsonString(String json, String key)
	{
		int keyIndex = json.indexOf("\"" + key + "\"");
		if (keyIndex < 0)
		{
			return null;
		}

		int colon = json.indexOf(':', keyIndex);
		if (colon < 0)
		{
			return null;
		}

		int start = json.indexOf('"', colon);
		if (start < 0)
		{
			return null;
		}

		int end = json.indexOf('"', start + 1);
		if (end < 0)
		{
			return null;
		}

		return json.substring(start + 1, end);
	}

	// Compares dotted versions numerically, ignoring a leading "v" and any
	// non-numeric suffix per part (e.g. "2.2.908" vs "v2.2.910").
	private static int compareVersions(String versionA, String versionB)
	{
		String[] partsA = stripLeadingV(versionA).split("\\.");
		String[] partsB = stripLeadingV(versionB).split("\\.");
		int length = Math.max(partsA.length, partsB.length);
		for (int i = 0; i < length; i++)
		{
			int a = i < partsA.length ? parsePart(partsA[i]) : 0;
			int b = i < partsB.length ? parsePart(partsB[i]) : 0;
			if (a != b)
			{
				return a < b ? -1 : 1;
			}
		}

		return 0;
	}

	private static String stripLeadingV(String version)
	{
		return version.startsWith("v") || version.startsWith("V") ? version.substring(1) : version;
	}

	private static int parsePart(String part)
	{
		int value = 0;
		boolean any = false;
		for (int i = 0; i < part.length(); i++)
		{
			char c = part.charAt(i);
			if (c < '0' || c > '9')
			{
				break;
			}

			value = value * 10 + (c - '0');
			any = true;
		}

		return any ? value : 0;
	}

	private static void notifyPlayer(EntityPlayer player)
	{
		String tag = latestTag;
		if (tag == null)
		{
			return;
		}

		ChatComponentText message = new ChatComponentText(EnumChatFormatting.GOLD + "[IC2] " + EnumChatFormatting.YELLOW + "Доступна новая версия IndustrialCraft 2: " + EnumChatFormatting.GREEN + tag + EnumChatFormatting.YELLOW + " (у вас v" + IC2.VERSION + "). Скачать: ");
		ChatComponentText link = new ChatComponentText(releaseUrl);
		link.getChatStyle().setColor(EnumChatFormatting.AQUA).setUnderlined(Boolean.TRUE).setChatClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, releaseUrl));
		message.appendSibling(link);
		player.addChatMessage(message);
	}

	// Must stay public: FML generates its ASM event wrapper in the
	// cpw.mods.fml.common.eventhandler package, and a private class here
	// dies with IllegalAccessError on the first player login.
	public static final class LoginHandler
	{
		private static final LoginHandler INSTANCE = new LoginHandler();

		@SubscribeEvent
		public void onPlayerLogin(PlayerLoggedInEvent event)
		{
			notifyPlayer(event.player);
		}
	}
}
