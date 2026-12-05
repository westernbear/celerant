Play as your own VRM avatar in Minecraft Java. Celerant imports self-contained `.vrm` models from VRoid Studio or any VRM 0.x / 1.0 tool and uses them as your local player model on **Fabric** and **NeoForge** for **Minecraft 26.2**. The optional **Paper 26.2** relay lets clients share avatars with other players on a server.

![Sendagaya Shino standing in Minecraft with the Endfield toon style](https://cdn.modrinth.com/data/ff5U1PHn/images/3ee121b8e374c26fe5496f92767f54064fb2ca10.png)

## Features

- Use a VRM 0.x or 1.0 model as your player avatar in first and third person.
- Minecraft walk, sprint, jump, crouch, ride, swim, attack, and elytra poses are retargeted to the VRM humanoid rig.
- Spring bone simulation with gravity, stiffness, drag, and sphere/capsule colliders.
- Place an avatar in the world to preview its scale, expressions, and materials.
- Iris-compatible toon shading with authored or automatically generated material profiles, face SDF, ramps, rim light, outlines, and metal/matcap response.
- Toon styles: `genshin`, `zenless-zone-zero` (`zzz`), and `endfield`.
- OneConfig control center: press `V` in game to load, place, style, or unload an avatar.
- Commands: `/celerant vrm load`, `avatar`, `here`, `unload`, and related subcommands.
- Optional Paper 26.2 relay for shared avatars on multiplayer servers.

![Walk and jump poses applied to the VRM rig](https://cdn.modrinth.com/data/ff5U1PHn/images/f11f6d69eea76e6eae1e737ffd0903f84886f72b.png)

## Requirements

- **Minecraft Java 26.2** and **Java 25**.
- **Fabric Loader 0.19.3+** or **NeoForge 26.2.0.1-beta+**.
- **MCglTF 26.2-2.4.0 (Celerant-compatible build)** for both loaders. Use the JARs from the [westernbear/MCglTF release](https://github.com/westernbear/MCglTF/releases/tag/v26.2-2.4.0); other MCglTF builds do not include the ToonShader API Celerant needs.
- **Paper 26.2** and **Java 25** for the optional server relay.

### Fabric

Install these alongside `Celerant-Fabric-*.jar`:

- [Fabric API](https://modrinth.com/mod/fabric-api)
- [Iris](https://modrinth.com/mod/iris) with [Sodium](https://modrinth.com/mod/sodium)
- [OneConfig](https://modrinth.com/mod/oneconfig)
- [MCglTF Fabric 26.2-2.4.0](https://github.com/westernbear/MCglTF/releases/tag/v26.2-2.4.0)

Fabric requires Iris and OneConfig for startup. ShaderPacks can stay disabled when loading an avatar.

### NeoForge

Install `Celerant-NeoForge-*.jar` with [MCglTF NeoForge 26.2-2.4.0](https://github.com/westernbear/MCglTF/releases/tag/v26.2-2.4.0).

[Iris](https://modrinth.com/mod/iris) and [Sodium](https://modrinth.com/mod/sodium) are optional and only needed for toon shading with a ShaderPack.

## Installation

Download the client JAR for your loader from the **Versions** tab and place it in the instance's `mods` folder with the dependencies above. The Paper JAR goes in the server's `plugins/` folder.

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

1. Download the Paper JAR from the **Versions** tab and place it in the server's `plugins/` folder.
2. Restart the server.
3. Clients with Celerant installed can share avatars through the relay. Clients without the mod ignore the channels.

The relay stores only opaque ciphertext and never writes plaintext VRM data.

See the [player guide](https://github.com/westernbear/celerant/blob/main/docs/README.md) for the full walkthrough, troubleshooting, and multiplayer scope.

## Try a sample avatar

The screenshots use **Sendagaya Shino** by the VRoid Project, released under [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/). Download it from [OpenGameArt](https://opengameart.org/content/vroid-studio-cc0-models), extract the ZIP, and load the contained `.vrm`. Rename it to `avatar.vrm` if you follow the NeoForge commands above.

## Avatar compatibility

- VRM 0.x and VRM 1.0 humanoid models with at least `hips`, `spine`, `head`, both upper/lower arms and hands, and both upper/lower legs and feet (15 joints) in a valid hierarchy.
- Assets must be self-contained. Directory escapes, symlink escapes, files over 256 MiB, and glTF assets that need external references are rejected.
- Humanoid-node glTF matrices are supported when they decompose losslessly to TRS.
- VRM first-person annotations hide head meshes, and a non-zero VRM0 `firstPersonBoneOffset` is converted to the Minecraft eye anchor.
- Vanilla armor, held items, capes, and elytra render layers are hidden in avatar mode; their poses still drive the VRM rig.

Celerant does not bundle avatars. You are responsible for the license and terms of the models you load.

## Toon shading

With Iris active, Celerant draws the avatar through MCglTF's separate ToonShader path and composites it over the ShaderPack scene. It does not modify, store, or redistribute ShaderPack ZIPs, GLSL, or G-buffer data, and unknown ShaderPack storage formats are never guessed.

If a model has no `model.vrm.toon.json` sidecar, Celerant derives one and its LightMap, face SDF, ramp, and matcap textures beside the `.vrm` on load. Existing profiles keep their textures and receive the selected numeric toon style. **Generate Toon assets** under **Rendering** can retry derivation and reports when no face material was identified.

ShaderPacks are optional; without one, MCglTF's standard MToon rendering is used.

## Multiplayer

Avatar replacement is client-side and works on ordinary servers. Shared avatar visibility requires a Celerant client (Fabric or NeoForge) plus the optional Paper 26.2 relay; install the Paper JAR from the **Versions** tab on the server. Clients without the mod ignore its plugin channels.

## Links

- [Source code](https://github.com/westernbear/celerant)
- [Player guide](https://github.com/westernbear/celerant/blob/main/docs/README.md)
- [Changelog](https://github.com/westernbear/celerant/blob/main/CHANGELOG.md)
- [Issue tracker](https://github.com/westernbear/celerant/issues)
- [Public API for mod developers](https://github.com/westernbear/celerant/blob/main/api/README.md)

## License and credits

Celerant is licensed under [AGPL-3.0-only](https://github.com/westernbear/celerant/blob/main/LICENSE).

- Sample avatar: **Sendagaya Shino** by the VRoid Project, CC0 1.0.
- Built with the [Celerant-compatible MCglTF build](https://github.com/westernbear/MCglTF), [Iris](https://modrinth.com/mod/iris), and [OneConfig](https://modrinth.com/mod/oneconfig).
- Not affiliated with Mojang, Microsoft, pixiv, VRoid, or any ShaderPack author.
