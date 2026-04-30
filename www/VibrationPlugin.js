var exec = require('cordova/exec');

var VibrationPlugin = {

  // Simple vibration — duration in milliseconds (Android only, iOS ignores duration)
  vibrate: function (duration, successCallback, errorCallback) {
    exec(successCallback, errorCallback, 'VibrationPlugin', 'vibrate', [duration]);
  },

  // Pattern vibration — array like [wait, vibrate, wait, vibrate] in ms
  vibratePattern: function (pattern, successCallback, errorCallback) {
    exec(successCallback, errorCallback, 'VibrationPlugin', 'vibratePattern', [pattern]);
  }

};

module.exports = VibrationPlugin;
