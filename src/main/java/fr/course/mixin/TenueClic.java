package fr.course.mixin;

import fr.course.Terrain;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class TenueClic {
    // Pendant un clic maintenu par Course, le contrôleur fournit lui-même la face vérifiée.
    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void course$tenir(boolean clic, CallbackInfo ci) {
        if (Terrain.clicEnCours()) ci.cancel();
    }
}
