---
trigger: always_on
description: Android TV (10-foot, D-pad remote) rules for any UI or player change in CCloud+
---

# CCloud+ Android TV rules

One codebase serves phones, tablets and Android TV. The current improvement effort targets TV, but no change may regress the mobile path.

## Focus is the primary interaction

- Every interactive element must be reachable by D-pad and must show a visible focus state. `Modifier.clickable` already adds a focus target, so pairs with `indication = null` need an explicit border/scale/brightness change.
- Use exactly one focus target per item: `clickable(interactionSource, indication, onClick)` alone, or `focusable(interactionSource).clickable(...)`. Never `clickable(...).focusable(...)` — the second node causes a dead first press.
- A screen must request initial focus on its primary action (`FocusRequester` + `LaunchedEffect` after the node is attached, wrapped in `runCatching`), and restore the previously focused item when returning from a detail screen.
- Animate focus with `Modifier.graphicsLayer { scaleX/scaleY }`, not `Modifier.scale`; `scale` re-runs layout every frame and stutters on TV boxes.

## Remote-first interaction patterns

- Long press is not a primary action on TV: pair `combinedClickable(onLongClick)` with a focusable «⋮» affordance, or map `KEYCODE_MENU`.
- Do not put TV flows behind touch-only UI: `ModalBottomSheet`, drag handles, swipe and `PullToRefreshBox` stay mobile-only. On TV use a centered `Dialog` with a focusable column, or an explicit «بازخوانی» button.
- Never intercept `DPAD_CENTER` / `DPAD_LEFT` / `DPAD_RIGHT` / `BACK` at Activity level; it makes focused buttons unreachable and the behavior depends on whether Compose holds focus. Handle a key only where the focused element needs it.
- Player controls are a focusable overlay: request focus when they appear, auto-hide only while focus is outside them, and never finish playback on `BACK` without a confirm/hide step.

## Layout at 10 feet

- Respect overscan: keep actionable content at least 48dp from the screen edges on TV.
- Text must stay legible at 3 m: body >= 18sp, labels >= 16sp, screen titles >= 24sp. `CCloudTypography` values are phone-sized — do not assume they are readable on TV.
- Do not scatter TV constants per screen. Grid column counts, paddings, poster sizes and focus scale must come from one shared TV dimension source; when you touch a screen, move its hardcoded values there instead of adding another literal.
- Leave room for the focus scale: extra content padding so scaled cards are not clipped at the grid edge or under the screen edge.

## Platform branching

- TV detection goes through `DeviceUtils.isTv()` / `isTablet()`. If you strengthen detection, keep the existing call sites working.
- Chrome differences are driven by `AppScreens.showSidebar` / `showBottomBar`, not by ad-hoc `if (isTv)` in the shell.
- When a behavior must differ per platform, implement it as a shared component with an `isTv` parameter, not as a duplicated screen.
