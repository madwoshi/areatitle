# Third-party notices

AreaTitle is licensed under **GPL-3.0-only** (see `LICENSE`). It bundles two
font files, both of which are used to reproduce the look of
[EndfieldTextGenerator](https://github.com/RXLX-CHINA/EndfieldTextGenerator).

## Noto Sans Hans Black (`title_cjk.otf`)

- File: `src/main/resources/assets/areatitle/font/title_cjk.otf`
- Upstream: Google Noto Sans CJK / Noto Sans SC
- License: **SIL Open Font License 1.1** — full text in `licenses/OFL-1.1.txt`
- Copyright: Copyright 2018 The Noto Project Authors
  (https://github.com/googlefonts/noto-fonts)

The font is redistributed unmodified inside the mod jar. The OFL permits
bundling and redistribution with software; the font itself may not be sold on
its own.

## EndfieldByButan (`title_display.ttf`)

- File: `src/main/resources/assets/areatitle/font/title_display.ttf`
- Upstream: [lhclbt/Endfield_Font](https://github.com/lhclbt/Endfield_Font),
  also distributed with
  [RXLX-CHINA/EndfieldTextGenerator](https://github.com/RXLX-CHINA/EndfieldTextGenerator)
- Nature: a fan-made display font inspired by the Arknights: Endfield UI
  (Sarkaz-style geometric lettering). The upstream repositories do not ship a
  separate font license file.
- Copyright belongs to the original font author(s). This mod only bundles the
  unmodified font for the decorative code line and the optional Latin display
  style.

If you plan to redistribute this mod commercially or on a large scale, verify
the font permission with the original author first. If that is not possible,
delete `title_display.ttf` and set `showCodeLine = false` (or accept the
built-in fallback font); the mod still works without it.

## EndfieldTextGenerator

- https://github.com/RXLX-CHINA/EndfieldTextGenerator — **GPL-3.0**
- AreaTitle's layout proportions and visual language (white heavy title, kicker,
  gradient divider, faded English subtitle, coded decoration line) are inspired
  by that project. AreaTitle does **not** include its Python source; the Java
  renderer in `com.areatitle.client.TitleRenderer` is an independent
  implementation for Minecraft's HUD.

## Minecraft / Forge

AreaTitle is an unofficial mod and is not affiliated with Mojang, Microsoft or
the Forge team. Minecraft is a trademark of Mojang Synergies AB.
