package matteroverdrive.client.render;

import matteroverdrive.MatterOverdrive;
import matteroverdrive.Reference;
import matteroverdrive.client.data.Color;
import matteroverdrive.util.MOLog;
import matteroverdrive.util.RenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HoloIcons {
    private static final int PADDING = 2;

    Map<String, HoloIcon> iconMap;
    public int sheetSize = 256;
    public ResourceLocation sheet = new ResourceLocation(Reference.MOD_ID, "textures/gui/holo_icons.png");

    private final Map<String, AtlasIcon> atlasIcons = new HashMap<>();
    private final AbstractTexture sheetTexture = new AbstractTexture() {
        @Override
        public void loadTexture(IResourceManager resourceManager) {
            // Sheet contents are uploaded manually in buildSheet().
        }
    };
    private boolean sheetRegistered = false;
    private boolean sheetBuilt = false;

    public HoloIcons() {
        iconMap = new HashMap<>();
        // NOTE: previously this loaded a custom TextureMap via
        // TextureEngine.loadTextureMap(). That posts TextureStitchEvent.Pre/Post
        // on the Forge event bus, and because it happened here - during mod init -
        // any loaded mod with a (broken) TextureStitchEvent handler could crash
        // the client (Mekanism CE casts the event to its own BoxBlacklistEvent).
        // The icon sheet is therefore packed manually into a plain GL texture
        // (see buildSheet()) and no stitch events are posted by this class.
    }

    public void registerIcons() {
        reg("holo_home", 14);
        reg("holo_dotted_circle", 20);
        reg("holo_factory", 14);
        reg("person", 18);
        reg("android_slot_arms", 16);
        reg("android_slot_chest", 16);
        reg("android_slot_head", 16);
        reg("android_slot_legs", 16);
        reg("android_slot_other", 16);
        reg("barrel", 16);
        reg("battery", 16);
        reg("color", 16);
        reg("factory", 16);
        reg("module", 16);
        reg("sights", 16);
        reg("shielding", 16);
        reg("scanner", 16);
        reg("upgrade", 16);
        reg("decompose", 16);
        reg("pattern_storage", 16);
        reg("home_icon", 14);
        reg("page_icon_home", 14);
        reg("page_icon_tasks", 15);
        reg("page_icon_upgrades", 12);
        reg("page_icon_config", 16);
        reg("page_icon_search", 16);
        reg("page_icon_info", 16);
        reg("page_icon_galaxy", 11);
        reg("page_icon_quadrant", 9);
        reg("page_icon_star", 12);
        reg("page_icon_planet", 16);
        reg("energy", 16);
        reg("arrow_right", 19);
        reg("travel_icon", 18);
        reg("icon_search", 16);
        reg("icon_size", 16);
        reg("icon_shuttle", 16);
        reg("icon_size", 16);
        reg("icon_stats", 16);
        reg("icon_scount_planet", 32);
        reg("icon_attack", 16);
        reg("up_arrow", 7);
        reg("crosshair", 3);
        reg("up_arrow_large", 18);
        reg("android_feature_icon_bg", 22);
        reg("android_feature_icon_bg_active", 22);
        reg("health", 18);
        reg("black_circle", 18);
        reg("connections", 16);
        reg("ammo", 18);
        reg("temperature", 18);
        reg("flash_drive", 16);
        reg("trade", 16);
        reg("mini_quit", 16);
        reg("mini_back", 16);
        reg("tick", 16);
        reg("list", 16);
        reg("grid", 16);
        reg("sort_random", 16);
        reg("minimap_target", 21);
        reg("question_mark", 20);
        reg("android_feature_icon_bg_black", 22);
        reg("smile", 16);

        MatterOverdrive.statRegistry.registerIcons(this);
        buildSheet();
    }

    private void reg(String iconName, int originalSize) {
        registerIcon(iconName, originalSize);
    }

    public HoloIcon registerIcon(String iconName, int originalSize) {
        AtlasIcon atlasIcon = atlasIcons.get(iconName);
        if (atlasIcon == null) {
            atlasIcon = new AtlasIcon(iconName, originalSize);
            atlasIcons.put(iconName, atlasIcon);
            sheetBuilt = false;
        }
        HoloIcon holoIcon = new HoloIcon(atlasIcon, originalSize, originalSize);
        iconMap.put(iconName, holoIcon);
        return holoIcon;
    }

    public HoloIcon getIcon(String icon) {
        return iconMap.get(icon);
    }

    public void bindSheet() {
        if (!sheetBuilt) {
            buildSheet();
        }
        Minecraft.getMinecraft().renderEngine.bindTexture(sheet);
    }

    /**
     * Packs all registered icon PNGs into a single sheet texture and uploads it
     * to GL. Unlike the previous TextureMap-based approach this posts no
     * TextureStitchEvent on the Forge event bus, so broken event handlers in
     * other mods cannot break (or crash) our initialization.
     */
    public void buildSheet() {
        try {
            final Map<AtlasIcon, BufferedImage> images = new HashMap<>();
            for (AtlasIcon icon : atlasIcons.values()) {
                images.put(icon, cropFrame(loadIconImage(icon), icon.requestedSize));
            }
            List<AtlasIcon> ordered = new ArrayList<>(images.keySet());
            ordered.sort(new Comparator<AtlasIcon>() {
                @Override
                public int compare(AtlasIcon a, AtlasIcon b) {
                    return Integer.compare(images.get(b).getHeight(), images.get(a).getHeight());
                }
            });

            BufferedImage sheetImage = new BufferedImage(sheetSize, sheetSize, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = sheetImage.createGraphics();
            try {
                int x = 0;
                int y = 0;
                int rowHeight = 0;
                for (AtlasIcon icon : ordered) {
                    BufferedImage image = images.get(icon);
                    int w = image.getWidth();
                    int h = image.getHeight();
                    if (x + w > sheetSize) {
                        x = 0;
                        y += rowHeight + PADDING;
                        rowHeight = 0;
                    }
                    if (y + h > sheetSize) {
                        MOLog.warn("Holo icon sheet overflow at icon %s, icon will be clipped", icon.name);
                    }
                    graphics.drawImage(image, x, y, null);
                    icon.setUVs(x, y, w, h, sheetSize, sheetSize);
                    x += w + PADDING;
                    rowHeight = Math.max(rowHeight, h);
                }
            } finally {
                graphics.dispose();
            }

            if (!sheetRegistered) {
                Minecraft.getMinecraft().renderEngine.loadTexture(sheet, sheetTexture);
                sheetRegistered = true;
            }
            TextureUtil.uploadTextureImageAllocate(sheetTexture.getGlTextureId(), sheetImage, false, false);
            sheetBuilt = true;
        } catch (Exception e) {
            sheetBuilt = false;
            MOLog.error("Failed to build holo icon sheet", e);
        }
    }

    private BufferedImage loadIconImage(AtlasIcon icon) {
        ResourceLocation location = new ResourceLocation(Reference.MOD_ID, "textures/gui/items/" + icon.name + ".png");
        try {
            IResource resource = Minecraft.getMinecraft().getResourceManager().getResource(location);
            try (InputStream stream = resource.getInputStream()) {
                BufferedImage image = ImageIO.read(stream);
                if (image != null) {
                    return image;
                }
            }
        } catch (Exception e) {
            MOLog.warn("Failed to load holo icon %s, using transparent placeholder", icon.name);
        }
        return new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
    }

    /**
     * Animated vanilla sprites are stored as vertical/horizontal strips of
     * equally sized frames. The previous TextureMap approach animated them;
     * here we use the first frame so the icon is not squished into its quad.
     */
    private BufferedImage cropFrame(BufferedImage image, int size) {
        int w = image.getWidth();
        int h = image.getHeight();
        if (w == size && h > size && h % size == 0) {
            return image.getSubimage(0, 0, size, size);
        }
        if (h == size && w > size && w % size == 0) {
            return image.getSubimage(0, 0, size, size);
        }
        return image;
    }

    public void renderIcon(String name, double x, double y) {
        HoloIcon icon = getIcon(name);
        renderIcon(icon, x, y, icon.getOriginalWidth(), icon.getOriginalHeight());
    }

    public void renderIcon(String name, double x, double y, int width, int height) {
        renderIcon(getIcon(name), x, y, width, height);
    }

    public void renderIcon(HoloIcon icon, double x, double y) {
        renderIcon(icon, x, y, icon.getOriginalWidth(), icon.getOriginalHeight());
    }

    public void renderIcon(HoloIcon icon, double x, double y, int width, int height) {
        if (icon != null) {
            bindSheet();
            RenderUtils.renderIcon(x, y, 0, icon.getIcon(), width, height);
        }
    }

    public static void tessalateParticleIcon(IIcon icon, double x, double y, double z, float size, Color color) {
        RenderUtils.tessalateParticle(Minecraft.getMinecraft().renderViewEntity, icon, size, Vec3.createVectorHelper(x, y, z), color);
    }

    public static void tessalateStaticIcon(IIcon icon, double x, double y, double z, float size, Color color) {
        tessalateStaticIcon(icon, x, y, z, size, color, 1);
    }

    public static void tessalateStaticIcon(IIcon icon, double x, double y, double z, float size, Color color, float multiply) {
        float halfSize = size / 2;
        float uMin = icon.getMinU();
        float uMax = icon.getMaxU();
        float vMin = icon.getMinV();
        float vMax = icon.getMaxV();

        Tessellator.instance.setColorRGBA_F(color.getFloatR() * multiply, color.getFloatG() * multiply, color.getFloatB() * multiply, color.getFloatA());
        Tessellator.instance.addVertexWithUV(x - halfSize, y - halfSize, z, uMax, vMax);
        Tessellator.instance.addVertexWithUV(x + halfSize, y - halfSize, z, uMin, vMax);
        Tessellator.instance.addVertexWithUV(x + halfSize, y + halfSize, z, uMin, vMin);
        Tessellator.instance.addVertexWithUV(x - halfSize, y + halfSize, z, uMax, vMin);
    }

    /**
     * Mutable {@link IIcon} backed by the manually packed sheet. UVs use the
     * same convention as vanilla TextureAtlasSprite (no vertical flip on
     * upload via TextureUtil.uploadTextureImageAllocate), so all existing
     * renderers keep working unchanged.
     */
    private static class AtlasIcon implements IIcon {
        final String name;
        final int requestedSize;
        private int width = 1;
        private int height = 1;
        private float minU;
        private float maxU;
        private float minV;
        private float maxV;

        AtlasIcon(String name, int requestedSize) {
            this.name = name;
            this.requestedSize = requestedSize;
        }

        void setUVs(int x, int y, int w, int h, int sheetWidth, int sheetHeight) {
            this.width = w;
            this.height = h;
            this.minU = (float) x / (float) sheetWidth;
            this.maxU = (float) (x + w) / (float) sheetWidth;
            this.minV = (float) y / (float) sheetHeight;
            this.maxV = (float) (y + h) / (float) sheetHeight;
        }

        @Override
        public int getIconWidth() {
            return width;
        }

        @Override
        public int getIconHeight() {
            return height;
        }

        @Override
        public String getIconName() {
            return name;
        }

        @Override
        public float getMinU() {
            return minU;
        }

        @Override
        public float getMaxU() {
            return maxU;
        }

        @Override
        public float getInterpolatedU(double p_94214_1_) {
            float f = maxU - minU;
            return minU + f * (float) p_94214_1_ / 16.0F;
        }

        @Override
        public float getMinV() {
            return minV;
        }

        @Override
        public float getMaxV() {
            return maxV;
        }

        @Override
        public float getInterpolatedV(double p_94216_1_) {
            float f = maxV - minV;
            return minV + f * (float) p_94216_1_ / 16.0F;
        }
    }
}
