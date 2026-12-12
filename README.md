# Nijatva Settings

The suite's control panel. Kotlin, framework-only (no AndroidX, no Compose), no INTERNET
permission.

```
com.nijatva.settings · minSdk 26 · targetSdk 35 · v0.1.0
```

## Kya hai

| Screen | Kya karta hai |
|---|---|
| **Home** | device card, Nijatva rows, Android rows |
| **Appearance** | theme (AMOLED / Dark / Light), accent (Terracotta / Haldi / Indigo / Forest) |
| **Default apps** | **asli Android roles** — `RoleManager` se Home, Phone, SMS, Browser |
| **Privacy** | ye app kya kar sakti hai aur kya nahi + system privacy links |
| **Diagnostics** | version, device, crash-free, report stub |
| **About** | version, suite line, license |

## Do tarah ke rows — aur farak saaf hai

| Row type | Kya hota hai |
|---|---|
| **Nijatva** | is app ki apni settings (theme, accent, privacy, diagnostics) |
| **Android** | asli system settings screen kholti hai (`Settings.ACTION_*`) — ye app unhe badalti nahi |

Koi fake toggle nahi. Jo row kaam nahi karti, wo "Not installed" ya "Is Android pe nahi" batati hai.

## Design

`nijatva-design` 1.2.0 tokens se:

- 12 colour roles, teen themes, runtime pe apply (restart nahi)
- radius 16 / 20 / 24 / pill
- surface + 1dp border, koi shadow nahi
- 17 vector icons, 1.7px stroke, monochrome

Accent colours contrast ke liye chune gaye hain:

| Accent | AMOLED | White |
|---|---|---|
| Terracotta | 6.13 | 5.74 |
| Haldi | 10.07 | 5.93 |
| Indigo | 6.49 | 6.46 |
| Forest | 7.96 | 5.32 |

## Build

```bash
gradle :app:assembleDebug
```

Gradle 8.9+, JDK 17, Android SDK 35.

## Files

```
app/src/main/java/com/nijatva/settings/
  MainActivity.kt   6 screens, role manager, system intents
  Theme.kt          3 themes + 4 accents, SharedPreferences
  Ui.kt             topBar · card · row · switchRow · chip · searchBar · note
  SettingsApp.kt    Application
app/src/main/res/drawable/   17 vector icons
```

## Agla kaam

1. `core:logging` jodna — Diagnostics ka asli report export
2. Hub se index stats lena (`content://com.nijatva.hub`)
3. Font scale slider (theme ke saath)
4. Icon pack picker (design repo ke 31 sets se)

## Licence

Nijatva is free software: you can redistribute it and/or modify it under the terms of the
GNU General Public License as published by the Free Software Foundation, either version 3 of
the License, or (at your option) any later version.

It is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
[LICENSE](LICENSE) file for the full text.
