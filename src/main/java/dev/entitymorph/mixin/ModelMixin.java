package dev.entitymorph.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.Model;

import dev.entitymorph.compat.HeadCulling;

/**
 * First-person head culling for any morph model. Every model's setupAnim starts with the base
 * implementation (which resets the pose), so hooking it here covers every mob type.
 */
@Mixin(Model.class)
public abstract class ModelMixin {
	@Inject(method = "setupAnim(Ljava/lang/Object;)V", at = @At("HEAD"), require = 0)
	private void entitymorph$restoreHead(Object state, CallbackInfo ci) {
		HeadCulling.restore((Model<?>) (Object) this);
	}

	@Inject(method = "setupAnim(Ljava/lang/Object;)V", at = @At("TAIL"), require = 0)
	private void entitymorph$cullHead(Object state, CallbackInfo ci) {
		HeadCulling.apply((Model<?>) (Object) this, state);
	}
}
