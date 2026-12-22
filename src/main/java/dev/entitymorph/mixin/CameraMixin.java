package dev.entitymorph.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.world.entity.Entity;

import dev.entitymorph.render.MorphCamera;

/**
 * Camera: Model eyes. The camera reads its entity's eye height when it ticks (it eases toward it)
 * and when it switches entity; each read is swapped for the morph's eye height.
 * Targeted by name so a moved Camera class can't stop the game from starting.
 */
@Pseudo
@Mixin(targets = {"net.minecraft.client.Camera", "net.minecraft.client.renderer.Camera"})
public abstract class CameraMixin {
	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getEyeHeight()F"), require = 0)
	private float entitymorph$morphEyes(Entity entity, Operation<Float> original) {
		return MorphCamera.eyeHeight(entity, original.call(entity));
	}
}
