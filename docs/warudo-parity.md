# Warudo feature parity in Celerant

Research baseline: the [Warudo Handbook](https://docs.warudo.app/docs/) (Introduction, Motion Capture,
Assets, Blueprints, Modding, Scripting) reviewed on 2026-12-22. Celerant is a Minecraft client avatar
mod, so this document separates features that can be recreated locally in Minecraft from desktop-only
systems that cannot be ported faithfully.

## Status summary

| Warudo area | Warudo features | Celerant status |
| --- | --- | --- |
| Character | VRM / `.warudo` loading, expressions, idle animations, 500+ motion library | VRM 0.x/1.0 loading, expressions (single + multi-expression mix), procedural locomotion + idle/breathing/sway, procedural one-shot emotes (`wave`, `cheer`, `bow`, `nod`, `dance`). `.warudo`/Unity assets and a bundled animation library are not portable. |
| Motion capture | MediaPipe, OpenSeeFace, iFacialMocap, Leap Motion, SteamVR, VMC, mocopi, Rokoko, Xsens, Virdyn, Noitom, StretchSense, MotionBuilder, Vicon, OptiTrack, Chingmu | Not implemented. Hardware/tracker SDKs do not exist inside Minecraft. The API already exposes pose override and skeleton profile hooks for future VMC/OSC bridges. |
| Physics | Pendulum physics, colliders, wind | Spring bones (UniVRM Verlet) with sphere/capsule colliders, shared collider worlds, and a configurable Wind asset (strength + direction) that pushes spring chains. |
| Assets | Character, Prop, Tail, Environment, Keyboard/Trackpad, Lights, Wind, Camera, VMC Sender, Music Player, Screen, Anchor, Motion Recorder, Motion Player, Director, NiloToon Volume, NiloToon Character Controller, Post Processing Volume | Wind, Motion Recorder/Player, Scene save/load, and local camera/vanilla world are available. Props, custom environments, screens, lights, post-processing volumes, director, and NiloToon volumes are desktop-renderer features and are not applicable to Minecraft's renderer. |
| Blueprints | Node graph scripting, expression hotkeys, chat/redeem interactions, one-shot overlays, prop interactions | Lightweight declarative Blueprint rules (`celerant/blueprints/*.json`): chat, interval, and manual triggers with expression, emote, avatar, wind, scene, and motion actions. Expression cycle/clear hotkeys (`K`/`L`) are built in. A visual node editor is not included. |
| Streaming interaction | Twitch/YouTube chat, redeems, channel points, alerts, overlays | Incoming Minecraft player chat feeds the Blueprint chat trigger, which is the closest local analog. Twitch/YouTube OAuth and APIs are out of scope. |
| Output | Virtual camera, NDI, Spout, window capture, transparent background | Not applicable inside Minecraft; the game window is the output. |
| Modding | Unity Mod SDK, `.warudo` character/prop/environment/particle mods | Not portable. Celerant keeps its public `celerant-api` module (`VrmAvatarHandle`, expression mix, pose override, skeleton profile, spring-bone toggle) as the extension surface. |
| Scripting | C# plugin SDK, scripting API, mixins, DMX | Not portable. Blueprint JSON rules cover the common trigger/action automation cases. |
| UI | Editor/main windows, gizmos, asset inspector, scene save/load | OneConfig control center, radial menu, and `/celerant` client commands. Scene presets are saved under `celerant/scenes/`. |

## Commands added for Warudo-style features

All commands are client-side and work on Fabric and NeoForge.

```text
/celerant emote list
/celerant emote <wave|cheer|bow|nod|dance>
/celerant emote stop

/celerant motion record start <name>
/celerant motion record stop
/celerant motion play <name>
/celerant motion stop
/celerant motion list

/celerant scene save <name>
/celerant scene load <name>
/celerant scene list

/celerant blueprint list
/celerant blueprint status
/celerant blueprint reload
/celerant blueprint trigger <name>
/celerant blueprint chat <message>
```

Key bindings: `K` cycles expressions, `L` clears the active expression, `B` opens the radial menu
(which includes an Emote slice), and `V` opens the Celerant control center.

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
`toggle_avatar`, `avatar` (`name` = `on`/`off`), `wind` (`x`,`y`,`z`), `scene_save`, `scene_load`,
`motion_play`, `motion_stop`, `motion_record_start`, `motion_record_stop`.

## Motion clips

Recorded clips are saved as JSON under `celerant/motions/<name>.json` with timestamped per-bone
normalized quaternion deltas. Playback loops and blends with normalized lerp on top of the current
locomotion/pose layer.

## Next stages

1. VMC/OSC input bridge feeding `VrmAvatarHandle.setPose` for external face/body tracking.
2. Prop attachment (custom glTF/VRM props attached to humanoid bones).
3. Sound/music cues and richer idle/overlay animation presets.
4. Blueprint editor UI or in-game command builder for the JSON rules.
