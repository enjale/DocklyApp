# Dockly design system

## Source of truth

The visual source of truth is `Dockly-Mobile-Fixed.html` supplied with the project and the attached Light/Dark/Liquid Glass references. The HTML is a specification only: the Android implementation remains native Kotlin/Compose and does not use a WebView.

## Appearance modes

`AppearanceMode` has exactly `Light`, `Dark`, and `LiquidGlass`. Screens share layout and components; palettes are injected through `LocalDocklyColors`. Preferences use DataStore and apply without an Activity restart.

## Core palettes

Light uses a solid grouped background (`#F4F5F9`) with opaque white surfaces and dock (`#FFFFFF`). The secondary background is `#FAFAFA`, secondary surface `#F7F7F8`, surface variant `#E9ECF3`, borders `#EBEDF3` and dividers `#E4E6EA`. Primary is `#1769FF`, pressed `#0054DB`, and the primary container is `#EAF2FF`. Dock selection uses `#E1EDFF` with `#075CD6` text and outlines. Text uses `#101426`, secondary `#526079`, and disabled `#929BAE`. The system bars show the same background with dark icons.

Dark uses an opaque `#0D111A` background and `#191F2B` cards. The dock is `#171E29` with a `#21416C` selection and `#D2E5FF` selected content. Borders and dividers use `#2B3545`. Text uses `#F5F7FF` and `#B7C1D3`. The accent is `#73A8FF` with a dark icon on the add button.

Liquid Glass artwork uses `#2B5C95`, `#1C4275` and `#343673` with cyan and violet highlights and a curved ribbon. Text is white with `#E1EBFF` secondary text. Repeated cards use translucent blue gradients and a directional `#E1F2FF` rim. The appearance dialog uses opaque `#223D69` to keep its labels readable in a separate window.

## Format colors

Word `#185ABD / #3988F5 / #103F91`; Excel `#107C41 / #35B879 / #07532C`; PowerPoint `#D35230 / #FF985C / #B93619`; PDF `#E53935 / #FF6666 / #A91F28`; Folder `#4295F5 / #83C5FF / #2469CE`; Image `#9333EA / #C084FC / #6B21A8`; Unknown `#64748B / #94A3B8 / #334155`.

## Dimensions and typography

Spacing is `4, 8, 12, 16, 20, 24, 32dp`. Radii are `8, 12, 16, 20, 24, 28, 36dp`; the dock is a full capsule. Home uses 11dp side insets, 7dp quick action gaps, 80dp minimum action height, 49dp search height and 68dp minimum file row height. The add button is 68 × 56dp with 24dp corners. The dock is 72dp high with 9dp margins, 23dp from the bottom. Touch targets remain at least `48dp`.

Typography: Home brand 39sp extra-bold with `-2.1sp` tracking; screen title 26sp bold; section title 19–20sp; document title 15–16sp medium; body 14–15sp; metadata 12sp; dock labels 10–11sp.

## Reusable components

The screens share the Home logo, search capsule, file icon and card, add button and floating navigation dock. The tab header repeats the Home wordmark before the 26sp screen title. The header text sits 16dp from the edge and cards sit 11dp from the edge.

Files and Favorites use 38dp format pills with 7dp gaps, 12sp labels, and the dock selection colors for All. Files uses 62dp minimum rows and 7dp gaps to keep the bottom of the list above the floating button. Favorites uses the 68dp file cards with 8dp gaps and a blue favorite mark.

PDF Tools uses two equal columns with 12dp gaps, 100dp minimum cards, 20dp corners and 17dp internal padding. Tool symbols use the HTML outline paths in accent blue. Settings uses a single white group with 20dp outer corners, 55dp minimum rows and inset 0.5dp dividers. The appearance dialog uses the same row style with a check mark for the selected theme.


## Graphics

Light uses opaque surfaces with a 0.5dp perimeter. Floating and standalone cards use #182B60 shadows at 5.5% opacity with an 8dp radius and 3dp vertical offset. The dock uses 12%, 14dp and 5dp respectively. The add button uses the same shadow geometry in accent blue. File and folder rows use a rounded fill and border, and their icons use the format gradient without elevation. Liquid Glass rows use the tinted card gradient and rim. Light has no backdrop blur, waves or glass reflections. Dock, search and add symbols follow the HTML SVG paths on a 24-unit grid with a 1.8-unit round stroke.

## Liquid Glass rendering

The AndroidLiquidGlass Backdrop library is pinned to 1.0.4 for Compose 1.10.0 and SDK 36. Its Apache-2.0 license is packaged in the APK. One Compose layer records the artwork for the search bars, add button and dock. On API 33 and newer, search and add use 4dp blur and a 12dp lens with 24dp displacement. The dock uses 3dp blur, a 17dp lens with 34dp displacement and chromatic dispersion at its perimeter.

The selected tab is a clear capsule with a white reflection and a neutral inner shade. At rest, one lens samples the dock material using 12dp depth and 15dp displacement. The capsule uses a clear gradient during movement to avoid resampling the filtered dock every frame. Taps glide the capsule between tabs. A horizontal drag lifts and moves it under the finger, then selects the nearest tab on release. The tint from the wallpaper remains visible through the selected capsule. API 31–32 uses 14dp blur on the fixed controls. API 26–30 and low-RAM devices use gradient surfaces. Repeated cards use lightweight gradients and rims in every tier.
