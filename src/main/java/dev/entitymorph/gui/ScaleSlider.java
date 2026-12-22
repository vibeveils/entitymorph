package dev.entitymorph.gui;

import java.util.function.Consumer;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

/** Logarithmic size slider from 1/16× to 16×, in steps of an eighth of a doubling (1× sits in the middle). */
public class ScaleSlider extends AbstractSliderButton {
	private static final int STEPS = 64; // -4..+4 doublings, 8 steps each
	private final Consumer<Float> onChange;

	public ScaleSlider(int x, int y, int w, float scale, Consumer<Float> onChange) {
		super(x, y, w, 20, Component.empty(), toSlider(scale));
		this.onChange = onChange;
		updateMessage();
	}

	private static double toSlider(float scale) {
		double log = Math.log(Math.max(0.0625, Math.min(16.0, scale))) / Math.log(2);
		return (log + 4.0) / 8.0;
	}

	public static float fromSlider(double v) {
		int step = (int) Math.round(Math.max(0, Math.min(1, v)) * STEPS);
		return (float) Math.pow(2.0, step / 8.0 - 4.0);
	}

	public static String label(float scale) {
		String num = scale >= 10 ? String.format("%.1f", scale) : scale >= 1 ? String.format("%.2f", scale) : String.format("%.4f", scale);
		num = num.contains(".") ? num.replaceAll("0+$", "").replaceAll("\\.$", "") : num;
		int inv = Math.round(1F / scale);
		String frac = scale < 1F && Math.abs(1F / scale - inv) < 1.0E-3 ? " (1/" + inv + ")" : "";
		return "Scale: " + num + "×" + frac;
	}

	@Override
	protected void updateMessage() {
		setMessage(Component.literal(label(fromSlider(this.value))));
	}

	@Override
	protected void applyValue() {
		onChange.accept(fromSlider(this.value));
	}
}
