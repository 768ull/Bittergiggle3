package io.github.neboyang.voicechanger;

/**
 * Java JNI wrapper for the bundled SoundTouch 2.4.1 engine.
 *
 * PCM format is signed 16-bit interleaved audio. Instances are not thread-safe
 * and must be closed on the thread that owns the processing pipeline.
 */
public final class SoundTouch implements AutoCloseable {
    private long handle;
    private final int channels;

    static {
        System.loadLibrary("soundtouch");
    }

    public SoundTouch(int sampleRate, int channels) {
        if (sampleRate < 8000 || sampleRate > 192000) {
            throw new IllegalArgumentException("sampleRate must be between 8000 and 192000 Hz");
        }
        if (channels != 1 && channels != 2) {
            throw new IllegalArgumentException("SoundTouch supports mono or stereo PCM");
        }
        this.channels = channels;
        long created = nativeNew();
        if (created == 0L) {
            throw new IllegalStateException("SoundTouch native engine could not be created");
        }
        try {
            nativeSetSampleRate(created, sampleRate);
            nativeSetChannels(created, channels);
            handle = created;
        } catch (RuntimeException | Error exception) {
            nativeDelete(created);
            throw exception;
        }
    }

    public void setPitchSemiTones(float semitones) {
        if (semitones < -24f || semitones > 24f) {
            throw new IllegalArgumentException("pitchSemiTones must be in [-24, 24]");
        }
        nativeSetPitchSemiTones(checkedHandle(), semitones);
    }

    public void setTempo(float tempo) {
        if (!(tempo > 0.1f && tempo <= 10f)) {
            throw new IllegalArgumentException("tempo must be in (0.1, 10]");
        }
        nativeSetTempo(checkedHandle(), tempo);
    }

    public void setRate(float rate) {
        if (!(rate > 0.1f && rate <= 10f)) {
            throw new IllegalArgumentException("rate must be in (0.1, 10]");
        }
        nativeSetRate(checkedHandle(), rate);
    }

    public void putSamples(short[] samples, int frames) {
        if (samples == null) throw new NullPointerException("samples");
        if (frames < 0 || (long) frames * channels > samples.length) {
            throw new IllegalArgumentException("frames exceeds the PCM sample array");
        }
        nativePutSamples(checkedHandle(), samples, frames);
    }

    public int receiveSamples(short[] buffer) {
        if (buffer == null) throw new NullPointerException("buffer");
        return nativeReceiveSamples(checkedHandle(), buffer, buffer.length / channels);
    }

    public void flush() {
        nativeFlush(checkedHandle());
    }

    public int availableFrames() {
        return nativeNumSamples(checkedHandle());
    }

    public static String getVersion() {
        return nativeGetVersion();
    }

    @Override
    public void close() {
        long old = handle;
        handle = 0L;
        if (old != 0L) nativeDelete(old);
    }

    private long checkedHandle() {
        long current = handle;
        if (current == 0L) throw new IllegalStateException("SoundTouch instance is closed");
        return current;
    }

    private static native long nativeNew();
    private static native void nativeDelete(long handle);
    private static native void nativeSetSampleRate(long handle, int sampleRate);
    private static native void nativeSetChannels(long handle, int channels);
    private static native void nativeSetTempo(long handle, float tempo);
    private static native void nativeSetRate(long handle, float rate);
    private static native void nativeSetPitchSemiTones(long handle, float semitones);
    private static native void nativePutSamples(long handle, short[] samples, int frames);
    private static native int nativeReceiveSamples(long handle, short[] output, int maxFrames);
    private static native void nativeFlush(long handle);
    private static native int nativeNumSamples(long handle);
    private static native String nativeGetVersion();
}