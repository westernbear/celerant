#!/usr/bin/env bash
set -euo pipefail

version="${1:?Usage: ./scripts/release.sh <version>}"
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z.-]+)?$ ]] || {
	echo "Version must be SemVer, for example 1.0.1 or 26.2-1.3.0" >&2
	exit 2
}

cd "$(git rev-parse --show-toplevel)"
[[ "$(git branch --show-current)" == main ]] || { echo "Release from main" >&2; exit 2; }
[[ -z "$(git status --porcelain)" ]] || { echo "Working tree is not clean" >&2; exit 2; }

git fetch origin main --tags
[[ "$(git rev-parse HEAD)" == "$(git rev-parse origin/main)" ]] || {
	echo "Local main must match origin/main" >&2
	exit 2
}
git rev-parse -q --verify "refs/tags/v$version" >/dev/null && {
	echo "Tag v$version already exists" >&2
	exit 2
}

sed -i "s/^version=.*/version=$version/" gradle.properties
grep -qxF "version=$version" gradle.properties

# `buildAll` needs the external MCglTF multiloader artifacts; unlike CI, a local
# release has no LOCAL_MCGLTF_* environment prepared by a workflow step.
local_mcgltf_env="$(mktemp)"
trap 'rm -f "$local_mcgltf_env"' EXIT
GITHUB_ENV="$local_mcgltf_env" bash .github/scripts/fetch-mcgltf.sh
# shellcheck disable=SC1090
source "$local_mcgltf_env"
./gradlew buildAll --no-daemon --stacktrace --max-workers=1 \
	-PlocalMcgltfApi="${LOCAL_MCGLTF_API}" \
	-PlocalMcgltfCommon="${LOCAL_MCGLTF_COMMON}" \
	-PlocalMcgltfFabric="${LOCAL_MCGLTF_FABRIC}" \
	-PlocalMcgltfNeoForge="${LOCAL_MCGLTF_NEOFORGE}"

if ! git diff --quiet -- gradle.properties; then
	git add gradle.properties
	git commit -m "chore: release v$version"
fi

git tag -a "v$version" -m "Celerant $version"
git push --atomic origin main "v$version"

echo "Release v$version pushed; GitHub Actions will upload per-loader artifacts and publish Fabric, NeoForge, and API JARs."
