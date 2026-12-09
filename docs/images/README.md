# Example images

Committed README images use only **CC0** VRM models. The repository does not
ship copyrighted character assets in `docs/images/`.

The [cast hero](example-cast-hero.png) shows five VRoid Project sample avatars
standing in Minecraft, left to right: **Vivi** (`AvatarSample_E`, genshin
style), **Victoria Rubin** (`AvatarSample_G`, zenless-zone-zero style),
**Vita** (`AvatarSample_F`, endfield style), **Sakurada Fumiriya** (genshin
style), and **Darkness Shibu** (`AvatarSample_D_Darkness`,
zenless-zone-zero style). Each avatar also has an individual portrait
(`example-vivi-portrait.png`, `example-victoria-rubin-portrait.png`,
`example-vita-portrait.png`, `example-sakurada-fumiriya-portrait.png`,
`example-darkness-shibu-portrait.png`), and Vita has a standing / walking /
jumping gallery ([`example-vita-poses.png`](example-vita-poses.png)). The
[`modrinth-icon.png`](modrinth-icon.png) and
[`github-social-preview.png`](github-social-preview.png) use the Vita
endfield capture in the same layout as before.

- Models: Vivi, Victoria Rubin, Vita, Sakurada Fumiriya, and Darkness Shibu
  (VRoid Studio samples, CC0)
- License: [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/)
- Source: [VRoid sample model terms](https://vroid.pixiv.help/hc/en-us/articles/4402614652569-Do-VRoid-Studio-s-sample-models-come-with-conditions-of-use)
  / [OpenGameArt mirror](https://opengameart.org/content/vroid-studio-cc0-models)
- ShaderPack: BSL 10.1.9 (Iris)
- Toon data: LightMaps / face SDF / ramps derived with
  `scripts/vrm_toon_assets.py` (all five models pass
  `scripts/check_vrm_corpus.py`), copied into the capture run; styles as
  listed per avatar above
- Capture: 2026-12-09, MCglTF 2.4.0, Toon ON in the Fabric ShaderPack GameTest
  (`scripts/toon-run-pack.sh`), noon, clear weather
- Visual baseline: [UnityGenshinToonShader](https://github.com/kaze-mio/UnityGenshinToonShader) `Images/image_0.png`

The `.vrm` files themselves are not vendored; download them from the CC0 pack
and load them once to regenerate the maps, as described in
`docs/examples/sendagaya-shino/README.md`. Character models from commercial
games (for example Genshin Impact or Wuthering Waves) are not used in these
images: their publishers do not license the official models for use on mod
pages, so only the CC0 samples above are shown.
