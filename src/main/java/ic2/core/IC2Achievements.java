package ic2.core;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import java.util.HashMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.Achievement;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.AchievementPage;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;

/**
 * Achievement registry. Point 35 of the 2.8.222 port: registers the
 * full 2.8.222 set. The 828 registry left compressUranium and
 * acquireMatter unregistered (they were only referenced as parents)
 * and lacked buildIDrill, buildJetpack, fallWithJetpack,
 * replicateObject, explodeMachine and getZapped; all six are wired
 * here (replicateObject and explodeMachine use the closest triggers
 * available in this build: crafting the replicator, and an
 * ExplosionIC2 blast ignited by the player destroying a machine).
 */
public class IC2Achievements {

    public final HashMap<String, Achievement> achievementList = new HashMap<String, Achievement>();
    public final int achievementBaseX = -4;
    public final int achievementBaseY = -5;

    public IC2Achievements() {
        Achievement acquireResin = this.registerAchievement("acquireResin", 2, 0, Ic2Items.resin, (Achievement) null, false);
        this.registerAchievement("mineOre", 4, 0, Ic2Items.copperOre, acquireResin, false);
        Achievement acquireRefinedIron = this.registerAchievement("acquireRefinedIron", 0, 0,
                new ItemStack(Items.iron_ingot), (Achievement) null, false);
        this.registerAchievement("buildCable", 0, 2, Ic2Items.insulatedCopperCableItem, acquireRefinedIron, false);
        this.registerAchievement("buildGenerator", 6, 2, Ic2Items.generator, "buildCable", false);
        this.registerAchievement("buildMacerator", 6, 0, Ic2Items.macerator, "buildGenerator", false);
        this.registerAchievement("buildCoalDiamond", 8, 0, Ic2Items.industrialDiamond, "buildMacerator", false);
        this.registerAchievement("buildElecFurnace", 8, 2, Ic2Items.electroFurnace, "buildGenerator", false);
        this.registerAchievement("buildIndFurnace", 10, 2, Ic2Items.inductionFurnace, "buildElecFurnace", false);
        this.registerAchievement("buildCompressor", 4, 4, Ic2Items.compressor, "buildGenerator", false);
        this.registerAchievement("compressUranium", 2, 4, Ic2Items.uraniumBlock, "buildCompressor", false);
        this.registerAchievement("dieFromOwnNuke", 0, 4, Ic2Items.nuke, "compressUranium", true);
        this.registerAchievement("buildExtractor", 8, 4, Ic2Items.extractor, "buildGenerator", false);
        this.registerAchievement("buildBatBox", 6, 6, Ic2Items.batBox, "buildGenerator", false);
        this.registerAchievement("buildDrill", 8, 6, Ic2Items.miningDrill, "buildBatBox", false);
        this.registerAchievement("buildDDrill", 10, 6, Ic2Items.diamondDrill, "buildDrill", false);
        this.registerAchievement("buildIDrill", 12, 6, Ic2Items.iridiumDrill, "buildDDrill", false);
        this.registerAchievement("buildChainsaw", 4, 6, Ic2Items.chainsaw, "buildBatBox", false);
        this.registerAchievement("killCreeperChainsaw", 2, 6, Ic2Items.chainsaw, "buildChainsaw", true);
        this.registerAchievement("buildMFE", 6, 8, Ic2Items.mfeUnit, "buildBatBox", false);
        this.registerAchievement("buildMassFab", 8, 8, Ic2Items.massFabricator, "buildBatBox", false);
        this.registerAchievement("acquireMatter", 10, 8, Ic2Items.uuMatterCell, "buildMassFab", false);
        this.registerAchievement("buildQArmor", 12, 8, Ic2Items.quantumBodyarmor, "acquireMatter", false);
        this.registerAchievement("starveWithQHelmet", 14, 8, Ic2Items.filledTinCan, "buildQArmor", true);
        this.registerAchievement("buildMiningLaser", 4, 8, Ic2Items.miningLaser, "buildMFE", false);
        this.registerAchievement("killDragonMiningLaser", 2, 8, Ic2Items.miningLaser, "buildMiningLaser", true);
        this.registerAchievement("buildMFS", 6, 10, Ic2Items.mfsUnit, "buildMFE", false);
        this.registerAchievement("buildTeleporter", 4, 10, Ic2Items.teleporter, "buildMFS", false);
        this.registerAchievement("teleportFarAway", 2, 10, Ic2Items.teleporter, "buildTeleporter", true);
        this.registerAchievement("buildTerraformer", 8, 10, Ic2Items.terraformer, "buildMFS", false);
        this.registerAchievement("terraformEndCultivation", 10, 10, Ic2Items.cultivationTerraformerBlueprint, "buildTerraformer", true);
        this.registerAchievement("buildJetpack", 2, 2, Ic2Items.jetpack, "buildCable", false);
        this.registerAchievement("fallWithJetpack", 4, 2, Ic2Items.jetpack, "buildJetpack", true);
        this.registerAchievement("replicateObject", 12, 10, Ic2Items.replicator, "buildMassFab", true);
        this.registerAchievement("explodeMachine", 6, 4, Ic2Items.machine, "buildGenerator", true);
        this.registerAchievement("getZapped", -2, 2, Ic2Items.insulatedCopperCableItem, "buildCable", true);

        AchievementPage.registerAchievementPage(new AchievementPage("IndustrialCraft 2",
                this.achievementList.values().toArray(new Achievement[this.achievementList.size()])));
        MinecraftForge.EVENT_BUS.register(this);
        FMLCommonHandler.instance().bus().register(this);
    }

    public Achievement registerAchievement(String name, int x, int y, ItemStack icon, Achievement parent, boolean special) {
        Achievement achievement = new Achievement("ic2." + name, name,
                x + this.achievementBaseX, y + this.achievementBaseY, icon, parent);
        if (special) {
            achievement.setSpecial();
        }
        achievement.registerStat();
        this.achievementList.put(name, achievement);
        return achievement;
    }

    public Achievement registerAchievement(String name, int x, int y, ItemStack icon, String parent, boolean special) {
        return this.registerAchievement(name, x, y, icon, this.getAchievement(parent), special);
    }

    public void issueAchievement(EntityPlayer player, String name) {
        if (this.achievementList.containsKey(name)) {
            player.triggerAchievement(this.achievementList.get(name));
        }
    }

    public Achievement getAchievement(String name) {
        return this.achievementList.get(name);
    }

    private void issueIfEqual(EntityPlayer player, ItemStack crafted, ItemStack target, String name) {
        if (crafted != null && target != null && crafted.isItemEqual(target)) {
            this.issueAchievement(player, name);
        }
    }

    private void issueIfSameItem(EntityPlayer player, ItemStack crafted, ItemStack target, String name) {
        if (crafted != null && target != null && crafted.getItem() == target.getItem()) {
            this.issueAchievement(player, name);
        }
    }

    @SubscribeEvent
    public void onCrafting(PlayerEvent.ItemCraftedEvent event) {
        ItemStack crafted = event.crafting;
        EntityPlayer player = event.player;
        this.issueIfEqual(player, crafted, Ic2Items.generator, "buildGenerator");
        this.issueIfSameItem(player, crafted, Ic2Items.insulatedCopperCableItem, "buildCable");
        this.issueIfEqual(player, crafted, Ic2Items.macerator, "buildMacerator");
        this.issueIfEqual(player, crafted, Ic2Items.electroFurnace, "buildElecFurnace");
        this.issueIfEqual(player, crafted, Ic2Items.compressor, "buildCompressor");
        this.issueIfEqual(player, crafted, Ic2Items.batBox, "buildBatBox");
        this.issueIfEqual(player, crafted, Ic2Items.mfeUnit, "buildMFE");
        this.issueIfEqual(player, crafted, Ic2Items.teleporter, "buildTeleporter");
        this.issueIfEqual(player, crafted, Ic2Items.massFabricator, "buildMassFab");
        this.issueIfEqual(player, crafted, Ic2Items.extractor, "buildExtractor");
        this.issueIfEqual(player, crafted, Ic2Items.miningDrill, "buildDrill");
        this.issueIfEqual(player, crafted, Ic2Items.diamondDrill, "buildDDrill");
        this.issueIfEqual(player, crafted, Ic2Items.iridiumDrill, "buildIDrill");
        this.issueIfEqual(player, crafted, Ic2Items.chainsaw, "buildChainsaw");
        this.issueIfEqual(player, crafted, Ic2Items.miningLaser, "buildMiningLaser");
        this.issueIfEqual(player, crafted, Ic2Items.mfsUnit, "buildMFS");
        this.issueIfEqual(player, crafted, Ic2Items.terraformer, "buildTerraformer");
        this.issueIfEqual(player, crafted, Ic2Items.industrialDiamond, "buildCoalDiamond");
        this.issueIfEqual(player, crafted, Ic2Items.inductionFurnace, "buildIndFurnace");
        this.issueIfEqual(player, crafted, Ic2Items.uraniumBlock, "compressUranium");
        this.issueIfEqual(player, crafted, Ic2Items.replicator, "replicateObject");
        this.issueIfSameItem(player, crafted, Ic2Items.jetpack, "buildJetpack");
        this.issueIfSameItem(player, crafted, Ic2Items.electricJetpack, "buildJetpack");
        this.issueIfSameItem(player, crafted, Ic2Items.quantumBodyarmor, "buildQArmor");
        this.issueIfSameItem(player, crafted, Ic2Items.quantumBoots, "buildQArmor");
        this.issueIfSameItem(player, crafted, Ic2Items.quantumHelmet, "buildQArmor");
        this.issueIfSameItem(player, crafted, Ic2Items.quantumLeggings, "buildQArmor");
    }

    @SubscribeEvent
    public void onSmelting(PlayerEvent.ItemSmeltedEvent event) {
        if (event.player instanceof net.minecraftforge.common.util.FakePlayer) {
            return;
        }
        if (event.smelting != null && event.smelting.getItem() == Items.iron_ingot) {
            this.issueAchievement(event.player, "acquireRefinedIron");
        }
    }

    @SubscribeEvent
    public void onItemPickup(EntityItemPickupEvent event) {
        ItemStack stack = event.item.getEntityItem();
        if (stack == null) {
            return;
        }
        if (stack.isItemEqual(Ic2Items.copperOre) || stack.isItemEqual(Ic2Items.tinOre)
                || stack.isItemEqual(Ic2Items.uraniumOre)) {
            this.issueAchievement(event.entityPlayer, "mineOre");
        }
        if (stack.isItemEqual(Ic2Items.resin)) {
            this.issueAchievement(event.entityPlayer, "acquireResin");
        }
        if (stack.isItemEqual(Ic2Items.uuMatterCell)) {
            this.issueAchievement(event.entityPlayer, "acquireMatter");
        }
    }

    @SubscribeEvent
    public void onHurt(LivingHurtEvent event) {
        if (event.entityLiving instanceof EntityPlayer
                && event.source == IC2DamageSource.electricity) {
            this.issueAchievement((EntityPlayer) event.entityLiving, "getZapped");
        }
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (event.entityLiving instanceof EntityPlayer && event.source == DamageSource.fall) {
            EntityPlayer player = (EntityPlayer) event.entityLiving;
            ItemStack chest = player.getCurrentArmor(2);
            if (chest != null && (chest.getItem() == Ic2Items.jetpack.getItem()
                    || chest.getItem() == Ic2Items.electricJetpack.getItem())) {
                this.issueAchievement(player, "fallWithJetpack");
            }
        }
    }
}
