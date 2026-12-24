package net.forshen.createtrucksandstuff.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Minecraft only gives a mono sound a place in the world; a stereo one is equally loud everywhere. */
class EngineSampleTest {
    private static final Path SOUNDS = Path.of("src/main/resources/assets/create_trucksandstuff/sounds");
    // where a Vorbis file keeps its number of channels: 28 bytes page header, 7 bytes packet type, 4 bytes version
    private static final int CHANNELS = 39;

    @ParameterizedTest
    @ValueSource(strings = {"truck_engine_idle", "truck_engine_start", "truck_engine_stop"})
    void engineSoundIsMono(String sound) throws IOException {
        byte[] file = Files.readAllBytes(SOUNDS.resolve(sound + ".ogg"));

        assertEquals("OggS", new String(file, 0, 4, StandardCharsets.US_ASCII));
        assertEquals("vorbis", new String(file, 29, 6, StandardCharsets.US_ASCII));
        assertEquals(1, file[CHANNELS]);
    }
}
