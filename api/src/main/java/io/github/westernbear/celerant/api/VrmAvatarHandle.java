package io.github.westernbear.celerant.api;

import java.nio.file.Path;
import java.util.Optional;

public interface VrmAvatarHandle {

	Optional<Path> loadedPath();

	float scale();

	boolean avatarEnabled();

	Optional<String> activeExpression();

	float activeExpressionWeight();
}
