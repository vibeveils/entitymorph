package dev.entitymorph.compat;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;

import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

import dev.entitymorph.EntityMorphClient;

/**
 * Hides a model's head while it is drawn as your first-person body. Works on any model by part
 * name, so wolves, horses, chickens, villagers, the dragon and modded mobs are covered, not just
 * humanoids. Parts are hidden after the model is posed and shown again before it is next posed, so a
 * model shared by every mob of that type is only affected for the morph.
 */
public final class HeadCulling {
	private HeadCulling() {
	}

	/** Set on a morph's render state while First Person is drawing it as your own body. */
	public static final RenderStateDataKey<Boolean> HIDE_HEAD = RenderStateDataKey.create(() -> "entitymorph hide head");

	/** Exact part names (besides anything containing "head") that belong to the head. */
	private static final Set<String> HEAD_PARTS = Set.of(
			"beak", "red_thing", "wattle", "nose", "snout", "jaw", "mouth",
			"left_ear", "right_ear", "ears", "left_horn", "right_horn", "horns", "neck");

	private static final Map<Model<?>, List<ModelPart>> PARTS = new WeakHashMap<>();
	private static final Map<Model<?>, List<ModelPart>> HIDDEN = new WeakHashMap<>();
	private static Field childrenField;
	private static boolean childrenLooked;

	public static boolean shouldHide(Object state) {
		return state instanceof FabricRenderState fs && Boolean.TRUE.equals(fs.getData(HIDE_HEAD));
	}

	/** Before posing: put back anything hidden for the previous draw of this model. */
	public static void restore(Model<?> model) {
		List<ModelPart> hidden = HIDDEN.remove(model);
		if (hidden != null) {
			for (ModelPart p : hidden) p.visible = true;
		}
	}

	/** After posing: hide the head parts if this draw is the first-person body. */
	public static void apply(Model<?> model, Object state) {
		if (!shouldHide(state)) return;
		List<ModelPart> parts = PARTS.computeIfAbsent(model, HeadCulling::findHeadParts);
		if (parts.isEmpty()) return;
		List<ModelPart> hidden = HIDDEN.computeIfAbsent(model, m -> new ArrayList<>());
		for (ModelPart p : parts) {
			// Leave parts that are already hidden alone (First Person's own humanoid hiding, armor stands…).
			if (p.visible) {
				p.visible = false;
				hidden.add(p);
			}
		}
	}

	private static List<ModelPart> findHeadParts(Model<?> model) {
		List<ModelPart> out = new ArrayList<>();
		try {
			collect(model.root(), out);
		} catch (Throwable t) {
			EntityMorphClient.LOGGER.debug("Could not read model parts of {}", model.getClass().getSimpleName(), t);
		}
		return out;
	}

	@SuppressWarnings("unchecked")
	private static void collect(ModelPart part, List<ModelPart> out) throws IllegalAccessException {
		Map<String, ModelPart> children = children(part);
		if (children == null) return;
		for (Map.Entry<String, ModelPart> e : children.entrySet()) {
			String name = e.getKey().toLowerCase(Locale.ROOT);
			if (name.contains("head") || HEAD_PARTS.contains(name)) {
				out.add(e.getValue()); // hiding a part hides its children, no need to go deeper
			} else {
				collect(e.getValue(), out);
			}
		}
	}

	@SuppressWarnings("unchecked")
	private static Map<String, ModelPart> children(ModelPart part) throws IllegalAccessException {
		if (!childrenLooked) {
			childrenLooked = true;
			for (Field f : ModelPart.class.getDeclaredFields()) {
				if (Map.class.isAssignableFrom(f.getType()) && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
					f.setAccessible(true);
					childrenField = f;
					break;
				}
			}
			if (childrenField == null) EntityMorphClient.LOGGER.warn("ModelPart children not found; first-person head culling disabled");
		}
		return childrenField == null ? null : (Map<String, ModelPart>) childrenField.get(part);
	}
}
