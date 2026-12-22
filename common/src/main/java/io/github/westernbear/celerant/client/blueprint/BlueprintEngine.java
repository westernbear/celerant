package io.github.westernbear.celerant.client.blueprint;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Executes loaded Blueprint rules from chat, interval, and manual triggers.
 */
public final class BlueprintEngine {
	public interface ActionExecutor {
		void execute(Blueprint.Action action);
	}

	private static final class ActiveRule {
		private final String blueprint;
		private final Blueprint.Rule rule;
		private double nextFire;

		private ActiveRule(String blueprint, Blueprint.Rule rule) {
			this.blueprint = blueprint;
			this.rule = rule;
		}
	}

	private final ActionExecutor executor;
	private final List<ActiveRule> rules = new ArrayList<>();
	private final List<String> blueprintNames = new ArrayList<>();

	public BlueprintEngine(ActionExecutor executor) {
		this.executor = executor;
	}

	public void clear() {
		rules.clear();
		blueprintNames.clear();
	}

	public int load(Path gameDirectory) throws IOException {
		clear();
		List<Blueprint> loaded = BlueprintStore.loadAll(gameDirectory);
		for (Blueprint blueprint : loaded) {
			blueprintNames.add(blueprint.name());
			for (Blueprint.Rule rule : blueprint.rules()) {
				rules.add(new ActiveRule(blueprint.name(), rule));
			}
		}
		return loaded.size();
	}

	public int ruleCount() {
		return rules.size();
	}

	public List<String> blueprintNames() {
		return List.copyOf(blueprintNames);
	}

	public void onChat(String message) {
		if (message == null || message.isEmpty()) {
			return;
		}
		String haystack = message.toLowerCase(Locale.ROOT);
		for (ActiveRule active : rules) {
			Blueprint.Trigger trigger = active.rule.trigger();
			if (!"chat".equals(trigger.type())) {
				continue;
			}
			String needle = trigger.match() == null ? "" : trigger.match().trim().toLowerCase(Locale.ROOT);
			if (needle.isEmpty() || haystack.contains(needle)) {
				run(active);
			}
		}
	}

	public void onRedeem(String rewardTitle, String userInput) {
		if (rewardTitle == null || rewardTitle.isEmpty()) {
			return;
		}
		String haystack = rewardTitle.toLowerCase(Locale.ROOT);
		for (ActiveRule active : rules) {
			Blueprint.Trigger trigger = active.rule.trigger();
			if (!"redeem".equals(trigger.type())) {
				continue;
			}
			String needle = trigger.match() == null ? "" : trigger.match().trim().toLowerCase(Locale.ROOT);
			if (needle.isEmpty() || haystack.contains(needle)) {
				run(active, rewardTitle, userInput);
			}
		}
	}

	public void triggerManual(String blueprintName) {
		if (blueprintName == null) {
			return;
		}
		for (ActiveRule active : rules) {
			if ("manual".equals(active.rule.trigger().type())
				&& active.blueprint.equalsIgnoreCase(blueprintName.trim())) {
				run(active);
			}
		}
	}

	public void tick(double nowSeconds) {
		if (!Double.isFinite(nowSeconds)) {
			return;
		}
		for (ActiveRule active : rules) {
			Blueprint.Trigger trigger = active.rule.trigger();
			if (!"interval".equals(trigger.type())) {
				continue;
			}
			double interval = trigger.seconds();
			if (interval <= 0.0) {
				continue;
			}
			if (active.nextFire == 0.0) {
				active.nextFire = nowSeconds + interval;
				continue;
			}
			if (nowSeconds >= active.nextFire) {
				active.nextFire = nowSeconds + interval;
				run(active);
			}
		}
	}

	private void run(ActiveRule active) {
		run(active, "", "");
	}

	private void run(ActiveRule active, String rewardTitle, String userInput) {
		for (Blueprint.Action action : active.rule.actions()) {
			try {
				executor.execute(substitute(action, rewardTitle, userInput));
			} catch (RuntimeException ignored) {
				// One broken action must not stop the remaining actions or rules.
			}
		}
	}

	private static Blueprint.Action substitute(Blueprint.Action action, String rewardTitle, String userInput) {
		String text = action.text();
		if (text == null || (!text.contains("{reward}") && !text.contains("{input}"))) {
			return action;
		}
		return new Blueprint.Action(action.type(),
			text.replace("{reward}", rewardTitle == null ? "" : rewardTitle)
				.replace("{input}", userInput == null ? "" : userInput),
			action.a(), action.b(), action.c());
	}
}
