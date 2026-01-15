import ExpoModulesCore
import AVFoundation

/**
 * Empty implementation of AudioRouter for iOS.
 * This module does nothing but provides the required interface.
 */
public class AudioRouterModule: Module {
    // Audio mode constants
    static let DEFAULT = 0
    static let AUDIO_CALL = 1
    static let VIDEO_CALL = 2
    
    public func definition() -> ModuleDefinition {
        Name("AudioRouter")
        
        Constants([
            "DEFAULT": Self.DEFAULT,
            "AUDIO_CALL": Self.AUDIO_CALL,
            "VIDEO_CALL": Self.VIDEO_CALL
        ])
        
        AsyncFunction("setMode") { (mode: Int, promise: Promise) in
            // Empty implementation - do nothing
            promise.resolve(nil)
        }
    }
}
