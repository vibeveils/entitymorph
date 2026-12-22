package dev.entitymorph.render;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;

import dev.entitymorph.config.MorphEntry;

/** "Camera: Model eyes": moves the view to the morph's eye height. */
public final class MorphCamera {
	private MorphCamera() {
	}

	/**
	 * The eye height the camera should use for {@code entity}, given the height vanilla asked for.
	 * Keeps the player's own ratio for crouching, swimming, sleeping and gliding, applied to the
	 * morph's standing eye height (which already includes Size and Baby).
	 */
	public static float eyeHeight(Entity entity, float vanilla) {
		try {
			if (!(entity instanceof LivingEntity)) return vanilla;
			MorphEntry e = MorphManager.entryFor(entity);
			if (e == null || !e.modelEyes || !e.hasModel()) return vanilla;
			Entity proxy = MorphManager.substitute(entity); // makes sure it exists, is synced and sized
			if (proxy == null || proxy == entity) return vanilla;

			float morphEye;
			if (DragonAnimator.isDragon(proxy)) {
				morphEye = proxy.getType().getDimensions().eyeHeight() * DragonAnimator.scaleOf(proxy);
			} else {
				morphEye = proxy.getDimensions(Pose.STANDING).eyeHeight();
			}
			float standing = entity.getDimensions(Pose.STANDING).eyeHeight();
			if (morphEye <= 0.01F || standing <= 0.01F) return vanilla;
			return morphEye * (vanilla / standing);
		} catch (Throwable t) {
			return vanilla;
		}
	}
}
