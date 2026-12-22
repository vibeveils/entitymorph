package dev.entitymorph.compat;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import dev.entitymorph.EntityMorphClient;
import dev.entitymorph.render.MorphManager;

/**
 * Optional support for tr7zw's First Person Model mod, with no compile-time dependency on it
 * (everything goes through reflection, so the mod works the same with or without it installed).
 *
 * <ul>
 *   <li><b>Head culling:</b> while First Person is drawing your own body, the morph's head parts are
 *   hidden ({@link HeadCulling}). First Person only knows how to hide a humanoid head.</li>
 *   <li><b>Placement:</b> an offset handler registered through First Person's API pushes a morph that
 *   is longer than a player (horse, wolf, ghast…) further behind the camera, so its neck and body sit
 *   behind you the way the player body does.</li>
 * </ul>
 */
public final class FirstPersonCompat {
	private FirstPersonCompat() {
	}

	private static final String CORE = "dev.tr7zw.firstperson.FirstPersonModelCore";
	private static final String API = "dev.tr7zw.firstperson.api.FirstPersonAPI";
	private static final String OFFSET_HANDLER = "dev.tr7zw.firstperson.api.PlayerOffsetHandler";

	private static boolean present;
	private static @Nullable Field instanceField;
	private static @Nullable Method renderingRaw;

	public static boolean isPresent() {
		return present;
	}

	/** Call once from the client initializer. */
	public static void init() {
		try {
			Class<?> core = Class.forName(CORE, false, FirstPersonCompat.class.getClassLoader());
			instanceField = core.getField("instance");
			try {
				renderingRaw = core.getMethod("isRenderingPlayerRaw");
			} catch (NoSuchMethodException e) {
				renderingRaw = core.getMethod("isRenderingPlayer");
			}
			present = true;
		} catch (ClassNotFoundException e) {
			return; // not installed
		} catch (Throwable t) {
			EntityMorphClient.LOGGER.warn("First Person Model found but its API looks different; compatibility disabled", t);
			return;
		}

		try {
			Class<?> handlerType = Class.forName(OFFSET_HANDLER, true, FirstPersonCompat.class.getClassLoader());
			Object handler = Proxy.newProxyInstance(FirstPersonCompat.class.getClassLoader(), new Class<?>[]{handlerType}, offsetHandler());
			Class<?> api = Class.forName(API, true, FirstPersonCompat.class.getClassLoader());
			api.getMethod("registerPlayerHandler", Object.class).invoke(null, handler);
			EntityMorphClient.LOGGER.info("First Person Model support enabled");
		} catch (Throwable t) {
			EntityMorphClient.LOGGER.warn("Could not register the First Person offset handler; morph placement uses First Person's default", t);
		}
	}

	/**
	 * True while First Person is extracting the camera entity for its first-person body (its "raw"
	 * flag: inventory previews and other captures keep the head).
	 */
	public static boolean isRenderingFirstPersonBody() {
		if (!present || renderingRaw == null || instanceField == null) return false;
		try {
			Object instance = instanceField.get(null);
			return instance != null && (boolean) renderingRaw.invoke(instance);
		} catch (Throwable t) {
			return false;
		}
	}

	/** Whether {@code source} is being drawn as your own first-person body right now. */
	public static boolean isFirstPersonBody(Entity source) {
		return source == Minecraft.getInstance().getCameraEntity() && isRenderingFirstPersonBody();
	}

	// ------------------------------------------------------------ offset handler

	/** Extra distance behind the camera so the morph's front lines up with where a player's would be. */
	private static Vec3 extraOffset(LivingEntity player, float delta) {
		Entity morph = MorphManager.existingProxy(player);
		if (morph == null) return Vec3.ZERO;
		double extra = (morph.getBbWidth() - player.getBbWidth()) / 2.0;
		if (extra <= 0.0) return Vec3.ZERO;
		float yaw = Mth.rotLerp(delta, player.yBodyRotO, player.yBodyRot);
		double rad = Math.toRadians(yaw);
		return new Vec3(extra * Math.sin(rad), 0.0, -extra * Math.cos(rad));
	}

	private static InvocationHandler offsetHandler() {
		return (self, method, args) -> {
			switch (method.getName()) {
				case "applyOffset" -> {
					// (AbstractClientPlayer entity, float delta, Vec3 original, Vec3 current) -> Vec3
					Vec3 current = (Vec3) args[3];
					try {
						if (args[0] instanceof LivingEntity player) {
							return current.add(extraOffset(player, (float) args[1]));
						}
					} catch (Throwable t) {
						EntityMorphClient.LOGGER.debug("First Person offset failed", t);
					}
					return current;
				}
				case "hashCode" -> {
					return System.identityHashCode(self);
				}
				case "equals" -> {
					return self == args[0];
				}
				case "toString" -> {
					return "EntityMorph first-person offset";
				}
				default -> {
					return null;
				}
			}
		};
	}
}
