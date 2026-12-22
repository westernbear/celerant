package io.github.westernbear.celerant.client.blueprint;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure layout model for the in-game Blueprint node editor.
 */
public final class BlueprintGraph {
	public enum Kind {
		TRIGGER,
		ACTION
	}

	public record Node(int x, int y, int width, int height, String label, Kind kind, int ruleIndex) {
	}

	public record Edge(Node from, Node to) {
	}

	public static final int NODE_WIDTH = 120;
	public static final int NODE_HEIGHT = 22;
	public static final int GAP_X = 18;
	public static final int GAP_Y = 8;

	private BlueprintGraph() {
	}

	public static List<Node> nodes(Blueprint blueprint, int areaX, int areaY, int areaWidth) {
		List<Node> out = new ArrayList<>();
		int columns = Math.max(1, (areaWidth + GAP_X) / (NODE_WIDTH + GAP_X));
		for (int ruleIndex = 0; ruleIndex < blueprint.rules().size(); ruleIndex++) {
			Blueprint.Rule rule = blueprint.rules().get(ruleIndex);
			int column = ruleIndex % columns;
			int row = ruleIndex / columns;
			int x = areaX + column * (NODE_WIDTH + GAP_X);
			int y = areaY + row * (NODE_HEIGHT * 2 + GAP_Y * 4 + 24);
			out.add(new Node(x, y, NODE_WIDTH, NODE_HEIGHT, triggerLabel(rule.trigger()), Kind.TRIGGER, ruleIndex));
			int actions = rule.actions().size();
			for (int actionIndex = 0; actionIndex < actions; actionIndex++) {
				int actionY = y + NODE_HEIGHT + GAP_Y + actionIndex * (NODE_HEIGHT + GAP_Y);
				out.add(new Node(x, actionY, NODE_WIDTH, NODE_HEIGHT,
					actionLabel(rule.actions().get(actionIndex)), Kind.ACTION, ruleIndex));
			}
		}
		return out;
	}

	public static List<Edge> edges(List<Node> nodes) {
		List<Edge> out = new ArrayList<>();
		for (Node trigger : nodes) {
			if (trigger.kind() != Kind.TRIGGER) {
				continue;
			}
			for (Node action : nodes) {
				if (action.kind() == Kind.ACTION && action.ruleIndex() == trigger.ruleIndex()) {
					out.add(new Edge(trigger, action));
				}
			}
		}
		return out;
	}

	public static String triggerLabel(Blueprint.Trigger trigger) {
		return switch (trigger.type()) {
			case "chat" -> "chat: " + trigger.match();
			case "interval" -> "every " + trim(trigger.seconds()) + "s";
			case "redeem" -> "redeem: " + trigger.match();
			default -> "manual";
		};
	}

	public static String actionLabel(Blueprint.Action action) {
		String text = action.text() == null || action.text().isBlank() ? ""
			: " " + (action.text().length() > 18 ? action.text().substring(0, 18) : action.text());
		return action.type() + text;
	}

	private static String trim(double seconds) {
		if (seconds == Math.floor(seconds) && !Double.isInfinite(seconds)) {
			return String.valueOf((long) seconds);
		}
		return String.format(java.util.Locale.ROOT, "%.1f", seconds);
	}
}
