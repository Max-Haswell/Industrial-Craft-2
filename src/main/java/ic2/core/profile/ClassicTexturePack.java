package ic2.core.profile;

import com.google.common.collect.Sets;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.IMetadataSerializer;
import net.minecraft.util.ResourceLocation;

/**
 * Resource pack backing the Classic texture profile (point 37 of the
 * 2.8.222 port): serves the genuine IC2 Classic textures shipped
 * under assets/ic2classic for the "ic2" domain. In 1.7.10 machines
 * use a single icon per block, so the classic front face stands in
 * for the whole block; armor layers and tool icons map directly.
 */
public class ClassicTexturePack implements IResourcePack {

    @Override
    public InputStream getInputStream(ResourceLocation location) throws IOException {
        InputStream stream = this.open(location);
        if (stream == null) {
            throw new IOException("classic texture not present: " + location);
        }
        return stream;
    }

    @Override
    public boolean resourceExists(ResourceLocation location) {
        try {
            InputStream stream = this.open(location);
            if (stream == null) {
                return false;
            }
            stream.close();
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private InputStream open(ResourceLocation location) {
        if (!"ic2".equals(location.getResourceDomain())) {
            return null;
        }
        String path = location.getResourcePath();
        if (path.startsWith("textures/")) {
            path = path.substring("textures/".length());
        }
        return ClassicTexturePack.class.getResourceAsStream("/assets/ic2classic/" + path);
    }

    @Override
    public Set<String> getResourceDomains() {
        return Sets.newHashSet("ic2");
    }

    // Raw signature on purpose: the mapped IResourcePack method in the
    // 1.7.10 workspace does not accept a generic <T> implementation.
    @Override
    @SuppressWarnings("unchecked")
    public IMetadataSection getPackMetadata(IMetadataSerializer serializer, String sectionName) throws IOException {
        return null;
    }

    @Override
    public BufferedImage getPackImage() throws IOException {
        return null;
    }

    @Override
    public String getPackName() {
        return "IC2 Classic Profile";
    }
}
