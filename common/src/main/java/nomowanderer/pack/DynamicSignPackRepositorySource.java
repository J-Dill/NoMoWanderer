package nomowanderer.pack;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackMetadataResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * {@link RepositorySource} providing {@link DynamicSignPackResources} as an always-enabled
 * built-in pack positioned at {@link Pack.Position#BOTTOM} so user resource packs and datapacks
 * can override any generated asset or data file.
 */
public class DynamicSignPackRepositorySource implements RepositorySource {

    public static final String PACK_ID = "nomowanderer_dynamic_signs";

    private final PackType packType;

    public DynamicSignPackRepositorySource(PackType packType) {
        this.packType = packType;
    }

    @Override
    public void loadPacks(Consumer<Pack> consumer) {
        PackLocationInfo locationInfo = new PackLocationInfo(
                PACK_ID,
                Component.literal("NoMoWanderer Dynamic Signs"),
                PackSource.BUILT_IN,
                Optional.empty()
        );
        PackSelectionConfig selectionConfig = new PackSelectionConfig(true, Pack.Position.BOTTOM, false);

        Pack.ResourcesSupplier supplier = new Pack.ResourcesSupplier() {
            @Override
            public PackMetadataResources openMetadata(PackLocationInfo location) {
                return new DynamicSignPackResources(location, packType);
            }

            @Override
            public Stream<PackResources> openResources(PackLocationInfo location, Pack.Metadata metadata) {
                return Stream.of(new DynamicSignPackResources(location, packType));
            }
        };

        Pack pack = Pack.readMetaAndCreate(locationInfo, supplier, this.packType, selectionConfig);
        if (pack != null) {
            consumer.accept(pack);
        }
    }
}
