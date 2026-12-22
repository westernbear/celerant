# Warudo feature parity in Celerant

Research baseline: the [Warudo Handbook](https://docs.warudo.app/docs/) (Introduction, Motion Capture,
Assets, Blueprints, Modding, Scripting) reviewed on 2026-12-22. Celerant is a Minecraft client avatar
mod, so this document separates features recreated locally in Minecraft from desktop-only systems that
cannot be ported faithfully.

## Status summary

| Warudo area | Warudo features | Celerant status |
| --- | --- | --- |
| Character | VRM / `.warudo` loading, expressions, idle animations, 500+ motion library | VRM 0.x/1.0 loading, single + multi-expression mix, procedural locomotion + idle/breathing/sway, idle presets (`default`, `relaxed`, `energetic`, `sleepy`, `shy`), and one-shot emotes (`wave`, `cheer`, `bow`, `nod`, `dance`, `clap`, `stretch`, `think`, `laugh`, `sleep`, `spin`). `.warudo`/Unity assets and a bundled 500-clip library are not portable. |
| Motion capture | MediaPipe, OpenSeeFace, iFacialMocap, Leap Motion, SteamVR, VMC, mocopi, Rokoko, Xsens, Virdyn, Noitom, StretchSense, MotionBuilder, Vicon, OptiTrack, Chingmu | VMC Protocol UDP receiver (`/VMC/Ext/Bone/Pos`, `/VMC/Ext/Blend/Val`, `/VMC/Ext/Blend/Clear`) with first-sample rest calibration, plus generic `/celerant/*` OSC commands for expressions, emotes, wind, avatar, scenes, and motions. Dedicated tracker SDKs and hardware drivers are not portable. |
| Physics | Pendulum physics, colliders, wind | Spring bones (UniVRM Verlet) with sphere/capsule colliders, shared collider worlds, and a configurable Wind asset (strength + direction) that pushes spring chains. |
| Assets | Character, Prop, Tail, Environment, Keyboard/Trackpad, Lights, Wind, Camera, VMC Sender, Music Player, Screen, Anchor, Motion Recorder, Motion Player, Director, NiloToon Volume, NiloToon Character Controller, Post Processing Volume | Prop attachment (`celerant/props/*.glb/.gltf/.vrm` rendered on a humanoid bone with offset/rotation/scale), Wind, Motion Recorder/Player, Scene save/load, Sound/Music cue playback, and idle presets. Custom environments, screens, lights, post-processing volumes, director, and NiloToon volumes are desktop-renderer features and are not applicable to Minecraft's renderer. |
| Blueprints | Node graph scripting, expression hotkeys, chat/redeem interactions, one-shot overlays, prop interactions | Declarative Blueprint rules (`celerant/blueprints/*.json`) with chat, interval, and manual triggers and expression, emote, idle, avatar, wind, scene, motion, sound/music, prop, and nested blueprint actions. In-game command builder (`create`, `add-chat`, `add-interval`, `add-manual`, `delete`). Expression cycle/clear hotkeys (`K`/`L`). A visual node editor is not included. |
| Streaming interaction | Twitch/YouTube chat, redeems, channel points, alerts, overlays | Incoming Minecraft player chat and a read-only Twitch IRC chat connection feed Blueprint chat triggers. YouTube OAuth/API and Twitch redeem/channel-point APIs are not included. |
| Output | Virtual camera, NDI, Spout, window capture, transparent background | Not applicable inside Minecraft; the game window is the output. |
| Modding | Unity Mod SDK, `.warudo` character/prop/environment/particle mods | Not portable. Celerant keeps its public `celerant-api` module (`VrmAvatarHandle`: expression mix, pose override, skeleton profile, spring-bone toggle, emotes, idle presets, wind) as the extension surface. |
| Scripting | C# plugin SDK, scripting API, mixins, DMX | Not portable. Blueprint JSON rules and the Java API cover local automation/extension cases. |
| UI | Editor/main windows, gizmos, asset inspector, scene save/load | OneConfig control center, radial menu, and `/celerant` client commands. Scene presets are saved under `celerant/scenes/`. |

## Commands

All commands are client-side and work on Fabric and NeoForge.

```text
/celerant emote list
/celerant emote <wave|cheer|bow|nod|dance|clap|stretch|think|laugh|sleep|spin>
/celerant emote stop

/celerant idle list
/celerant idle <default|relaxed|energetic|sleepy|shy>

/celerant motion record start <name>
/celerant motion record stop
/celerant motion play <name>
/celerant motion stop
/celerant motion list

/celerant scene save <name>
/celerant scene load <name>
/celerant scene list

/celerant sound play <id> [volume] [pitch] [loop]
/celerant sound stop

/celerant prop load <file> [bone]
/celerant prop attach <bone>
/celerant prop scale <value>
/celerant prop offset <x> <y> <z>
/celerant prop rotate <x> <y> <z>
/celerant prop clear
/celerant prop info

/celerant wind <x> <y> <z>
/celerant wind off

/celerant vmc status
/celerant vmc start <port>
/celerant vmc stop
/celerant vmc calibrate

/celerant stream status
/celerant stream twitch <channel>
/celerant stream stop

/celerant blueprint list
/celerant blueprint status
/celerant blueprint reload
/celerant blueprint trigger <name>
/celerant blueprint chat <message>
/celerant blueprint create <name>
/celerant blueprint add-chat <name> <match> <action>
/celerant blueprint add-interval <name> <seconds> <action>
/celerant blueprint add-manual <name> <action>
/celerant blueprint delete <name>
```

Key bindings: `K` cycles expressions, `L` clears the active expression, `B` opens the radial menu
(which includes an Emote slice), and `V` opens the Celerant control center.

## VMC / OSC input

Enable `Input → VMC receiver` (default off) and set the UDP port (default `39539`), or run
`/celerant vmc start <port>`. Supported incoming messages:

- `/VMC/Ext/Bone/Pos`: bone name, position, rotation quaternion. The first sample per bone is stored
  as rest; later samples become rest-relative deltas applied on top of locomotion. Run
  `/celerant vmc calibrate` to recapture the rest pose.
- `/VMC/Ext/Blend/Val`: blend shape name and weight, applied through multi-expression mixing.
- `/VMC/Ext/Blend/Clear`: clears VMC-driven expressions.
- `/celerant/expression <name> <weight>`, `/celerant/clear_expression`, `/celerant/emote <id>`,
  `/celerant/stop_emote`, `/celerant/wind <x> <y> <z>`, `/celerant/avatar <0|1>`,
  `/celerant/scene <name>`, `/celerant/motion <name>`.

## Props

Place self-contained `.glb`, `.gltf`, or `.vrm` files in `<gameDir>/celerant/props/`. External buffer
and image URIs are rejected. Load with `/celerant prop load <file> [bone]`, then tune with
`/celerant prop attach`, `scale`, `offset`, and `rotate`. Props are rendered after the avatar using
the bone's world transform.

## Sound and music cues

`/celerant sound play <id> [volume] [pitch] [loop]` plays any sound available in Minecraft's client
sound manager (for example `minecraft:block.note_block.bell` or `music_disc.pigstep`). Looping cues are
tracked and stopped by `/celerant sound stop` or on disconnect.

## Wind configuration

`Motion → Wind` enables wind, `Wind strength` sets acceleration (0–10), and `Wind direction` sets the
world-space X/Z direction in degrees. Wind is added to the spring-bone solver as a per-step
acceleration alongside gravity, so cloth and hair react even when gravity power is zero.

## Blueprint file format

Files live in `<gameDir>/celerant/blueprints/<name>.json`:

```json
{
  "version": 1,
  "name": "chat_interactions",
  "rules": [
    {
      "trigger": { "type": "chat", "match": "wave" },
      "actions": [
        { "type": "expression", "name": "happy", "weight": 1.0 },
        { "type": "emote", "name": "wave" }
      ]
    },
    {
      "trigger": { "type": "interval", "seconds": 30 },
      "actions": [
        { "type": "wind", "x": 1.5, "y": 0, "z": 0 }
      ]
    },
    {
      "trigger": { "type": "manual" },
      "actions": [
        { "type": "scene_load", "name": "stream" }
      ]
    }
  ]
}
```

Triggers: `chat` (case-insensitive substring match), `interval` (seconds), `manual`.

Actions: `expression` (`name`, optional `weight`), `clear_expression`, `emote`, `stop_emote`,
`idle`, `toggle_avatar`, `avatar` (`name` = `on`/`off`), `wind` (`x`,`y`,`z`), `scene_save`,
`scene_load`, `motion_play`, `motion_stop`, `motion_record_start`, `motion_record_stop`,
`sound` (`name`, optional volume/pitch via `a`/`b`), `music`, `stop_sound`, `prop_bone`,
`prop_clear`, `blueprint_trigger`.

Compact action specs for the in-game builder: `emote:wave`, `expression:happy@0.5`, `wind:1,0,0`,
`sound:minecraft:entity.player.levelup@0.8@1.2`, `scene_load:stream`, `motion_play:clip`,
`idle:relaxed`, `avatar:on`, `toggle_avatar`, `clear_expression`.

## Motion clips

Recorded clips are saved as JSON under `celerant/motions/<name>.json` with timestamped per-bone
normalized quaternion deltas. Playback loops and blends with normalized lerp on top of the current
locomotion/pose layer.

## Remaining non-portable Warudo features

These are tied to Warudo's desktop Unity renderer or third-party accounts/hardware and have no
faithful Minecraft equivalent: dedicated face/body mocap SDKs and hardware drivers, Unity `.warudo`
mod SDK, C# scripting/mixins, Twitch redeems/channel points and YouTube OAuth APIs, virtual
camera/NDI/Spout output, desktop scene assets (environment models, screens, lights, post-processing
volumes, director, NiloToon volumes), and a visual Blueprint node editor.
