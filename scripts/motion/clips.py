"""Which take becomes which motion of the mod."""
import numpy as np
from bake import K, gait, swap, ladder, crawl, once, still, load, I, HIP, LEG


def relax(g, share):
    """takes part of the mean forward bend out of a take"""
    for n in ("hips_pitch", "spine_pitch"):
        c = g["c"][:, K[n]]; c -= (1 - share) * c.mean()
    return g


def flex(c, s):
    """elbow bend, and the hand for another bend of the same upper arm; both bones are half an arm long"""
    h = np.stack([c[:, K[s + x]] for x in ("hand_out", "hand_up", "hand_forward")], 1)
    e = np.stack([c[:, K[s + x]] for x in ("elbow_out", "elbow_up", "elbow_forward")], 1)
    d = np.linalg.norm(h, axis=1, keepdims=True); axis = h / d
    e = e - (e * axis).sum(1, keepdims=True) * axis; e /= np.linalg.norm(e, axis=1, keepdims=True)
    half = np.minimum(d / 2, 0.499); elbow = axis * half + e * np.sqrt(0.25 - half ** 2)
    up = elbow / np.linalg.norm(elbow, axis=1, keepdims=True); low = h - elbow
    front = low - (low * up).sum(1, keepdims=True) * up; front /= np.linalg.norm(front, axis=1, keepdims=True)
    return np.pi - 2 * np.arcsin(np.clip(d[:, 0], 0, 1)), up, front


def swing(g, other, bend, tuck=0.7):
    """arms of another take of the same gait; people run with the elbow near a right angle and close to the body"""
    c, o = g["c"], other["c"]
    for s in ("l_", "r_"):
        b, up, front = flex(o, s)
        b = np.radians(bend) + (b - b.mean()) * 0.8
        # The upper arm comes in to the ribs, the hand stays off the middle of the chest.
        up[:, 0] *= tuck; up /= np.linalg.norm(up, axis=1, keepdims=True)
        front -= (front * up).sum(1, keepdims=True) * up; front /= np.linalg.norm(front, axis=1, keepdims=True)
        hand = 0.5 * up + 0.5 * (np.cos(b)[:, None] * up + np.sin(b)[:, None] * front)
        for i, x in enumerate(("out", "up", "forward")):
            c[:, K[s + "hand_" + x]] = hand[:, i]; c[:, K[s + "elbow_" + x]] = (up - hand / np.linalg.norm(hand, axis=1, keepdims=True))[:, i]
        e = np.stack([c[:, K[s + "elbow_" + x]] for x in ("out", "up", "forward")], 1); e /= np.linalg.norm(e, axis=1, keepdims=True)
        for i, x in enumerate(("out", "up", "forward")): c[:, K[s + "elbow_" + x]] = e[:, i]
    return g


def air(path, a, b, ref):
    """a stretch without ground: the hips stay where the game has the body"""
    g = once(path, a, b, ref=ref, follow=True)
    dy = g["c"][:, K["hips_up"]].copy()
    for n in ("hips_up", "l_foot_up", "r_foot_up"):
        g["c"][:, K[n]] -= dy
    return g


def loop(path, a, b, fade=1.0):
    """a quiet stretch whose end fades into its start; the feet keep their mean spot"""
    g = once(path, a - fade, b); c = g["c"]; n = int(round(fade * 30))
    w = np.linspace(0, 1, n)[:, None]; w = w * w * (3 - 2 * w)
    body, lead = c[n:].copy(), c[:n]
    body[-n:] = body[-n:] * (1 - w) + lead * w
    c = body[::5].copy()                                  # slow motion, 6 frames a second are enough
    for s in ("l_", "r_"):
        for x in ("foot_out", "foot_up", "foot_forward", "foot_pitch", "foot_yaw", "toe_bend"):
            c[:, K[s + x]] = c[:, K[s + x]].mean()
        c[:, K[s + "foot_up"]] = 0
    mid = 0.5 * (c[:, K["r_foot_forward"]] + c[:, K["l_foot_forward"]]).mean()
    for x in ("hips_forward", "l_foot_forward", "r_foot_forward"):
        c[:, K[x]] -= mid
    side = 0.5 * (c[:, K["r_foot_out"]] - c[:, K["l_foot_out"]]).mean()
    c[:, K["hips_right"]] -= side; c[:, K["r_foot_out"]] -= side; c[:, K["l_foot_out"]] += side
    g.update(c=c, loop=1, seconds=len(body) / 30)
    return g


def build():
    c = {}
    c["walk1"] = gait(["g1/walk1.3.npz"], (0.8, 7.4))
    c["walk2"] = gait(["g1/walk2.3.npz"], (0.8, 7.4))
    c["walk3"] = gait(["g1/walk3.1.npz"], (0.8, 6.4))
    c["run1"] = gait(["g1/run1.3.npz"], (0.8, 5.2))
    c["run2"] = gait(["g2/run2.2.npz"], (0.4, 2.8))
    c["run3"] = gait(["g2/run3.3.npz"], (0.3, 2.3))
    c["run4"] = gait(["a1/sprint_c.2.npz"], (0.8, 2.6))
    swing(c["run1"], gait(["g1/run1.0.npz"], (0.8, 5.2)), 92)
    swing(c["run2"], gait(["g1/run2.1.npz"], (0.8, 4.4)), 94)
    swing(c["run3"], gait(["g2/run3.6.npz"], (0.3, 2.3)), 96)
    swing(c["run4"], gait(["a1/sprint_c.3.npz"], (0.8, 2.6)), 98)
    c["back1"] = gait(["g1/back1.0.npz"], (0.8, 6.4))
    c["back2"] = gait(["g2/back2.6.npz"], (0.6, 3.6))
    c["left1"] = gait(["g1/left1.0.npz"], (0.8, 5.4), symmetric=False, axis="side")
    c["right1"] = swap(c["left1"])
    c["left2"] = gait(["g1/left2.0.npz"], (0.8, 4.4), symmetric=False, axis="side")
    c["right2"] = swap(c["left2"])
    c["sneak1"] = relax(gait(["g1/sneak1.2.npz"], (0.8, 7.4)), 0.55)
    c["sneak2"] = relax(gait(["g1/sneak2.1.npz"], (0.8, 6.4)), 0.65)
    c["sneakb"] = relax(gait(["g1/sneakb.2.npz"], (0.8, 6.4)), 0.55)
    c["idle"] = loop("a1/idle_c.0.npz", 1.5, 7.4)
    i = c["idle"]["c"]                                    # at ease: hips over the feet, one foot a little ahead
    i[:, K["hips_forward"]] *= 0.35; i[:, K["hips_pitch"]] *= 0.5; i[:, K["spine_pitch"]] *= 0.6
    i[:, K["hips_up"]] += 0.02; i[:, K["hips_right"]] *= 0.6
    for s, d in (("l_", 0.05), ("r_", -0.05)):
        i[:, K[s + "foot_forward"]] += d; i[:, K[s + "foot_out"]] += 0.015
    c["crouch"] = relax(loop("a1/sneakidle.2.npz", 3.4, 5.9, 0.6), 0.65)
    c["push"] = still("a1/push.0.npz", 2.3, 2.7)
    for n in ("hips_roll", "spine_roll", "hips_right"):
        c["push"]["c"][:, K[n]] *= 0.3
    c["push"]["c"][:, [K["l_foot_out"], K["r_foot_out"]]] = 0.02
    c["jump"] = air("a1/jump.0.npz", 0.97, 1.43, 1.2)
    c["leap"] = air("a1/runjump.3.npz", 1.70, 2.20, 1.93)
    c["fall"] = air("a1/hardland.0.npz", 1.35, 1.42, 1.4)
    c["land"] = once("a1/jump.0.npz", 1.43, 2.10, ref=1.6)
    c["hard"] = once("a1/hardland.0.npz", 1.62, 2.55, ref=1.87)
    c["roll"] = once("a1/roll.1.npz", 1.0, 2.55, ref=0.7, follow=True, tumble=True)
    c["crawl"] = crawl(["a1/crawl.1.npz"], (3.0, 7.5))
    c["ladder"] = ladder(["a1/ladder.2.npz"], (1.5, 5.0))
    c["chair"] = relax(still("a1/sitchair.0.npz", 3.0, 4.0), 0.4)
    c["floor"] = relax(still("a1/sitground.0.npz", 3.0, 4.0), 0.4)
    c["slash"] = once("a1/slash_a.0.npz", 0.93, 2.10, ref=0.8)
    c["chop"] = once("a1/slash_c.3.npz", 0.77, 2.10, ref=1.0)
    c["stab"] = once("a1/thrust.2.npz", 0.40, 1.70, ref=0.8)
    c["punch"] = once("a1/punch.2.npz", 0.40, 1.13, ref=0.8)
    for n in ("push", "land", "hard", "slash", "chop", "stab", "punch"):
        for s in ("l_foot_up", "r_foot_up"):               # soles are thicker on the recorded body
            g = c[n]["c"]; g[:, K[s]] -= g[:, K[s]].min()
    return c
