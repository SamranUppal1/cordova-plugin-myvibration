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
            v.vibrate(VibrationEffect.createWaveform(pattern, -1)); // -1 = no repeat
        } else {
            v.vibrate(pattern, -1);
        }
        callbackContext.success();
    }
}
