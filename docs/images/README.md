# Example images

Committed README images use only **CC0** VRM models. The repository does not
ship copyrighted character assets in `docs/images/`.

## Sendagaya Shino ShaderPack gallery (2026-12-15)

`example-shino-bsl.png`, `example-shino-reimagined.png`, `example-shino-unbound.png`,
and `example-shino-toon-off.png` are the representative gallery. They show
**Sendagaya Shino** (VRoid Project sample, CC0 1.0) with its derived v2 toon sidecar.
The same capture is used for `modrinth-icon.png` and `github-social-preview.png`.

- Model: [Sendagaya Shino, VRoid CC0 sample models](https://opengameart.org/content/vroid-studio-cc0-models)
  - License: [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/)
- ShaderPacks:
  - BSL 10.1.9 (SHA-256 `0bea0219...a31d16`)
  - Complementary Reimagined r5.10.1 (SHA-256 `f4044091...5a928`)
  - Complementary Unbound r5.10.1 (SHA-256 `1e0f191d...2759c4`)
  - Each was active in its own fresh Minecraft 26.3 / Iris 1.12.3 / MCglTF 26.3-2.5.1 process.
- Toon style/data: generated `Sendagaya_Shino.vrm.toon.json` + maps from
  `scripts/vrm_toon_assets.py`; test copy `ShinoToon.vrm` with per-vertex tangents added
  outside the repo for the mapped-normal materials.
- Capture: 2026-12-15, 1280x720, noon, clear weather, placed-avatar matrix camera,
  Toon ON (first three) and Toon OFF (last, BSL 10.1.9).
- Visual baseline: [UnityGenshinToonShader](https://github.com/kaze-mio/UnityGenshinToonShader) `Images/image_1.png`
- Source evidence TSVs: `autoresearch/impl-261215-1120/evidence/3pack-*.tsv` and
  `BSL_v10.1.9-ShinoToon-P3-P10-300s.tsv`.

### Time-of-day and motion captures (2026-12-16)

`example-shino-times-of-day.png`, `example-shino-motion.gif`, and `example-shino-daynight.gif`
extend the gallery with the same **Sendagaya Shino** CC0 model, derived v2 toon sidecar, and
tangent-augmented capture copy, with BSL 10.1.9 active in a fresh Minecraft 26.3 / Iris 1.12.3 /
MCglTF 26.3-2.5.1 process. Toon ON, genshin style, clear weather.

- `example-shino-times-of-day.png`: 2x2 collage of the placed-avatar matrix camera at
  morning (tick 1000), noon (6000), sunset (12500), and night (15000).
- `example-shino-motion.gif`: 35 frames of the local avatar in third-person front (idle,
  walk, jump) at noon, cropped to 640x360 from the 1280x720 captures.
- `example-shino-daynight.gif`: 12 frames across ticks 0–22000, 960x540, 0.6 s per frame.
- Capture run: 2026-12-16, Fabric GameTest with the CC0 Shino example; no `Skipping ToonShader`
  warnings and `toon_signal=true` in the matrix TSV.
