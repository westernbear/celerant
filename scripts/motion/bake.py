"""bake.py <out.bin> : Kimodo takes -> body-relative motion channels for celerant's HumanoidSolver.

Frame used here: x right, y up, z backward (the solver's frame). Lengths: legs / arms = 1. Channel order = CH.
"""
import json, os, struct, sys
import numpy as np
from scipy.signal import savgol_filter

HERE = os.path.dirname(os.path.abspath(__file__))
I = {n: i for i, n in enumerate(json.load(open(os.path.join(HERE, "bones.json"))))}
LEG, ARM, HIP, FPS = 0.433 + 0.4225, 0.288 + 0.271, 0.998, 30.0
REST_BALL = np.array([0.100, 0.009, -0.115])          # right, up, backward from the point under the hips
FLIP = np.array([-1.0, 1.0, -1.0])
CH = ["hips_right", "hips_up", "hips_forward", "root_pitch", "root_yaw", "root_roll", "hips_pitch", "hips_yaw", "hips_roll",
      "spine_pitch", "spine_yaw", "spine_roll", "look_pitch", "look_yaw", "look_roll"]
ARMC = ["hand_out", "hand_up", "hand_forward", "elbow_out", "elbow_up", "elbow_forward"]
LEGC = ["foot_out", "foot_up", "foot_forward", "knee_out", "knee_up", "knee_forward", "foot_pitch", "foot_yaw", "toe_bend"]
CH += [s + c for s in ("l_", "r_") for c in ARMC] + [s + c for s in ("l_", "r_") for c in LEGC]
K = {n: i for i, n in enumerate(CH)}


def yxz(r):
    """yaw, pitch, roll angles a, b, c with R = Ry(a) Rx(b) Rz(c)"""
    return (np.arctan2(r[..., 0, 2], r[..., 2, 2]), np.arcsin(np.clip(-r[..., 1, 2], -1, 1)),
            np.arctan2(r[..., 1, 0], r[..., 1, 1]))


def rot(axis, a):
    a = np.asarray(a, float); c, s = np.cos(a), np.sin(a); o, z = np.ones_like(c), np.zeros_like(c)
    m = {"x": [o, z, z, z, c, -s, z, s, c], "y": [c, z, s, z, o, z, -s, z, c]}[axis]
    return np.stack(m, -1).reshape(a.shape + (3, 3))


def T(m):
    return np.swapaxes(m, -1, -2)


def mv(m, v):
    return np.einsum("...ij,...j->...i", m, v)


def unit(v):
    return v / np.maximum(np.linalg.norm(v, axis=-1, keepdims=True), 1e-9)


def load(path):
    z = np.load(os.path.join(HERE, path))
    p = z["p"].astype(float) * FLIP
    r = z["r"].astype(float) * FLIP[:, None] * FLIP[None, :]
    w = 5
    p = savgol_filter(p, w, 2, axis=0)
    r = savgol_filter(r, w, 2, axis=0)
    u, _, v = np.linalg.svd(r)
    return p, u @ v


def channels(p, r, origin, yaw, tilt=None, lying=False):
    """origin [T,3] point on the ground under the avatar, yaw [T] turn (solver sense, +right), tilt [T] root pitch"""
    n = len(p)
    turn = rot("y", yaw)                                 # undo heading: the avatar then looks along -z
    q = mv(turn[:, None], p - origin[:, None])
    g = turn[:, None] @ r
    if lying:                                            # the game lays the body down: up -> ahead, ahead -> down
        lay = np.array([[1.0, 0, 0], [0, 0, -1.0], [0, 1.0, 0]])   # world -> model: up = ahead (-z), back (z) = up
        q = mv(lay, q); g = lay @ g
    out = np.zeros((n, len(CH)))
    root = np.repeat(np.eye(3)[None], n, 0) if tilt is None else rot("x", -tilt)
    hip = q[:, I["Hips"]]
    base = 0.0 if lying else HIP
    out[:, 0], out[:, 1], out[:, 2] = hip[:, 0] / LEG, (hip[:, 1] - base) / LEG, -hip[:, 2] / LEG
    if tilt is not None:
        out[:, K["root_pitch"]] = tilt
    hips, chest, head = g[:, I["Hips"]], g[:, I["Chest"]], g[:, I["Head"]]
    for name, m in (("hips", T(root) @ hips), ("spine", T(hips) @ chest), ("look", T(root) @ head)):
        a, b, c = yxz(m)
        out[:, K[name + "_pitch"]], out[:, K[name + "_yaw"]], out[:, K[name + "_roll"]] = -b, -a, -c
    for side, sign, s in (("Left", -1.0, "l_"), ("Right", 1.0, "r_")):
        sh, el, ha = (q[:, I[side + b]] for b in ("Arm", "ForeArm", "Hand"))
        hand = mv(T(chest), ha - sh) / ARM
        axis = unit(ha - sh)
        bend = (el - sh) - axis * np.sum((el - sh) * axis, -1, keepdims=True)
        # A straight arm has no elbow direction of its own; the upper arm bone still knows it.
        back = mv(g[:, I[side + "Arm"]], np.array([0.0, 0.0, 1.0]))
        back = unit(back - axis * np.sum(back * axis, -1, keepdims=True))
        size = np.linalg.norm(bend, axis=-1, keepdims=True)
        share = np.clip((size - 0.02) / 0.05, 0, 1)
        elbow = mv(T(chest), unit(unit(bend) * share + back * (1 - share)))
        out[:, K[s + "hand_out"]], out[:, K[s + "hand_up"]], out[:, K[s + "hand_forward"]] = sign * hand[:, 0], hand[:, 1], -hand[:, 2]
        out[:, K[s + "elbow_out"]], out[:, K[s + "elbow_up"]], out[:, K[s + "elbow_forward"]] = sign * elbow[:, 0], elbow[:, 1], -elbow[:, 2]
        th, kn, an, ball = (q[:, I[side + b]] for b in ("Leg", "Shin", "Foot", "ToeBase"))
        axis = unit(an - th)
        bend = (kn - th) - axis * np.sum((kn - th) * axis, -1, keepdims=True)
        front = mv(g[:, I[side + "Leg"]], np.array([0.0, 0.0, -1.0]))
        front = unit(front - axis * np.sum(front * axis, -1, keepdims=True))
        size = np.linalg.norm(bend, axis=-1, keepdims=True)
        share = np.clip((size - 0.03) / 0.07, 0, 1)
        knee = mv(T(hips), unit(unit(bend) * share + front * (1 - share)))
        out[:, K[s + "knee_out"]], out[:, K[s + "knee_up"]], out[:, K[s + "knee_forward"]] = sign * knee[:, 0], knee[:, 1], -knee[:, 2]
        rel = mv(T(root), ball - hip) + hip
        if lying:
            foot = np.stack([sign * rel[:, 0] - REST_BALL[0], rel[:, 1], -rel[:, 2]], -1)
        else:
            foot = np.stack([sign * rel[:, 0] - REST_BALL[0], rel[:, 1] - REST_BALL[1], -(rel[:, 2] - REST_BALL[2])], -1)
        for c, v in zip(("foot_out", "foot_up", "foot_forward"), foot.T):
            out[:, K[s + c]] = v / LEG
        fr = T(root) @ g[:, I[side + "Foot"]]
        # Yaw from the sideways axis, which stays level: the forward one points straight down at every toe-off.
        a = np.arctan2(-fr[:, 2, 0], fr[:, 0, 0]); m = rot("y", -a) @ fr; b = np.arctan2(m[:, 2, 1], m[:, 1, 1])
        out[:, K[s + "foot_pitch"]], out[:, K[s + "foot_yaw"]] = b, -sign * a
        out[:, K[s + "toe_bend"]] = yxz(T(g[:, I[side + "Foot"]]) @ g[:, I[side + "ToeBase"]])[1]
    return out


def heading(r):
    """yaw of the hips, solver sense (+ right)"""
    return np.unwrap(-yxz(r[:, I["Hips"]])[0])


def mirror(c):
    m = c.copy()
    for n in ("hips_right", "root_yaw", "root_roll", "hips_yaw", "hips_roll", "spine_yaw", "spine_roll", "look_yaw", "look_roll"):
        m[..., K[n]] *= -1
    for names in (ARMC, LEGC):
        for n in names:
            m[..., K["l_" + n]], m[..., K["r_" + n]] = c[..., K["r_" + n]].copy(), c[..., K["l_" + n]].copy()
    return m


def box(x, n):
    """mean over a window of n (fractional) frames"""
    k = int(n) // 2; w = np.ones(2 * k + 1); w[0] = w[-1] = (n - (2 * k - 1)) / 2
    pad = np.concatenate([np.repeat(x[:1], k, 0), x, np.repeat(x[-1:], k, 0)])
    return np.stack([np.convolve(pad[:, i], w / w.sum(), "valid") for i in range(x.shape[1])], 1)


def harmonics(c, k):
    f = np.fft.rfft(c, axis=0); f[k + 1:] = 0
    return np.fft.irfft(f, len(c), axis=0)


def at(c, phase):
    """periodic linear lookup"""
    x = (np.asarray(phase) % 1.0) * len(c); i = np.floor(x).astype(int); f = (x - i)[..., None]
    return c[i % len(c)] * (1 - f) + c[(i + 1) % len(c)] * f


def cycle(paths, window, symmetric=True, axis="forward", frames=32, lying=False, vertical=False):
    """mean left-right cycle of one or more takes"""
    sums, count, periods, travels = 0, 0, [], []
    for path in paths:
        p, r = load(path)
        a, b = int(window[0] * FPS), min(len(p), int(window[1] * FPS))
        yaw = np.full(len(p), np.mean(heading(r)[a:b])) if not lying else np.zeros(len(p))
        turn = rot("y", yaw)
        names = ("LeftToeBase", "RightToeBase")
        d = mv(turn, p[:, I[names[0]]] - p[:, I[names[1]]])
        s = d[:, 1] if vertical else -d[:, 2] if axis == "forward" else d[:, 0]
        s = s[a:b] - np.mean(s[a:b])
        ac = np.array([np.sum(s[:-l] * s[l:]) / (len(s) - l) for l in range(10, min(75, len(s) - 8))])
        peaks = [i for i in range(1, len(ac) - 1) if ac[i] >= ac[i - 1] and ac[i] >= ac[i + 1]]
        best = max(ac[i] for i in peaks); lag = next(i for i in peaks if ac[i] > 0.8 * best)
        per = lag + 10 + 0.5 * (ac[lag - 1] - ac[lag + 1]) / (ac[lag - 1] - 2 * ac[lag] + ac[lag + 1])
        # path of the body without the sway of the steps
        hip = p[:, I["Hips"]].copy(); smooth = box(hip, per); smooth = box(smooth, max(3, per / 2))
        origin = smooth.copy()
        if not vertical:
            origin[:, 1] = 0
        else:
            origin[:, 1] -= HIP
        c = channels(p, r, origin, yaw, lying=lying)
        # upward zero crossings with a clean period
        ph = np.convolve(s, np.ones(3) / 3, "same")
        cross = [i + ph[i] / (ph[i] - ph[i + 1]) for i in range(len(ph) - 1) if ph[i] < 0 <= ph[i + 1]]
        cuts = [(x + a, y + a) for x, y in zip(cross, cross[1:]) if abs(y - x - per) < 0.13 * per]
        assert cuts, f"{path}: no clean cycle (period {per:.1f}, crossings {np.round(cross, 1)})"
        for x, y in cuts:
            t = x + (y - x) * np.arange(frames) / frames
            i = np.floor(t).astype(int); f = (t - i)[:, None]
            one = c[i] * (1 - f) + c[np.minimum(i + 1, len(c) - 1)] * f
            end = c[min(int(round(y)), len(c) - 1)] - one[0]
            one = one - np.arange(frames)[:, None] / frames * end      # close the loop
            sums = sums + one; count += 1
            periods.append((y - x) / FPS)
            m = mv(turn[0], smooth[int(round(y))] - smooth[int(round(x))])
            travels.append(m)
    c = sums / count
    if symmetric:
        c = 0.5 * (c + np.roll(mirror(c), frames // 2, axis=0))
    return c, float(np.mean(periods)), np.mean(travels, 0), count


def contact(c, side, period, travel):
    """landing phase and share on the ground of one foot; travel = body movement in one cycle, leg lengths"""
    s = "l_" if side == 0 else "r_"; sign = -1.0 if side == 0 else 1.0
    n = len(c); step = np.array([travel[0], -travel[2]]) / n
    pos = np.stack([sign * c[:, K[s + "foot_out"]], c[:, K[s + "foot_forward"]]], 1)
    v = (np.roll(pos, -1, 0) - np.roll(pos, 1, 0)) / 2 + step
    speed = np.linalg.norm(v, axis=1) / max(1e-6, np.linalg.norm(step))
    pitch = c[:, K[s + "foot_pitch"]]
    up = c[:, K[s + "foot_up"]] - np.maximum(0, np.sin(pitch)) * 0.16
    low = up < np.percentile(up, 8) + 0.040
    on = low & (speed < 0.42)
    # longest run on the circle
    best = (0, 0)
    for i in range(n):
        if on[i] and not on[i - 1]:
            l = 0
            while l < n and (on[(i + l) % n] or (on[(i + l + 1) % n] and l > 0)):
                l += 1
            best = max(best, (l, i))
    return best[1] / n, best[0] / n


def plant(c, side, on, duty, travel):
    """holds the ball of the foot still in the world while it carries weight"""
    s = "l_" if side == 0 else "r_"; sign = -1.0 if side == 0 else 1.0
    n = len(c); ph = (np.arange(n) / n - on) % 1.0
    for ch, move, k in (("foot_out", travel[0] * sign, 1.0), ("foot_forward", -travel[2], 1.0)):
        col = c[:, K[s + ch]]
        world = col + move * ph
        inside = ph <= duty
        mid = (ph > 0.15 * duty) & (ph < 0.8 * duty)
        hold = np.median(world[mid])
        e = np.where(inside, hold - world, 0.0)
        order = np.argsort(ph)
        first, last = e[order[0]], e[order[int(np.sum(inside)) - 1]]
        x = np.clip((ph - duty) / (1 - duty), 0, 1); x = x * x * (3 - 2 * x)
        c[:, K[s + ch]] = col + np.where(inside, e, last + (first - last) * x)
    up, pitch = c[:, K[s + "foot_up"]], c[:, K[s + "foot_pitch"]]
    mid = (ph > 0.25 * duty) & (ph < 0.7 * duty)
    up = up - np.median(up[mid])
    inside = ph <= duty
    target = np.maximum(0, np.sin(pitch)) * 0.16
    up = np.where(inside, target, np.maximum(up, 0.0))
    c[:, K[s + "foot_up"]] = up
    flat = np.median(pitch[mid])
    c[:, K[s + "foot_pitch"]] = pitch - flat * np.where(inside, 1, 0.5)


def gait(paths, window, symmetric=True, axis="forward"):
    c, period, travel, count = cycle(paths, window, symmetric, axis)
    travel = travel / LEG
    if symmetric:
        travel[0] = 0.0
    c = harmonics(c, 9)
    on, duty = contact(c, 0, period, travel)
    c = at(c, np.arange(len(c)) / len(c) + on)           # the left foot lands at 0
    marks = [contact(c, side, period, travel) for side in (0, 1)]
    marks[0] = (0.0, marks[0][1])
    for side in (0, 1):
        plant(c, side, *marks[side], travel)
    for n in ("hips_right", "hips_forward"):
        c[:, K[n]] -= c[:, K[n]].mean()
    return dict(c=c, loop=1, seconds=period, travel=travel, marks=marks, count=count)


def swap(g):
    """the same gait to the other side"""
    c = mirror(g["c"]); (a, da), (b, db) = g["marks"]
    c = at(c, np.arange(len(c)) / len(c) + b)
    t = g["travel"] * np.array([-1, 1, 1])
    return dict(c=c, loop=1, seconds=g["seconds"], travel=t, marks=[(0.0, db), ((a - b) % 1.0, da)], count=g["count"])


def ladder(paths, window):
    c, period, travel, count = cycle(paths, window, vertical=True)
    return dict(c=harmonics(c, 5), loop=1, seconds=period, travel=travel / LEG, marks=[(0, 0), (0, 0)], count=count)


def crawl(paths, window):
    c, period, travel, count = cycle(paths, window, lying=True)
    return dict(c=harmonics(c, 5), loop=1, seconds=period, travel=travel / LEG, marks=[(0, 0), (0, 0)], count=count)


def once(path, a, b, ref=None, follow=False, tumble=False, flip=False, lying=False):
    """a stretch of one take; the avatar stands where the hips are at time ref"""
    p, r = load(path)
    i, j = int(round(a * FPS)), int(round(b * FPS)) + 1
    k = i if ref is None else int(round(ref * FPS))
    yaw = np.full(len(p), heading(r)[k])
    hip = p[:, I["Hips"]]
    origin = np.repeat(hip[k:k + 1], len(p), 0) if not follow else hip.copy()
    origin[:, 1] = 0
    tilt = None
    if tumble:
        up = mv(rot("y", yaw), mv(r[:, I["Hips"]], np.array([0.0, 1.0, 0.0])))
        tilt = np.unwrap(np.arctan2(-up[:, 2], up[:, 1]))
        tilt = tilt - np.round(tilt[i] / (2 * np.pi)) * 2 * np.pi
    c = channels(p, r, origin, yaw, tilt, lying)[i:j]
    if flip:
        c = mirror(c)
    return dict(c=c, loop=0, seconds=(j - i - 1) / FPS, travel=np.zeros(3), marks=[(0, 0), (0, 0)], count=1)


def still(path, a, b=None, **kw):
    """one mean pose"""
    g = once(path, a, a + 0.5 if b is None else b, **kw)
    g["c"] = g["c"].mean(0, keepdims=True); g["seconds"] = 0.0
    return g


def write(out, clips):
    with open(out, "wb") as f:
        f.write(struct.pack(">HH", len(clips), len(CH)))
        for name, g in clips.items():
            raw = name.encode()
            f.write(struct.pack(">H", len(raw)) + raw)
            (a, da), (b, db) = g["marks"]
            f.write(struct.pack(">Bf3f4fH", g["loop"], g["seconds"], *g["travel"], a, da, b, db, len(g["c"])))
            f.write(np.clip(np.round(g["c"] * 4096), -32768, 32767).astype(">i2").tobytes())


if __name__ == "__main__":
    from clips import build
    clips = build()
    write(sys.argv[1], clips)
    for n, g in clips.items():
        t = g["travel"]
        print(f"{n:12s} frames {len(g['c']):3d} s {g['seconds']:.2f} cycles {g['count']:2d} travel {t[0]:+.2f} {t[1]:+.2f} {-t[2]:+.2f} "
              f"speed {np.hypot(t[0], t[2]) * LEG / max(g['seconds'], 1e-3) if g['loop'] else 0:.2f} "
              f"L {g['marks'][0][0]:.2f}+{g['marks'][0][1]:.2f} R {g['marks'][1][0]:.2f}+{g['marks'][1][1]:.2f}")
    print(os.path.getsize(sys.argv[1]), "bytes")
