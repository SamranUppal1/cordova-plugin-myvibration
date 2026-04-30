import AudioToolbox

@objc(VibrationPlugin)
class VibrationPlugin: CDVPlugin {

    // iOS does not support custom duration — always uses system haptic
    @objc(vibrate:)
    func vibrate(command: CDVInvokedUrlCommand) {
        AudioServicesPlaySystemSound(kSystemSoundID_Vibrate)
        let result = CDVPluginResult(status: CDVCommandStatus_OK)
        self.commandDelegate.send(result, callbackId: command.callbackId)
    }

    // iOS vibrates once per pattern entry (ignores timing values)
    @objc(vibratePattern:)
    func vibratePattern(command: CDVInvokedUrlCommand) {
        AudioServicesPlaySystemSound(kSystemSoundID_Vibrate)
        let result = CDVPluginResult(status: CDVCommandStatus_OK)
        self.commandDelegate.send(result, callbackId: command.callbackId)
    }
}
