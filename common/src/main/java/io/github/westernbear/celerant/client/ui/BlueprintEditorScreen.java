package io.github.westernbear.celerant.client.ui;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import io.github.westernbear.celerant.Celerant;
import io.github.westernbear.celerant.client.Blueprints;
import io.github.westernbear.celerant.client.blueprint.Blueprint;
import io.github.westernbear.celerant.client.blueprint.BlueprintActionParser;
import io.github.westernbear.celerant.client.blueprint.BlueprintGraph;
import io.github.westernbear.celerant.client.blueprint.BlueprintStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * Warudo-style Blueprint visual node editor: lists blueprints, draws trigger/action nodes
 * with edges, and accepts keyboard commands to add, delete, and trigger rules.
 */
public final class BlueprintEditorScreen extends Screen {
	private boolean graphMode;
	private int selectedBlueprint;
	private int selectedRule;
	private boolean inputMode;
	private final StringBuilder input = new StringBuilder();
	private String status = "Up/Down select · Enter open · T command · Esc close";

	public BlueprintEditorScreen() {
		super(Component.literal("Celerant Blueprints"));
	}

	public static void open() {
		Minecraft client = Minecraft.getInstance();
		client.execute(() -> client.gui.setScreen(new BlueprintEditorScreen()));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, this.width, this.height, 0xEE0B0E14);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		Blueprints.ensureLoaded();
		List<String> names = Blueprints.engine().blueprintNames();
		int cy = 18;
		graphics.centeredText(this.font, this.title, this.width / 2, cy, 0xFFFFFFFF);
		cy += 14;

		if (names.isEmpty()) {
			graphics.centeredText(this.font, "No blueprints loaded", this.width / 2, this.height / 2,
				0xFFD0D4DC);
			drawStatus(graphics);
			return;
		}
		selectedBlueprint = Math.floorMod(selectedBlueprint, names.size());
		if (!graphMode) {
			for (int i = 0; i < names.size(); i++) {
				boolean active = i == selectedBlueprint;
				int y = cy + 12 + i * 16;
				graphics.centeredText(this.font, names.get(i), this.width / 2, y,
					active ? 0xFF7FA8FF : 0xFFD0D4DC);
				if (active) {
					graphics.fill(this.width / 2 - 80, y - 2, this.width / 2 + 80, y + this.font.lineHeight,
						0x332A4D8F);
				}
			}
			drawStatus(graphics);
			return;
		}

		Blueprint blueprint = currentBlueprint(names);
		if (blueprint == null) {
			graphMode = false;
			return;
		}
		selectedRule = Math.floorMod(selectedRule, Math.max(1, blueprint.rules().size()));
		List<BlueprintGraph.Node> nodes = BlueprintGraph.nodes(blueprint, 16, cy + 10, this.width - 32);
		for (BlueprintGraph.Edge edge : BlueprintGraph.edges(nodes)) {
			drawEdge(graphics, edge.from(), edge.to());
		}
		for (BlueprintGraph.Node node : nodes) {
			boolean selected = node.ruleIndex() == selectedRule;
			int fill = node.kind() == BlueprintGraph.Kind.TRIGGER ? 0xCC1F3A6E : 0xCC24354F;
			int rim = selected ? 0xFFE8F0FF : 0xFF6E7E96;
			graphics.fill(node.x(), node.y(), node.x() + node.width(), node.y() + node.height(),
				selected ? 0xCC3D7EFF : fill);
			graphics.fill(node.x(), node.y(), node.x() + node.width(), node.y() + 2, rim);
			graphics.fill(node.x(), node.y() + node.height() - 2, node.x() + node.width(),
				node.y() + node.height(), rim);
			graphics.centeredText(this.font, node.label(),
				node.x() + node.width() / 2, node.y() + (node.height() - this.font.lineHeight) / 2,
				0xFFFFFFFF);
		}
		drawStatus(graphics);
	}

	private Blueprint currentBlueprint(List<String> names) {
		String name = names.get(selectedBlueprint);
		try {
			return BlueprintStore.load(gameDirectory(), name);
		} catch (IOException exception) {
			status = "Could not reload " + name + ": " + exception.getMessage();
			return null;
		}
	}

	private void drawStatus(GuiGraphicsExtractor graphics) {
		int y = this.height - (inputMode ? 34 : 16);
		graphics.fill(0, y - 4, this.width, this.height, 0x88000000);
		if (inputMode) {
			graphics.text(this.font, "> " + input + "_", 8, y, 0xFFFFFFFF);
			graphics.text(this.font, "chat <match> <action> · interval <s> <action> · manual <action> · redeem <reward> <action> · delete · trigger · reload · close",
				8, y + 12, 0xFF9AA7B8);
		} else {
			graphics.centeredText(this.font, status + (inputMode ? "" : " · T command"), this.width / 2, y,
				0xFFD0D4DC);
		}
	}

	private void drawEdge(GuiGraphicsExtractor graphics, BlueprintGraph.Node from, BlueprintGraph.Node to) {
		int x0 = from.x() + from.width() / 2;
		int x1 = to.x() + to.width() / 2;
		int y0 = from.y() + from.height();
		int y1 = to.y();
		int mid = y0 + Math.max(4, (y1 - y0) / 2);
		graphics.fill(x0 - 1, y0, x0 + 1, mid, 0xFF6E7E96);
		graphics.fill(Math.min(x0, x1), mid - 1, Math.max(x0, x1) + 1, mid + 1, 0xFF6E7E96);
		graphics.fill(x1 - 1, mid, x1 + 1, y1, 0xFF6E7E96);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == InputConstants.KEY_ESCAPE) {
			if (inputMode) {
				inputMode = false;
				input.setLength(0);
				return true;
			}
			if (graphMode) {
				graphMode = false;
				return true;
			}
			onClose();
			return true;
		}
		if (inputMode) {
			if (event.key() == InputConstants.KEY_RETURN) {
				submitInput();
				return true;
			}
			if (event.key() == InputConstants.KEY_BACKSPACE) {
				if (!input.isEmpty()) {
					input.deleteCharAt(input.length() - 1);
				}
				return true;
			}
			return true;
		}
		switch (event.key()) {
			case InputConstants.KEY_T -> {
				inputMode = true;
				input.setLength(0);
				return true;
			}
			case InputConstants.KEY_UP -> {
				if (graphMode) {
					selectedRule--;
				} else {
					selectedBlueprint--;
				}
				return true;
			}
			case InputConstants.KEY_DOWN -> {
				if (graphMode) {
					selectedRule++;
				} else {
					selectedBlueprint++;
				}
				return true;
			}
			case InputConstants.KEY_RETURN -> {
				if (graphMode) {
					triggerSelected();
				} else {
					graphMode = true;
					selectedRule = 0;
				}
				return true;
			}
			case InputConstants.KEY_DELETE -> {
				if (graphMode) {
					deleteSelectedRule();
				}
				return true;
			}
			default -> {
				return super.keyPressed(event);
			}
		}
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (inputMode && event.isAllowedChatCharacter()) {
			input.append(event.codepointAsString());
			return true;
		}
		return super.charTyped(event);
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(null);
	}

	private void submitInput() {
		String line = input.toString().trim();
		input.setLength(0);
		inputMode = false;
		if (line.isEmpty()) {
			return;
		}
		String lower = line.toLowerCase(java.util.Locale.ROOT);
		if (lower.equals("close")) {
			onClose();
			return;
		}
		if (lower.equals("reload")) {
			Blueprints.reload(gameDirectory());
			status = Blueprints.status();
			return;
		}
		if (lower.equals("trigger")) {
			triggerSelected();
			return;
		}
		if (lower.equals("delete")) {
			deleteSelectedRule();
			return;
		}
		String[] parts = line.split("\\s+", 3);
		if (parts.length < 2) {
			status = "Unknown command: " + line;
			return;
		}
		String kind = parts[0].toLowerCase(java.util.Locale.ROOT);
		String first = parts[1];
		String actionSpec = parts.length >= 3 ? parts[2] : "";
		try {
			Blueprint.Rule rule = switch (kind) {
				case "chat" -> rule("chat", first, 0.0, actionSpec);
				case "interval" -> rule("interval", "", Double.parseDouble(first), actionSpec);
				case "manual" -> rule("manual", "", 0.0, line.substring(kind.length()).trim());
				case "redeem" -> rule("redeem", first, 0.0, actionSpec);
				default -> null;
			};
			if (rule == null) {
				status = "Unknown trigger: " + kind;
				return;
			}
			List<String> names = Blueprints.engine().blueprintNames();
			if (names.isEmpty()) {
				status = "No blueprint selected";
				return;
			}
			selectedBlueprint = Math.floorMod(selectedBlueprint, names.size());
			BlueprintStore.appendRule(gameDirectory(), names.get(selectedBlueprint), rule);
			Blueprints.reload(gameDirectory());
			status = "Added " + kind + " rule to " + names.get(selectedBlueprint);
		} catch (IOException | IllegalArgumentException exception) {
			status = "Failed: " + exception.getMessage();
		}
	}

	private static Blueprint.Rule rule(String type, String match, double seconds, String actionSpec) {
		Blueprint.Action action = BlueprintActionParser.parse(actionSpec);
		if (action == null) {
			throw new IllegalArgumentException("invalid action: " + actionSpec);
		}
		return new Blueprint.Rule(new Blueprint.Trigger(type, match, seconds), List.of(action));
	}

	private void triggerSelected() {
		List<String> names = Blueprints.engine().blueprintNames();
		if (names.isEmpty()) {
			return;
		}
		selectedBlueprint = Math.floorMod(selectedBlueprint, names.size());
		Blueprints.engine().triggerManual(names.get(selectedBlueprint));
		status = "Triggered " + names.get(selectedBlueprint);
	}

	private void deleteSelectedRule() {
		List<String> names = Blueprints.engine().blueprintNames();
		if (names.isEmpty()) {
			return;
		}
		selectedBlueprint = Math.floorMod(selectedBlueprint, names.size());
		String name = names.get(selectedBlueprint);
		try {
			Blueprint blueprint = BlueprintStore.load(gameDirectory(), name);
			if (blueprint.rules().isEmpty()) {
				return;
			}
			selectedRule = Math.floorMod(selectedRule, blueprint.rules().size());
			List<Blueprint.Rule> rules = new java.util.ArrayList<>(blueprint.rules());
			rules.remove(selectedRule);
			BlueprintStore.save(gameDirectory(), new Blueprint(blueprint.name(), List.copyOf(rules)));
			Blueprints.reload(gameDirectory());
			status = "Deleted rule " + selectedRule + " from " + name;
		} catch (IOException exception) {
			status = "Failed: " + exception.getMessage();
		}
	}

	private static Path gameDirectory() {
		return Minecraft.getInstance().gameDirectory.toPath();
	}
}
