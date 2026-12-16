package matteroverdrive.init;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import matteroverdrive.api.android.IAndroidStatRegistry;
import matteroverdrive.data.biostats.*;
import matteroverdrive.handler.ConfigurationHandler;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

public class MatterOverdriveBioticStats {
    public static BioticStatTeleport teleport;
    public static BiostatNanobots nanobots;
    public static BioticStatNanoArmor nanoArmor;
    public static BioticStatFlotation flotation;
    public static BioticStatSpeed speed;
    public static BioticStatHighJump highJump;
    public static BioticStatEqualizer equalizer;
    public static BioticStatShield shield;
    public static BioticStatAttack attack;
    public static BioticStatCloak cloak;
    public static BioticStatNightVision nightvision;
    public static BioticStatMinimap minimap;
    public static BioticStatFlashCooling flashCooling;
    public static BioticStatShockwave shockwave;
    public static BioticStatAutoShield autoShield;
    public static BioticStatStepAssist stepAssist;
    public static BioticStatWirelessCharger wirelessCharger;
    public static BioticStatInertialDampers inertialDampers;
    public static BioticStatItemMagnet itemMagnet;
    public static BioticStatAirDash airDash;
    public static BioticStatZeroCalories zeroCalories;
    public static BioticStatOxygen oxygen;

    public static void init(FMLPreInitializationEvent event) {
        teleport = new BioticStatTeleport("teleport", 48);
        nanobots = new BiostatNanobots("nanobots", 26);
        nanoArmor = new BioticStatNanoArmor("nano_armor", 30);
        flotation = new BioticStatFlotation("floatation", 14);
        speed = new BioticStatSpeed("speed", 18);
        highJump = new BioticStatHighJump("high_jump", 36);
        highJump.addReqiredItm(new ItemStack(Blocks.piston));
        equalizer = new BioticStatEqualizer("equalizer", 24);
        equalizer.addReqiredItm(new ItemStack(MatterOverdriveItems.spacetime_equalizer));
        shield = new BioticStatShield("shield", 36);
        attack = new BioticStatAttack("attack", 30);
        cloak = new BioticStatCloak("cloak", 36);
        nightvision = new BioticStatNightVision("nightvision", 28);
        minimap = new BioticStatMinimap("minimap", 18);
        flashCooling = new BioticStatFlashCooling("flash_cooling", 28);
        shockwave = new BioticStatShockwave("shockwave", 32);
        autoShield = new BioticStatAutoShield("auto_shield", 26);
        stepAssist = new BioticStatStepAssist("step_assist", 24);
        wirelessCharger = new BioticStatWirelessCharger("wireless_charger", 32);
        inertialDampers = new BioticStatInertialDampers("inertial_dampers", 18);
        itemMagnet = new BioticStatItemMagnet("item_magnet", 24);
        airDash = new BioticStatAirDash("air_dash", 28);
        zeroCalories = new BioticStatZeroCalories("zero_calories", 18);
        oxygen = new BioticStatOxygen("oxygen", 12);
    }

    public static void register(FMLInitializationEvent event) {
        teleport.addReqiredItm(new ItemStack(MatterOverdriveItems.h_compensator));
        teleport.addToEnabledBlacklist(shield);

        nanobots.addReqiredItm(new ItemStack(MatterOverdriveItems.me_conversion_matrix));
        nanoArmor.setRoot(nanobots, 1);
        nanoArmor.addCompetitor(attack);
        nanoArmor.addReqiredItm(new ItemStack(MatterOverdriveItems.androidParts, 1, 0));
        nanoArmor.addReqiredItm(new ItemStack(MatterOverdriveItems.androidParts, 2, 1));
        nanoArmor.addReqiredItm(new ItemStack(MatterOverdriveItems.androidParts, 1, 3));
        nanoArmor.addReqiredItm(new ItemStack(MatterOverdriveItems.androidParts, 2, 2));

        flotation.addReqiredItm(new ItemStack(Items.ghast_tear, 2));
        nightvision.addReqiredItm(new ItemStack(Items.spider_eye, 2));
        speed.addReqiredItm(new ItemStack(MatterOverdriveItems.item_upgrade, 2, 1));

        highJump.setRoot(speed, 1);
        highJump.addToEnabledBlacklist(shield);
        highJump.addReqiredItm(new ItemStack(MatterOverdriveItems.item_upgrade, 1, 4));
        equalizer.setRoot(highJump, 1);

        shield.setRoot(nanoArmor, 1);
        shield.addReqiredItm(new ItemStack(MatterOverdriveItems.forceFieldEmitter, 1));
        attack.addCompetitor(nanoArmor);
        attack.setRoot(nanobots, 1);
        attack.addReqiredItm(new ItemStack(MatterOverdriveItems.energyPack, 16));

        cloak.setRoot(shield, 1);
        cloak.addReqiredItm(new ItemStack(MatterOverdriveItems.forceFieldEmitter, 4));
        minimap.addReqiredItm(new ItemStack(Items.compass));
        flashCooling.setRoot(attack, 1);
        flashCooling.addReqiredItm(new ItemStack(Items.water_bucket));
        shockwave.setRoot(flashCooling, 1);
        shockwave.addReqiredItm(new ItemStack(MatterOverdriveItems.item_upgrade, 1, 5));

        autoShield.setRoot(shield, 1);
        autoShield.addReqiredItm(new ItemStack(MatterOverdriveItems.forceFieldEmitter, 4));
        stepAssist.addReqiredItm(new ItemStack(MatterOverdriveItems.androidParts, 2, 2));
        stepAssist.addReqiredItm(new ItemStack(MatterOverdriveItems.tritaniumSpine));
        wirelessCharger.addReqiredItm(new ItemStack(MatterOverdriveItems.item_upgrade, 1, 2));
        inertialDampers.setRoot(highJump, 1);
        inertialDampers.addReqiredItm(new ItemStack(Items.slime_ball, 2));
        itemMagnet.addReqiredItm(new ItemStack(MatterOverdriveItems.s_magnet));
        airDash.setRoot(highJump, 1);
        airDash.addReqiredItm(new ItemStack(MatterOverdriveItems.androidParts, 2, 2));
        zeroCalories.addReqiredItm(new ItemStack(MatterOverdriveItems.emergency_ration, 64));
        oxygen.setRoot(zeroCalories, 1);
        oxygen.addReqiredItm(new ItemStack(MatterOverdriveItems.artifact));
    }

    public static void registerAll(ConfigurationHandler configurationHandler, IAndroidStatRegistry androidStatRegistry) {
        androidStatRegistry.registerStat(teleport);
        androidStatRegistry.registerStat(nanobots);
        androidStatRegistry.registerStat(nanoArmor);
        androidStatRegistry.registerStat(flotation);
        androidStatRegistry.registerStat(speed);
        androidStatRegistry.registerStat(highJump);
        androidStatRegistry.registerStat(equalizer);
        androidStatRegistry.registerStat(shield);
        androidStatRegistry.registerStat(attack);
        androidStatRegistry.registerStat(cloak);
        androidStatRegistry.registerStat(nightvision);
        androidStatRegistry.registerStat(minimap);
        androidStatRegistry.registerStat(flashCooling);
        androidStatRegistry.registerStat(shockwave);
        androidStatRegistry.registerStat(autoShield);
        androidStatRegistry.registerStat(stepAssist);
        androidStatRegistry.registerStat(wirelessCharger);
        androidStatRegistry.registerStat(inertialDampers);
        androidStatRegistry.registerStat(itemMagnet);
        androidStatRegistry.registerStat(airDash);
        androidStatRegistry.registerStat(zeroCalories);
        androidStatRegistry.registerStat(oxygen);

        configurationHandler.subscribe(teleport);
        configurationHandler.subscribe(shield);
        configurationHandler.subscribe(nanobots);
        configurationHandler.subscribe(cloak);
        configurationHandler.subscribe(highJump);
        configurationHandler.subscribe(nightvision);
    }
}
