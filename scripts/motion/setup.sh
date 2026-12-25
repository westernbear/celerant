#!/usr/bin/env bash
# Installs NVIDIA Kimodo and its weights next to this script (several GB); needs uv, git and an NVIDIA card.
set -euo pipefail
cd "$(dirname "$0")"
export HF_HUB_DISABLE_IMPLICIT_TOKEN=1 HF_HOME="$PWD/hf" PYTHONUTF8=1
[ -d venv ] || uv venv -q --python 3.11 venv
PY=venv/bin/python; [ -x "$PY" ] || PY=venv/Scripts/python.exe
uv pip install -q --python "$PY" torch --index-url https://download.pytorch.org/whl/cu126
uv pip install -q --python "$PY" "transformers==5.1.0" "peft>=0.18" safetensors hydra-core omegaconf numpy scipy einops tqdm \
	packaging pydantic filelock trimesh boto3 bvhio pillow matplotlib accelerate gradio_client
if [ ! -d src ]; then
	git clone -q https://github.com/nv-tlabs/kimodo.git src
	git -C src -c advice.detachedHead=false checkout -q e1c219c99b4b94ba48be1fb6a1cbc64ecee4c954
fi
uv pip install -q --python "$PY" --no-deps -e src
"$PY" - <<'P'
from huggingface_hub import hf_hub_download, snapshot_download
snapshot_download("nvidia/Kimodo-SOMA-RP-v1.2", revision="0e3c89024d896064b6851201373f7834784a386b")
snapshot_download("Qwen/Qwen3-Embedding-0.6B", ignore_patterns=["onnx/*"])
# Stands in for the gated Llama 3 text encoder.
snapshot_download("ubaada/kimodo-qwen3-0.6b-adapter", allow_patterns=["*.json", "*.safetensors"])
hf_hub_download("ubaada/kimodo-qwen3-0.6b-adapter", "kimodo_qwen_encoder.py", local_dir="enc")
P
