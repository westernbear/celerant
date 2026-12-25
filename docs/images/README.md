# Example images

Everything here is recorded in Minecraft with **CC0** VRM models. The repository ships no copyrighted character.

- Models: [VRoid CC0 sample models](https://opengameart.org/content/vroid-studio-cc0-models) by the VRoid Project, [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/). **Sendagaya Shino** unless noted. `avatars.webp` adds AvatarSample D, E, F, and G and Sakurada Fumiriya.
- Setup: Minecraft 26.3, Celerant 1.7.0, MCglTF 26.3-2.6.0, Iris 1.12.3, BSL 10.1.9 unless labeled, 2026-12-25.
- Recorder: [`AvatarReel`](../../fabric/src/gametest/java/io/github/westernbear/celerant/client/AvatarReel.java) in the Fabric client GameTest, in a generated world with the seed `celerant`. One picture per game tick, played at 20 per second unless noted. Labels, crops, and the wipe are added afterwards; the avatar and the world are not retouched.

| File | What it shows |
| --- | --- |
| `hero.webp` | The default player and the avatar on the same run, joined by a wipe |
| `styles.webp` | BSL with the toon shader off, then the three styles, from 400 to 11500 ticks |
| `tuning.webp` | Outline width 1 to 3, shadow tint white to blue, saturation 1 to 0. The sliders are drawn from the values in use |
| `motions.webp` | Nine motions |
| `motion-before-after.webp` | **Interaction motions** off, which is how 1.6 moved, and on |
| `emotes.webp` | Ten of the emotes on the radial menu |
| `day.webp` | One day in 80 pictures, 14 per second |
| `campfire.webp` | The hands reach for a campfire at night |
| `shaderpacks.webp` | Twelve ShaderPacks at 2200 ticks, each in a fresh process |
| `avatars.webp` | Six models with the **wave** emote |
| `performance.png` | Median frame times of 300 samples in a flat test world with one detailed avatar |
| `settings-*.webp` | The control center |
| `example-shino-*.png` | Full pictures with BSL, Complementary Reimagined, Complementary Unbound, and BSL with the toon shader off |
| `example-shino-motion.gif`, `example-shino-daynight.gif`, `example-shino-times-of-day.png` | The motions and the day again for pages that do not show WebP |

The styles follow publicly documented behavior of each game's character rendering. No game code, assets, or screenshots are included.
