# Example images

Committed README images use only **CC0** VRM models. The repository does not
ship copyrighted character assets in `docs/images/`.

The representative portrait ([`example-lyra-hero.png`](example-lyra-hero.png))
shows **Lyra Archmage** by [LBG Studios](https://sdesharches.itch.io/cyber-fantasy-avatar-pack-1)
(CC0 1.0, built on the official CC0 Victoria base model; attribution
appreciated but not required) facing the camera with relaxed arms in the
genshin toon style, captured front-on at noon in the close ShaderPack matrix
camera — the same framing as the old Sendagaya Shino portrait, with
[`kaze-mio/UnityGenshinToonShader`](https://github.com/kaze-mio/UnityGenshinToonShader)
`Images/image_1.png` as the visual reference (composition and shading quality
only; no reference asset is embedded). For this capture only, a local copy of
the model had its upper-arm rest joints lowered by 70° so the rest pose reads
as relaxed instead of a T-pose; the model file itself is not redistributed.
The itch.io pack page showed the pack-03 upload as updated 22 hours before
this capture; the pack's own rating count was not displayed there.

The [cast hero](example-cast-hero.png) shows four VRoid Project sample avatars
standing in Minecraft, left to right: **Vivi** (`AvatarSample_E`, genshin
style), **Victoria Rubin** (`AvatarSample_G`, zenless-zone-zero style),
**Vita** (`AvatarSample_F`, endfield style), and **Shibu**
(`AvatarSample_D`, genshin style). Each avatar also has an individual portrait,
and Vita has a standing / walking / jumping gallery
([`example-vita-poses.png`](example-vita-poses.png)). The
[`modrinth-icon.png`](modrinth-icon.png) and
[`github-social-preview.png`](github-social-preview.png) use the Vita
endfield capture in the same layout as before.

Sakurada Fumiriya and Darkness Shibu were captured and reviewed, then removed
from the lineup: Sakurada Fumiriya is 1.91 m tall, so the matrix camera crops
the head and the hair mesh covers most of the face at capture distance;
Darkness Shibu's pale pink skin texture, large ears, and red eyes — correct
per the model — read as rendering artifacts at page size. Only captures that
pass the direct visual check are shipped.

- Models: Lyra Archmage (LBG Studios, CC0 kitbash on the CC0 Victoria base),
  plus Vita, Vivi, Victoria Rubin, and Shibu (VRoid Studio samples, CC0)
- License: [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/)
  for the VRoid samples; Lyra Archmage is CC0 per the pack's bundled
  `LICENCE.txt` (commercial use allowed, attribution appreciated)
- Source: [VRoid sample model terms](https://vroid.pixiv.help/hc/en-us/articles/4402614652569-Do-VRoid-Studio-s-sample-models-come-with-conditions-of-use)
  / [OpenGameArt mirror](https://opengameart.org/content/vroid-studio-cc0-models);
  Lyra Archmage from the [Cyber-Fantasy Avatar Pack #1 on itch.io](https://sdesharches.itch.io/cyber-fantasy-avatar-pack-1)
- ShaderPack: BSL 10.1.9 (Iris)
- Toon data: LightMaps / face SDF / ramps derived with
  `scripts/vrm_toon_assets.py` (all captured models pass
  `scripts/check_vrm_corpus.py`), copied into the capture run; styles as
  listed per avatar above
- Capture: 2026-12-09, MCglTF 2.4.0, Toon ON in the Fabric ShaderPack GameTest
  (`scripts/toon-run-pack.sh`), noon, clear weather
- Visual baseline: [UnityGenshinToonShader](https://github.com/kaze-mio/UnityGenshinToonShader) `Images/image_1.png`

The `.vrm` files themselves are not vendored; download them from the CC0 pack
and load them once to regenerate the maps, as described in
`docs/examples/sendagaya-shino/README.md`. Character models from commercial
games (for example Genshin Impact or Wuthering Waves) are not used in these
images: their publishers do not license the official models for use on mod
pages, so only the CC0 samples above are shown.

## Sendagaya Shino ShaderPack gallery (2026-12-15)

`example-shino-bsl.png`, `example-shino-reimagined.png`, `example-shino-unbound.png`,
and `example-shino-toon-off.png` show **Sendagaya Shino** (VRoid Project sample, CC0 1.0)
with its derived v2 toon sidecar. Model: [VRoid CC0 sample models](https://opengameart.org/content/vroid-studio-cc0-models).
License: [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/).

- ShaderPacks: BSL 10.1.9 (SHA-256 `0bea0219...a31d16`), Complementary Reimagined r5.10.1
  (`f4044091...5a928`), Complementary Unbound r5.10.1 (`1e0f191d...2759c4`), each active in its
  own fresh Minecraft 26.3 / Iris 1.12.3 / MCglTF 26.3-2.5.0 process
- Toon style/data: generated `Sendagaya_Shino.vrm.toon.json` + maps from
  `scripts/vrm_toon_assets.py`; test copy `ShinoToon.vrm` with per-vertex tangents added
  outside the repo for the mapped-normal materials
- Capture: 2026-12-15, 1280x720, noon, clear weather, placed-avatar matrix camera,
  Toon ON (first three) and Toon OFF (last, BSL 10.1.9)
- Source evidence TSVs: `autoresearch/impl-261215-1120/evidence/3pack-*.tsv` and
  `BSL_v10.1.9-ShinoToon-P3-P10-300s.tsv`
- Visual baseline: [UnityGenshinToonShader](https://github.com/kaze-mio/UnityGenshinToonShader) `Images/image_1.png`
