package com.bittergiggle.android;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Catálogo local de efeitos do Bittergiggle. Os nomes são os exibidos no PDF
 * de referência; os parâmetros e filtros são implementações próprias.
 *
 * DSP flags are bit masks consumed by SmartMediaExporter.
 */
public final class BittergiggleVoiceEffects {
    public static final int DSP_ROBOT = 1;
    public static final int DSP_ECHO = 1 << 1;
    public static final int DSP_BAND_PASS = 1 << 2;
    public static final int DSP_TREMOLO = 1 << 3;
    public static final int DSP_BITCRUSH = 1 << 4;
    public static final int DSP_LOW_PASS = 1 << 5;
    public static final int DSP_REVERB = 1 << 6;
    public static final int DSP_DISTORTION = 1 << 7;
    public static final int DSP_FLANGER = 1 << 8;
    public static final int DSP_ROTATE = 1 << 9;
    public static final int DSP_WOBBLE = 1 << 10;
    public static final int DSP_UNDERWATER = 1 << 11;
    public static final int DSP_MEGAPHONE = 1 << 12;
    public static final int DSP_RADIO = 1 << 13;

    public static final class Preset {
        public final String id;
        public final String name;
        public final String category;
        public final float pitchSemiTones;
        public final float tempo;
        public final float rate;
        public final int dspMode;
        public final boolean backwards;
        public final boolean musicStyle;

        private Preset(String id, String name, String category,
                       float pitchSemiTones, float tempo, float rate,
                       int dspMode, boolean backwards, boolean musicStyle) {
            this.id = id;
            this.name = name;
            this.category = category;
            this.pitchSemiTones = pitchSemiTones;
            this.tempo = tempo;
            this.rate = rate;
            this.dspMode = dspMode;
            this.backwards = backwards;
            this.musicStyle = musicStyle;
        }

        public String description() {
            if (backwards) return "Reproduz a trilha de trás para frente e espelha a imagem";
            if (musicStyle) return "Coloração musical processada a partir da trilha original";
            if (dspMode == 0 && pitchSemiTones == 0f && tempo == 1f && rate == 1f) {
                return "Áudio original, sem transformação";
            }
            return "Transformação local de tom, velocidade e filtros de áudio";
        }
    }

    private static final List<Preset> ALL;
    private static final List<Preset> VOICE;
    private static final List<Preset> MUSIC;

    static {
        ArrayList<Preset> all = new ArrayList<>();
        add(all, "normal", "Normal", "Áudio", 0, 1, 1, 0, false, false);
        add(all, "backwards", "Para trás", "Áudio", 0, 1, 1, 0, true, false);

        add(all, "helium", "Hélio", "Voz", 10, 1.02f, 1.04f, DSP_TREMOLO, false, false);
        add(all, "hexafluoride", "Hexafluoreto", "Voz", -5, 0.98f, 0.92f, DSP_LOW_PASS | DSP_WOBBLE, false, false);
        add(all, "robot", "Robô", "Voz", -3, 1, 0.96f, DSP_ROBOT, false, false);
        add(all, "big_robot", "Grande robô", "Voz", -9, 0.93f, 0.88f, DSP_ROBOT | DSP_DISTORTION, false, false);
        add(all, "cave", "Caverna", "Ambiente", -2, 0.98f, 0.97f, DSP_REVERB | DSP_ECHO, false, false);
        add(all, "deep_voice", "Voz grave", "Voz", -8, 1, 0.96f, DSP_LOW_PASS, false, false);

        add(all, "monster", "Monstro", "Voz", -6, 0.92f, 0.88f, DSP_DISTORTION | DSP_ROBOT, false, false);
        add(all, "little_creature", "Criaturinha", "Voz", 6, 1.10f, 1.08f, DSP_TREMOLO, false, false);
        add(all, "optimus_robot", "Optimus Robô", "Voz", -4, 0.98f, 0.96f, DSP_ROBOT | DSP_ECHO, false, false);
        add(all, "telephone", "Telefone", "Rádio e comunicação", -3, 1, 0.96f, DSP_BAND_PASS, false, false);
        add(all, "nervous", "Nervoso", "Voz", 3, 1.10f, 1.08f, DSP_TREMOLO | DSP_WOBBLE, false, false);
        add(all, "extraterrestrial", "Extraterrestre", "Voz", 8, 1.02f, 1, DSP_ROBOT | DSP_FLANGER, false, false);

        add(all, "cathedral", "Catedral", "Ambiente", -2, 0.98f, 0.98f, DSP_REVERB, false, false);
        add(all, "cyborg", "Cyborg", "Voz", -2, 1, 1, DSP_ROBOT | DSP_BITCRUSH, false, false);
        add(all, "poltergeist", "Poltergeist", "Ambiente", 4, 1, 1, DSP_ECHO | DSP_FLANGER, false, false);
        add(all, "singing_squirrels", "Esquilos cantores", "Voz", 9, 1.03f, 1.02f, DSP_REVERB, false, false);
        add(all, "android", "Android", "Voz", -2, 0.98f, 0.96f, DSP_ROBOT | DSP_BITCRUSH, false, false);
        add(all, "skull_mask", "Máscara de caveira", "Voz", -5, 0.96f, 0.94f, DSP_LOW_PASS | DSP_REVERB, false, false);
        add(all, "drunk", "Bêbado", "Voz", 1, 1.08f, 1.03f, DSP_WOBBLE | DSP_FLANGER, false, false);

        add(all, "giant", "Gigante", "Voz", -6, 0.90f, 0.88f, DSP_LOW_PASS, false, false);
        add(all, "squirrel", "Esquilo", "Voz", 10, 1.08f, 1.08f, DSP_TREMOLO, false, false);
        add(all, "dark_cyborg", "Ciborgue das trevas", "Voz", -8, 0.96f, 0.92f, DSP_ROBOT | DSP_DISTORTION, false, false);
        add(all, "grand_canyon", "Grand Canyon", "Ambiente", -2, 1, 0.96f, DSP_ECHO | DSP_REVERB, false, false);
        add(all, "old_radio", "Rádio antigo", "Rádio e comunicação", -3, 0.96f, 0.94f, DSP_RADIO | DSP_BITCRUSH, false, false);
        add(all, "zombie", "Zumbi", "Voz", -6, 0.92f, 0.90f, DSP_LOW_PASS | DSP_DISTORTION, false, false);
        add(all, "child", "Criança", "Voz", 5, 1.04f, 1.03f, 0, false, false);

        add(all, "galactic_soldier", "Soldado galáctico", "Voz", -2, 1, 1, DSP_ROBOT | DSP_REVERB, false, false);
        add(all, "underwater", "Debaixo d'água", "Ambiente", -1, 1, 1, DSP_UNDERWATER | DSP_ECHO, false, false);
        add(all, "duck", "Pato", "Voz", 3, 1.02f, 1.02f, DSP_TREMOLO | DSP_FLANGER, false, false);
        add(all, "vocoder", "Vocoder", "Voz", 1, 1, 1, DSP_ROBOT | DSP_BAND_PASS, false, false);
        add(all, "weak_battery", "Bateria fraca", "Voz", -4, 0.86f, 0.88f, DSP_LOW_PASS | DSP_TREMOLO, false, false);
        add(all, "retraction", "Retração", "Voz", -5, 0.90f, 0.88f, DSP_ECHO | DSP_WOBBLE, false, false);
        add(all, "devil", "Diabo", "Voz", -10, 0.92f, 0.86f, DSP_DISTORTION | DSP_REVERB, false, false);

        add(all, "megaphone", "Megafone", "Rádio e comunicação", -1, 1.02f, 0.96f, DSP_MEGAPHONE, false, false);
        add(all, "fan", "Ventilador", "Ambiente", 2, 1.04f, 1.02f, DSP_TREMOLO, false, false);
        add(all, "sarcastic_robot", "Robô sarcástico", "Voz", -1, 1, 1, DSP_ROBOT | DSP_FLANGER, false, false);
        add(all, "8bit", "8-bit", "Voz", 2, 1.06f, 1.04f, DSP_BITCRUSH, false, false);
        add(all, "alien", "Alien", "Voz", 7, 1, 1, DSP_ROBOT | DSP_FLANGER, false, false);
        add(all, "small_alien", "Pequeno alien", "Voz", 12, 1.04f, 1.03f, DSP_ROBOT | DSP_TREMOLO, false, false);
        add(all, "villain", "Vilão", "Voz", -6, 0.98f, 0.94f, DSP_DISTORTION | DSP_REVERB, false, false);

        add(all, "sheep", "Ovelha", "Voz", 4, 1.02f, 1.02f, DSP_TREMOLO | DSP_WOBBLE, false, false);
        add(all, "man", "Homem", "Voz", -4, 1, 1, 0, false, false);
        add(all, "woman", "Mulher", "Voz", 5, 1, 1, 0, false, false);
        add(all, "death", "Morte", "Voz", -12, 0.90f, 0.86f, DSP_REVERB | DSP_LOW_PASS, false, false);
        add(all, "eliminator_robot", "Robô eliminador", "Voz", -3, 1, 1, DSP_ROBOT | DSP_DISTORTION | DSP_BITCRUSH, false, false);
        add(all, "dizzy", "Tudo está girando", "Ambiente", 2, 1, 1, DSP_FLANGER | DSP_ROTATE | DSP_WOBBLE, false, false);
        add(all, "dark_lord", "Senhor das Trevas", "Voz", -12, 0.92f, 0.88f, DSP_DISTORTION | DSP_REVERB | DSP_ECHO, false, false);

        // The PDF labels these rows with a music-note badge. They remain available
        // in a separate section and are implemented as tonal/rhythm processing of
        // the same source track (not as copied songs or prerecorded files).
        add(all, "summer_rhythms", "Summer Rhythms", "Estilos musicais", 2, 1.10f, 1.03f, DSP_TREMOLO | DSP_REVERB, false, true);
        add(all, "synthwave_chords", "Synthwave Chords", "Estilos musicais", 2, 1.06f, 1.02f, DSP_REVERB | DSP_FLANGER, false, true);
        add(all, "electrifying_beats", "Electrifying Beats", "Estilos musicais", 3, 1.14f, 1.04f, DSP_TREMOLO | DSP_DISTORTION, false, true);
        add(all, "time_twist_tunes", "Time-Twist Tunes", "Estilos musicais", 5, 1.18f, 1.08f, DSP_ECHO | DSP_WOBBLE, false, true);
        add(all, "cyber_hip_hop", "Cyber Hip-Hop", "Estilos musicais", -5, 0.94f, 0.94f, DSP_LOW_PASS | DSP_BITCRUSH, false, true);
        add(all, "infinite_party", "Infinite Party", "Estilos musicais", 4, 1.16f, 1.06f, DSP_ECHO | DSP_TREMOLO, false, true);
        add(all, "astral_sunset_joyride", "Astral Sunset Joyride", "Estilos musicais", -3, 0.92f, 0.94f, DSP_REVERB | DSP_FLANGER, false, true);
        add(all, "happy_dance", "Happy Dance", "Estilos musicais", 6, 1.20f, 1.10f, DSP_TREMOLO | DSP_ROTATE, false, true);

        ALL = Collections.unmodifiableList(all);
        ArrayList<Preset> voice = new ArrayList<>();
        ArrayList<Preset> music = new ArrayList<>();
        for (Preset preset : all) {
            if (preset.musicStyle) music.add(preset);
            else voice.add(preset);
        }
        VOICE = Collections.unmodifiableList(voice);
        MUSIC = Collections.unmodifiableList(music);
    }

    private BittergiggleVoiceEffects() { }

    private static void add(List<Preset> list, String id, String name, String category,
                            float pitch, float tempo, float rate, int dspMode,
                            boolean backwards, boolean musicStyle) {
        list.add(new Preset(id, name, category, pitch, tempo, rate,
                dspMode, backwards, musicStyle));
    }

    public static List<Preset> all() { return ALL; }
    public static List<Preset> voice() { return VOICE; }
    public static List<Preset> music() { return MUSIC; }

    public static Preset get(String id) {
        if (id == null) return ALL.get(0);
        for (Preset preset : ALL) {
            if (preset.id.equals(id)) return preset;
        }
        return ALL.get(0);
    }
}
