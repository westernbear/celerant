# Celerant VRM for Minecraft

Play as your own VRM avatar in Minecraft Java. Celerant imports self-contained `.vrm` models from VRoid Studio or other VRM tools and uses them as your local player model in **Minecraft 26.3** on **Fabric** and **NeoForge**.

[Download](https://github.com/westernbear/celerant/releases/latest) · [Installation](#installation) · [Try a sample avatar](docs/README.md#try-a-sample-avatar) · [Get help](#support)

![A default Minecraft player runs through a cherry grove and turns into a VRM avatar](docs/images/hero.webp)

### Shaded like the games you know

Three styles after **Genshin Impact**, **Zenless Zone Zero**, and **Arknights: Endfield**, on top of the ShaderPack you already use. The shadow crosses the face with the sun.

![The same avatar with BSL alone and in the three toon styles while the sun crosses the sky](docs/images/styles.webp)

Every style has its own page of sliders and colors. Drag one and the avatar changes at once.

![Outline width, shadow tint, and saturation of the avatar change while their sliders move](docs/images/tuning.webp)

### Moves like a person

Feet land on every stair. Hands climb, swim, draw the bow, and hold the reins.

![Nine clips of the avatar: stairs, running, leaping, climbing, swimming, gliding, sword combos, a bow, and riding](docs/images/motions.webp)

The same stairs and the same run, before and after 1.7:

![The old vanilla poses next to the new motions on stairs and while sprinting](docs/images/motion-before-after.webp)

Wave, clap, bow, or dance from the radial menu.

![Ten emotes: wave, cheer, clap, dance, stretch, bow, laugh, think, spin, and sleep](docs/images/emotes.webp)

### Belongs in the scene

It takes the color of the sunset, the dark of the night, and the glow of a fire, and warms its hands there.

![A full Minecraft day passes around the avatar](docs/images/day.webp)

![The avatar warms its hands at a campfire at night](docs/images/campfire.webp)

### Works with your ShaderPack

No pack is patched and none needs its own setting. 24 of 27 popular Modrinth packs passed a check in December 2026.

![The avatar in twelve ShaderPacks](docs/images/shaderpacks.webp)

### Any VRM will do

Export from VRoid Studio, pick the file, play. Toon materials are made for you on the first load.

![Six different VRM avatars wave in Minecraft](docs/images/avatars.webp)

### Light on your frame time

![Median frame time before and after 1.7: 14.5 to 0.6 ms without a ShaderPack, 13.4 to 7.5 ms with BSL and the toon shader off, 3.4 to 2.6 ms with it on](docs/images/performance.png)

*All pictures are taken in the game. Models: Sendagaya Shino and other VRoid Project samples, [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/). ShaderPack: BSL 10.1.9 unless labeled. [Capture details](docs/images/README.md)*

## What you can do

- Use a VRM 0.x or 1.0 model as your avatar in first or third person, with walking, jumping, and spring bone motion.
- Place a VRM in the world to preview its scale, expressions, and materials.
- Apply toon shading to your avatar with an active Iris ShaderPack, using an authored or automatically generated material profile.
- Use Warudo-style local and streaming features: expression hotkeys, idle presets, one-shot emotes, wind-driven spring bones, motion recording/playback, scene presets, prop attachment, sound/music cues, VMC/OSC mocap input, Minecraft/Twitch/YouTube chat plus Twitch redemption triggers, an MJPEG virtual camera output, environment/camera/post-process Blueprint actions, and Blueprint rules with a visual node editor. See [Warudo feature parity](docs/warudo-parity.md) and the [mocap bridge design](docs/mocap-bridge-design.md).

## Installation

Use **Minecraft Java 26.3** with **Java 25**. Download the JAR for your loader from [GitHub Releases](https://github.com/westernbear/celerant/releases/latest), then put it and its dependencies in the instance's `mods` folder.

| Loader | Player download | Dependencies and first launch |
| --- | --- | --- |
| Fabric | `Celerant-Fabric-*.jar` | [Fabric setup and dependencies](docs/README.md#fabric). In-world, press `V` to open the control center and load an avatar. |
| NeoForge | `Celerant-NeoForge-*.jar` | [NeoForge setup and dependencies](docs/README.md#neoforge). Put your avatar in `celerant/models/` and load it with `/celerant vrm load avatar.vrm`. |

These guides cover local player replacement. The standard setup works without a server plugin. See the [player docs](docs/README.md) for the CC0 sample, troubleshooting, and multiplayer scope.

## Model compatibility

The `/celerant vrm` commands also work on Fabric. Commands load relative paths under `celerant/models/`. The Fabric file picker supports an explicitly selected `.vrm` anywhere on disk.

The loader rejects directory escapes, symlink escapes, files larger than 256 MiB, and glTF assets that need external references. Humanoid-node glTF matrices are supported when they decompose losslessly to TRS; shear or singular transforms that cannot be animated safely are rejected.

Avatar mode uses the same VRM in first and third person. VRM first-person annotations hide head meshes, and the avatar moves with its own motions, described below. A minimum of `hips`, `spine`, `head`, both upper/lower arms and hands, and both upper/lower legs and feet (15 joints) with a correct parent hierarchy is required.

### Motions

The avatar walks, runs, sneaks, stops, turns, jumps, lands, rolls, climbs, swims, crawls, glides, flies, rides, and sleeps with motions made for a human body, and places both feet on slopes, stairs, and slabs. Its hands reach for the block being used, placed, or mined, and hold bows, crossbows, shields, tridents, spyglasses, food, and tools the way each is used. It looks at nearby creatures, warms its hands at a campfire, greets villagers, shivers in powder snow, and staggers away from the side it was hit on. **Interaction motions** under **Motion** turns these motions off and restores the poses of the vanilla player model. Held items and elytra are drawn on the avatar either way.

The walks, runs, jumps, landings, and strokes were generated offline with [NVIDIA Kimodo](https://github.com/nv-tlabs/kimodo) and are bundled as an 83 KB file; the game never runs a neural network. See [`scripts/motion`](scripts/motion/README.md).

Retargeting follows [pixiv/three-vrm’s normalized humanoid design](https://github.com/pixiv/three-vrm/blob/cbd9a77a0d17f0099fdac5dcc2b4c7ee30342869/packages/three-vrm-core/src/humanoid/VRMHumanoidRig.ts), reimplemented independently in Java/JOML. Animation deltas are converted into each bone’s parent rest space and composed onto the original rest pose; hips translation also goes through the inverse of the parent world transform so bone roll and rotated/scaled parents are preserved.

A non-zero VRM0 `firstPersonBoneOffset` is converted from VRM0 Z into glTF coordinates for the first-person camera anchor; zero or missing values fall back safely to the Minecraft eye position.

VRM spring bones (`VRMC_springBone` / VRM0 `secondaryAnimation`) are simulated client-side with the UniVRM / three-vrm Verlet reference (rest-axis stiffness, gravity, drag, length constraint, sphere/capsule colliders); toggle under OneConfig Motion → Spring bone. Vanilla armor and capes are hidden in avatar mode to avoid duplicate meshes.

## ToonShader and ShaderPack boundaries

Celerant does not modify, store, or redistribute ShaderPack ZIPs, original GLSL, Iris-transformed programs, or G-buffer attachments. After Iris `finalizeLevelRendering`, MCglTF’s separate `ToonShader` renderer draws selected VRM primitives into its own HDR color/depth targets, compares against ShaderPack scene depth, and composites onto the main color target with premultiplied alpha. There is no branching on pack name, archive hash, or per-pack thresholds, and unknown ShaderPack storage formats are never guessed with a codec.

Because it only needs the scene depth and the finished picture, the toon pass does not depend on the pack. In December 2026, 24 of 27 popular Modrinth packs were checked with it on Iris 1.12.3, from noon to night, in caves, and under water. Iris itself could not run the other three: Body Camera Shader 1.6.2, BVS 1.9.3, and Bloop 1.8.0-Alpha-3.

- The avatar takes its brightness and color from the light around it: night, sunset, caves, torches, and shade. **Scene light** on each style page sets how much; at 0 the avatar keeps its daylight colors everywhere.
- It casts the pack's own shadow on the ground, and water, stained glass, and blocks in front of it cover it.
- Inventory screens and other previews show the avatar with the standard MToon pass.
- Effects a pack applies to the whole picture before the avatar is drawn do not reach it: lens distortion, depth of field, motion blur, and reflections in water.

Ordinary MCglTF users keep the standard glTF/MToon path. Only models Celerant explicitly requests with `RenderedGltfModel.MTOON_OVERLAY_REQUEST` enter the ToonShader queue, so MCglTF as a whole is not turned into a toon-only renderer. When ShaderPacks are off, MCglTF’s existing managed MToon pass is used.

If a `model.vrm.toon.json` v2 sidecar is present, you can author per-material or per-mesh-primitive LightMap/ramp data, separate face LightMap and shadow SDF with head forward/right, authored or explicitly generated smooth normals, normal-map tangents, metal/non-metal specular and matcap, emission, blush, depth rim, outline width texture/vertex alpha/distance scale/per-material color, and base/outline screen offsets. Celerant attempts derivation when loading a model without a sidecar. If derivation fails, standard MToon materials use the neutral fallback. See the **Optional ToonShader sidecar** section in the MCglTF README for the schema.

## Deriving sidecar data for any VRM

[`scripts/vrm_toon_assets.py`](scripts/vrm_toon_assets.py) writes a v2 sidecar and its LightMap, face SDF, ramp, and matcap textures for an arbitrary VRM, with nothing keyed to a model or to material names. The face material is taken from the mesh the VRM blink and vowel expressions drive, the head is separated from the body by the head-bone skin weights that the specification's first-person `auto` rule uses, and forward/right follow the VRM coordinate table, which is `-Z`/`+X` for VRM 0.x and `+Z`/`-X` for VRM 1.0. Where a model carries no expressions, the head-attached surface facing furthest forward is used instead, and a humanoid map that points `head` at a leaf joint is repaired to the joint that actually carries the eye, hair, and jaw joints. When no face can be identified at all, the facial SDF path is left unconfigured and reported rather than approximated with a generic effect.

[`scripts/check_vrm_corpus.py`](scripts/check_vrm_corpus.py) runs that derivation across directories of models and fails if a character's face cannot be found, if the two face SDF channels stop being complementary, if a ramp runs light-to-shadow instead of shadow-to-light, or if the lit sweep stops following the character's right axis in object space. Feature-test scenes that are not avatars are reported as skipped rather than as misses.

```bash
python3 -m venv .venv && .venv/bin/pip install pillow numpy
.venv/bin/python scripts/vrm_toon_assets.py /absolute/path/model.vrm
.venv/bin/python scripts/check_vrm_corpus.py /path/to/vrms --build /tmp/out
```

When a validated VRM has no sidecar, MCglTF derives the profile and its textures off the render thread and writes them beside the `.vrm`. If a profile already exists, Celerant reuses it unchanged. **Generate Toon assets** under **Rendering** can retry derivation and reports when no face material was identified.

### Toon styles

**Toon style** under **Rendering** picks one of three shading models: Genshin Impact (default), Zenless Zone Zero, and Arknights: Endfield. Each has its own page under **Toon style profiles**, with sliders and colors for shadow, material colors, face, highlight, rim, and outline. Changes apply at once, are saved per style, and never touch the sidecar; **Reset** on a page restores that style's defaults. Styles affect models with a toon profile while a ShaderPack is active.

The styles follow publicly documented behavior of each game's character rendering. No game code or assets are included.

The offline script estimates the face shape from horizontal slices of the mesh. Automatic generation uses the face SDF algorithm in the installed MCglTF version. Both generators produce v2 profiles.

Users must verify the licenses and terms of their VRM models and installed ShaderPacks themselves.

Celerant is distributed under AGPL-3.0-only per the repository `LICENSE`.

## Building from source

Local builds use MCglTF multiloader JARs.

```bash
./gradlew buildAll \
  -PlocalMcgltfApi=/path/mcgltf-api-26.3-26.3-2.6.0.jar \
  -PlocalMcgltfCommon=/path/mcgltf-common-26.3-26.3-2.6.0.jar \
  -PlocalMcgltfFabric=/path/MCglTF-Fabric-26.3-2.6.0.jar \
  -PlocalMcgltfNeoForge=/path/MCglTF-NeoForge-26.3-2.6.0.jar
```

CI downloads the same artifacts from the MCglTF GitHub Release or builds `mcgltf-common` if the artifact is unavailable.

## Public API

Other mods can compile against [`celerant-api`](api/README.md) and depend on the loader JAR at runtime.

```java
CelerantApi.get().localAvatar().ifPresent(handle -> { /* ... */ });
```

See [the API documentation](api/README.md) for Gradle coordinates and public types.

## Support

Start with [troubleshooting](docs/README.md#troubleshooting). Search [GitHub Issues](https://github.com/westernbear/celerant/issues) or [report a bug](https://github.com/westernbear/celerant/issues/new?template=bug.yml). See [contributing](CONTRIBUTING.md) and the [security policy](SECURITY.md) for other ways to help.

## Testing

On Linux, the full user flow runs against a real Fabric client, OneConfig, Iris, and Sodium under llvmpipe. The client GameTest opens the OneConfig screen with the real `V` binding, finds control coordinates from the Compose accessibility tree, then drives categories, file picking, numeric/text/slider/switch controls, every action button, and screen re-entry with mouse and keyboard. Invalid/valid file loads, placement, scale, expressions, avatar mode, Motion (L3/breathing/sway/spring), Multiplayer upload-without-plugin and cache clear, radial menu (`B`), first-person vanilla arm cancel, status, toon toggle, and unload are asserted via runtime status, mixin probes, and OneConfig notifications. In headless environments the real file-picker button is clicked and only the OS native dialog return value is replaced by a test mixin; the requested title and `*.vrm` filter are still checked. OS-level captures of the X11 world and control-center frames confirm the UI changes at least 40% of the window. Closing the screen must leave the Iris pipeline and ShaderPack intact.

The same client GameTest renders the same VRM with ToonShader ON/OFF/restored ON from a fixed camera. Scene and model bounds must hold, and at least 30% of model pixels that are stable across both ON frames must change only in OFF.

```bash
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew :fabric:runClientGameTest --offline
```

NeoForge smoke harness (platform + ToonShader toggle):

```bash
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew :neoforge:runClientGameTest -PirisRuntime=true --offline
```

Test VRMs and ShaderPacks are created dynamically in the run directory and are not shipped in the release JAR. When a local model is set, a same-named `.toon.json` and referenced PNGs are copied into the test run directory only.

Local VRM daylight toon rendering takes a model path from an environment variable, asserts near-noon ON/OFF/restored ON pixels, and captures 1280×720 front/back, first-person, walk, and jump rising/falling frames at morning (0), noon (6000), dusk (12500), and night (18000). That path keeps copyrighted models out of CI while still allowing local visual approval of real materials and style; it does not replace the synthetic VRM CI assertions above.

```bash
CELERANT_VISUAL_VRM=/absolute/path/model.vrm \
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runClientGameTest --offline
```

Comparison images land in `build/run/clientGameTest/screenshots/`; the model is deleted when the test ends. Local VRM/toon images are not part of the release artifact; only the two synthetic OneConfig screen captures are uploaded as main/PR CI artifacts.

### ShaderPack matrix

Run each ShaderPack in a fresh, memory-capped Minecraft process. The runner records the source and copy hashes, Iris state, entity program count, and median/p95/p99 frame times. It archives the TSV, screenshots, and log under `build/toon-evidence/` before the next pack runs. The recorder defaults to 12 samples after 5 warm-up frames; set `CELERANT_MATRIX_SAMPLES` and `CELERANT_MATRIX_WARMUP` for longer timing runs (for example `300` and `30`).

```bash
CELERANT_VISUAL_VRM=/absolute/path/model.vrm \
CELERANT_TOON_STYLE=endfield \
./scripts/toon-run-pack.sh /absolute/path/ShaderPack.zip
```

### Recording the README media

`AvatarReel` in the Fabric client GameTest records the clips above, one picture per game tick, in a generated world. `CELERANT_REEL` lists the scenes, for example `hero,styles,motions`.

```bash
CELERANT_REEL=hero,styles \
CELERANT_VISUAL_VRM=/absolute/path/model.vrm \
CELERANT_SURVEY_PACK=/absolute/path/ShaderPack.zip \
./gradlew :fabric:runClientGameTest --no-daemon --max-workers=1
```

As of 2026-12-25 on Minecraft 26.3 / Iris 1.12.3 / MCglTF 26.3-2.6.0, BSL 10.1.9, Complementary Reimagined r5.10.1, and Complementary Unbound r5.10.1 were each run in a separate fresh JVM. All three kept the source ZIP SHA-256 intact, `patched_entity_programs=0`, the pack active in ON/OFF/restored states, and a restored pixel stability of `1.000`. Median frame times with one detailed avatar at 1280x720 on an RTX 4070 SUPER, toon ON / OFF / no pack: BSL 2.6 / 7.5 / 0.6 ms, Reimagined 2.6 / 7.9 / 0.5 ms, Unbound 2.4 / 8.2 / 0.5 ms. Two visual gates of `AGENTS.md` are still open: one-pixel notches in outlines at sleeve cuffs, and rim, hair, and metal highlights that are weaker than in the reference. Shipped README and example images use only CC0 VRoid Project sample models, captured as described in [`docs/images/`](docs/images/README.md) (the Sendagaya Shino sidecar example remains under [`docs/examples/sendagaya-shino/`](docs/examples/sendagaya-shino/)); copyrighted models stay in local-only validation runs.

Local MCglTF builds override Maven during capture and GameTest:

```bash
./gradlew :fabric:runClientGameTest --offline \
  -PlocalMcgltfApi=... -PlocalMcgltfCommon=... -PlocalMcgltfFabric=...
```

## CI and releases

The main branch and pull requests run `:common:test`, `:fabric:runClientGameTest`, and `:neoforge:runClientGameTest`. Create a release from a clean, synced `main` branch:

```bash
./scripts/release.sh 1.3.2
```

The Release workflow for `v*` tags builds and tests each loader in parallel jobs, uploads separate Actions artifacts (`celerant-fabric-*`, `celerant-neoforge-*`, `celerant-api-*`), then publishes the main **Celerant-Fabric**, **Celerant-NeoForge**, and **celerant-api** JARs (no sources/javadoc) with SHA-256 checksums on the GitHub Release.
