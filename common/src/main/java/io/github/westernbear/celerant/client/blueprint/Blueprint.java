package io.github.westernbear.celerant.client.blueprint;

import java.util.List;

/**
 * Warudo-style Blueprint: event triggers mapped to a sequence of actions.
 */
public record Blueprint(String name, List<Rule> rules) {
	public record Trigger(String type, String match, double seconds) {
	}

	/**
	 * Action parameters: {@code text} names an expression/emote/scene/motion, {@code a/b/c}
	 * carry a weight ({@code expression}) or a wind vector ({@code wind}).
	 */
	public record Action(String type, String text, float a, float b, float c) {
		public static Action of(String type, String text) {
			return new Action(type, text, 0.0F, 0.0F, 0.0F);
		}
	}

	public record Rule(Trigger trigger, List<Action> actions) {
	}
}
