Play as your own VRM avatar in Minecraft Java. Celerant imports self-contained `.vrm` models from VRoid Studio or any VRM 0.x / 1.0 tool and uses them as your local player model on **Fabric** and **NeoForge** for **Minecraft 26.3**. The optional **Paper 26.3** relay lets clients share avatars with other players on a server.

![A default Minecraft player runs through a cherry grove and turns into a VRM avatar](https://raw.githubusercontent.com/westernbear/celerant/feat/minecraft-26.3/docs/images/hero.webp)

## Shaded like the games you know

Three styles after **Genshin Impact**, **Zenless Zone Zero**, and **Arknights: Endfield**, on top of the ShaderPack you already use. The shadow crosses the face with the sun.

![The same avatar with BSL alone and in the three toon styles while the sun crosses the sky](https://raw.githubusercontent.com/westernbear/celerant/feat/minecraft-26.3/docs/images/styles.webp)

Every style has its own page of sliders and colors. Drag one and the avatar changes at once.

![Outline width, shadow tint, and saturation of the avatar change while their sliders move](https://raw.githubusercontent.com/westernbear/celerant/feat/minecraft-26.3/docs/images/tuning.webp)

## Moves like a person

Feet land on every stair. Hands climb, swim, draw the bow, and hold the reins.

![Nine clips of the avatar: stairs, running, leaping, climbing, swimming, gliding, sword combos, a bow, and riding](https://raw.githubusercontent.com/westernbear/celerant/feat/minecraft-26.3/docs/images/motions.webp)

The same stairs and the same run, before and after 1.7:

![The old vanilla poses next to the new motions on stairs and while sprinting](https://raw.githubusercontent.com/westernbear/celerant/feat/minecraft-26.3/docs/images/motion-before-after.webp)

Wave, clap, bow, or dance from the radial menu.

![Ten emotes: wave, cheer, clap, dance, stretch, bow, laugh, think, spin, and sleep](https://raw.githubusercontent.com/westernbear/celerant/feat/minecraft-26.3/docs/images/emotes.webp)

## Belongs in the scene

It takes the color of the sunset, the dark of the night, and the glow of a fire, and warms its hands there.

![A full Minecraft day passes around the avatar](https://raw.githubusercontent.com/westernbear/celerant/feat/minecraft-26.3/docs/images/day.webp)

![The avatar warms its hands at a campfire at night](https://raw.githubusercontent.com/westernbear/celerant/feat/minecraft-26.3/docs/images/campfire.webp)

## Works with your ShaderPack

No pack is patched and none needs its own setting. 24 of 27 popular Modrinth packs passed a check in December 2026.

![The avatar in twelve ShaderPacks](https://raw.githubusercontent.com/westernbear/celerant/feat/minecraft-26.3/docs/images/shaderpacks.webp)

## Any VRM will do

Export from VRoid Studio, pick the file, play. Toon materials are made for you on the first load.

![Six different VRM avatars wave in Minecraft](https://raw.githubusercontent.com/westernbear/celerant/feat/minecraft-26.3/docs/images/avatars.webp)

## Light on your frame time

![Median frame time before and after 1.7: 14.5 to 0.6 ms without a ShaderPack, 13.4 to 7.5 ms with BSL and the toon shader off, 3.4 to 2.6 ms with it on](https://raw.githubusercontent.com/westernbear/celerant/feat/minecraft-26.3/docs/images/performance.png)

*All pictures are taken in the game. Models: Sendagaya Shino and other VRoid Project samples, [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/). ShaderPack: BSL 10.1.9 unless labeled.*

## Everything it does

- Use a VRM 0.x or 1.0 model as your player avatar in first and third person.
- Motions made for a human body for walking, running, stopping, jumping, landing, climbing, swimming, gliding, flying, riding, fighting, and more, with feet on every stair and hands on the block being used.
- Held items and elytra are drawn on the avatar, and it reacts to creatures, campfires, villagers, cold, and hits.
- Spring bone simulation with gravity, stiffness, drag, and sphere/capsule colliders.
- Place an avatar in the world to preview its scale, expressions, and materials.
- Iris-compatible toon shading with authored or automatically generated material profiles, face SDF, ramps, rim light, outlines, and metal/matcap response.
- Toon styles after Genshin Impact, Zenless Zone Zero, and Arknights: Endfield, each with its own page of live sliders and colors for shadow, face, highlight, rim, and outline.
- OneConfig control center: press `V` in game to load, place, style, or unload an avatar.
- Commands: `/celerant vrm load`, `avatar`, `here`, `unload`, and related subcommands.
- Optional Paper 26.3 relay for shared avatars on multiplayer servers.
- Warudo-style local features: expression hotkeys, idle presets, one-shot emotes, wind-driven spring bones, motion recording/playback, scene presets, prop attachment, and sound/music cues.
- VMC Protocol / OSC mocap input with rest-pose calibration for external tracking apps.
- Minecraft chat, Twitch chat, Twitch channel-point redemptions, and YouTube live chat as Blueprint triggers.
- HTTP MJPEG virtual camera output (`/celerant vcam`) for OBS, Streamlabs, or any browser.
- Blueprint rules with chat, interval, manual, and redemption triggers, an in-game command builder, and a visual node editor.
- Environment, camera, and post-processing Blueprint actions (`command`, `title`, `camera`, `toon_bloom`, and more).

> **Streaming integrations note:** Twitch channel-point redemptions and YouTube OAuth live chat have not been directly tested in this release. If you encounter any errors, please report them on the [issue tracker](https://github.com/westernbear/celerant/issues) with the relevant log output.

## Requirements

- **Minecraft Java 26.3** and **Java 25**.
- **Fabric Loader 0.19.5+** or **NeoForge 26.3.0.119+**.
- **MCglTF 26.3-2.6.0 (Celerant-compatible build)** for both loaders. Download it from the [MCglTF with VRM CurseForge project](https://www.curseforge.com/minecraft/mc-mods/mcgltf-with-vrm) (Files tab); other MCglTF builds do not include the ToonShader API Celerant needs.
- **Paper 26.3** and **Java 25** for the optional server relay.

### Fabric

Install these alongside `Celerant-Fabric-*.jar`:

- [Fabric API](https://modrinth.com/mod/fabric-api)
- [Iris](https://modrinth.com/mod/iris) with [Sodium](https://modrinth.com/mod/sodium)
- [OneConfig](https://modrinth.com/mod/oneconfig)
- [MCglTF Fabric 26.3-2.6.0](https://www.curseforge.com/minecraft/mc-mods/mcgltf-with-vrm)

Fabric requires Iris and OneConfig for startup. ShaderPacks can stay disabled when loading an avatar.

### NeoForge

Install `Celerant-NeoForge-*.jar` with [MCglTF NeoForge 26.3-2.6.0](https://www.curseforge.com/minecraft/mc-mods/mcgltf-with-vrm).

[Iris](https://modrinth.com/mod/iris) and [Sodium](https://modrinth.com/mod/sodium) are optional and only needed for toon shading with a ShaderPack.

## Installation

Download the client JAR for your loader from the **Files** tab and place it in the instance's `mods` folder with the dependencies above. The Paper JAR goes in the server's `plugins/` folder.

### Fabric

1. Enter a world and press `V` to open the **Celerant VRM** control center.
2. Under **VRM model**, choose a self-contained `.vrm` file and select **Load selected VRM**.
3. Enable **Replace local player** under **Avatar**, then switch to third person with `F5`.

### NeoForge

1. Put your avatar in `celerant/models/` inside the Minecraft instance directory.
2. Run `/celerant vrm load avatar.vrm` and `/celerant vrm avatar true`.
3. Switch to third person with `F5`.

### Paper

The Paper plugin is optional and only needed for shared avatars.

1. Download the Paper JAR from the **Files** tab and place it in the server's `plugins/` folder.
2. Restart the server.
3. Clients with Celerant installed can share avatars through the relay. Clients without the mod ignore the channels.

The relay stores only opaque ciphertext and never writes plaintext VRM data.

See the [player guide](https://github.com/westernbear/celerant/blob/main/docs/README.md) for the full walkthrough, troubleshooting, and multiplayer scope.

## Try a sample avatar

The screenshots show **Sendagaya Shino**, a **VRoid Project** sample avatar released under [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/). Download the CC0 sample from [OpenGameArt](https://opengameart.org/content/vroid-studio-cc0-models) (`sendagaya_shino.zip`), extract the `.vrm`, and load it in Minecraft. Rename it to `avatar.vrm` if you follow the NeoForge commands above. Shipped Celerant images use only CC0 models; load only models whose license you have verified.

## Avatar compatibility

- VRM 0.x and VRM 1.0 humanoid models with at least `hips`, `spine`, `head`, both upper/lower arms and hands, and both upper/lower legs and feet (15 joints) in a valid hierarchy.
- Assets must be self-contained. Directory escapes, symlink escapes, files over 256 MiB, and glTF assets that need external references are rejected.
- Humanoid-node glTF matrices are supported when they decompose losslessly to TRS.
- VRM first-person annotations hide head meshes, and a non-zero VRM0 `firstPersonBoneOffset` is converted to the Minecraft eye anchor.
- Vanilla armor and capes are hidden in avatar mode.

Celerant does not bundle avatars. You are responsible for the license and terms of the models you load.

## Toon shading

With Iris active, Celerant draws the avatar through MCglTF's separate ToonShader path and composites it over the ShaderPack scene. It does not modify, store, or redistribute ShaderPack ZIPs, GLSL, or G-buffer data, and unknown ShaderPack storage formats are never guessed.

If a model has no `model.vrm.toon.json` sidecar, Celerant derives one and its LightMap, face SDF, ramp, and matcap textures beside the `.vrm` on load. Existing profiles are used unchanged. The **Toon style** setting and its per-style pages change the look live, without rewriting files. **Generate Toon assets** under **Rendering** can retry derivation and reports when no face material was identified.

The toon pass uses no pack-specific code. In December 2026, 24 of 27 popular Modrinth packs were checked with it on Iris 1.12.3, from noon to night, in caves, and under water. Iris itself could not run the other three: Body Camera Shader 1.6.2, BVS 1.9.3, and Bloop 1.8.0-Alpha-3. The avatar follows the light around it, casts the pack's shadow, and is covered by water and glass. Lens distortion, depth of field, motion blur, and water reflections of a pack do not include the avatar.

ShaderPacks are optional; without one, MCglTF's standard MToon rendering is used.

## Multiplayer

Avatar replacement is client-side and works on ordinary servers. Shared avatar visibility requires a Celerant client (Fabric or NeoForge) plus the optional Paper 26.3 relay; install the Paper JAR from the **Files** tab on the server. Clients without the mod ignore its plugin channels.

## Links

- [Source code](https://github.com/westernbear/celerant)
- [Player guide](https://github.com/westernbear/celerant/blob/main/docs/README.md)
- [Changelog](https://github.com/westernbear/celerant/blob/main/CHANGELOG.md)
- [Issue tracker](https://github.com/westernbear/celerant/issues)
- [Public API for mod developers](https://github.com/westernbear/celerant/blob/main/api/README.md)

## License and credits

Celerant is licensed under [AGPL-3.0-only](https://github.com/westernbear/celerant/blob/main/LICENSE).

- Sample avatar: **Sendagaya Shino** by the VRoid Project, CC0 1.0.
- Built with the [MCglTF with VRM CurseForge project](https://www.curseforge.com/minecraft/mc-mods/mcgltf-with-vrm), [Iris](https://modrinth.com/mod/iris), and [OneConfig](https://modrinth.com/mod/oneconfig).
- Not affiliated with Mojang, Microsoft, pixiv, VRoid, or any ShaderPack author.
