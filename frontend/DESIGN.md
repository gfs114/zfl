---
version: alpha
name: Window Serif
description: "A dark, picture-first iOS style where the screen is a living dusk scene darkened toward night ink, and the interface is only a classical old-style serif laid centred over it. The signature anchor is the halo window: one circular cut-out of the scene ringed by a 1pt luminous pale-cyan line and faint echo arcs. The UI has no hue of its own: warm white type, smoked glass, one cyan line."
colors:
  primary: "#F4F1EA"
  accent: "#8DD4E9"
  dark:
    canvas: "#0A1820"
    field: "#15313F"
    field-lifted: "#1F3E4D"
    dusk: "#453137"
    dusk-deep: "#2E2226"
    scrim: "#0A1820D9"
    glass: "#FFFFFF24"
    glass-stroke: "#FFFFFF4D"
    hairline: "#FFFFFF1F"
    ink: "#F4F1EA"
    text: "#F4F1EA"
    secondary: "#C8CDD0"
    tertiary: "#8A969C"
    initial: "#DCE7EA"
    halo: "#8DD4E9"
    halo-echo: "#78AABA66"
    bar: "#B9B0AE"
  light:
    canvas: "#F4F1EA"
    surface: "#FBF9F4"
    hairline: "#D9D4CA"
    ink: "#1E2A30"
    text: "#1E2A30"
    secondary: "#4F5C62"
    tertiary: "#7D878C"
    initial: "#2C4650"
    halo: "#3E8EA6"
    glass: "#1E2A300F"
    glass-stroke: "#1E2A3033"
typography:
  display: { fontFamily: Cormorant Garamond, fontSize: 30px, fontWeight: 400, lineHeight: 1.15, letterSpacing: 0.2px }
  screen-title: { fontFamily: Cormorant Garamond, fontSize: 28px, fontWeight: 400, lineHeight: 1.15, letterSpacing: 0.2px }
  place: { fontFamily: Cormorant Garamond, fontSize: 17px, fontWeight: 400, lineHeight: 1.3, letterSpacing: 0.1px }
  body: { fontFamily: Cormorant Garamond, fontSize: 17px, fontWeight: 400, lineHeight: 1.5, letterSpacing: 0px }
  initial: { fontFamily: Cormorant Garamond, fontSize: 78px, fontWeight: 400, lineHeight: 0.9, letterSpacing: 0px }
  figure: { fontFamily: Cormorant Garamond, fontSize: 24px, fontWeight: 400, lineHeight: 1.0, letterSpacing: 0.3px }
  row: { fontFamily: Cormorant Garamond, fontSize: 16px, fontWeight: 400, lineHeight: 1.3, letterSpacing: 0px }
  tile-title: { fontFamily: Cormorant Garamond, fontSize: 15px, fontWeight: 400, lineHeight: 1.2, letterSpacing: 0.1px }
  button: { fontFamily: Cormorant Garamond, fontSize: 15px, fontWeight: 400, lineHeight: 1.0, letterSpacing: 0.2px }
  filter: { fontFamily: Cormorant Garamond, fontSize: 13px, fontWeight: 400, lineHeight: 1.0, letterSpacing: 0.3px }
  tag: { fontFamily: Cormorant Garamond, fontSize: 12px, fontWeight: 400, lineHeight: 1.2, letterSpacing: 0.4px }
  caption: { fontFamily: Cormorant Garamond, fontSize: 11px, fontWeight: 400, lineHeight: 1.2, letterSpacing: 0.4px }
rounded:
  bar: 9999px
  window: 9999px
  tile: 9999px
  icon-button: 9999px
  capsule: 20px
  sheet: 24px
  rule: 0px
spacing:
  margin: 24px
  window-diameter: 322px
  tile-diameter: 128px
  grid-gap: 22px
  section-gap: 28px
  row-height: 41px
  button-height: 40px
  icon-button: 44px
---

## Project overrides

- 运行平台为 Vue 3 + Vite 移动端 Web（非原生 iOS）：1pt 按 1px 处理，视口容器 `max-width: 402px` 居中，外层桌面底为更深的夜色。
- 黄昏场景暂以纯 CSS 渐变模拟（尚无摄影作品素材）；后续接入真实照片后须以图片为背景，并按规范叠加底部 85% night-ink scrim 后再放置正文。
- 中文排版沿用规范：同一套字重 400 的字体栈，中文 `+0.05em` 字距、行高 1.7、绝不加粗；中文标题不使用负 `letter-spacing`。
- 网格 medallion 直径按 402px 视口两列布局自适应：`min(128px, (100vw - 边距×2 - 列距) / 2)`。
- 本阶段仅深色主模式；浅色 bone 主题变量已入 Token 文件，留给后续设置页。

# Design System: Window Serif (iOS)

All dimensions are iOS points (front matter writes px; 1px = 1pt). Reference device: iPhone 17 Pro, 402pt wide.

## 1. Visual Theme & Atmosphere

Window Serif is a still evening seen through a round pane of glass. There is no base colour: the full-bleed illustration *is* the background, and a gradient pulls its lower half into night ink `#0A1820` at 85% so text can sit there. Browse screens use a still field (`#15313F`, or dusk `#453137` for evening data), lighter at the top like sky.

The signature is **the halo window**: a circular cut-out of the scene (80% of width) in the upper half, ringed by a 1pt pale-cyan line `#8DD4E9` with soft glow and 2–3 faint echo arcs (`#78AABA` 40%) — light refracting on glass. In grids it shrinks to a 128pt medallion; only the featured one keeps its halo.

Everything else is type: one classical old-style serif with long ascenders, centred, regular weight, warm white plus two quieter greys. Controls are smoked glass. Nothing bold, nothing boxed, nothing coloured but the cyan line.

**Key Characteristics:**
- Dark is the primary mode; light bone `#F4F1EA` is Settings-only
- Halo window: 1pt `#8DD4E9` ring + 8pt glow 35% + echo arcs
- One serif, weight 400 only; hierarchy by size and colour
- Three-up stat strip with 0.5pt vertical hairlines
- Glass capsules `#FFFFFF` 14%, 0.5pt `#FFFFFF` 30% stroke
- 44pt glass icon buttons in top corners; no nav or tab bar
- Three-line drop initial `#DCE7EA` on long-form text
- Thin pill bars; one cyan datum, rest warm grey

## 2. Color Palette & Roles

### Ink (on dark)
- **Warm white** `#F4F1EA`: titles, body, rows, figures, selected filter, labels. 15.8:1 on `#0A1820`, 9.0:1 on `#453137`.
- **Place grey** `#C8CDD0`: place line, subtitles. 11.4:1 on night ink.
- **Tag grey** `#8A969C`: tags, captions, idle filters, axis, counts. ~5.6:1 on night ink — metadata only.
- **Initial** `#DCE7EA`: drop capital, cooler white.

### Surfaces
- **Picture + scrim**: clear at 40% height → `#0A1820` 85% at bottom.
- **Field** `#15313F` (top lifted to `#1F3E4D`): grid/browse screens.
- **Dusk** `#453137` → `#2E2226`: stats/evening screens.
- **Glass** `#FFFFFF` 14% + 30% stroke, 20pt blur over pictures.
- **Hairline** `#FFFFFF` 12%, 0.5pt: rows, dividers, baseline.
- **Medallion rim**: 4pt `#1F3E4D` ring on grid tiles.

### Accent discipline
- **Halo cyan** `#8DD4E9`, the only drawn hue: halo ring or one highlighted bar per screen.
- **Echo** `#78AABA` 40%: arcs only. All other colour comes from the pictures.

**Light (Settings only)**: bone `#F4F1EA`, ink `#1E2A30` (13.1:1), rules `#D9D4CA`.

## 3. Typography & Hierarchy

Family: Cormorant Garamond (bundled); fallback Iowan Old Style → Georgia. Chinese: PingFang SC Light, centred, generous spacing (+0.05em, line height 1.7); never bold.

| Role | Size | Weight | Line height | Tracking | Use |
|---|---|---|---|---|---|
| Display | 30pt | 400 | 1.15 | +0.2 | Cover/detail title |
| Screen Title | 28pt | 400 | 1.15 | +0.2 | Browse/stats header |
| Place | 17pt | 400 | 1.3 | +0.1 | Place line / subtitle in `#C8CDD0` |
| Body | 17pt | 400 | 1.5 | 0 | Intro / story |
| Initial | 78pt | 400 | 0.9 | 0 | Drop cap spanning 3 body lines |
| Figure | 24pt | 400 | 1.0 | +0.3 | Stat numerals |
| Row | 16pt | 400 | 1.3 | 0 | List rows |
| Tile Title | 15pt | 400 | 1.2 | +0.1 | Medallion caption |
| Button | 15pt | 400 | 1.0 | +0.2 | Capsule labels, sentence case |
| Filter | 13pt | 400 | 1.0 | +0.3 | Text filter tabs |
| Tag | 12pt | 400 | 1.2 | +0.4 | Dotted tag line |
| Caption | 11pt | 400 | 1.2 | +0.4 | Units, meta, axis |

Principles: sentence case; no all-caps or UI italics; separators ` · `; durations `3 h 10`; lining figures in stats.

## 4. Component & Surface Craft

- **Halo window**: 322pt circle, centre ~34% height; parallax crop, slightly brighter than surround. Ring 1pt cyan, glow r8 35%; echo arcs 1pt, 60–120° sweeps, radii +10/+18pt.
- **Medallion tile**: 128pt circle, 4pt rim; featured adds halo at +8pt. Tile Title 10pt below, Caption meta 3pt below. Two columns.
- **Glass icon button**: 44pt circle, 18pt glyph at 1.5pt stroke, 16pt from edges.
- **Capsule button**: 40pt, r20, 18pt h-padding, 14pt glyph + 8pt + label. Single: centred, intrinsic. Paired: equal widths, 12pt gap.
- **Stat strip**: 3 columns, max 300pt; figure, 4pt, caption; dividers 36pt tall.
- **Filter tabs**: plain text, 22pt apart; selected warm white; no underline, no pill.
- **List row**: 41pt; title left, count (Caption) at 70% width, duration right; hairline below.
- **Section label / footnote**: Caption or Filter size, tag grey.

## 5. Layout, Spacing & Rhythm

- Margins 24pt (rows 28pt); cover body max 320pt, centred.
- Cover: window →36→ title →8→ place →10→ tags →32→ body →28→ stats →40→ capsule.
- Browse: title →6→ subtitle →18→ filters →20→ grid (row gap 22).
- Stats: header →24→ strip →40→ chart (150pt) →28→ list.
- Bottom inset: 34pt home indicator + 24pt; no tab bar.
- Text starts below the window or on the scrim, never on bright sky.

## 6. Data, Media & Interactive States

- **Bar chart**: 12 bars, 5pt wide, round caps, `#B9B0AE` 85%; zero = 6×1pt dash. Highlight: cyan + 6pt glow, value label above, month letter in warm white. No gridlines or y-axis.
- **Stat figures**: no deltas, no colour; units spelled out.
- **Media**: painterly flat layers, dusk palettes; drift ≤ 1.5% / 20s; parallax 0.3×.
- **Selected**: text turns warm white; tile gains halo. Never a tinted background.
- **Pressed**: glass 22%, scale 0.97 (icons 0.94), 120ms.
- **Loading**: field-filled window, rotating echo arc; no spinners.
- **Empty**: empty halo ring over one centred Place line in tag grey.

## 7. Do's & Don'ts

**Do**
- Let the picture be the background and the halo window the single focal point.
- Centre titles, place lines and tags; set every string in the one serif at weight 400.
- Keep controls as smoked glass capsules or 44pt glass circles with white glyphs.
- Reserve `#8DD4E9` for one element per screen: the halo or the highlighted datum.
- Darken toward the bottom with the night-ink scrim before placing body text.

**Don't**
- Never use sans-serif titles (or bold serif to fake hierarchy).
- Never use coloured buttons — glass and white only.
- Never put white panels or cards over the picture.
- Never set text over the brightest part of the image.
- Don't add a tab bar or nav bar on picture screens.
- Don't add rectangular cards, drop shadows, or a second accent hue.
- Don't use all-caps labels, red/green deltas, or chart gridlines.
