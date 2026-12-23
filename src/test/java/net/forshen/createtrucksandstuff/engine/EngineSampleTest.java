package net.forshen.createtrucksandstuff.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Minecraft only gives a mono sound a place in the world; a stereo one is equally loud everywhere. */
class EngineSampleTest {
    private static final Path ENGINE_LOOP =
        Path.of("src/main/resources/assets/create_trucksandstuff/sounds/truck_engine_idle.ogg");
    // where a Vorbis file keeps its number of channels: 28 bytes page header, 7 bytes packet type, 4 bytes version
    private static final int CHANNELS = 39;

    @Test
    void engineLoopIsMono() throws IOException {
        byte[] file = Files.readAllBytes(ENGINE_LOOP);

        assertEquals("OggS", new String(file, 0, 4, StandardCharsets.US_ASCII));
        assertEquals("vorbis", new String(file, 29, 6, StandardCharsets.US_ASCII));
        assertEquals(1, file[CHANNELS]);
    }
}
