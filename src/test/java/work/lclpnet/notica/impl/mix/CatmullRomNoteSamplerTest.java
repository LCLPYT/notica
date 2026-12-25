package work.lclpnet.notica.impl.mix;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.lwjgl.BufferUtils;
import work.lclpnet.notica.impl.FabricInstrumentSoundProvider;
import work.lclpnet.notica.util.NoteHelper;
import work.lclpnet.notica.util.TestUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static work.lclpnet.notica.util.TestUtil.AUDIO_FORMAT;

class CatmullRomNoteSamplerTest {

    private static final boolean EXPORT = false, OPEN = false;

    @Test
    void resample() throws IOException {
        TestUtil.initSoundRegistry();

        float[] baseSample = TestUtil.getSoundSample(FabricInstrumentSoundProvider.FLUTE);
        float[] paddedSample = CatmullRomNoteSampler.paddedSample(baseSample);

        byte key           = 10;
        float notePitch    = 0;

        float pitch = NoteHelper.openAlPitch((short) (key * 100 + notePitch));

        int inFrames = baseSample.length / 2;
        int outFrames = (int) (inFrames / pitch);

        float[] out = new float[AUDIO_FORMAT.getChannels() * (outFrames + 1024)];  // output buffer is bigger than needed most of the time

        int resampledFrames = CatmullRomNoteSampler.resample(paddedSample, out, pitch, AUDIO_FORMAT);

        assertEquals(outFrames, resampledFrames);

        ByteBuffer buffer = BufferUtils.createByteBuffer(resampledFrames * AUDIO_FORMAT.getFrameSize());
        UnifiedSoundLoader.toInterleavedBytes(out, resampledFrames, buffer, AUDIO_FORMAT);

        buffer.flip();

        if (!EXPORT) return;

        Path path = TestUtil.exportSound(buffer);

        System.out.println(path);

        if (!OPEN) return;

        TestUtil.openFile(path.getParent());
    }

    @Test
    void changePitch() throws IOException {
        TestUtil.initSoundRegistry();

        float pitch = 1.5f;

        float[] baseSample = TestUtil.getSoundSample(FabricInstrumentSoundProvider.FLUTE);
        float[] transformed = CatmullRomNoteSampler.changePitch(baseSample, pitch, AUDIO_FORMAT);

        assertEquals(2 * (int) (baseSample.length / 2 / pitch), transformed.length);

        if (!EXPORT) return;

        var path = TestUtil.exportSound(transformed);

        System.out.println(path);

        if (!OPEN) return;

        TestUtil.openFile(path);
    }

    @ParameterizedTest
    @ValueSource(floats = {1.85f, 1.95f, 2.0f})
    void changePitch_evenLength(float pitch) {
        // pitches of block.fire.extinguish; the resampled frame count multiplied by the channel count must stay stereo
        int frames = 59919;
        float[] transformed = CatmullRomNoteSampler.changePitch(new float[frames * 2], pitch, AUDIO_FORMAT);

        assertEquals(2 * (int) (frames / pitch), transformed.length);

        // the result is padded again when the sound is loaded
        assertDoesNotThrow(() -> CatmullRomNoteSampler.paddedSample(transformed));
    }
}