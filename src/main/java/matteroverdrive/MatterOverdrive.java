package matteroverdrive;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.Mod.Instance;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.*;
import cpw.mods.fml.common.eventhandler.EventBus;
import cpw.mods.fml.common.network.NetworkRegistry;
import matteroverdrive.commands.*;
import matteroverdrive.compat.MatterOverdriveCompat;
import matteroverdrive.core.CFG;
import matteroverdrive.dialog.DialogRegistry;
import matteroverdrive.entity.player.AndroidPlayer;
import matteroverdrive.handler.*;
import matteroverdrive.handler.quest.Quests;
import matteroverdrive.imc.MOIMCHandler;
import matteroverdrive.init.*;
import matteroverdrive.matter_network.MatterNetworkRegistry;
import matteroverdrive.network.PacketPipeline;
import matteroverdrive.proxy.CommonProxy;
import matteroverdrive.util.*;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;

import java.io.File;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Mod(modid = Reference.MOD_ID, name = Reference.MOD_NAME, version = Reference.VERSION, guiFactory = Reference.GUI_FACTORY_CLASS, dependencies = Reference.DEPENDENCIES)
public class MatterOverdrive {
    @SidedProxy(clientSide = Reference.CLIENT_PROXY_CLASS, serverSide = Reference.SERVER_PROXY_CLASS)
    public static CommonProxy proxy;

    /**
     * Dedicated bus for all Matter Overdrive custom events. Custom events are
     * no longer posted on MinecraftForge.EVENT_BUS: broken @SubscribeEvent
     * handlers in other mods (e.g. Mekanism CE's onBlacklistUpdate, which
     * casts every event it receives to its own BoxBlacklistEvent) could
     * otherwise crash the game. Mods listening to MO events must register
     * their handlers on this bus instead.
     */
    public static final EventBus EVENT_BUS = new EventBus();

    public static final ResourceLocation shaders_fix = new ResourceLocation(Reference.MOD_ID, "textures/shaders_workaround.png");

    public static final MatterOverdriveTab tabMatterOverdrive = new MatterOverdriveTab("tabMatterOverdrive");
    public static final MatterOverdriveTab tabMatterOverdrive_modules = new MatterOverdriveTab("tabMatterOverdrive_modules");
    public static final MatterOverdriveTab tabMatterOverdrive_upgrades = new MatterOverdriveTab("tabMatterOverdrive_upgrades");
    public static final MatterOverdriveTab tabMatterOverdrive_food = new MatterOverdriveTab("tabMatterOverdrive_food");
    public static final MatterOverdriveTab tabMatterOverdrive_ships = new MatterOverdriveTab("tabMatterOverdrive_ships");
    public static final MatterOverdriveTab tabMatterOverdrive_buildings = new MatterOverdriveTab("tabMatterOverdrive_buildings");
    public static final MatterOverdriveTab tabMatterOverdrive_decorative = new MatterOverdriveTab("tabMatterOverdrive_decorative");

    public static TickHandler tickHandler;
    public static PlayerEventHandler playerEventHandler;
    public static ConfigurationHandler configHandler;
    public static GuiHandler guiHandler;
    public static PacketPipeline packetPipeline;
    public static BucketHandler bucketHandler;
    @Instance(Reference.MOD_ID)
    public static MatterOverdrive instance;
    public static MatterOverdriveWorld moWorld;
    public static EntityHandler entityHandler;
    public static MatterRegistry matterRegistry;
    public static AndroidStatRegistry statRegistry;
    public static DialogRegistry dialogRegistry;
    public static MatterRegistrationHandler matterRegistrationHandler;
    public static WeaponFactory weaponFactory;
    public static AndroidPartsFactory androidPartsFactory;
    public static Quests quests;
    public static QuestFactory questFactory;
    public static DialogFactory dialogFactory;
    public static BlockHandler blockHandler;
    public static final ExecutorService threadPool = Executors.newFixedThreadPool(2);

    private static File configDirectory;

    /**
     * Mekanism CE registers an onBlacklistUpdate(BoxBlacklistEvent) handler on
     * MinecraftForge.EVENT_BUS whose generated wrapper casts EVERY event it
     * receives to BoxBlacklistEvent. With Mekanism CE present, the first post
     * of any event whose listener list is created afterwards (our old
     * TextureStitchEvent load, MO registration events, even Forge's own
     * OreRegisterEvent from OreDictionary.registerOre) crashes the game with
     * a ClassCastException. Remove that single broken listener from all Forge
     * listener lists so the game can start. Called at preInit, init and
     * postInit to cover whichever phase Mekanism registers in; a no-op when
     * Mekanism CE is absent, and any failure is only logged.
     */
    private static void removeBrokenMekanismBlacklistListener() {
        try {
            Class<?> listenerListClass = null;
            try {
                listenerListClass = Class.forName("cpw.mods.fml.common.eventhandler.ListenerList");
            } catch (Throwable ignored) {
            }
            if (listenerListClass == null) {
                for (Field field : EventBus.class.getDeclaredFields()) {
                    if (field.getType().getSimpleName().equals("ListenerList")) {
                        listenerListClass = field.getType();
                        break;
                    }
                }
            }
            if (listenerListClass == null) {
                return;
            }
            Map<?, ?> lists = null;
            for (Field field : listenerListClass.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) && Map.class.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    Object value = field.get(null);
                    if (value instanceof Map && !((Map<?, ?>) value).isEmpty()) {
                        lists = (Map<?, ?>) value;
                        break;
                    }
                }
            }
            if (lists == null) {
                return;
            }
            int removed = 0;
            List<Object> allLists = new ArrayList<Object>(lists.values());
            for (Object list : allLists) {
                removed += stripBrokenMekanismListener(list);
            }
            if (removed > 0) {
                MOLog.warn("Removed %d broken Mekanism CE blacklist listener(s) from the Forge event bus (they crashed the game with ClassCastException on unrelated events)", removed);
            }
        } catch (Throwable throwable) {
            MOLog.debug("Mekanism blacklist listener cleanup skipped: %s", throwable);
        }
    }

    private static int stripBrokenMekanismListener(Object listenerList) {
        int removed = 0;
        for (Field field : listenerList.getClass().getDeclaredFields()) {
            try {
                field.setAccessible(true);
                Class<?> type = field.getType();
                if (type.isArray() && type.getComponentType().getSimpleName().equals("IEventListener")) {
                    Object array = field.get(listenerList);
                    if (array == null) {
                        continue;
                    }
                    int length = Array.getLength(array);
                    List<Object> kept = new ArrayList<Object>(length);
                    boolean changed = false;
                    for (int i = 0; i < length; i++) {
                        Object listener = Array.get(array, i);
                        if (isBrokenMekanismListener(listener)) {
                            removed++;
                            changed = true;
                        } else {
                            kept.add(listener);
                        }
                    }
                    if (changed) {
                        Object newArray = Array.newInstance(type.getComponentType(), kept.size());
                        for (int i = 0; i < kept.size(); i++) {
                            Array.set(newArray, i, kept.get(i));
                        }
                        field.set(listenerList, newArray);
                    }
                } else if (List.class.isAssignableFrom(type)) {
                    Object value = field.get(listenerList);
                    if (value instanceof List) {
                        Iterator<?> iterator = ((List<?>) value).iterator();
                        while (iterator.hasNext()) {
                            if (isBrokenMekanismListener(iterator.next())) {
                                iterator.remove();
                                removed++;
                            }
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return removed;
    }

    private static boolean isBrokenMekanismListener(Object listener) {
        if (listener == null || !listener.getClass().getSimpleName().contains("ASMEventHandler")) {
            return false;
        }
        boolean isBlacklistUpdate = false;
        boolean isMekanism = false;
        for (Field field : listener.getClass().getDeclaredFields()) {
            try {
                field.setAccessible(true);
                Object value = field.get(listener);
                if (value instanceof Method) {
                    Method method = (Method) value;
                    if (method.getName().equals("onBlacklistUpdate")) {
                        isBlacklistUpdate = true;
                        if (method.getDeclaringClass().getName().toLowerCase().contains("mekanism")) {
                            isMekanism = true;
                        }
                    }
                } else if (value != null && value.getClass().getName().toLowerCase().contains("mekanism")) {
                    isMekanism = true;
                }
            } catch (Throwable ignored) {
            }
        }
        return isBlacklistUpdate && isMekanism;
    }

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        //checkJavaVersion();
        configDirectory = event.getModConfigurationDirectory();
        matterRegistry = new MatterRegistry();
        statRegistry = new AndroidStatRegistry();
        dialogRegistry = new DialogRegistry();
        guiHandler = new GuiHandler();
        packetPipeline = new PacketPipeline();
        entityHandler = new EntityHandler();
        configHandler = new ConfigurationHandler(new File(event.getModConfigurationDirectory().getAbsolutePath() + File.separator + "MatterMegadrive" + File.separator + Reference.MOD_NAME + ".cfg"));
        playerEventHandler = new PlayerEventHandler();
        bucketHandler = new BucketHandler();
        matterRegistrationHandler = new MatterRegistrationHandler(event.getModConfigurationDirectory().getAbsolutePath() + File.separator + "MatterMegadrive" + File.separator + "Registry" + ".matter");
        weaponFactory = new WeaponFactory();
        androidPartsFactory = new AndroidPartsFactory();
        quests = new Quests();
        questFactory = new QuestFactory();
        dialogFactory = new DialogFactory(dialogRegistry);
        blockHandler = new BlockHandler();

        FMLCommonHandler.instance().bus().register(configHandler);
        tickHandler = new TickHandler(configHandler, playerEventHandler);
        FMLCommonHandler.instance().bus().register(tickHandler);
        FMLCommonHandler.instance().bus().register(playerEventHandler);
        MinecraftForge.EVENT_BUS.register(playerEventHandler);
        EVENT_BUS.register(playerEventHandler);
        MinecraftForge.EVENT_BUS.register(bucketHandler);
        MinecraftForge.EVENT_BUS.register(blockHandler);
        MatterOverdriveFluids.init(event);
        MatterOverdriveBlocks.init(event);
        MatterOverdriveItems.init(event);
        moWorld = new MatterOverdriveWorld(configHandler);
        MatterOverdriveEntities.init(event, configHandler);
        MatterOverdriveEnchantments.init(event, configHandler);
        moWorld.register();
        MatterNetworkRegistry.register();
        packetPipeline.registerPackets();
        MatterOverdriveBioticStats.init(event);
        matterRegistry.preInit(event, configHandler);
        UpdateTabs();
        
        proxy.registerCompatModules();
        MatterOverdriveCompat.preInit(event);
        removeBrokenMekanismBlacklistListener();
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        removeBrokenMekanismBlacklistListener();
        guiHandler.register(event.getSide());
        NetworkRegistry.INSTANCE.registerGuiHandler(this, guiHandler);
        MinecraftForge.EVENT_BUS.register(entityHandler);
        EVENT_BUS.register(entityHandler);
        proxy.init(event);
        configHandler.init();
        MatterOverdriveCompat.init(event);

        // Load client-side kotmatross tweaks from Forge's resolved configuration directory
        File modConfigDir = new File(configDirectory != null ? configDirectory : new File("config"), "MatterMegadrive");
        CFG.loadConfig(new File(new File(modConfigDir, "kotmatrossConfig"), "Misc.cfg"));
        
        MatterOverdriveBlocks.register(event);
        MatterOverdriveItems.register(event);
        MatterOverdriveFluids.register(event);
        
        proxy.registerItemRenderers();
        
        MatterOverdriveBioticStats.register(event);
        MatterOverdriveBioticStats.registerAll(configHandler, MatterOverdrive.statRegistry);
        MatterOverdriveQuests.init(event);
        MatterOverdriveQuests.register(event, quests);
        MatterOverdriveDialogs.init(event, configHandler, dialogRegistry);

        MatterOverdriveRecipes.registerBlockRecipes(event);
        MatterOverdriveRecipes.registerItemRecipes(event);
        MatterOverdriveRecipes.registerInscriberRecipes(event);

        weaponFactory.initModules();
        weaponFactory.initWeapons();
        androidPartsFactory.initParts();

        AndroidPlayer.loadConfigs(configHandler);
    }

    @EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        removeBrokenMekanismBlacklistListener();
        proxy.postInit(event);
        MatterOverdriveCompat.postInit(event);
        MatterOverdriveEntities.register(event);
        MatterOverdriveItems.addToDungeons();
        MatterOverdriveItems.addToMODungeons();

        MatterOverdriveMatter.init(configHandler);
        MatterOverdriveMatter.registerBlacklistFromConfig(configHandler);
        MatterOverdriveMatter.registerFromConfig(configHandler);
        if (configHandler.getBool(ConfigurationHandler.KEY_REGISTER_BASIC_MATTER, ConfigurationHandler.CATEGORY_MATTER, true)) {
            MatterOverdriveMatter.registerBasic(configHandler);
        }

        configHandler.postInit();
    }


    @EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new AndroidCommands());
        event.registerServerCommand(new MatterRegistryCommands());
        event.registerServerCommand(new QuestCommands());
        event.registerServerCommand(new SaveWorldToImage());
        event.registerServerCommand(new WorldGenCommands());
    }

    @EventHandler
    public void serverStart(FMLServerStartedEvent event) {
        matterRegistrationHandler.serverStart(event);
        tickHandler.onServerStart(event);
    }

    @EventHandler
    public void imcCallback(FMLInterModComms.IMCEvent event) {
        MOIMCHandler.imcCallback(event);
    }

    private void UpdateTabs() {
        tabMatterOverdrive.item = MatterOverdriveItems.matter_scanner;
        tabMatterOverdrive_modules.item = MatterOverdriveItems.weapon_module_color;
        tabMatterOverdrive_upgrades.item = MatterOverdriveItems.item_upgrade;
        tabMatterOverdrive_food.item = MatterOverdriveItems.earl_gray_tea;
        tabMatterOverdrive_ships.item = MatterOverdriveItems.colonizerShip;
        tabMatterOverdrive_buildings.item = MatterOverdriveItems.buildingBase;
        tabMatterOverdrive_decorative.item = new ItemBlock(MatterOverdriveBlocks.decorative_stripes);
    }

    private void checkJavaVersion() {
        String versionString = System.getProperty("java.version");
        int pos = versionString.indexOf('.');
        pos = versionString.indexOf('.', pos + 1);
        double version = Double.parseDouble(versionString.substring(0, pos));
        if (version < 1.8) {
            MOLog.warn("Matter Megadrive only supports Java 8 and above. Please update your Java version. You are currently using: " + version);
        }
    }
}
