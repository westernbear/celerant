# Recorded motion

`common/src/main/resources/assets/celerant/motion/clips.bin` holds the walks, runs, jumps, landings and strokes that
the avatar plays. They were generated with [NVIDIA Kimodo](https://github.com/nv-tlabs/kimodo)
(`Kimodo-SOMA-RP-v1.2`, NVIDIA Open Model License) from the prompts in `g1.txt`, `g2.txt` and `a1.txt`, and reduced to
the channels of `MotionPose` here. Only the reduced clips are part of the mod.

```sh
./setup.sh                      # once
venv/bin/python gen.py g1.txt g1 4
venv/bin/python gen.py g2.txt g2 8
venv/bin/python gen.py a1.txt a1 4
venv/bin/python bake.py ../../common/src/main/resources/assets/celerant/motion/clips.bin
```

The official text encoder of Kimodo is built on the gated Llama 3 8B. `setup.sh` uses the open
[Qwen3 adapter](https://huggingface.co/ubaada/kimodo-qwen3-0.6b-adapter) of a third party instead.

`clips.py` says which take becomes which clip. Another graphics card or PyTorch version gives other takes for the same
prompts, so look at them and choose again after `gen.py`.
