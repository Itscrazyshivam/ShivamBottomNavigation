<div align="center">

# ShivamBottomNavigation

**A modern, animated and customizable bottom navigation library for Android, built with Java.**

Create a polished navigation experience with an expanding selected item, a sliding indicator, and flexible styling APIs.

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

- **Animated selection:** choreographed liquid indicator slide with stretch, smooth item expansion, active icon pop, and color/label cross-fades.
- **Black & White default theme:** adaptive monochrome defaults for Light and Dark modes (`cbnTheme`: `auto`, `light`, `dark`).
- **Expandable items:** selected and unselected items use different layout weights.
- **Custom indicator:** configure its color, shape, background, margins and padding.
- **XML menu support:** define navigation destinations with a standard Android menu resource.
- **Runtime styling:** customize icon size, icon tint, text visibility, typography and colors.
- **Custom backgrounds:** provide drawable backgrounds for the bar and indicator.
- **RTL-aware layout:** supports right-to-left layout direction.
- **Liquid Glass interaction:** physics-driven floating glass capsule that glides smoothly from item to item on hover or finger drag, adapts to light and dark bars, lifts nearby items, and previews the indicator under your finger.
- **Animation control:** enable or disable selection animations.
- **Selection state restoration:** restores the selected menu item after view recreation.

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
    implementation 'com.github.Itscrazyshivam:ShivamBottomNavigation:1.0.6'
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
    app:cbnAnimationEnabled="true"
    app:cbnLiquidGlassEffect="true"
    app:cbnIconSize="24dp"
    app:cbnIconColor="#777777"
    app:cbnSelectedIconColor="#1C1B1F"
    app:cbnTextSize="12sp"
    app:cbnTextColor="#777777"
    app:cbnSelectedTextColor="#1C1B1F"
    app:cbnTextVisibility="selected"
    app:cbnBarColor="#FFFFFF"
    app:cbnBarRadius="32dp"
    app:cbnIndicatorColor="#D6D4D5"
    app:cbnIndicatorRadius="100dp"
    app:cbnIndicatorAlpha="0.5"
    app:cbnIndicatorMarginStart="4dp"
    app:cbnIndicatorMarginEnd="4dp"
    app:cbnIndicatorMarginTop="4dp"
    app:cbnIndicatorMarginBottom="4dp" />
```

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
// Select by menu item ID
bottomNavigation.setSelectedItemId(R.id.nav_home);

// Select by zero-based position
bottomNavigation.setSelectedItemPosition(0);

// Read current selection
int selectedId = bottomNavigation.getSelectedItemId();
int selectedPosition = bottomNavigation.getSelectedItemPosition();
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

bottomNavigation.setBarRadius(32f);
bottomNavigation.setBarStroke(1f, Color.parseColor("#22000000"));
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
| `cbnLiquidGlassEffect` | Enables translucent mouse/stylus hover, touch-press feedback, and finger-drag indicator preview; defaults to `true` and can be disabled with `false` |
| `cbnIconSize` | Navigation icon size |
| `cbnIconColor` | Default icon color |
| `cbnSelectedIconColor` | Selected icon color |
| `cbnTextSize` | Navigation title text size |
| `cbnTextColor` | Default title color |
| `cbnSelectedTextColor` | Selected title color |
| `cbnTextVisibility` | Title visibility: `none`, `selected`, or `all` |
| `cbnBarColor` | Navigation bar color |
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
./gradlew :shivambottomnavigation:assembleRelease
```

On Windows:

```bat
gradlew.bat :shivambottomnavigation:assembleRelease
```

The release AAR is generated in:

```text
shivambottomnavigation/build/outputs/aar/
```

## Version history

- **1.0.0** — Initial stable release.
- **1.0.2** — Bug fixes.
- **1.0.3** — Sequenced indicator and item expansion animations, improved measurement, and selected-item state restoration.
- **1.0.4** — Liquid Glass hover/touch feedback and drag indicator preview.
- **1.0.6** — Physics-driven floating Liquid Glass capsule, unified single-pill hover/drag, adaptive Black & White default theme (`cbnTheme`), choreographed selection animations, and runtime styling setters.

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
