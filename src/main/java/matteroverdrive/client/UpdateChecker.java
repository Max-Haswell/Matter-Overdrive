package matteroverdrive.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.MatterOverdrive;
import matteroverdrive.Reference;
import matteroverdrive.handler.ConfigurationHandler;
import matteroverdrive.util.MOLog;
import net.minecraft.client.Minecraft;
import net.minecraft.event.ClickEvent;
import net.minecraft.event.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;

/** Checks GitHub's latest-release redirect off-thread and posts a clickable client notice. */
@SideOnly(Side.CLIENT)
public final class UpdateChecker {
    private static final UpdateChecker INSTANCE = new UpdateChecker();
    private static final String RELEASE_TAG_PATH = "/Max-Haswell/Matter-Overdrive-Megadrive/releases/tag/";

    private boolean checkStarted;
    private volatile String pendingVersion;

    private UpdateChecker() {
    }

    public static UpdateChecker instance() {
        return INSTANCE;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft minecraft = Minecraft.getMinecraft();
        if (!isInReadyWorld(minecraft)) {
            return;
        }

        // Wait until the player has actually joined a world. In singleplayer, also
        // wait for the integrated server loop to be running; remote-server clients
        // reach this point only after the login/world hand-off has completed.
        if (!checkStarted) {
            checkStarted = true;
            if (MatterOverdrive.configHandler.getBool(ConfigurationHandler.KEY_CHECK_FOR_UPDATES,
                    ConfigurationHandler.CATEGORY_CLIENT, true)) {
                startBackgroundCheck();
            }
        }

        String version = pendingVersion;
        if (version != null) {
            pendingVersion = null;
            showUpdateNotice(minecraft, version);
        }
    }

    private static boolean isInReadyWorld(Minecraft minecraft) {
        if (minecraft.thePlayer == null || minecraft.theWorld == null) {
            return false;
        }

        if (minecraft.isSingleplayer()) {
            MinecraftServer integratedServer = minecraft.getIntegratedServer();
            return integratedServer != null && integratedServer.isServerRunning();
        }
        return true;
    }

    private void startBackgroundCheck() {
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String latestVersion = getLatestReleaseVersion();
                    if (isNewerVersion(Reference.getVersion(), latestVersion)) {
                        pendingVersion = latestVersion;
                    }
                } catch (Exception exception) {
                    // Update checks are best-effort: offline play and GitHub outages must not affect startup.
                    MOLog.debug("Matter Overdrive update check did not complete: %s", exception.toString());
                }
            }
        }, "MatterOverdrive-UpdateChecker");
        thread.setDaemon(true);
        thread.start();
    }

    private static String getLatestReleaseVersion() throws IOException {
        HttpURLConnection connection = null;
        try {
            URL endpoint = new URL(Reference.UPDATE_CHECK_URL);
            connection = (HttpURLConnection) endpoint.openConnection();
            connection.setRequestMethod("HEAD");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            connection.setUseCaches(false);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("User-Agent", "Matter-Overdrive-Megadrive/" + Reference.getVersion());
            connection.setRequestProperty("Accept", "text/html");

            int status = connection.getResponseCode();
            if (!isRedirect(status)) {
                throw new IOException("GitHub latest-release endpoint returned HTTP " + status);
            }

            String location = connection.getHeaderField("Location");
            if (location == null || location.trim().isEmpty()) {
                throw new IOException("GitHub latest-release response did not include a redirect target");
            }

            URL latestRelease = new URL(endpoint, location);
            if (!"https".equalsIgnoreCase(latestRelease.getProtocol())
                    || !"github.com".equalsIgnoreCase(latestRelease.getHost())) {
                throw new IOException("GitHub latest-release response redirected to an unexpected host");
            }

            String path = latestRelease.getPath();
            if (!path.startsWith(RELEASE_TAG_PATH)) {
                throw new IOException("GitHub latest-release response did not point to a release tag");
            }

            String encodedTag = path.substring(RELEASE_TAG_PATH.length());
            if (encodedTag.isEmpty() || encodedTag.indexOf('/') >= 0) {
                throw new IOException("GitHub latest-release response contained an invalid release tag");
            }
            return URLDecoder.decode(encodedTag, "UTF-8");
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static boolean isRedirect(int status) {
        return status == HttpURLConnection.HTTP_MOVED_PERM
                || status == HttpURLConnection.HTTP_MOVED_TEMP
                || status == HttpURLConnection.HTTP_SEE_OTHER
                || status == 307
                || status == 308;
    }

    private static boolean isNewerVersion(String currentVersion, String latestVersion) {
        int[] current = parseVersion(currentVersion);
        int[] latest = parseVersion(latestVersion);
        if (current == null || latest == null) {
            return false;
        }

        for (int index = 0; index < Math.max(current.length, latest.length); index++) {
            int currentPart = index < current.length ? current[index] : 0;
            int latestPart = index < latest.length ? latest[index] : 0;
            if (latestPart != currentPart) {
                return latestPart > currentPart;
            }
        }
        return false;
    }

    private static int[] parseVersion(String version) {
        if (version == null) {
            return null;
        }

        String numericVersion = version.trim();
        if (numericVersion.startsWith("v") || numericVersion.startsWith("V")) {
            numericVersion = numericVersion.substring(1);
        }
        int suffix = numericVersion.indexOf('-');
        if (suffix >= 0) {
            numericVersion = numericVersion.substring(0, suffix);
        }
        suffix = numericVersion.indexOf('+');
        if (suffix >= 0) {
            numericVersion = numericVersion.substring(0, suffix);
        }

        String[] components = numericVersion.split("\\.", -1);
        if (components.length == 0) {
            return null;
        }

        int[] parsed = new int[components.length];
        try {
            for (int index = 0; index < components.length; index++) {
                if (components[index].isEmpty()) {
                    return null;
                }
                for (int character = 0; character < components[index].length(); character++) {
                    if (!Character.isDigit(components[index].charAt(character))) {
                        return null;
                    }
                }
                parsed[index] = Integer.parseInt(components[index]);
            }
        } catch (NumberFormatException ignored) {
            return null;
        }
        return parsed;
    }

    private static void showUpdateNotice(Minecraft minecraft, String latestVersion) {
        IChatComponent modNameLink = createReleaseLink(new ChatComponentText(Reference.MOD_DISPLAY_NAME));
        IChatComponent downloadUrlLink = createReleaseLink(new ChatComponentText(Reference.MOD_URL));
        IChatComponent message = new ChatComponentTranslation("alert.new_update", modNameLink,
                displayVersion(latestVersion), displayVersion(Reference.getVersion()));
        message.setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GOLD));
        message.appendSibling(new ChatComponentText(" "));
        message.appendSibling(new ChatComponentTranslation("info.mo.updater.download", downloadUrlLink));
        minecraft.thePlayer.addChatMessage(message);
    }

    private static IChatComponent createReleaseLink(IChatComponent text) {
        ChatStyle linkStyle = new ChatStyle();
        linkStyle.setColor(EnumChatFormatting.AQUA);
        linkStyle.setUnderlined(Boolean.TRUE);
        linkStyle.setChatClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, Reference.MOD_URL));
        linkStyle.setChatHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                new ChatComponentTranslation("info.mo.updater.hover")));
        text.setChatStyle(linkStyle);
        return text;
    }

    private static String displayVersion(String version) {
        if (version == null || version.isEmpty()) {
            return "v";
        }
        if (version.charAt(0) == 'v' || version.charAt(0) == 'V') {
            return "v" + version.substring(1);
        }
        return "v" + version;
    }
}
