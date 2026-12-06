package ic2.core.crop;

import ic2.api.crops.ICropTile;
import ic2.core.IC2;
import java.util.function.Supplier;
import net.minecraft.item.ItemStack;

/**
 * Data-driven crop card for the 2.8.222 crops ported in point 33,
 * mirroring upstream's GenericCropCard: name, discoverer, tier and
 * the five stats, attributes, sizes, growth duration and drops.
 * getGain is rolled once per dropped stack by the crop tile, so
 * special drops are mixed in with a 30% share.
 */
public class GenericCropAdded extends Ic2CropCard {

    private final String cropName;
    private final String discoverer;
    private final int tier;
    private final int[] stats;
    private final String[] attributes;
    private final int maxSize;
    private final int afterHarvest;
    private final int growth;
    private final Supplier<ItemStack> drop;
    private final Supplier<ItemStack>[] specialDrops;

    @SafeVarargs
    public GenericCropAdded(String name, String discoverer, int tier, int[] stats,
                            String[] attributes, int maxSize, int afterHarvest, int growth,
                            Supplier<ItemStack> drop, Supplier<ItemStack>... specialDrops) {
        this.cropName = name;
        this.discoverer = discoverer;
        this.tier = tier;
        this.stats = stats;
        this.attributes = attributes;
        this.maxSize = maxSize;
        this.afterHarvest = afterHarvest;
        this.growth = growth;
        this.drop = drop;
        this.specialDrops = specialDrops;
    }

    @Override
    public String name() {
        return this.cropName;
    }

    @Override
    public String discoveredBy() {
        return this.discoverer;
    }

    @Override
    public int tier() {
        return this.tier;
    }

    @Override
    public int stat(int i) {
        return i >= 0 && i < this.stats.length ? this.stats[i] : 0;
    }

    @Override
    public String[] attributes() {
        return this.attributes;
    }

    @Override
    public int maxSize() {
        return this.maxSize;
    }

    @Override
    public boolean canGrow(ICropTile crop) {
        return crop.getSize() < this.maxSize;
    }

    @Override
    public int weightInfluences(ICropTile crop, float humidity, float nutrients, float air) {
        return (int) (humidity * 0.7F + nutrients + air * 0.9F);
    }

    @Override
    public boolean canBeHarvested(ICropTile crop) {
        return crop.getSize() == this.maxSize;
    }

    @Override
    public int getOptimalHavestSize(ICropTile crop) {
        return this.maxSize;
    }

    @Override
    public ItemStack getGain(ICropTile crop) {
        if (this.specialDrops.length > 0 && IC2.random.nextInt(100) < 30) {
            return this.specialDrops[IC2.random.nextInt(this.specialDrops.length)].get();
        }
        return this.drop.get();
    }

    @Override
    public int growthDuration(ICropTile crop) {
        return this.growth;
    }

    @Override
    public byte getSizeAfterHarvest(ICropTile crop) {
        return (byte) this.afterHarvest;
    }
}
