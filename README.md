<div align="center">

# ShivamBottomNavigation

**A modern, liquid-animated, and customizable bottom navigation SDK for Android, built with pure Java and zero external dependencies.**

Create a fluid navigation bar featuring spring-physics Liquid Glass hover and drag tracking, expanding active tabs, adaptive Black & White defaults, and customizable bar strokes.

[![JitPack](https://jitpack.io/v/Itscrazyshivam/ShivamBottomNavigation.svg)](https://jitpack.io/#Itscrazyshivam/ShivamBottomNavigation)
![Android](https://img.shields.io/badge/Android-API%2021%2B-3DDC84?logo=android&logoColor=white)
![Java](https://img.shields.io/badge/Language-Java-orange)
![License](https://img.shields.io/badge/License-Apache--2.0-blue)

</div>

---

## Preview

<p align="center">
  <img src="docs/images/demo.png" alt="ShivamBottomNavigation preview showing an animated selected Favorites item" width="850"/>
</p>

## Features

- **Liquid spring selection & re-tap pulse:** distance-adaptive leading/trailing-edge droplet morph with arrival jelly cushion, diagonal caustic shimmer sweep, internal refraction ripple, directional icon momentum pop, rising/scaling label reveal, and a tactile jelly bounce when tapping the active item.
- **Single-pill Liquid Glass hover & drag:** physics-driven floating glass capsule with curved dome sheen, motion-reactive rim refraction, magnetic item wake (lift + horizontal micro-pull), edge rubber-banding, and seamless return to rest.
- **Black & White default theme:** adaptive monochrome defaults for Light and Dark modes (`cbnTheme`: `auto`, `light`, `dark`) with automatic contrast-aware glass highlights.
- **Bar border stroke:** configure navigation bar outline width and color in XML (`cbnBarStrokeWidth`, `cbnBarStrokeColor`) or Java.
- **Expandable items:** selected and unselected items animate smoothly between layout weights.
- **Custom indicator:** configure its color, shape, alpha, background, margins, and padding.
- **XML menu & runtime state:** define destinations via Android menu resources and enable/disable items at runtime.
- **RTL-aware layout & state restoration:** supports right-to-left layouts and restores selection across configuration changes.

## Installation

### 1. Add JitPack

In your project's `settings.gradle`:

```groovy
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url 'https://jitpack.io' }
    }
}
```

### 2. Add the dependency

The version badge at the top of this README is linked to JitPack and reflects the latest version published there. The pinned example below uses the latest documented release:

```groovy
dependencies {
    implementation 'com.github.Itscrazyshivam:ShivamBottomNavigation:2.0'
}
```

For production apps, prefer a pinned version so builds remain reproducible. Update the dependency when you choose to adopt a newer release.

## Quick start

### 1. Create a menu

Create `res/menu/bottom_navigation_menu.xml`:

```xml
<menu xmlns:android="http://schemas.android.com/apk/res/android">
    <item
        android:id="@+id/nav_home"
        android:icon="@drawable/ic_home"
        android:title="Home" />

    <item
        android:id="@+id/nav_recent"
        android:icon="@drawable/ic_recent"
        android:title="Recent" />

    <item
        android:id="@+id/nav_trending"
        android:icon="@drawable/ic_trending"
        android:title="Trending" />

    <item
        android:id="@+id/nav_favorites"
        android:icon="@drawable/ic_favorite"
        android:title="Favorites" />
</menu>
```

### 2. Add the view to your layout

Add the `app` namespace to the root layout:

```xml
xmlns:app="http://schemas.android.com/apk/res-auto"
```

Then add the navigation view:

```xml
<com.shivam.bottomnavigation.ShivamBottomNavigation
    android:id="@+id/bottomNavigation"
    android:layout_width="match_parent"
    android:layout_height="64dp"
    app:cbnMenu="@menu/bottom_navigation_menu"
    app:cbnTheme="auto"
    app:cbnAnimationEnabled="true"
    app:cbnLiquidGlassEffect="true"
    app:cbnIconSize="24dp"
    app:cbnTextSize="12sp"
    app:cbnTextVisibility="selected"
    app:cbnBarRadius="32dp"
    app:cbnBarStrokeWidth="1dp"
    app:cbnIndicatorRadius="100dp"
    app:cbnIndicatorAlpha="0.5"
    app:cbnIndicatorMarginStart="4dp"
    app:cbnIndicatorMarginEnd="4dp"
    app:cbnIndicatorMarginTop="4dp"
    app:cbnIndicatorMarginBottom="4dp" />
```

> [!TIP]
> With `app:cbnTheme="auto"` (the default), the bar uses crisp **Black & White** colors in both Light and Dark mode automatically. You can override any individual color with `cbnBarColor`, `cbnBarStrokeColor`, `cbnIndicatorColor`, `cbnIconColor`, `cbnSelectedIconColor`, `cbnTextColor`, or `cbnSelectedTextColor`.

### 3. Handle selection in Java

```java
ShivamBottomNavigation bottomNavigation =
        findViewById(R.id.bottomNavigation);

bottomNavigation.setOnItemSelectedListener(itemId -> {
    if (itemId == R.id.nav_home) {
        // Show Home
    } else if (itemId == R.id.nav_recent) {
        // Show Recent
    } else if (itemId == R.id.nav_trending) {
        // Show Trending
    } else if (itemId == R.id.nav_favorites) {
        // Show Favorites
    }
});
```

## Java API

### Selection

```java
// Select by menu item ID (triggers the liquid spring transition)
bottomNavigation.setSelectedItemId(R.id.nav_home);

// Select by zero-based position (triggers the liquid spring transition)
bottomNavigation.setSelectedItemPosition(0);

// Read current selection and item count
int selectedId = bottomNavigation.getSelectedItemId();
int selectedPosition = bottomNavigation.getSelectedItemPosition();
int itemCount = bottomNavigation.getItemCount();
```

### Animation

```java
// Enable or disable selection animations
bottomNavigation.setAnimationEnabled(true);
boolean animationsEnabled = bottomNavigation.isAnimationEnabled();

// Enable or disable Liquid Glass hover and touch feedback
bottomNavigation.setLiquidGlassEffectEnabled(true);
boolean liquidGlassEnabled = bottomNavigation.isLiquidGlassEffectEnabled();
```

### Runtime styling and item state

```java
// Switch default Black & White theme mode (THEME_AUTO, THEME_LIGHT, THEME_DARK)
bottomNavigation.setThemeMode(ShivamBottomNavigation.THEME_AUTO);
int themeMode = bottomNavigation.getThemeMode();

// Bar background opacity, corner radius, and border stroke
bottomNavigation.setBarAlpha(0.85f);
float barAlpha = bottomNavigation.getBarAlpha();
bottomNavigation.setBarRadius(32f);
bottomNavigation.setBarStrokeWidth(1f);
bottomNavigation.setBarStrokeColor(Color.parseColor("#22000000"));
bottomNavigation.setBarStroke(1f, Color.parseColor("#22000000"));

// Indicator styling and typography
bottomNavigation.setIndicatorRadius(100f);
bottomNavigation.setIndicatorAlpha(0.5f);
bottomNavigation.setIndicatorMargins(4, 4, 4, 4);
bottomNavigation.setTextSize(12f);

// Enable or disable an item at runtime
bottomNavigation.setItemEnabled(R.id.nav_favorites, false);
boolean favoritesEnabled = bottomNavigation.isItemEnabled(R.id.nav_favorites);
```

### Menu note

`getMenu()` returns a newly inflated menu instance. Editing that returned instance does not automatically rebuild the displayed navigation items. Use `setMenu()` when you need to replace/rebuild the menu.

## XML attributes

| Attribute | Description |
|---|---|
| `cbnMenu` | Menu resource used to create navigation items |
| `cbnTheme` | Default Black &amp; White theme mode: `auto` (system Light/Dark), `light`, or `dark` |
| `cbnAnimationEnabled` | Enables or disables selection animations |
| `cbnLiquidGlassEffect` | Enables the single-pill Liquid Glass hover and drag glide effect; defaults to `true` and can be disabled with `false` |
| `cbnIconSize` | Navigation icon size |
| `cbnIconColor` | Default icon color |
| `cbnSelectedIconColor` | Selected icon color |
| `cbnTextSize` | Navigation title text size |
| `cbnTextColor` | Default title color |
| `cbnSelectedTextColor` | Selected title color |
| `cbnTextVisibility` | Title visibility: `none`, `selected`, or `all` |
| `cbnBarColor` | Navigation bar color |
| `cbnBarAlpha` | Navigation bar background opacity from `0.0` (transparent) to `1.0` (opaque); defaults to `1.0` when omitted |
| `cbnBarRadius` | Navigation bar corner radius |
| `cbnBarStrokeWidth` | Navigation bar border stroke width |
| `cbnBarStrokeColor` | Navigation bar border stroke color |
| `cbnBarBackground` | Custom navigation bar drawable |
| `cbnIndicatorColor` | Indicator color |
| `cbnIndicatorRadius` | Indicator corner radius |
| `cbnIndicatorAlpha` | Indicator opacity from `0.0` (transparent) to `1.0` (opaque); defaults to `1.0` when omitted |
| `cbnIndicatorBackground` | Custom indicator drawable |
| `cbnIndicatorMarginStart` | Indicator start margin |
| `cbnIndicatorMarginTop` | Indicator top margin |
| `cbnIndicatorMarginEnd` | Indicator end margin |
| `cbnIndicatorMarginBottom` | Indicator bottom margin |
| `cbnIndicatorPaddingStart` | Indicator drawable start padding |
| `cbnIndicatorPaddingTop` | Indicator drawable top padding |
| `cbnIndicatorPaddingEnd` | Indicator drawable end padding |
| `cbnIndicatorPaddingBottom` | Indicator drawable bottom padding |

## Requirements

| Requirement | Version |
|---|---|
| Minimum Android | API 21 (Android 5.0) |
| Language | Java |
| Android Gradle Plugin | 8.7.3 |
| JDK | 17 or newer |
| Compile SDK | 36 |

## Build from source

```bash
git clone https://github.com/Itscrazyshivam/ShivamBottomNavigation.git
```

Open the project in Android Studio, sync Gradle, and build the library:

```bash
./gradlew assembleRelease
```

On Windows:

```bat
gradlew.bat assembleRelease
```

The release AAR is generated in:

```text
build/outputs/aar/
```

## Version history

- **1.0.0** — Initial stable release.
- **1.0.2** — Bug fixes.
- **1.0.3** — Sequenced indicator and item expansion animations, improved measurement, and selected-item state restoration.
- **1.0.4** — Liquid Glass hover/touch feedback and drag indicator preview.
- **1.0.6** — Physics-driven floating Liquid Glass capsule, adaptive Black & White default theme (`cbnTheme`), and runtime styling setters.
- **1.0.7** — Eliminated duplicate indicators on hover/drag with unified single-pill handoff, added bar background stroke width/color (`cbnBarStrokeWidth`, `cbnBarStrokeColor`), and added liquid spring selection animations for both user interactions and programmatic selection.
- **1.0.8** — Unified the resting indicator and hover capsule into a single Liquid Glass indicator (`LiquidGlassView`), removed per-frame indicator layout churn, and added an asymmetric leading/trailing-edge liquid droplet slide animation when selecting items.
- **1.0.9** — Fixed the dark second-shape artifact and double border outline behind `LiquidGlassView` on light bars by removing the unblurred shadow rect and inner ring, leaving a single crisp frosted Liquid Glass pill.
- **1.0.10** — Added subtle dark frosted contrast and balanced specular rim tuning on light/white bars in day mode for clearer indicator visibility.
- **1.0.11** — Upgraded the day-mode indicator to a crisp dark smoked-glass effect with stronger contrast rim, non-washout specular highlight, and custom `GradientDrawable` bar surface detection.
- **1.0.12** — Fixed day-mode light-surface detection when `cbnBarColor="@android:color/transparent"` is used inside a light container (such as `MaterialCardView`), so the dark smoked-glass indicator renders properly in day mode.
- **1.0.13** — Added configurable navigation bar background opacity (`cbnBarAlpha` XML attribute and `setBarAlpha`/`getBarAlpha` Java API) without affecting icon, label, or indicator clarity.
- **2.0** — Major Liquid Glass overhaul: balanced translucent day-mode glass tuning, curved dome sheen, diagonal caustic shimmer sweep, arrival jelly cushion & internal refraction ripple, active-tab re-tap jelly pulse, directional icon momentum & rising/scaling label choreography, magnetic fluid item wake, edge rubber-banding, and mid-flight drag interruption fix.

Check the [JitPack page](https://jitpack.io/#Itscrazyshivam/ShivamBottomNavigation) for published versions and build status.

## Contributing

Bug reports, feature requests and pull requests are welcome. Please include reproduction steps for bugs and screenshots or recordings for visual changes.

## License

Copyright © 2026 Shivam Raj.

Licensed under the [Apache License 2.0](LICENSE).

---

<div align="center">

**Developed by [Shivam Raj](https://github.com/Itscrazyshivam)**

</div>
