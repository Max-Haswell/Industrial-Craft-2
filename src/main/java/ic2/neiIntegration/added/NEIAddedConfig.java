package ic2.neiIntegration.added;

import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;

/**
 * NEI integration for this fork's added machines (stage 3 of the
 * improvement plan). NEI discovers this class by name (NEI*Config
 * implementing IConfigureNEI) and calls loadConfig() when NEI is
 * installed; without NEI the class is never loaded, so the mod jar
 * stays NEI-free at runtime. Upstream's own ic2.neiIntegration only
 * knows the 2.2.828 machines, so the coke kiln and the fluid
 * electrolyzer register their handlers here.
 */
public class NEIAddedConfig implements IConfigureNEI {

    @Override
    public void loadConfig() {
        CokeKilnRecipeHandler cokeKiln = new CokeKilnRecipeHandler();
        API.registerRecipeHandler(cokeKiln);
        API.registerUsageHandler(cokeKiln);

        FluidElectrolyzerRecipeHandler electrolyzer = new FluidElectrolyzerRecipeHandler();
        API.registerRecipeHandler(electrolyzer);
        API.registerUsageHandler(electrolyzer);
    }

    @Override
    public String getName() {
        return "IC2 Added Content";
    }

    @Override
    public String getVersion() {
        return "1.0";
    }
}
