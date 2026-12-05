# Example images

Committed README images use only **CC0** VRM models. The repository does not
ship copyrighted character assets in `docs/images/`.

The [portrait](example-sendagaya-shino-portrait.png) shows the VRoid Project
**Sendagaya Shino** sample facing the camera with relaxed, open arms. The
[motion gallery](example-sendagaya-shino-poses.png) shows the same model standing,
walking, and jumping. Celerant generated the sidecar on first load and applied
the `endfield` style. The [GitHub social preview](github-social-preview.png)
uses the same CC0 portrait.

- Model: Sendagaya Shino (VRoid Studio sample, CC0)
- License: [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/)
- Source: [VRoid sample model terms](https://vroid.pixiv.help/hc/en-us/articles/4402614652569-Do-VRoid-Studio-s-sample-models-come-with-conditions-of-use)
  / [OpenGameArt mirror](https://opengameart.org/content/vroid-studio-cc0-models)
- ShaderPack: BSL 10.1.8 for the portrait and Complementary Unbound r5.10.1 for the gallery (Iris)
- Toon data: LightMaps / face SDF / ramps derived automatically by `ToonAssetGenerator`, Endfield style
- Capture: 2026-12-04, MCglTF 2.4.0, Toon ON in the Fabric ShaderPack GameTest
- Visual baseline: [UnityGenshinToonShader](https://github.com/kaze-mio/UnityGenshinToonShader) `Images/image_0.png`

The `.vrm` itself is not vendored; download it and load it once to regenerate the
maps, as described in `docs/examples/sendagaya-shino/README.md`.
