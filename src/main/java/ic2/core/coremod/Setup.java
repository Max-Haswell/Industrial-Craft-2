package ic2.core.coremod;

import cpw.mods.fml.relauncher.IFMLCallHook;
import java.util.Map;

/**
 * Early FML hook. EJML is packaged as classes in the IC2 jar, so the
 * upstream Libraries.init extraction and classpath injection are no longer
 * needed. Keep the hook itself for compatibility with IC2core.
 *
 * The only library bundled in the upstream 2.2.828 jar is EJML. Do not
 * delete files left in mods/ic2 by older releases: they may belong to the
 * user or to another installation.
 */
public class Setup implements IFMLCallHook {
    @Override
    public void injectData(Map<String, Object> data) {
        // No external libraries to install.
    }

    @Override
    public Void call() {
        return null;
    }
}
