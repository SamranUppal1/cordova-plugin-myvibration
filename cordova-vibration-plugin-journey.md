# Building a Custom Cordova Vibration Plugin for OutSystems
> A complete end-to-end journey — what worked, what failed, and how we fixed it.

---

## Overview

This document covers the full process of building a custom Cordova vibration plugin from scratch and integrating it into an OutSystems O11 Mobile App. It includes every failure encountered along the way and how each one was resolved.

---

## The Full Pipeline

```
Phase 1: Build Plugin → Phase 2: Publish → Phase 3: Configure in OutSystems → Phase 4: Test on Device
```

### Phase 1 — Plugin Structure

A Cordova plugin has exactly three parts:

```
cordova-plugin-myvibration/     ← repo root (plugin.xml MUST be here)
├── plugin.xml                  ← plugin descriptor
├── www/
│   └── VibrationPlugin.js      ← JS bridge (cordova.exec)
└── src/
    ├── android/
    │   └── VibrationPlugin.java
    └── ios/
        └── VibrationPlugin.swift
```

### Phase 2 — JS Interface (`www/VibrationPlugin.js`)

```javascript
var exec = require('cordova/exec');

var VibrationPlugin = {
  vibrate: function (duration, successCallback, errorCallback) {
    exec(successCallback, errorCallback, 'VibrationPlugin', 'vibrate', [duration]);
  },
  vibratePattern: function (pattern, successCallback, errorCallback) {
    exec(successCallback, errorCallback, 'VibrationPlugin', 'vibratePattern', [pattern]);
  }
};

module.exports = VibrationPlugin;
```

### Phase 3 — Android Native (`src/android/VibrationPlugin.java`)

```java
package com.example.vibration;

import org.apache.cordova.CordovaPlugin;
import org.apache.cordova.CallbackContext;
import org.json.JSONArray;
import org.json.JSONException;
import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

public class VibrationPlugin extends CordovaPlugin {

    @Override
    public boolean execute(String action, JSONArray args, CallbackContext callbackContext)
            throws JSONException {
        if (action.equals("vibrate")) {
            long duration = args.getLong(0);
            this.vibrate(duration, callbackContext);
            return true;
        } else if (action.equals("vibratePattern")) {
            JSONArray patternArray = args.getJSONArray(0);
            long[] pattern = new long[patternArray.length()];
            for (int i = 0; i < patternArray.length(); i++) {
                pattern[i] = patternArray.getLong(i);
            }
            this.vibratePattern(pattern, callbackContext);
            return true;
        }
        return false;
    }

    private Vibrator getVibrator() {
        Context context = cordova.getActivity().getApplicationContext();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager vm = (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            return vm.getDefaultVibrator();
        } else {
            return (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        }
    }

    private void vibrate(long duration, CallbackContext callbackContext) {
        Vibrator v = getVibrator();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            v.vibrate(duration);
        }
        callbackContext.success();
    }

    private void vibratePattern(long[] pattern, CallbackContext callbackContext) {
        Vibrator v = getVibrator();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createWaveform(pattern, -1));
        } else {
            v.vibrate(pattern, -1);
        }
        callbackContext.success();
    }
}
```

### Phase 4 — iOS Native (`src/ios/VibrationPlugin.swift`)

```swift
import AudioToolbox

@objc(VibrationPlugin)
class VibrationPlugin: CDVPlugin {

    @objc(vibrate:)
    func vibrate(command: CDVInvokedUrlCommand) {
        AudioServicesPlaySystemSound(kSystemSoundID_Vibrate)
        let result = CDVPluginResult(status: CDVCommandStatus_OK)
        self.commandDelegate.send(result, callbackId: command.callbackId)
    }

    @objc(vibratePattern:)
    func vibratePattern(command: CDVInvokedUrlCommand) {
        AudioServicesPlaySystemSound(kSystemSoundID_Vibrate)
        let result = CDVPluginResult(status: CDVCommandStatus_OK)
        self.commandDelegate.send(result, callbackId: command.callbackId)
    }
}
```

> **iOS Note:** Apple does not expose vibration duration control via public APIs. `kSystemSoundID_Vibrate` always triggers the system haptic regardless of duration passed.

---

## OutSystems Integration

### Button → Client Action → JS Node flow

```
Button (On Click)
  └── Client Action: VibrateOnClick
        └── JavaScript Node
              └── cordova.plugins.VibrationPlugin.vibrate(500, ...)
```

### JavaScript Node code (simple vibrate)

```javascript
cordova.plugins.VibrationPlugin.vibrate(
  500,
  function() { console.log("Vibrated!"); },
  function(err) { console.error("Error: " + err); }
);
```

### JavaScript Node code (pattern)

```javascript
cordova.plugins.VibrationPlugin.vibratePattern(
  [0, 300, 200, 600],
  function() { console.log("Pattern done!"); },
  function(err) { console.error("Error: " + err); }
);
```

### Extensibility Configurations (final working config)

```json
{
    "plugins": [
        {
            "identifier": "cordova-plugin-myvibration"
        }
    ]
}
```

> Placed at the **module level** in Service Studio → Module Properties → Advanced → Extensibility Configurations.

---

## What Failed and Why

### ❌ Failure 1 — Wrong repo folder structure

**What happened:** Plugin files were pushed inside a subfolder `cordova-plugin-vibration/` instead of at the repo root.

**Error:** MABS couldn't find `plugin.xml`.

**Fix:**
```bash
git mv cordova-plugin-vibration/plugin.xml plugin.xml
git mv cordova-plugin-vibration/www www
git mv cordova-plugin-vibration/src src
git commit -m "Fix: move plugin files to repo root"
git push
```

**Rule:** `plugin.xml` must always be at the repo root — not inside any subfolder.

---

### ❌ Failure 2 — Plain GitHub URL failed in MABS (OS-MABS-PLG-50002)

**What happened:** Used the plain GitHub repo URL in Extensibility Configurations.

```json
{
  "plugin": {
    "url": "https://github.com/SamranUppal1/cordova-plugin-myvibration"
  }
}
```

**Error:** `Couldn't fetch the Cordova plugin. OS-MABS-PLG-50002`

**Also tried and failed:**
```json
{ "url": "https://github.com/SamranUppal1/cordova-plugin-myvibration#main" }
{ "url": "https://github.com/SamranUppal1/cordova-plugin-myvibration/archive/refs/heads/main.tar.gz" }
```

**Root cause:** MABS cloud servers could not reliably reach plain GitHub URLs due to network/timeout issues on their infrastructure.

**Fix:** Published to npm and used the `identifier` key instead (see Failure 3 resolution).

---

### ❌ Failure 3 — npm publish blocked by E403

**What happened:** Running `npm publish` returned:

```
npm error code E403
npm error 403 Forbidden - Two-factor authentication or granular access token
with bypass 2fa enabled is required to publish packages.
```

**What didn't work:**
- `npm logout` + `npm login` — still failed
- `npm publish --registry https://registry.npmjs.org/` — still failed
- The npm website showed 2FA was NOT enabled, making the error misleading

**Fix:** Generated a **Granular Access Token** on npmjs.com with:
- Packages and scopes: **All packages** (not scoped to `@samranuppal1`)
- Permission: **Read and write**
- Bypass 2FA: **Enabled**

Then:
```bash
npm config set //registry.npmjs.org/:_authToken YOUR_TOKEN_HERE
npm publish
```

**Result:** `+ cordova-plugin-myvibration@1.0.0` ✅

---

### ❌ Failure 4 — Plugin loaded but no vibration felt

**What happened:** Console showed "Plugin found! Attempting vibrate..." and "Vibrated!" — success callbacks firing correctly — but no physical vibration.

**Root cause:** Device vibration was turned off in system settings (Sound & Vibration settings on Android).

**Fix:** Enabled vibration in Android Settings → Sound & Vibration.

**Debugging approach used:**
```javascript
if (typeof cordova === 'undefined') {
    console.error("Cordova is not available");
} else if (typeof cordova.plugins === 'undefined') {
    console.error("Cordova plugins not loaded");
} else if (typeof cordova.plugins.VibrationPlugin === 'undefined') {
    console.error("VibrationPlugin not found");
} else {
    console.log("Plugin found! Attempting vibrate...");
    cordova.plugins.VibrationPlugin.vibrate(
        500,
        function() { console.log("Vibrated!"); },
        function(err) { console.error("Error: " + err); }
    );
}
```

Debugged via **Chrome DevTools** → `chrome://inspect/#devices` → Inspect WebView.

---

## What Worked ✅

| Step | What worked |
|---|---|
| Plugin structure | `plugin.xml` at repo root with `www/` and `src/` folders |
| GitHub repo | Public repo at `github.com/SamranUppal1/cordova-plugin-myvibration` |
| npm publish | Granular access token with "All packages" + bypass 2FA |
| Extensibility Config | `identifier` key pointing to npm package name |
| OutSystems wiring | JavaScript node inside Client Action triggered by Button On Click |
| Debugging | Chrome DevTools `chrome://inspect/#devices` on real Android device |
| Final result | Plugin vibrated successfully on real Android device 📳 |

---

## Key Lessons

1. **Always use npm identifier** in Extensibility Configurations — not a raw GitHub URL. MABS is unreliable with direct GitHub fetches.
2. **`plugin.xml` must be at repo root** — not inside any subfolder.
3. **Extensibility Configurations goes at module level** in O11 (module properties → Advanced).
4. **Plugins only work on a real device** — browser preview and OutSystems Now app won't load custom Cordova plugins.
5. **Always generate a new MABS build** after changing Extensibility Configurations — publishing alone is not enough.
6. **Chrome DevTools is essential** for debugging — `chrome://inspect/#devices` lets you see console logs from the WebView running on the device.
7. **npm E403 error is misleading** — it says "2FA required" even when 2FA is disabled. The fix is a granular access token with bypass 2FA enabled and "All packages" scope.

---

## npm Package

- **Package name:** `cordova-plugin-myvibration`
- **npm URL:** `https://www.npmjs.com/package/cordova-plugin-myvibration`
- **GitHub:** `https://github.com/SamranUppal1/cordova-plugin-myvibration`
- **Version:** `1.0.0`
