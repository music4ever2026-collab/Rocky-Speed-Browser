package de.firetvstick2k2.rockyspeedbrowser.gecko;

/** Playback-only subset of the pinned Mozilla geckoview-isolated-process test configuration.
 * Release Gecko uses Java MediaCodec by default; isolated content cannot bind its service.
 * Use native MediaCodec via ffvpx in GPU / RDD, retaining the existing isolation.
 * No recording, DRM, network, debug, or security preferences are modified.
 */
final class GeckoMediaProfile {
    private GeckoMediaProfile(){}
    static String startupYaml(){
        return "prefs:\n"
            +"  media.android-media-codec.enabled: false\n"
            +"  media.android-media-codec.preferred: false\n"
            +"  media.ffvpx-hw.enabled: true\n"
            +"  media.gpu-process-decoder: true\n"
            +"  media.rdd-ffvpx.enabled: true\n"
            +"  media.rdd-opus.enabled: true\n"
            +"  media.rdd-process.enabled: true\n"
            +"  media.rdd-vorbis.enabled: true\n"
            +"  media.rdd-vpx.enabled: true\n"
            +"  media.rdd-wav.enabled: true\n";
    }
}
