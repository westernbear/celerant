package io.github.westernbear.celerant.client.vmc;

import java.util.List;

public record OscMessage(String address, List<Object> args) {
	public String stringArg(int index, String fallback) {
		if (args == null || index < 0 || index >= args.size()) {
			return fallback;
		}
		Object value = args.get(index);
		return value instanceof String text ? text : fallback;
	}

	public float floatArg(int index, float fallback) {
		if (args == null || index < 0 || index >= args.size()) {
			return fallback;
		}
		Object value = args.get(index);
		if (value instanceof Number number) {
			float result = number.floatValue();
			return Float.isFinite(result) ? result : fallback;
		}
		return fallback;
	}
}
