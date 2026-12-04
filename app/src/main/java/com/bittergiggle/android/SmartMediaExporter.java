package com.bittergiggle.android;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.media.AudioFormat;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import android.media.Image;
import android.os.Build;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import io.github.neboyang.voicechanger.SoundTouch;

/**
 * Creates smart downloads from the live Bittergiggle settings without relying on
 * the four pre-rendered video variants bundled for the traditional download menu.
 *
 * The already-rendered AAC/M4A selected by the user is decoded and encoded as AAC
 * only when a video container needs it; no effect processing is repeated. A still-image AVC video track is generated
 * from the selected artwork, mirroring and red alignment frame, then muxed with
 * that AAC track. All processing happens locally on the Android device.
 */
public final class SmartMediaExporter {
    public interface ProgressListener {
        void onProgress(String stage, int percent);
    }

    private static final int VIDEO_WIDTH = 960;
    private static final int VIDEO_HEIGHT = 544;
    private static final int AUDIO_BIT_RATE = 192_000;
    private static final int VIDEO_BIT_RATE = 850_000;
    private static final long CODEC_TIMEOUT_US = 10_000L;

    private SmartMediaExporter() { }

    public static File createSmartAudio(
            Context context,
            int audioResource,
            float playbackSpeed,
            File outputFile,
            ProgressListener listener
    ) throws Exception {
        return createSmartAudio(context, audioResource, playbackSpeed,
                0f, 1f, 1f, 0, outputFile, listener);
    }

    public static File copyRawResourceToFile(
            Context context,
            int audioResource,
            File outputFile,
            ProgressListener listener
    ) throws IOException {
        File parent = outputFile.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            throw new IOException("Não foi possível criar a pasta de destino do áudio.");
        }
        report(listener, "Copiando o áudio original do efeito selecionado", 10);
        try (java.io.InputStream input = context.getResources().openRawResource(audioResource);
             FileOutputStream output = new FileOutputStream(outputFile)) {
            byte[] buffer = new byte[64 * 1024];
            long copied = 0L;
            int count;
            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
                copied += count;
            }
            output.getFD().sync();
            if (copied <= 0) throw new IOException("O áudio selecionado está vazio.");
        }
        report(listener, "Áudio pronto, sem recodificação", 100);
        return outputFile;
    }

    public static File createSmartAudio(
            Context context,
            int audioResource,
            float playbackSpeed,
            float pitchSemiTones,
            float voiceTempo,
            float voiceRate,
            int dspMode,
            File outputFile,
            ProgressListener listener
    ) throws Exception {
        File workDirectory = new File(context.getCacheDir(),
                "bittergiggle-aac-" + System.nanoTime());
        if (!workDirectory.mkdirs() && !workDirectory.isDirectory()) {
            throw new IOException("Não foi possível criar a pasta temporária do vídeo.");
        }
        File pcmFile = new File(workDirectory, "selected-effect.pcm");
        try {
            report(listener, "Lendo o AAC/M4A pré-renderizado", 8);
            PcmInfo pcmInfo = decodeResourceToPcm(context, audioResource, pcmFile, listener);
            if (pcmInfo.frames <= 0 || pcmInfo.channels <= 0 || pcmInfo.sampleRate <= 0) {
                throw new IOException("O AAC/M4A do efeito selecionado não contém áudio válido.");
            }
            short[] samples = readPcmSamples(pcmFile);
            report(listener, "Preparando o áudio AAC para o vídeo", 58);
            // The selected effect is already rendered in its AAC/M4A. This conversion
            // only changes the container codec needed for MP4; it does not add DSP,
            // alter pitch, apply SoundTouch, or generate a different effect.
            encodePcmToAac(samples, pcmInfo.channels, pcmInfo.sampleRate, outputFile, listener);
            report(listener, "Áudio do vídeo pronto", 100);
            return outputFile;
        } finally {
            deleteQuietly(pcmFile);
            deleteQuietly(workDirectory);
        }
    }

    public static File createSmartVideo(
            Context context,
            int artworkResource,
            boolean mirrorArtwork,
            boolean showRedFrame,
            int audioResource,
            float playbackSpeed,
            File outputFile,
            ProgressListener listener
    ) throws Exception {
        return createSmartVideo(context, artworkResource, mirrorArtwork, showRedFrame,
                audioResource, playbackSpeed, 0f, 1f, 1f, 0, outputFile, listener);
    }

    public static File createSmartVideo(
            Context context,
            int artworkResource,
            boolean mirrorArtwork,
            boolean showRedFrame,
            int audioResource,
            float playbackSpeed,
            float pitchSemiTones,
            float voiceTempo,
            float voiceRate,
            int dspMode,
            File outputFile,
            ProgressListener listener
    ) throws Exception {
        return createSmartVideo(context, artworkResource, mirrorArtwork, showRedFrame,
                Color.RED, audioResource, playbackSpeed, pitchSemiTones, voiceTempo,
                voiceRate, dspMode, outputFile, listener);
    }

    public static File createSmartVideo(
            Context context,
            int artworkResource,
            boolean mirrorArtwork,
            boolean showRedFrame,
            int alignmentFrameColor,
            int audioResource,
            float playbackSpeed,
            float pitchSemiTones,
            float voiceTempo,
            float voiceRate,
            int dspMode,
            File outputFile,
            ProgressListener listener
    ) throws Exception {
        File workDirectory = new File(context.getCacheDir(),
                "bittergiggle-smart-video-" + System.nanoTime());
        if (!workDirectory.mkdirs() && !workDirectory.isDirectory()) {
            throw new IOException("Não foi possível criar a pasta temporária do vídeo inteligente.");
        }

        File audioFile = new File(workDirectory, "current-audio.m4a");
        File videoOnlyFile = new File(workDirectory, "current-artwork-video.mp4");
        Bitmap artwork = null;
        try {
            report(listener, "Preparando o áudio e as configurações atuais", 3);
            createSmartAudio(context, audioResource, playbackSpeed,
                    pitchSemiTones, voiceTempo, voiceRate, dspMode, audioFile,
                    (stage, percent) -> report(listener, stage, Math.min(55, 5 + percent / 2)));

            report(listener, "Preparando a imagem selecionada", 58);
            artwork = createVideoArtwork(
                    context, artworkResource, mirrorArtwork, showRedFrame, alignmentFrameColor
            );

            report(listener, "Renderizando o vídeo", 65);
            createStillVideoTrack(artwork, audioFile, videoOnlyFile, listener);

            report(listener, "Unindo imagem e áudio", 94);
            muxAudioAndVideo(videoOnlyFile, audioFile, outputFile);
            report(listener, "Vídeo inteligente pronto", 100);
            return outputFile;
        } finally {
            if (artwork != null && !artwork.isRecycled()) artwork.recycle();
            deleteQuietly(audioFile);
            deleteQuietly(videoOnlyFile);
            deleteQuietly(workDirectory);
        }
    }


    private static final class ShortAccumulator {
        private short[] values;
        private int size;

        ShortAccumulator(int initialCapacity) {
            values = new short[Math.max(8192, initialCapacity)];
        }

        void append(short[] source, int count) {
            if (count <= 0) return;
            long required = (long) size + count;
            if (required > Integer.MAX_VALUE - 8L) {
                throw new IllegalArgumentException("O áudio processado excede o limite de memória do aparelho.");
            }
            if (required > values.length) {
                int capacity = values.length;
                while (capacity < required) {
                    long next = Math.max((long) capacity + 8192L, (long) capacity * 3L / 2L);
                    capacity = (int) Math.min(Integer.MAX_VALUE - 8L, next);
                    if (capacity < required && capacity == Integer.MAX_VALUE - 8) {
                        throw new IllegalArgumentException("O áudio processado é grande demais.");
                    }
                }
                values = Arrays.copyOf(values, capacity);
            }
            System.arraycopy(source, 0, values, size, count);
            size += count;
        }

        short[] toArray() {
            return Arrays.copyOf(values, size);
        }
    }

    /**
     * Pitch/tempo/rate are provided by the open-source SoundTouch JNI engine.
     * Extra timbral and spatial colour is applied by the app's own DSP stages.
     */
    private static short[] applyVoiceEffect(
            short[] input,
            int channels,
            int sampleRate,
            float pitchSemiTones,
            float tempo,
            float rate,
            int dspMode,
            ProgressListener listener
    ) throws IOException {
        boolean needsSoundTouch = Math.abs(pitchSemiTones) > 0.001f
                || Math.abs(tempo - 1f) > 0.001f
                || Math.abs(rate - 1f) > 0.001f;
        short[] processed = input;

        if (needsSoundTouch) {
            try (SoundTouch soundTouch = new SoundTouch(sampleRate, channels)) {
                soundTouch.setPitchSemiTones(Math.max(-24f, Math.min(24f, pitchSemiTones)));
                soundTouch.setTempo(Math.max(0.11f, Math.min(10f, tempo)));
                soundTouch.setRate(Math.max(0.11f, Math.min(10f, rate)));

                ShortAccumulator output = new ShortAccumulator(input.length + channels * 8192);
                short[] outputBuffer = new short[8192 * channels];
                int inputChunkFrames = 4096;
                int totalFrames = input.length / channels;
                int lastProgress = -1;

                for (int frameOffset = 0; frameOffset < totalFrames; frameOffset += inputChunkFrames) {
                    int frames = Math.min(inputChunkFrames, totalFrames - frameOffset);
                    int sampleOffset = frameOffset * channels;
                    short[] chunk = Arrays.copyOfRange(
                            input, sampleOffset, sampleOffset + frames * channels
                    );
                    soundTouch.putSamples(chunk, frames);
                    drainSoundTouch(soundTouch, outputBuffer, output, channels);
                    if (listener != null) {
                        int progress = 46 + (int) Math.round(
                                2.0 * (frameOffset + frames) / Math.max(1, totalFrames));
                        if (progress != lastProgress) {
                            report(listener, "Transformando tom e ritmo", progress);
                            lastProgress = progress;
                        }
                    }
                }

                soundTouch.flush();
                drainSoundTouch(soundTouch, outputBuffer, output, channels);
                processed = output.toArray();
            } catch (LinkageError error) {
                throw new IOException("A biblioteca nativa SoundTouch não está disponível para a arquitetura deste aparelho.", error);
            } catch (RuntimeException exception) {
                throw new IOException("O motor SoundTouch não conseguiu transformar a trilha.", exception);
            }
        }

        if (dspMode != 0) {
            applyVoiceDsp(processed, channels, sampleRate, dspMode);
        }
        return processed;
    }

    private static void drainSoundTouch(
            SoundTouch soundTouch,
            short[] buffer,
            ShortAccumulator output,
            int channels
    ) {
        while (true) {
            int frames = soundTouch.receiveSamples(buffer);
            if (frames <= 0) break;
            output.append(buffer, frames * channels);
        }
    }

    private static void applyVoiceDsp(
            short[] samples,
            int channels,
            int sampleRate,
            int mode
    ) {
        if ((mode & BittergiggleVoiceEffects.DSP_ROBOT) != 0) {
            applyRingModulation(samples, channels, sampleRate, 62f, 0.78f);
        }
        if ((mode & BittergiggleVoiceEffects.DSP_BAND_PASS) != 0) {
            applyBandPass(samples, channels, sampleRate, 420f, 3100f);
        }
        if ((mode & BittergiggleVoiceEffects.DSP_RADIO) != 0) {
            applyBandPass(samples, channels, sampleRate, 330f, 3400f);
            applyBitCrush(samples, channels, 8, 2);
        }
        if ((mode & BittergiggleVoiceEffects.DSP_MEGAPHONE) != 0) {
            applyBandPass(samples, channels, sampleRate, 450f, 2600f);
            applyDistortion(samples, 2.3f);
        }
        if ((mode & BittergiggleVoiceEffects.DSP_LOW_PASS) != 0) {
            applyLowPass(samples, channels, sampleRate, 1250f);
        }
        if ((mode & BittergiggleVoiceEffects.DSP_UNDERWATER) != 0) {
            applyLowPass(samples, channels, sampleRate, 720f);
            applyTremolo(samples, channels, sampleRate, 3.2f, 0.44f);
        }
        if ((mode & BittergiggleVoiceEffects.DSP_BITCRUSH) != 0) {
            applyBitCrush(samples, channels, 6, 3);
        }
        if ((mode & BittergiggleVoiceEffects.DSP_DISTORTION) != 0) {
            applyDistortion(samples, 2.0f);
        }
        if ((mode & BittergiggleVoiceEffects.DSP_ECHO) != 0) {
            applyEcho(samples, channels, sampleRate, 0.19f, 0.36f);
        }
        if ((mode & BittergiggleVoiceEffects.DSP_REVERB) != 0) {
            applyReverb(samples, channels, sampleRate);
        }
        if ((mode & BittergiggleVoiceEffects.DSP_FLANGER) != 0) {
            applyFlanger(samples, channels, sampleRate, 0.006f, 0.0028f);
        }
        if ((mode & BittergiggleVoiceEffects.DSP_WOBBLE) != 0) {
            applyTremolo(samples, channels, sampleRate, 5.5f, 0.56f);
            applyFlanger(samples, channels, sampleRate, 0.004f, 0.002f);
        }
        if ((mode & BittergiggleVoiceEffects.DSP_TREMOLO) != 0) {
            applyTremolo(samples, channels, sampleRate, 11f, 0.60f);
        }
        if ((mode & BittergiggleVoiceEffects.DSP_ROTATE) != 0 && channels == 2) {
            applyStereoRotate(samples, sampleRate);
        }
    }

    private static void applyRingModulation(
            short[] samples, int channels, int sampleRate, float frequency, float depth
    ) {
        int frames = samples.length / channels;
        for (int frame = 0; frame < frames; frame++) {
            double carrier = Math.sin(2.0 * Math.PI * frequency * frame / sampleRate);
            float gain = (float) ((1.0 - depth) + depth * carrier);
            int base = frame * channels;
            for (int channel = 0; channel < channels; channel++) {
                samples[base + channel] = clampShort(samples[base + channel] * gain);
            }
        }
    }

    private static void applyTremolo(
            short[] samples, int channels, int sampleRate, float frequency, float depth
    ) {
        int frames = samples.length / channels;
        for (int frame = 0; frame < frames; frame++) {
            double wave = 0.5 + 0.5 * Math.sin(2.0 * Math.PI * frequency * frame / sampleRate);
            float gain = (float) (1.0 - depth + depth * wave);
            int base = frame * channels;
            for (int channel = 0; channel < channels; channel++) {
                samples[base + channel] = clampShort(samples[base + channel] * gain);
            }
        }
    }

    private static void applyBandPass(
            short[] samples, int channels, int sampleRate, float lowCut, float highCut
    ) {
        double hpAlpha = Math.exp(-2.0 * Math.PI * lowCut / sampleRate);
        double lpAlpha = 1.0 - Math.exp(-2.0 * Math.PI * highCut / sampleRate);
        double[] previousInput = new double[channels];
        double[] previousHigh = new double[channels];
        double[] low = new double[channels];
        for (int frame = 0; frame < samples.length / channels; frame++) {
            int base = frame * channels;
            for (int channel = 0; channel < channels; channel++) {
                double input = samples[base + channel];
                double high = hpAlpha * (previousHigh[channel] + input - previousInput[channel]);
                previousInput[channel] = input;
                previousHigh[channel] = high;
                low[channel] += lpAlpha * (high - low[channel]);
                samples[base + channel] = clampShort(low[channel] * 1.35);
            }
        }
    }

    private static void applyLowPass(
            short[] samples, int channels, int sampleRate, float cutoff
    ) {
        double alpha = 1.0 - Math.exp(-2.0 * Math.PI * cutoff / sampleRate);
        double[] state = new double[channels];
        for (int frame = 0; frame < samples.length / channels; frame++) {
            int base = frame * channels;
            for (int channel = 0; channel < channels; channel++) {
                state[channel] += alpha * (samples[base + channel] - state[channel]);
                samples[base + channel] = clampShort(state[channel]);
            }
        }
    }

    private static void applyBitCrush(
            short[] samples, int channels, int bits, int holdFrames
    ) {
        int shift = Math.max(1, Math.min(12, 16 - bits));
        int mask = ~((1 << shift) - 1);
        short[] held = new short[channels];
        int hold = Math.max(1, holdFrames);
        for (int frame = 0; frame < samples.length / channels; frame++) {
            if (frame % hold == 0) {
                for (int channel = 0; channel < channels; channel++) {
                    held[channel] = (short) (samples[frame * channels + channel] & mask);
                }
            }
            for (int channel = 0; channel < channels; channel++) {
                samples[frame * channels + channel] = held[channel];
            }
        }
    }

    private static void applyDistortion(short[] samples, float drive) {
        double normalizer = Math.tanh(drive);
        for (int i = 0; i < samples.length; i++) {
            double value = samples[i] / 32768.0;
            samples[i] = clampShort(Math.tanh(value * drive) / normalizer * 32767.0);
        }
    }

    private static void applyEcho(
            short[] samples, int channels, int sampleRate, float delaySeconds, float feedback
    ) {
        short[] dry = Arrays.copyOf(samples, samples.length);
        int delayFrames = Math.max(1, Math.round(sampleRate * delaySeconds));
        int secondDelay = delayFrames * 2;
        for (int frame = 0; frame < samples.length / channels; frame++) {
            int base = frame * channels;
            for (int channel = 0; channel < channels; channel++) {
                double value = dry[base + channel];
                if (frame >= delayFrames) value += dry[(frame - delayFrames) * channels + channel] * feedback;
                if (frame >= secondDelay) value += dry[(frame - secondDelay) * channels + channel] * feedback * 0.45;
                samples[base + channel] = clampShort(value);
            }
        }
    }

    private static void applyReverb(short[] samples, int channels, int sampleRate) {
        short[] dry = Arrays.copyOf(samples, samples.length);
        int[] delays = new int[]{
                Math.max(1, Math.round(sampleRate * 0.047f)),
                Math.max(1, Math.round(sampleRate * 0.083f)),
                Math.max(1, Math.round(sampleRate * 0.131f)),
                Math.max(1, Math.round(sampleRate * 0.197f))
        };
        float[] gains = new float[]{0.28f, 0.19f, 0.13f, 0.085f};
        for (int frame = 0; frame < samples.length / channels; frame++) {
            for (int channel = 0; channel < channels; channel++) {
                double value = dry[frame * channels + channel];
                for (int tap = 0; tap < delays.length; tap++) {
                    if (frame >= delays[tap]) {
                        value += dry[(frame - delays[tap]) * channels + channel] * gains[tap];
                    }
                }
                samples[frame * channels + channel] = clampShort(value);
            }
        }
    }

    private static void applyFlanger(
            short[] samples, int channels, int sampleRate, float baseDelay, float depthSeconds
    ) {
        short[] dry = Arrays.copyOf(samples, samples.length);
        int frames = samples.length / channels;
        for (int frame = 0; frame < frames; frame++) {
            double lfo = 0.5 + 0.5 * Math.sin(2.0 * Math.PI * 0.23 * frame / sampleRate);
            int delay = Math.max(1, (int) Math.round(sampleRate * (baseDelay + depthSeconds * lfo)));
            int delayedFrame = frame - delay;
            for (int channel = 0; channel < channels; channel++) {
                double value = dry[frame * channels + channel];
                if (delayedFrame >= 0) value += dry[delayedFrame * channels + channel] * 0.48;
                samples[frame * channels + channel] = clampShort(value * 0.72);
            }
        }
    }

    private static void applyStereoRotate(short[] samples, int sampleRate) {
        int frames = samples.length / 2;
        for (int frame = 0; frame < frames; frame++) {
            double pan = 0.5 + 0.5 * Math.sin(2.0 * Math.PI * 0.18 * frame / sampleRate);
            float leftGain = (float) (0.40 + 0.60 * (1.0 - pan));
            float rightGain = (float) (0.40 + 0.60 * pan);
            samples[frame * 2] = clampShort(samples[frame * 2] * leftGain);
            samples[frame * 2 + 1] = clampShort(samples[frame * 2 + 1] * rightGain);
        }
    }

    private static short clampShort(double value) {
        return (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(value)));
    }

    private static final class PcmInfo {
        final int sampleRate;
        final int channels;
        final long frames;

        PcmInfo(int sampleRate, int channels, long frames) {
            this.sampleRate = sampleRate;
            this.channels = channels;
            this.frames = frames;
        }
    }

    private static PcmInfo decodeResourceToPcm(
            Context context,
            int resourceId,
            File pcmFile,
            ProgressListener listener
    ) throws Exception {
        MediaExtractor extractor = new MediaExtractor();
        MediaCodec decoder = null;
        int sampleRate = 0;
        int channels = 0;
        long writtenBytes = 0;
        try (AssetFileDescriptor descriptor =
                     context.getResources().openRawResourceFd(resourceId);
             FileOutputStream pcmOutput = new FileOutputStream(pcmFile)) {
            if (descriptor == null) {
                throw new IOException("O arquivo de áudio não pode ser aberto para leitura.");
            }
            extractor.setDataSource(
                    descriptor.getFileDescriptor(),
                    descriptor.getStartOffset(),
                    descriptor.getLength()
            );

            int audioTrack = -1;
            MediaFormat inputFormat = null;
            for (int i = 0; i < extractor.getTrackCount(); i++) {
                MediaFormat candidate = extractor.getTrackFormat(i);
                String mime = candidate.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")) {
                    audioTrack = i;
                    inputFormat = candidate;
                    break;
                }
            }
            if (audioTrack < 0 || inputFormat == null) {
                throw new IOException("Não foi encontrada uma faixa de áudio no arquivo selecionado.");
            }
            String inputMime = inputFormat.getString(MediaFormat.KEY_MIME);
            decoder = MediaCodec.createDecoderByType(inputMime);
            decoder.configure(inputFormat, null, null, 0);
            decoder.start();
            extractor.selectTrack(audioTrack);

            boolean inputDone = false;
            boolean outputDone = false;
            MediaCodec.BufferInfo outputInfo = new MediaCodec.BufferInfo();
            int pcmEncoding = AudioFormat.ENCODING_PCM_16BIT;

            while (!outputDone) {
                if (!inputDone) {
                    int inputIndex = decoder.dequeueInputBuffer(CODEC_TIMEOUT_US);
                    if (inputIndex >= 0) {
                        ByteBuffer inputBuffer = decoder.getInputBuffer(inputIndex);
                        if (inputBuffer == null) {
                            throw new IOException("O decodificador não forneceu um buffer de entrada.");
                        }
                        inputBuffer.clear();
                        int sampleSize = extractor.readSampleData(inputBuffer, 0);
                        if (sampleSize < 0) {
                            decoder.queueInputBuffer(
                                    inputIndex, 0, 0, 0,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            );
                            inputDone = true;
                        } else {
                            long presentationTime = extractor.getSampleTime();
                            decoder.queueInputBuffer(
                                    inputIndex, 0, sampleSize, Math.max(0L, presentationTime), 0
                            );
                            extractor.advance();
                        }
                    }
                }

                int outputIndex = decoder.dequeueOutputBuffer(outputInfo, CODEC_TIMEOUT_US);
                if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    MediaFormat outputFormat = decoder.getOutputFormat();
                    sampleRate = outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                    channels = outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                    if (Build.VERSION.SDK_INT >= 24
                            && outputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                        pcmEncoding = outputFormat.getInteger(MediaFormat.KEY_PCM_ENCODING);
                    }
                } else if (outputIndex >= 0) {
                    ByteBuffer outputBuffer = decoder.getOutputBuffer(outputIndex);
                    if (outputInfo.size > 0 && outputBuffer != null) {
                        if (sampleRate <= 0 || channels <= 0) {
                            MediaFormat outputFormat = decoder.getOutputFormat();
                            sampleRate = outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                            channels = outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                        }
                        outputBuffer.position(outputInfo.offset);
                        outputBuffer.limit(outputInfo.offset + outputInfo.size);
                        writtenBytes += writePcm16Bit(
                                outputBuffer.slice(), pcmEncoding, pcmOutput
                        );
                    }
                    boolean endOfStream =
                            (outputInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                    decoder.releaseOutputBuffer(outputIndex, false);
                    if (endOfStream) outputDone = true;
                }

                if (writtenBytes > 0 && listener != null) {
                    report(listener, "Decodificando a trilha", 12);
                }
            }
            pcmOutput.flush();
        } finally {
            if (decoder != null) {
                try { decoder.stop(); } catch (Exception ignored) { }
                decoder.release();
            }
            extractor.release();
        }

        if (sampleRate <= 0 || channels <= 0) {
            throw new IOException("O decodificador não informou a frequência ou os canais do áudio.");
        }
        long frames = pcmFile.length() / (2L * channels);
        return new PcmInfo(sampleRate, channels, frames);
    }

    private static long writePcm16Bit(
            ByteBuffer input,
            int encoding,
            FileOutputStream output
    ) throws IOException {
        int count = input.remaining();
        if (count <= 0) return 0;
        if (encoding == AudioFormat.ENCODING_PCM_16BIT) {
            byte[] bytes = new byte[count];
            input.get(bytes);
            output.write(bytes);
            return count;
        }

        ByteBuffer littleEndian = input.order(ByteOrder.LITTLE_ENDIAN);
        if (encoding == AudioFormat.ENCODING_PCM_FLOAT) {
            int samples = count / 4;
            byte[] converted = new byte[samples * 2];
            ByteBuffer target = ByteBuffer.wrap(converted).order(ByteOrder.LITTLE_ENDIAN);
            for (int i = 0; i < samples; i++) {
                float value = littleEndian.getFloat();
                value = Math.max(-1.0f, Math.min(1.0f, value));
                target.putShort((short) Math.round(value * 32767.0f));
            }
            output.write(converted);
            return converted.length;
        }
        if (encoding == AudioFormat.ENCODING_PCM_8BIT) {
            byte[] converted = new byte[count * 2];
            ByteBuffer target = ByteBuffer.wrap(converted).order(ByteOrder.LITTLE_ENDIAN);
            while (input.hasRemaining()) {
                target.putShort((short) (((input.get() & 0xff) - 128) << 8));
            }
            output.write(converted);
            return converted.length;
        }
        throw new IOException("Formato PCM não suportado pelo download inteligente: " + encoding);
    }

    private static short[] readPcmSamples(File pcmFile) throws IOException {
        long sampleCount = pcmFile.length() / 2L;
        if (sampleCount <= 0 || sampleCount > Integer.MAX_VALUE - 8L) {
            throw new IOException("A trilha é grande demais para processar neste aparelho.");
        }
        short[] samples = new short[(int) sampleCount];
        byte[] buffer = new byte[16 * 1024];
        int sampleOffset = 0;
        try (java.io.FileInputStream input = new java.io.FileInputStream(pcmFile)) {
            int count;
            while ((count = input.read(buffer)) != -1) {
                int usable = count - (count % 2);
                ByteBuffer bytes = ByteBuffer.wrap(buffer, 0, usable).order(ByteOrder.LITTLE_ENDIAN);
                while (bytes.remaining() >= 2 && sampleOffset < samples.length) {
                    samples[sampleOffset++] = bytes.getShort();
                }
            }
        }
        if (sampleOffset != samples.length) {
            throw new IOException("A leitura da trilha PCM ficou incompleta.");
        }
        return samples;
    }

    /**
     * WSOLA time stretching keeps musical pitch much closer to the MediaPlayer
     * PlaybackParams configuration than simple sample-rate conversion.
     */
    private static short[] stretchPcm(
            short[] source,
            int channels,
            int sampleRate,
            float speed,
            ProgressListener listener
    ) throws IOException {
        float safeSpeed = Math.max(0.5f, Math.min(2.0f, speed));
        if (Math.abs(safeSpeed - 1.0f) < 0.005f) return source;

        int sourceFrames = source.length / channels;
        int targetFrames = (int) Math.ceil(sourceFrames / (double) safeSpeed);
        if (targetFrames <= 0 || (long) targetFrames * channels > Integer.MAX_VALUE - 8L) {
            throw new IOException("A duração ajustada não cabe na memória disponível.");
        }

        int window = Math.max(512, Math.min(2048, sampleRate / 20));
        if ((window & 1) != 0) window++;
        int overlap = window / 2;
        int hop = window - overlap;
        int search = Math.max(48, Math.min(480, sampleRate / 100));
        short[] output = new short[targetFrames * channels];

        int initialFrames = Math.min(window, sourceFrames);
        System.arraycopy(source, 0, output, 0, initialFrames * channels);
        int outputPosition = initialFrames;
        double expectedSourcePosition = initialFrames;

        while (outputPosition < targetFrames) {
            int candidate = findBestOverlap(
                    source, output, channels, sourceFrames, outputPosition,
                    overlap, window, (int) Math.round(expectedSourcePosition), search
            );

            int crossfadeFrames = Math.min(overlap, outputPosition);
            for (int frame = 0; frame < crossfadeFrames; frame++) {
                float mix = (frame + 1.0f) / (crossfadeFrames + 1.0f);
                int destination = (outputPosition - crossfadeFrames + frame) * channels;
                int sourceIndex = Math.min(sourceFrames - 1, candidate + frame) * channels;
                for (int channel = 0; channel < channels; channel++) {
                    float oldValue = output[destination + channel];
                    float newValue = source[sourceIndex + channel];
                    output[destination + channel] =
                            (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE,
                                    Math.round(oldValue * (1.0f - mix) + newValue * mix)));
                }
            }

            int copyFrames = Math.min(hop, targetFrames - outputPosition);
            for (int frame = 0; frame < copyFrames; frame++) {
                int sourceFrame = Math.min(sourceFrames - 1, candidate + overlap + frame);
                System.arraycopy(
                        source, sourceFrame * channels,
                        output, (outputPosition + frame) * channels,
                        channels
                );
            }

            outputPosition += copyFrames;
            expectedSourcePosition = candidate + hop * safeSpeed;
            if (listener != null && (outputPosition & 0x3fff) < hop) {
                int percent = 28 + (int) Math.round(18.0 * outputPosition / targetFrames);
                report(listener, "Ajustando a velocidade sem alterar o tom", percent);
            }
        }
        return output;
    }

    private static int findBestOverlap(
            short[] source,
            short[] output,
            int channels,
            int sourceFrames,
            int outputPosition,
            int overlap,
            int window,
            int expected,
            int search
    ) {
        int maximum = Math.max(0, sourceFrames - window);
        int start = Math.max(0, Math.min(maximum, expected - search));
        int end = Math.max(start, Math.min(maximum, expected + search));
        int outputStart = Math.max(0, outputPosition - overlap);
        double bestScore = -Double.MAX_VALUE;
        int best = Math.max(0, Math.min(maximum, expected));

        for (int candidate = start; candidate <= end; candidate += 4) {
            double dot = 0.0;
            double sourceEnergy = 1.0;
            double outputEnergy = 1.0;
            for (int frame = 0; frame < overlap; frame += 4) {
                int sourceIndex = (candidate + frame) * channels;
                int outputIndex = (outputStart + frame) * channels;
                int a = source[sourceIndex];
                int b = output[outputIndex];
                dot += (double) a * b;
                sourceEnergy += (double) a * a;
                outputEnergy += (double) b * b;
            }
            double score = dot / Math.sqrt(sourceEnergy * outputEnergy);
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    private static void encodePcmToAac(
            short[] samples,
            int channels,
            int sampleRate,
            File outputFile,
            ProgressListener listener
    ) throws Exception {
        File parent = outputFile.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            throw new IOException("Não foi possível criar a pasta do áudio codificado.");
        }
        deleteQuietly(outputFile);

        MediaFormat format = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels
        );
        format.setInteger(MediaFormat.KEY_AAC_PROFILE,
                MediaCodecInfo.CodecProfileLevel.AACObjectLC);
        format.setInteger(MediaFormat.KEY_BIT_RATE, AUDIO_BIT_RATE);
        format.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16 * 1024);

        MediaCodec encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC);
        MediaMuxer muxer = new MediaMuxer(
                outputFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
        );
        boolean muxerStarted = false;
        boolean encoderStarted = false;
        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            encoder.start();
            encoderStarted = true;

            int totalFrames = samples.length / channels;
            int inputFrame = 0;
            boolean inputDone = false;
            boolean outputDone = false;
            int audioTrack = -1;
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();

            while (!outputDone) {
                if (!inputDone) {
                    int inputIndex = encoder.dequeueInputBuffer(CODEC_TIMEOUT_US);
                    if (inputIndex >= 0) {
                        ByteBuffer inputBuffer = encoder.getInputBuffer(inputIndex);
                        if (inputBuffer == null) {
                            throw new IOException("O codificador AAC não forneceu um buffer de entrada.");
                        }
                        inputBuffer.clear();
                        inputBuffer.order(ByteOrder.LITTLE_ENDIAN);
                        int maximumFrames = inputBuffer.remaining() / (2 * channels);
                        int frames = Math.min(maximumFrames, totalFrames - inputFrame);
                        if (frames > 0) {
                            int sampleStart = inputFrame * channels;
                            for (int i = 0; i < frames * channels; i++) {
                                inputBuffer.putShort(samples[sampleStart + i]);
                            }
                            long presentationTimeUs =
                                    (long) inputFrame * 1_000_000L / sampleRate;
                            encoder.queueInputBuffer(
                                    inputIndex, 0, frames * channels * 2,
                                    presentationTimeUs, 0
                            );
                            inputFrame += frames;
                            if (listener != null) {
                                int percent = 48 + (int) Math.round(
                                        27.0 * inputFrame / Math.max(1, totalFrames));
                                report(listener, "Codificando áudio AAC", percent);
                            }
                        } else {
                            long endTimeUs = (long) totalFrames * 1_000_000L / sampleRate;
                            encoder.queueInputBuffer(
                                    inputIndex, 0, 0, endTimeUs,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            );
                            inputDone = true;
                        }
                    }
                }

                int outputIndex = encoder.dequeueOutputBuffer(info, CODEC_TIMEOUT_US);
                if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    audioTrack = muxer.addTrack(encoder.getOutputFormat());
                    muxer.start();
                    muxerStarted = true;
                } else if (outputIndex >= 0) {
                    ByteBuffer outputBuffer = encoder.getOutputBuffer(outputIndex);
                    if (info.size > 0 && outputBuffer != null
                            && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        if (!muxerStarted || audioTrack < 0) {
                            throw new IOException("O codificador AAC não iniciou o contêiner M4A.");
                        }
                        outputBuffer.position(info.offset);
                        outputBuffer.limit(info.offset + info.size);
                        muxer.writeSampleData(audioTrack, outputBuffer, info);
                    }
                    boolean eos = (info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                    encoder.releaseOutputBuffer(outputIndex, false);
                    if (eos) outputDone = true;
                }
            }

            if (!muxerStarted || !outputFile.isFile() || outputFile.length() < 1024) {
                throw new IOException("O arquivo M4A não foi gerado corretamente.");
            }
        } finally {
            if (encoderStarted) {
                try { encoder.stop(); } catch (Exception ignored) { }
            }
            encoder.release();
            if (muxerStarted) {
                try { muxer.stop(); } catch (Exception ignored) { }
            }
            muxer.release();
        }
    }

    private static Bitmap createVideoArtwork(
            Context context,
            int artworkResource,
            boolean mirrored,
            boolean showRedFrame,
            int alignmentFrameColor
    ) throws IOException {
        Bitmap source = BitmapFactory.decodeResource(
                context.getResources(), artworkResource
        );
        if (source == null) throw new IOException("Não foi possível abrir a imagem atual do Bittergiggle.");

        Bitmap output = Bitmap.createBitmap(
                VIDEO_WIDTH, VIDEO_HEIGHT, Bitmap.Config.ARGB_8888
        );
        Canvas canvas = new Canvas(output);
        canvas.drawColor(Color.BLACK);

        float scale = Math.min(
                VIDEO_WIDTH / (float) source.getWidth(),
                VIDEO_HEIGHT / (float) source.getHeight()
        );
        float width = source.getWidth() * scale;
        float height = source.getHeight() * scale;
        RectF destination = new RectF(
                (VIDEO_WIDTH - width) / 2f,
                (VIDEO_HEIGHT - height) / 2f,
                (VIDEO_WIDTH + width) / 2f,
                (VIDEO_HEIGHT + height) / 2f
        );

        Paint imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        if (mirrored) {
            canvas.save();
            canvas.scale(-1f, 1f, VIDEO_WIDTH / 2f, VIDEO_HEIGHT / 2f);
        }
        canvas.drawBitmap(source, null, destination, imagePaint);
        if (mirrored) canvas.restore();

        if (showRedFrame) {
            Paint framePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            framePaint.setColor(alignmentFrameColor);
            framePaint.setStyle(Paint.Style.STROKE);
            framePaint.setStrokeWidth(Math.max(4f, VIDEO_WIDTH * 0.005f));
            float inset = framePaint.getStrokeWidth() / 2f;
            canvas.drawRect(
                    inset, inset, VIDEO_WIDTH - inset, VIDEO_HEIGHT - inset, framePaint
            );
        }
        if (!source.isRecycled()) source.recycle();
        return output;
    }

    private static final class VideoEncoderChoice {
        final String codecName;
        final int colorFormat;

        VideoEncoderChoice(String codecName, int colorFormat) {
            this.codecName = codecName;
            this.colorFormat = colorFormat;
        }
    }

    private static VideoEncoderChoice findVideoEncoder() throws IOException {
        MediaCodecList codecList = new MediaCodecList(MediaCodecList.ALL_CODECS);
        for (MediaCodecInfo codecInfo : codecList.getCodecInfos()) {
            if (!codecInfo.isEncoder()) continue;
            for (String type : codecInfo.getSupportedTypes()) {
                if (!"video/avc".equalsIgnoreCase(type)) continue;
                MediaCodecInfo.CodecCapabilities capabilities =
                        codecInfo.getCapabilitiesForType(type);
                int[] preferred = new int[]{
                        MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible,
                        MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar,
                        MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar
                };
                for (int wanted : preferred) {
                    for (int supported : capabilities.colorFormats) {
                        if (wanted == supported) {
                            return new VideoEncoderChoice(codecInfo.getName(), wanted);
                        }
                    }
                }
            }
        }
        throw new IOException(
                "Este aparelho não disponibilizou um codificador AVC com entrada YUV para o vídeo inteligente."
        );
    }

    private static void createStillVideoTrack(
            Bitmap artwork,
            File audioFile,
            File outputFile,
            ProgressListener listener
    ) throws Exception {
        long durationUs = getAudioDurationUs(audioFile);
        if (durationUs <= 0L) throw new IOException("Não foi possível determinar a duração do áudio.");

        VideoEncoderChoice choice = findVideoEncoder();
        MediaCodec encoder = MediaCodec.createByCodecName(choice.codecName);
        MediaMuxer muxer = new MediaMuxer(
                outputFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
        );
        boolean encoderStarted = false;
        boolean muxerStarted = false;
        try {
            MediaFormat format = MediaFormat.createVideoFormat(
                    MediaFormat.MIMETYPE_VIDEO_AVC, VIDEO_WIDTH, VIDEO_HEIGHT
            );
            format.setInteger(MediaFormat.KEY_COLOR_FORMAT, choice.colorFormat);
            format.setInteger(MediaFormat.KEY_BIT_RATE, VIDEO_BIT_RATE);
            format.setInteger(MediaFormat.KEY_FRAME_RATE, 1);
            format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2);
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            encoder.start();
            encoderStarted = true;

            int totalFrames = Math.max(2, (int) Math.ceil(durationUs / 1_000_000.0));
            int frameIndex = 0;
            boolean inputDone = false;
            boolean outputDone = false;
            int videoTrack = -1;
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            int[] pixels = new int[VIDEO_WIDTH * VIDEO_HEIGHT];
            artwork.getPixels(
                    pixels, 0, VIDEO_WIDTH, 0, 0, VIDEO_WIDTH, VIDEO_HEIGHT
            );

            while (!outputDone) {
                if (!inputDone) {
                    int inputIndex = encoder.dequeueInputBuffer(CODEC_TIMEOUT_US);
                    if (inputIndex >= 0) {
                        if (frameIndex < totalFrames) {
                            long presentationTimeUs = frameIndex * 1_000_000L;
                            int inputSize = fillVideoInput(
                                    encoder, inputIndex, choice.colorFormat, pixels,
                                    VIDEO_WIDTH, VIDEO_HEIGHT
                            );
                            encoder.queueInputBuffer(
                                    inputIndex, 0, inputSize, presentationTimeUs, 0
                            );
                            frameIndex++;
                            if (listener != null && (frameIndex % 5 == 0 || frameIndex == totalFrames)) {
                                int percent = 65 + (int) Math.round(
                                        27.0 * frameIndex / totalFrames);
                                report(listener, "Renderizando o vídeo", percent);
                            }
                        } else {
                            encoder.queueInputBuffer(
                                    inputIndex, 0, 0, totalFrames * 1_000_000L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            );
                            inputDone = true;
                        }
                    }
                }

                int outputIndex = encoder.dequeueOutputBuffer(info, CODEC_TIMEOUT_US);
                if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    videoTrack = muxer.addTrack(encoder.getOutputFormat());
                    muxer.start();
                    muxerStarted = true;
                } else if (outputIndex >= 0) {
                    ByteBuffer outputBuffer = encoder.getOutputBuffer(outputIndex);
                    if (info.size > 0 && outputBuffer != null
                            && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        if (!muxerStarted || videoTrack < 0) {
                            throw new IOException("O codificador AVC não iniciou o contêiner de vídeo.");
                        }
                        outputBuffer.position(info.offset);
                        outputBuffer.limit(info.offset + info.size);
                        muxer.writeSampleData(videoTrack, outputBuffer, info);
                    }
                    boolean eos = (info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                    encoder.releaseOutputBuffer(outputIndex, false);
                    if (eos) outputDone = true;
                }
            }

            if (!muxerStarted || !outputFile.isFile() || outputFile.length() < 1024) {
                throw new IOException("A faixa de vídeo não foi gerada corretamente.");
            }
        } finally {
            if (encoderStarted) {
                try { encoder.stop(); } catch (Exception ignored) { }
            }
            encoder.release();
            if (muxerStarted) {
                try { muxer.stop(); } catch (Exception ignored) { }
            }
            muxer.release();
        }
    }

    private static int fillVideoInput(
            MediaCodec encoder,
            int inputIndex,
            int colorFormat,
            int[] pixels,
            int width,
            int height
    ) throws IOException {
        if (colorFormat == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible) {
            Image image = encoder.getInputImage(inputIndex);
            if (image == null) {
                throw new IOException("O codificador AVC não forneceu a imagem YUV de entrada.");
            }
            try {
                fillFlexibleYuvImage(image, pixels, width, height);
            } finally {
                image.close();
            }
            return width * height * 3 / 2;
        }

        ByteBuffer input = encoder.getInputBuffer(inputIndex);
        if (input == null) throw new IOException("O codificador AVC não forneceu um buffer de entrada.");
        input.clear();
        int required = width * height * 3 / 2;
        if (input.remaining() < required) {
            throw new IOException("O buffer YUV do codificador AVC é pequeno demais.");
        }
        byte[] yuv = new byte[required];
        fillYuvByteArray(yuv, pixels, width, height, colorFormat);
        input.put(yuv);
        return yuv.length;
    }

    private static void fillFlexibleYuvImage(
            Image image,
            int[] pixels,
            int width,
            int height
    ) throws IOException {
        Image.Plane[] planes = image.getPlanes();
        if (planes == null || planes.length < 3) {
            throw new IOException("O codificador AVC forneceu planos YUV incompletos.");
        }
        writeYPlane(planes[0], pixels, width, height);
        writeChromaPlane(planes[1], planes[2], pixels, width, height);
    }

    private static void writeYPlane(
            Image.Plane plane,
            int[] pixels,
            int width,
            int height
    ) throws IOException {
        ByteBuffer buffer = plane.getBuffer();
        int rowStride = plane.getRowStride();
        int pixelStride = plane.getPixelStride();
        for (int y = 0; y < height; y++) {
            int rowStart = y * rowStride;
            for (int x = 0; x < width; x++) {
                int color = pixels[y * width + x];
                int luminance = clamp(((66 * Color.red(color)
                        + 129 * Color.green(color) + 25 * Color.blue(color) + 128) >> 8) + 16);
                int index = rowStart + x * pixelStride;
                if (index < buffer.limit()) buffer.put(index, (byte) luminance);
            }
        }
    }

    private static void writeChromaPlane(
            Image.Plane uPlane,
            Image.Plane vPlane,
            int[] pixels,
            int width,
            int height
    ) throws IOException {
        ByteBuffer uBuffer = uPlane.getBuffer();
        ByteBuffer vBuffer = vPlane.getBuffer();
        for (int y = 0; y < height; y += 2) {
            for (int x = 0; x < width; x += 2) {
                int red = 0, green = 0, blue = 0, count = 0;
                for (int dy = 0; dy < 2; dy++) {
                    for (int dx = 0; dx < 2; dx++) {
                        int color = pixels[(y + dy) * width + x + dx];
                        red += Color.red(color);
                        green += Color.green(color);
                        blue += Color.blue(color);
                        count++;
                    }
                }
                red /= count;
                green /= count;
                blue /= count;
                int u = clamp(((-38 * red - 74 * green + 112 * blue + 128) >> 8) + 128);
                int v = clamp(((112 * red - 94 * green - 18 * blue + 128) >> 8) + 128);
                int uIndex = (y / 2) * uPlane.getRowStride()
                        + (x / 2) * uPlane.getPixelStride();
                int vIndex = (y / 2) * vPlane.getRowStride()
                        + (x / 2) * vPlane.getPixelStride();
                if (uIndex < uBuffer.limit()) uBuffer.put(uIndex, (byte) u);
                if (vIndex < vBuffer.limit()) vBuffer.put(vIndex, (byte) v);
            }
        }
    }

    private static void fillYuvByteArray(
            byte[] output,
            int[] pixels,
            int width,
            int height,
            int colorFormat
    ) throws IOException {
        boolean planar = colorFormat
                == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar;
        boolean semiPlanar = colorFormat
                == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar;
        if (!planar && !semiPlanar) {
            throw new IOException("Formato de cor AVC não suportado: " + colorFormat);
        }

        int ySize = width * height;
        int chromaSize = ySize / 4;
        int chromaOffset = ySize;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int color = pixels[y * width + x];
                int yy = ((66 * Color.red(color) + 129 * Color.green(color)
                        + 25 * Color.blue(color) + 128) >> 8) + 16;
                output[y * width + x] = (byte) clamp(yy);
            }
        }

        int planarU = chromaOffset;
        int planarV = chromaOffset + chromaSize;
        int semi = chromaOffset;
        for (int y = 0; y < height; y += 2) {
            for (int x = 0; x < width; x += 2) {
                int red = 0, green = 0, blue = 0;
                for (int dy = 0; dy < 2; dy++) {
                    for (int dx = 0; dx < 2; dx++) {
                        int color = pixels[(y + dy) * width + x + dx];
                        red += Color.red(color);
                        green += Color.green(color);
                        blue += Color.blue(color);
                    }
                }
                red /= 4;
                green /= 4;
                blue /= 4;
                int u = clamp(((-38 * red - 74 * green + 112 * blue + 128) >> 8) + 128);
                int v = clamp(((112 * red - 94 * green - 18 * blue + 128) >> 8) + 128);
                if (planar) {
                    output[planarU++] = (byte) u;
                    output[planarV++] = (byte) v;
                } else {
                    output[semi++] = (byte) u;
                    output[semi++] = (byte) v;
                }
            }
        }
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private static long getAudioDurationUs(File audioFile) throws IOException {
        MediaExtractor extractor = new MediaExtractor();
        try {
            extractor.setDataSource(audioFile.getAbsolutePath());
            for (int i = 0; i < extractor.getTrackCount(); i++) {
                MediaFormat format = extractor.getTrackFormat(i);
                String mime = format.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")
                        && format.containsKey(MediaFormat.KEY_DURATION)) {
                    return format.getLong(MediaFormat.KEY_DURATION);
                }
            }
        } catch (Exception exception) {
            throw new IOException("Não foi possível ler a duração do áudio codificado.", exception);
        } finally {
            extractor.release();
        }
        throw new IOException("A faixa AAC não informou sua duração.");
    }

    private static void muxAudioAndVideo(
            File videoOnlyFile,
            File audioFile,
            File outputFile
    ) throws IOException {
        MediaExtractor videoExtractor = new MediaExtractor();
        MediaExtractor audioExtractor = new MediaExtractor();
        MediaMuxer muxer = null;
        boolean muxerStarted = false;
        try {
            videoExtractor.setDataSource(videoOnlyFile.getAbsolutePath());
            audioExtractor.setDataSource(audioFile.getAbsolutePath());

            int videoTrack = findTrack(videoExtractor, "video/");
            int audioTrack = findTrack(audioExtractor, "audio/");
            if (videoTrack < 0 || audioTrack < 0) {
                throw new IOException("Não foi possível localizar as faixas para montar o MP4.");
            }

            MediaFormat videoFormat = videoExtractor.getTrackFormat(videoTrack);
            MediaFormat audioFormat = audioExtractor.getTrackFormat(audioTrack);
            muxer = new MediaMuxer(
                    outputFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
            );
            int outputVideoTrack = muxer.addTrack(videoFormat);
            int outputAudioTrack = muxer.addTrack(audioFormat);
            muxer.start();
            muxerStarted = true;

            copyTrackSamples(videoExtractor, videoTrack, muxer, outputVideoTrack);
            copyTrackSamples(audioExtractor, audioTrack, muxer, outputAudioTrack);
        } catch (Exception exception) {
            deleteQuietly(outputFile);
            if (exception instanceof IOException) throw (IOException) exception;
            throw new IOException("Não foi possível combinar o áudio e o vídeo inteligentes.", exception);
        } finally {
            if (muxer != null) {
                if (muxerStarted) {
                    try { muxer.stop(); } catch (Exception ignored) { }
                }
                muxer.release();
            }
            videoExtractor.release();
            audioExtractor.release();
        }

        if (!outputFile.isFile() || outputFile.length() < 4096) {
            throw new IOException("O MP4 inteligente ficou incompleto.");
        }
    }

    private static int findTrack(MediaExtractor extractor, String typePrefix) {
        for (int i = 0; i < extractor.getTrackCount(); i++) {
            String mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME);
            if (mime != null && mime.startsWith(typePrefix)) return i;
        }
        return -1;
    }

    private static void copyTrackSamples(
            MediaExtractor extractor,
            int sourceTrack,
            MediaMuxer muxer,
            int destinationTrack
    ) throws IOException {
        extractor.selectTrack(sourceTrack);
        long declaredMaximum = 0L;
        MediaFormat format = extractor.getTrackFormat(sourceTrack);
        if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
            declaredMaximum = format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE);
        }
        int capacity = (int) Math.max(1024L * 1024L,
                Math.min(8L * 1024L * 1024L, declaredMaximum));
        ByteBuffer buffer = ByteBuffer.allocateDirect(capacity);
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();

        while (true) {
            buffer.clear();
            int size = extractor.readSampleData(buffer, 0);
            if (size < 0) break;
            if (size > buffer.capacity()) {
                throw new IOException("Uma amostra de mídia excedeu o buffer do muxer.");
            }
            info.offset = 0;
            info.size = size;
            info.presentationTimeUs = extractor.getSampleTime();
            info.flags = extractor.getSampleFlags();
            buffer.position(0);
            buffer.limit(size);
            muxer.writeSampleData(destinationTrack, buffer, info);
            extractor.advance();
        }
    }

    private static void report(ProgressListener listener, String stage, int percent) {
        if (listener != null) {
            listener.onProgress(stage, Math.max(0, Math.min(100, percent)));
        }
    }

    private static void deleteQuietly(File file) {
        if (file == null || !file.exists()) return;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) deleteQuietly(child);
            }
        }
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }
}