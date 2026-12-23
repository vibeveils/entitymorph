package dev.entitymorph.mixin;

import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import dev.entitymorph.render.MorphManager;

/**
 * Inventory / creative inventory / mount inventory / editor preview: the paper-doll's render state is
 * extracted through this method. Handing it the (freshly synced) proxy shows the morph.
 */
@Mixin(EntityPortraitWidget.class)
public abstract class EntityPortraitWidgetMixin {
	@ModifyVariable(method = "extractRenderState(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;", at = @At("HEAD"), argsOnly = true)
	private static Entity entitymorph$swapEntity(Entity entity) {
		return MorphManager.substitute(entity);
	}
}
