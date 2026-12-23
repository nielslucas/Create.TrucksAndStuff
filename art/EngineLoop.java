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
 * Looks for the place and length where the engine repeats itself best. The end of the loop then fades into what came
 * before its start. Two sounds that differ get weaker while they are mixed, so the fade makes up for that.
 *
 * truck_engine_idle.ogg: Freesound 435656 by YellowJacketStudios (CC0), 43 s to 52.8 s, loop of 6 to 9.4 seconds.
 */
public final class EngineLoop {
    private static final double FADE_SECONDS = 0.25;
    private static final double PEAK = 0.7;
    // the search first runs on one averaged sample per this many, then looks closer around the best place
    private static final int COARSE = 20;
    private static final int COARSE_START_STEP = 10;

    private EngineLoop() {
    }

    public static void main(String[] arguments) throws IOException {
        double[] recording = read(Path.of(arguments[0]));
        int sampleRate = Integer.parseInt(arguments[2]);
        int fade = (int) (FADE_SECONDS * sampleRate);
        int shortest = (int) (Double.parseDouble(arguments[3]) * sampleRate);
        int longest = (int) (Double.parseDouble(arguments[4]) * sampleRate);
        double[] coarse = averaged(recording);
        Cut rough = best(coarse, 0, coarse.length, COARSE_START_STEP, shortest / COARSE, longest / COARSE, fade / COARSE);
        int start = rough.start * COARSE;
        int length = rough.length * COARSE;
        Cut cut = best(recording, start, start + 1, 1, length - COARSE, length + COARSE, fade);

        Files.write(Path.of(arguments[1]), loop(recording, cut, fade));
        System.out.printf("starts at %.3f s, %.3f s long, likeness at the seam %.2f (rumble only: %.2f)%n",
            (double) cut.start / sampleRate, (double) cut.length / sampleRate, cut.likeness, rough.likeness);
    }

    private static Cut best(double[] recording, int firstStart, int endStart, int startStep, int shortest, int longest,
        int fade) {
        Cut best = new Cut(0, shortest, -1);

        for (int start = firstStart; start < endStart; start += startStep) {
            for (int length = shortest; length <= longest && start + length + fade <= recording.length; length++) {
                double likeness = likeness(recording, start, start + length, fade);

                if (likeness > best.likeness) {
                    best = new Cut(start, length, likeness);
                }
            }
        }

        return best;
    }

    /** How much two stretches of the recording look like each other: 1 is the same, 0 is unrelated. */
    private static double likeness(double[] recording, int first, int second, int fade) {
        double product = 0;
        double firstPower = 0;
        double secondPower = 0;

        for (int sample = 0; sample < fade; sample++) {
            double one = recording[first + sample];
            double other = recording[second + sample];

            product += one * other;
            firstPower += one * one;
            secondPower += other * other;
        }

        return product / Math.sqrt(firstPower * secondPower + 1);
    }

    private static byte[] loop(double[] recording, Cut cut, int fade) {
        double[] loop = new double[cut.length];
        double loudest = 1;

        for (int sample = 0; sample < cut.length; sample++) {
            loop[sample] = recording[cut.start + fade + sample];

            int intoFade = sample - (cut.length - fade);

            if (intoFade >= 0) {
                double part = (double) intoFade / fade;
                double rest = 1 - part;
                double strength = Math.sqrt(part * part + rest * rest + 2 * part * rest * Math.max(cut.likeness, 0));

                loop[sample] = (loop[sample] * rest + recording[cut.start + intoFade] * part) / strength;
            }

            loudest = Math.max(loudest, Math.abs(loop[sample]));
        }

        ByteBuffer bytes = ByteBuffer.allocate(cut.length * Short.BYTES).order(ByteOrder.LITTLE_ENDIAN);

        for (double sample : loop) {
            bytes.putShort((short) (sample / loudest * PEAK * Short.MAX_VALUE));
        }

        return bytes.array();
    }

    private static double[] averaged(double[] recording) {
        double[] averaged = new double[recording.length / COARSE];

        for (int sample = 0; sample < averaged.length * COARSE; sample++) {
            averaged[sample / COARSE] += recording[sample] / COARSE;
        }

        return averaged;
    }

    private static double[] read(Path path) throws IOException {
        ShortBuffer samples = ByteBuffer.wrap(Files.readAllBytes(path)).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
        double[] recording = new double[samples.remaining()];

        for (int sample = 0; sample < recording.length; sample++) {
            recording[sample] = samples.get(sample);
        }

        return recording;
    }

    private record Cut(int start, int length, double likeness) {
    }
}
