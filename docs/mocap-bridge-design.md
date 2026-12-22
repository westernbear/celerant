# Mocap hardware/software bridge design

Status: design document only. No proprietary mocap SDK is bundled in Celerant.

## Goal

Let external motion-capture software (webcam face/body tracking, phone trackers, VMC senders,
hardware mocap suites) drive a Celerant VRM avatar without shipping vendor SDKs or hardware drivers
inside Minecraft.

Celerant already implements the first adapter: a VMC Protocol / OSC UDP receiver
(`client/vmc/VmcBridge`, `VmcState`, `OscCodec`). This document defines the general bridge design for
the remaining Warudo mocap integrations: MediaPipe, OpenSeeFace, iFacialMocap / FaceMotion3D, RhyLive,
SteamVR, Leap Motion, Sony mocopi, Rokoko, Xsens MVN, Virdyn, Noitom Axis, StretchSense, Autodesk
MotionBuilder, Vicon Shogun, OptiTrack Motive, and Chingmu Avatar.

## Architecture

```
External tracker app / hardware
        │  (VMC, OSC, WebSocket, local file, or vendor app bridge)
        ▼
Celerant input adapter (per protocol, client side, off render thread)
        │  normalize into PoseFrame / BlendFrame / RootFrame
        ▼
Calibration + retarget layer (VmcState-style rest pose, bone-name mapping, units)
        │
        ├─► VrmAvatarHandle.setPose(...) / setExpressions(...)   (existing API)
        ├─► VrmRuntime external pose rotations + expression mix
        └─► Blueprint triggers/actions (e.g. on tracking lost, on gesture)
```

### Adapter categories

1. **Network protocol adapters (preferred)**
   - VMC Protocol over UDP: already supported (`/VMC/Ext/Bone/Pos`, `/VMC/Ext/Blend/Val`,
     `/VMC/Ext/Blend/Clear`).
   - Generic OSC over UDP: already supported for `/celerant/*` commands.
   - Vendor bridge apps that already expose VMC/OSC (mocopi, Rokoko, Xsens, Virdyn, Noitom, Vicon,
     OptiTrack, MotionBuilder, Chingmu, SteamVR via VMC) need no new Minecraft-side SDK: users run
     the vendor app and point it at Celerant's UDP port.
   - WebSocket adapters (for example a local browser helper) are added only when a vendor exposes a
     documented local WebSocket API.

2. **Local helper process adapters**
   - MediaPipe / OpenSeeFace / Leap Motion / StretchSense / iFacialMocap can run as a small helper
     process on the same machine that converts the tracker output into VMC or OSC frames.
   - The helper is optional and user-installed. Celerant documents the frame contract and does not
     redistribute the tracker runtime or models.

3. **Direct file replay adapters**
   - Recorded mocap takes (BVH / VMD / custom JSON) can be imported as Celerant Motion Clips
     (`celerant/motions/*.json`) and replayed with `/celerant motion play`.

## Normalized frame contract

```text
PoseFrame:
  timestampSeconds: float
  bones: map<canonical humanoid bone, quaternion (x, y, z, w)>
  rootTranslation: optional [x, y, z]
  trackingValid: boolean

BlendFrame:
  timestampSeconds: float
  weights: map<VRM expression/blend-shape name, 0..1>
```

- Bone names use VRM humanoid names (`hips`, `spine`, `chest`, `upperChest`, `neck`, `head`, eyes,
  shoulders, arms, hands, legs, feet, toes). Incoming vendor names are normalized by a
  case-insensitive canonical map; unknown bones are ignored rather than guessed.
- First valid sample per bone is stored as the rest pose (calibration). Later samples are emitted as
  rest-relative quaternion deltas (`current * inverse(rest)`) and applied on top of Celerant's
  locomotion/idle layer, matching the current `VmcState` behavior.
- Expression weights go through `VrmRuntime.setExpressionMix` so VRM 1.0 override rules and binary
  expressions are respected.
- Tracking loss (no packet for a configurable timeout, default 2 seconds) clears the external pose
  and VMC-driven expression weights instead of freezing the avatar.

## Threading and performance

- Network adapters bind only on explicit enable (config or `/celerant vmc start`).
- Socket reads and JSON parsing run on a daemon thread; state changes are applied on the client
  thread via `Minecraft.getInstance().execute(...)`.
- Pose frames are throttled to at most once per client tick or per received bone batch; expression
  maps are only re-applied when a blend value changes.
- All public adapter entry points validate packet sizes (UDP <= 65 KiB), finite floats, and ignore
  malformed packets without killing the receiver thread.

## Security

- Listeners are off by default and bind to localhost/UDP as configured; no cloud upload.
- No arbitrary code execution: adapters only accept numeric pose/blend data and a fixed command
  allow-list.
- Blueprint actions triggered from external input are limited to the same local actions as manual
  commands (no shell/network commands).
- Vendor tokens are read from environment variables, never written into blueprint or scene files.

## Implementation phases

1. **Done**: VMC/OSC UDP adapter with rest calibration, expression mix, and `/celerant/*` commands.
2. **Phase 2**: Adapter interface extraction (`PoseInputAdapter`) shared by VMC, WebSocket helpers, and
   file replay; add tracking-loss timeout and per-adapter enable/status commands.
3. **Phase 3**: Helper-process examples (documented protocol only) for MediaPipe/OpenSeeFace face
   tracking and Leap Motion hand tracking, emitting VMC frames to Celerant.
4. **Phase 4**: BVH/VMD import into Motion Clips with unit/scale conversion and validation.
5. **Phase 5**: Optional vendor bridge presets (mocopi/Rokoko/Xsens/Virdyn/Noitom/Vicon/OptiTrack/
   MotionBuilder/Chingmu) that only configure the UDP target; no vendor SDK binaries are shipped.

## Out of scope

Proprietary SDK binaries, license-gated tracker runtimes, and hardware driver installation are not
shipped by Celerant. Celerant integrates at the protocol/helper boundary so users can keep using
their existing tracker software.
