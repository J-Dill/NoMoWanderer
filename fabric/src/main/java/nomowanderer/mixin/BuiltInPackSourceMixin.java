package nomowanderer.mixin;

import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.BuiltInPackSource;
import net.minecraft.server.packs.repository.Pack;
import nomowanderer.pack.DynamicSignPackRepositorySource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

@Mixin(BuiltInPackSource.class)
public abstract class BuiltInPackSourceMixin {

    @Shadow
    @Final
    private PackType packType;

    @Inject(method = "loadPacks", at = @At("RETURN"))
    private void nomowanderer$addDynamicSignPack(Consumer<Pack> result, CallbackInfo ci) {
        new DynamicSignPackRepositorySource(this.packType).loadPacks(result);
    }
}
