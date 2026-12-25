"""gen.py <list.txt> <outdir> [seeds] : one line per clip: name | seconds | speed right,ahead or - | prompt"""
import os, sys, time
os.environ.update(HF_HUB_OFFLINE="1", HF_HOME=os.path.join(os.path.dirname(os.path.abspath(__file__)), "hf"))
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "enc"))
import numpy as np, torch
from huggingface_hub import hf_hub_download
from kimodo.model.load_model import load_model
from kimodo.constraints import Root2DConstraintSet
from kimodo_qwen_encoder import QwenKimodoEncoder, quantize_kimodo

items = []
for line in open(sys.argv[1], encoding="utf-8"):
    if line.strip() and not line.startswith("#"):
        name, sec, vel, prompt = [part.strip() for part in line.split("|")]
        items.append((name, float(sec), None if vel == "-" else [float(x) for x in vel.split(",")], prompt))
out = sys.argv[2]; os.makedirs(out, exist_ok=True)
seeds = int(sys.argv[3]) if len(sys.argv) > 3 else 3

enc = QwenKimodoEncoder.from_pretrained(os.path.dirname(hf_hub_download("ubaada/kimodo-qwen3-0.6b-adapter", "config.json")), device="cuda")
model = quantize_kimodo(load_model("Kimodo-SOMA-RP-v1.2", device="cuda", text_encoder=enc), "bf16")
fps = int(model.fps)
jobs = [(it, s) for it in items for s in range(seeds)]
# a batch holds clips with a path or clips without one
jobs.sort(key=lambda j: (j[0][2] is None, j[0][1]))
t0 = time.time()
torch.manual_seed(7)
i = 0
while i < len(jobs):
    batch = [j for j in jobs[i:i + 24] if (j[0][2] is None) == (jobs[i][0][2] is None)]
    i += len(batch)
    frames = [int(round(it[1] * fps)) for it, _ in batch]
    cons = []
    for (it, _), n in zip(batch, frames):
        if it[2] is not None:
            # x is the left of a person who looks along +z
            t = torch.arange(n, device="cuda").float() / fps
            path = torch.stack([-it[2][0] * t, it[2][1] * t], 1)
            head = torch.tensor([[1.0, 0.0]], device="cuda").repeat(n, 1)
            cons.append([Root2DConstraintSet(model.skeleton, torch.arange(n), path, global_root_heading=head)])
    res = model([it[3] for it, _ in batch], frames, 60, constraint_lst=cons, cfg_type="separated",
                cfg_weight=[2.0, 2.0], return_numpy=True, progress_bar=lambda x: x)
    for b, ((it, s), n) in enumerate(zip(batch, frames)):
        np.savez(os.path.join(out, f"{it[0]}.{s}.npz"), p=res["posed_joints"][b, :n].astype(np.float32),
                 r=res["global_rot_mats"][b, :n].astype(np.float32), c=res["foot_contacts"][b, :n], fps=fps,
                 prompt=it[3], vel=np.array(it[2] if it[2] else [np.nan, np.nan]))
    print(f"{i}/{len(jobs)} {time.time() - t0:.0f}s", flush=True)
