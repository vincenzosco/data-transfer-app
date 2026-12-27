---
name: Copia Dati
description: Quiet native Android utility for moving a phone's content straight to another phone.
colors:
  paper: "#F4F4F2"
  surface: "#FFFFFF"
  surface-alt: "#E9EAE6"
  ink: "#1C1F21"
  soft-ink: "#565D62"
  line: "#DCDDD8"
  accent: "#1D4E80"
  accent-soft: "#E3ECF5"
  on-accent: "#FFFFFF"
  attention-soft: "#F7EFD9"
  attention-ink: "#6B4E12"
  danger: "#B3261E"
  danger-soft: "#F9E3E0"
  on-danger-soft: "#5B1510"
  dark-paper: "#101214"
  dark-surface: "#191C1F"
  dark-surface-alt: "#24282C"
  dark-ink: "#ECEEEF"
  dark-soft-ink: "#A7ADB3"
  dark-line: "#30353A"
  dark-accent: "#89B2DE"
  dark-accent-soft: "#1C2C3D"
  dark-on-accent: "#0A1B2D"
  dark-attention-soft: "#342D1D"
  dark-attention-ink: "#E8CE95"
  dark-danger: "#FF8A80"
  dark-danger-soft: "#44211E"
  dark-on-danger-soft: "#FFDAD6"
typography:
  display-large:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "44px"
    fontWeight: 600
    lineHeight: 1.08
    letterSpacing: "-0.6px"
  display-medium:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "36px"
    fontWeight: 600
    lineHeight: 1.12
    letterSpacing: "-0.4px"
  display-small:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "30px"
    fontWeight: 600
    lineHeight: 1.18
    letterSpacing: "-0.2px"
  headline-large:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "25px"
    fontWeight: 600
    lineHeight: 1.22
    letterSpacing: "-0.2px"
  headline-medium:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "22px"
    fontWeight: 600
    lineHeight: 1.26
    letterSpacing: "-0.2px"
  headline-small:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "19px"
    fontWeight: 600
    lineHeight: 1.3
  title-large:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "18px"
    fontWeight: 600
    lineHeight: 1.35
  title-medium:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "16px"
    fontWeight: 600
    lineHeight: 1.35
  title-small:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "14.5px"
    fontWeight: 500
    lineHeight: 1.4
  body-large:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "16px"
    fontWeight: 400
    lineHeight: 1.5
  body-medium:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "15px"
    fontWeight: 400
    lineHeight: 1.45
  body-small:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "13px"
    fontWeight: 400
    lineHeight: 1.4
  label-large:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "15px"
    fontWeight: 500
    lineHeight: 1.25
  label-medium:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "13px"
    fontWeight: 500
    lineHeight: 1.3
  label-small:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "12px"
    fontWeight: 400
    lineHeight: 1.35
  section-label:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "13px"
    fontWeight: 500
    lineHeight: 1.3
  mono-code-display:
    fontFamily: "Atkinson Hyperlegible Mono, monospace"
    fontSize: "36px"
    fontWeight: 500
    lineHeight: 1.15
    letterSpacing: "2px"
    fontFeature: "tnum"
  mono-code-input:
    fontFamily: "Atkinson Hyperlegible Mono, monospace"
    fontSize: "26px"
    fontWeight: 500
    lineHeight: 1.2
    letterSpacing: "8px"
    fontFeature: "tnum"
  metric-display:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "44px"
    fontWeight: 600
    lineHeight: 1
    fontFeature: "tnum"
  metric-total:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "30px"
    fontWeight: 600
    lineHeight: 1.2
    fontFeature: "tnum"
  metric-small:
    fontFamily: "Atkinson Hyperlegible Next, sans-serif"
    fontSize: "12.5px"
    fontWeight: 400
    lineHeight: 1.3
    fontFeature: "tnum"
rounded:
  thumb: "8px"
  control: "10px"
  panel: "14px"
  dialog: "16px"
spacing:
  xs: "4px"
  sm: "8px"
  md: "12px"
  base: "16px"
  page: "20px"
  section: "28px"
components:
  action-plate-primary:
    backgroundColor: "{colors.accent}"
    textColor: "{colors.on-accent}"
    typography: "{typography.title-medium}"
    rounded: "{rounded.panel}"
    padding: "14px 16px"
    height: "76px"
  action-plate-secondary:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    typography: "{typography.title-medium}"
    rounded: "{rounded.panel}"
    padding: "14px 16px"
    height: "76px"
  button-filled:
    backgroundColor: "{colors.accent}"
    textColor: "{colors.on-accent}"
    typography: "{typography.label-large}"
    rounded: "{rounded.control}"
    padding: "14px 20px"
    height: "52px"
  button-outlined:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    typography: "{typography.label-large}"
    rounded: "{rounded.control}"
    padding: "14px 20px"
    height: "52px"
  button-text:
    backgroundColor: "transparent"
    textColor: "{colors.accent}"
    typography: "{typography.label-large}"
    rounded: "{rounded.control}"
    padding: "10px 12px"
    height: "48px"
  button-destructive-outline:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.danger}"
    typography: "{typography.label-large}"
    rounded: "{rounded.control}"
    padding: "14px 20px"
    height: "52px"
  panel:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.panel}"
    padding: "16px"
  chip:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    typography: "{typography.label-large}"
    rounded: "{rounded.control}"
    padding: "6px 6px"
  chip-selected:
    backgroundColor: "{colors.accent-soft}"
    textColor: "{colors.accent}"
    typography: "{typography.label-large}"
    rounded: "{rounded.control}"
  text-field:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    typography: "{typography.body-medium}"
    rounded: "{rounded.control}"
    padding: "16px"
  pairing-code:
    textColor: "{colors.ink}"
    typography: "{typography.mono-code-display}"
  notice-attention:
    backgroundColor: "{colors.attention-soft}"
    textColor: "{colors.ink}"
    rounded: "{rounded.panel}"
    padding: "14px"
  notice-error:
    backgroundColor: "{colors.danger-soft}"
    textColor: "{colors.on-danger-soft}"
    rounded: "{rounded.panel}"
    padding: "14px"
  notice-info:
    backgroundColor: "{colors.accent-soft}"
    textColor: "{colors.ink}"
    rounded: "{rounded.panel}"
    padding: "14px"
---

# Design System: Copia Dati

## Overview

**Creative North Star: "The Quiet Handoff"**

Copia Dati is a phone-to-phone migration utility used in hand, often with two phones side by side and no reliable internet. The interface is a quiet, well-made Android tool: it states what travels, which two phones are involved, what is selected and what is happening now. Warm neutral paper, white hairline panels, deep ink and a single blue accent replace the airmail ribbon, stamps, perforations, uppercase mono labels and boxed cards of the previous pass that still read as AI-generated.

The look is native Material 3 with one deliberate point of view: Atkinson Hyperlegible Next set in sentence case at calm weights, real tabular numbers for everything counted or measured, and one thin route line that joins the sender and receiver. Colour does only functional jobs; borders separate; white space and type weight carry hierarchy. Nothing imitates paper, ink, stamps or other physical material, and nothing asks the user to decode a metaphor before moving gigabytes.

**Key Characteristics:**
- Warm neutral paper (`#F4F4F2`) with white 1px-bordered panels (`#FFFFFF`), ink `#1C1F21`, soft ink `#565D62` and hairline `#DCDDD8`.
- One deep blue accent (`#1D4E80`, dark `#89B2DE`) for the primary action, active state and the route line; no secondary decorative colour.
- Dark graphite palette (`#101214` ground, `#191C1F` panels) mirrored for night use, not a separate black theme.
- Atkinson Hyperlegible Next for all UI and tabular metrics; Atkinson Hyperlegible Mono only for the six-digit pairing code and code entry.
- Sentence-case section labels, flat 1px borders, 8–16dp radii and zero shadows on panels and controls.
- Signature components: the two-endpoint `RouteEndpoints` row, the thin 6dp progress line that fills between sender and receiver, and the white pairing `SurfacePanel` with QR, code and expiry.

## Colors

A restrained neutral scale with one deep blue accent and functional attention, danger and selection tints, mirrored in a graphite dark palette.

### Primary
- **Deep Blue Accent** (`#1D4E80`): the filled "Send data" plate and primary buttons, active progress fill, links, text-button labels, active tab, selected chip text and checked checkboxes. On dark surfaces the tint lifts to **Night Accent** (`#89B2DE`) with **Night On-Accent** (`#0A1B2D`) text.
- **Accent Soft** (`#E3ECF5`): selected chip fill, selected media-row wash at 55%, info notice ground. On dark, **Night Accent Soft** (`#1C2C3D`).

### Secondary
- **Attention Soft** (`#F7EFD9`) and **Attention Ink** (`#6B4E12`): permission notices, USB permission requests and other things the user must resolve. On dark, **Night Attention Soft** (`#342D1D`) and **Night Attention Ink** (`#E8CE95`).

### Tertiary
- **Danger** (`#B3261E`), **Danger Soft** (`#F9E3E0`) and **On-Danger Soft** (`#5B1510`): failed transfers, stop-transfer controls and confirmation, expired pairing code. On dark, **Night Danger** (`#FF8A80`), **Night Danger Soft** (`#44211E`) and **Night On-Danger Soft** (`#FFDAD6`).

### Neutral
- **Paper** (`#F4F4F2`): scaffold, app-bar ground and launch window in light mode; **Night Paper** (`#101214`) in dark mode.
- **Surface** (`#FFFFFF`): panels, outlined buttons, chips, inputs and dialogs; **Night Surface** (`#191C1F`) in dark mode.
- **Surface Alt** (`#E9EAE6`): thumbnails without images, disabled button ground, progress track; **Night Surface Alt** (`#24282C`) in dark mode.
- **Ink** (`#1C1F21`) and **Soft Ink** (`#565D62`): primary and secondary text, icons and labels; **Night Ink** (`#ECEEEF`) and **Night Soft Ink** (`#A7ADB3`) in dark mode.
- **Line** (`#DCDDD8`): every 1px panel border, hairline divider, input outline and tab divider; **Night Line** (`#30353A`) in dark mode.

### Named Rules
**The One Accent Rule.** Deep blue (`#1D4E80` / `#89B2DE`) marks the primary action, the active state, the route line and selection. Attention yellow and danger red appear only to report a condition the user can act on; everything else stays on the neutral scale.

**The Functional Colour Rule.** A colour never carries meaning alone: selection adds a checkbox or chip fill, transfer state adds an icon and a word, expiry adds text and a timer-off icon.

## Typography

**Display / Body / Label Fonts:** Atkinson Hyperlegible Next (400/500/600/700) for all prose, headings, controls and tabular numbers; Atkinson Hyperlegible Mono (400/500/700) only for the six-digit pairing code and the pairing-code entry field. Both faces are self-hosted under `assets/fonts/` with their SIL OFL licenses. Next's low-vision-friendly letterforms carry long Italian and English copy at 1.3× text scale; Mono is reserved for the one code the user may read aloud or type character by character.

### Hierarchy
- **Display Large / Medium / Small** (44/36/30px, 600, 1.08–1.18, -0.6 to -0.2px tracking): reserved for the single monumental number in a state — the live percentage, transferred total or delivered size.
- **Headline Large / Medium / Small** (25/22/19px, 600, 1.22–1.3): screen leads such as "Cerca l'altro telefono" and transfer status "Invio in corso".
- **Title Large / Medium / Small** (18/16/14.5px, 600/500, 1.35–1.4): app-bar titles, endpoint names, action-plate titles, row titles, notice titles and dialogs.
- **Body Large / Medium / Small** (16/15/13px, 400, 1.4–1.5): explanatory sentences, dialog body and supporting copy in ink or soft ink.
- **Label Large / Medium / Small** (15/13/12px, 500/400, 1.25–1.35): button and chip labels, compact metadata.
- **Section Label** (13px, 500, 1.3, soft ink, sentence case): quiet group headings such as "Altri strumenti", "Dove cercare" and "Elemento in corso".
- **Mono Code Display / Code Input** (36px / 26px Atkinson Hyperlegible Mono, 500, tabular, 2px / 8px tracking): the six-digit pairing code and the centered code field.
- **Metric Display / Total / Small** (44/30/12.5px, 600/600/400 Next, tabular figures, `FontFeature.tabularFigures()`): percent, transferred bytes, counts, sizes, dates, timers and speeds.

### Named Rules
**The Sentence-Case Label Rule.** Section labels are 13px Next in sentence case. No uppercase tracked eyebrows, no mono field labels and no letterspaced metadata costume; hierarchy comes from weight, size and soft ink.

**The Code-Only Mono Rule.** Atkinson Hyperlegible Mono appears only on the six-digit pairing code and its entry field. Counts, sizes, dates, percentages and speeds use tabular Next; prose is never mono.

## Layout

A single compact phone column built on Material 3 `Scaffold`, `AppBar`, `TabBar`, `ChoiceChip`, `CheckboxListTile`, `AlertDialog` and `PopupMenuButton`. Screens use `ListView` with 20px side padding, 8–12px top padding and 28px bottom padding; panels use 16–20px internal padding; 14–22px separates groups, 12px separates the two home action plates, and chips wrap with 8px gaps.

- **Home:** app-bar title and globe language action, plain explanatory sentence, `RouteEndpoints` row (This phone → The other phone), optional permission notice, filled "Send data" plate, outlined "Receive data" plate, sentence-case "More options" hairline list with USB cable and Received log, quiet footer.
- **Receive:** explanatory sentence, white pairing panel with QR tile, six-digit code, expiry timer and "New code" outlined button, status line "Listening", numbered "On the other phone" steps and Wi-Fi fallback note.
- **Send:** lead heading and instructions, `RouteEndpoints` row, full-width outlined refresh button, optional notices, discovered-peer hairline list with device names and connection kind, or a quiet waiting line.
- **Content chooser:** sentence-case group labels above wrapping scope, album and content chips; a wrapping toolbar with list label, Select all and sort menu; hairline media or category rows; a white bottom summary bar with selected count, destination and a full-width primary button.
- **Transfer:** `RouteEndpoints` with From/To names and the thin 6dp progress line, status heading with icon, large tabular percentage beside transferred/total bytes, current item with speed, and a red-outlined stop button; completion shows a flat summary panel with items, bytes and details.
- **Large text:** the media toolbar wraps and the bottom summary bar stacks summary above the button, so 360dp width at 1.3× font scale never squeezes labels. `test/large_text_layout_test.dart` guards every screen and state at 360×800 logical, 1.3× text scale.
- **Touch targets:** Material padded tap targets; filled and outlined buttons are 52px tall, text buttons 48px, action plates at least 76px, list rows at least 64px.
- **System chrome:** transparent status bar with palette-matched icons, paper-colored navigation bar, and a root `PopScope` that routes system Back to Home from any sub-screen while letting Back exit from Home.
- **Launch surface:** Android launch/splash grounds use `#F4F4F2` light and `#101214` dark via `values/colors.xml` and `values-night/colors.xml`; the adaptive launcher background is `#1D4E80` with the white Material `swap_horiz` foreground.

## Elevation & Depth

No shadows on panels, buttons, chips, dialogs or rows. Depth comes from tonal layering — `paper` ground, `surface` panel, `surfaceAlt` track/thumbnail — separated by 1px `line` borders. Everything uses `elevation: 0` and `surfaceTint: Colors.transparent`. The only shadow is the Material elevation-2 shadow under popup menus (language, sort); snackbars use the inverted ink ground.

**Shadow Vocabulary**
- **popup-menu** (`Material elevation 2`, approx. `0 2px 6px rgba(28, 31, 33, 0.18)`): language and sort popup menus only.
- **flat** (`none`): every panel, action plate, button, chip, dialog, notice and list row.

### Named Rules
**The Flat Hairline Rule.** If an element needs separation, add a 1px border or a tonal step, never a drop shadow or glow. Dialogs keep elevation 0 with a 1px line border.

## Shapes

Calm rounded rectangles with full 1px outlines: thumbnails and QR tile 8px, controls/chips/inputs 10px, panels/action plates/notices 14px, dialogs 16px, progress line 3px (6px tall). No stamps, rotated badges, perforated edges, diagonal ribbons, side stripes, glass or faked physical material.

### Named Rules
**The One Route Line Rule.** The only signature ornament is the single thin route line under the two endpoint fields, and it appears only on Transfer. It fills left to right in the accent colour and is always paired with the percentage and byte count in text.

## Components

**Action plates** are the home's two large choices, both full-width, 76px minimum height, 14px corners, 16/14px padding and no shadow. The primary plate is accent-filled with on-accent icon, title, subtitle and trailing arrow; the secondary is surface white with 1px line border, accent leading icon, ink title and soft-ink trailing arrow. They respond with Material `InkWell` ripple and clip their ink to the panel shape.

**Buttons** carry one filled accent action per screen: 52px minimum height, 10px radius, 14/20px padding, 15px 500 label, disabled ground `surfaceAlt` with soft-ink text. Outlined buttons use surface ground, ink text and 1px line border; text buttons are accent, 48px minimum target, 10/12px padding. Stop transfer is an outlined button with danger text and 45%-opacity danger border; its confirmation dialog uses the danger fill. Dialogs keep Material 3 actions and 16px corners with a 1px border.

**Panels** (`SurfacePanel`) are flat white surfaces with a 1px `line` border, 14px radius and no shadow. They hold the pairing sheet, transfer summary and preparing/cancelled states. Lists do not sit in boxed cards; they use `_HairlineGroup` — a top and bottom hairline with 1px dividers indented beside icons or thumbnails.

**Inputs & Chips** use the Material 3 `TextField` filled with white, 10px corners and a 1px line outline; focus border is 1.6px accent. Pairing-code entry centres 26px Mono digits with 8px tracking. Scope, album and content chips are white with 1px line borders and 13.5px Next labels; selected chips take `accentSoft` fill, a 55%-opacity accent border and medium accent label, with no checkmark.

**Navigation** stays native Material 3: a top `AppBar` with 18px 600 title on the paper ground, a 48dp back arrow returning to Home, and a globe `PopupMenuButton` for Italian/English on Home. Received log uses a two-tab `TabBar` with an accent indicator and hairline divider; system Back returns to Home through `PopScope`.

**RouteEndpoints & EndpointField.** The two-phone row used on Home, Send and Transfer: two `Expanded` endpoint columns separated by an 18px forward arrow icon, each with a 12.5px sentence-case soft-ink label, a 16px 600 ink name (up to two lines, ellipsized) and an optional 12.5px tabular detail. On Transfer it adds a 6px `LinearProgressIndicator` that animates over 300ms ease-out (instant under reduced motion), with semantics label and percent value.

**Receive pairing panel.** A white `SurfacePanel` with 20px padding: centred 172px QR tile on a white 8px-cornered square with 1px line border (keeps QR scannable in dark mode), 36px Mono spaced code (`482 913`), schedule icon with "Code expires in m:ss" tabular timer, and full-width outlined "New code" button. Expired state swaps QR and code for a surface-alt placeholder with timer-off icon, danger "Code expired" title, soft-ink instruction and the same new-code action.

**Notices** (`NoticeCard`) are flat 14px-radius tinted sheets with 14px padding, 20px leading icon, 14.5px 600 title and 13px detail. Attention uses attention-soft ground with attention-ink icon, error uses danger-soft with danger text/icon, info uses accent-soft with accent icon; an optional text action is 48px tall. Completion is not a notice: it is a flat summary panel with items, total bytes in accent and per-category detail lines.

**Lists & rows.** Media rows are at least 64px tall with a 48px 8px-radius thumbnail (surface-alt icon tile until loaded), 15px medium ink file name, 12.5px tabular soft-ink size and album, and a trailing Material checkbox; selected rows wash accent-soft at 55%. Category rows are `CheckboxListTile` with 22px soft-ink category icon, title and tabular count/size subtitle. Received rows show icon, contact/number, tabular date on the right and message or call type beneath.

## Do's and Don'ts

### Do:
- **Do** keep the light ground `#F4F4F2`, dark ground `#101214`, ink `#1C1F21` / `#ECEEEF` and 1px rules `#DCDDD8` / `#30353A`.
- **Do** reserve `#1D4E80` / `#89B2DE` for the single primary action, active tab, route line, links and selection.
- **Do** set every code, count, size, date, percentage and speed in Atkinson Hyperlegible Next with tabular figures; use Mono only for the pairing code and code field.
- **Do** write section labels in sentence case at 13px and keep hierarchy in weight, size and space.
- **Do** keep panels, action plates, buttons, chips and dialogs flat at elevation 0 with 1px borders and 8–16px radii.
- **Do** preserve Material 3 navigation, 48dp tap targets, system Back behavior, Italian/English strings, light/dark themes and complete states at 360dp and 1.3× text scale.

### Don't:
- **Don't** reintroduce the airmail world: no chevron ribbon, postmark stamp, perforated edge, rotate badge, diagonal tape or customs-slip decoration.
- **Don't** use uppercase tracked mono labels, decorative eyebrows, monospaced technical costumes or prose in Mono.
- **Don't** use warm cream grounds, teal accents, Sora typography, gradients, glass/blur or drop shadows on panels and controls.
- **Don't** use attention yellow or danger red for decoration, primary buttons or general backgrounds; they are functional only.
- **Don't** use a coloured bar down one side of a box, side stripes, nested cards, emoji, unicode glyphs as icons or hand-drawn stand-ins for Material icons.
- **Don't** colour-code state without a word or icon, hide real counts and sizes, or replace Material controls with bespoke imitations.
