import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Cuts a seamless loop out of a steady engine recording. Reads and writes raw 16-bit little-endian mono samples:
 * java art/EngineLoop.java in.raw out.raw sampleRate shortestSeconds longestSeconds
 *
 * The loop gets the length at which the engine repeats itself best, then its end fades into what came before its start.
 *
 * truck_engine_idle.ogg: Freesound 435656 by YellowJacketStudios (CC0), 44 s to 52 s, loop of 4 to 7 seconds.
 */
public final class EngineLoop {
    private static final double FADE_SECONDS = 0.25;
    private static final double PEAK = 0.7;

    private EngineLoop() {
    }

    public static void main(String[] arguments) throws IOException {
        short[] recording = read(Path.of(arguments[0]));
        int sampleRate = Integer.parseInt(arguments[2]);
        int fade = (int) (FADE_SECONDS * sampleRate);
        int shortest = (int) (Double.parseDouble(arguments[3]) * sampleRate);
        int longest = Math.min((int) (Double.parseDouble(arguments[4]) * sampleRate), recording.length - fade);
        int length = shortest;
        double best = -1;

        for (int candidate = shortest; candidate <= longest; candidate++) {
            double likeness = likeness(recording, candidate, fade);

            if (likeness > best) {
                best = likeness;
                length = candidate;
            }
        }

        Files.write(Path.of(arguments[1]), loop(recording, length, fade));
        System.out.printf("loop of %.3f s, likeness at the seam %.2f%n", (double) length / sampleRate, best);
    }

    /** How much the recording after this many samples looks like its beginning: 1 is the same, 0 is unrelated. */
    private static double likeness(short[] recording, int offset, int fade) {
        double product = 0;
        double startPower = 0;
        double endPower = 0;

        for (int sample = 0; sample < fade; sample++) {
            double start = recording[sample];
            double end = recording[offset + sample];

            product += start * end;
            startPower += start * start;
            endPower += end * end;
        }

        return product / Math.sqrt(startPower * endPower + 1);
    }

    private static byte[] loop(short[] recording, int length, int fade) {
        double[] loop = new double[length];
        double loudest = 1;

        for (int sample = 0; sample < length; sample++) {
            loop[sample] = recording[sample + fade];

            int intoFade = sample - (length - fade);

            if (intoFade >= 0) {
                double part = (double) intoFade / fade;

                loop[sample] = loop[sample] * (1 - part) + recording[intoFade] * part;
            }

            loudest = Math.max(loudest, Math.abs(loop[sample]));
        }

        ByteBuffer bytes = ByteBuffer.allocate(length * Short.BYTES).order(ByteOrder.LITTLE_ENDIAN);

        for (double sample : loop) {
            bytes.putShort((short) (sample / loudest * PEAK * Short.MAX_VALUE));
        }

        return bytes.array();
    }

    private static short[] read(Path path) throws IOException {
        ShortBuffer samples = ByteBuffer.wrap(Files.readAllBytes(path)).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
        short[] recording = new short[samples.remaining()];

        samples.get(recording);

        return recording;
    }
}
