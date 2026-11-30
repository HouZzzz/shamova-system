import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class VowelCounter {

    private static final int THREADS = 4;
    private static final int BUFFER = 8192;

    // 256 нулей
    private static final int[] VOWEL = new int[256];

    static {
        for (char c : "aeiouAEIOU".toCharArray()) {
            // ascii индексы английских гласных = 1
            VOWEL[c] = 1;
        }
    }

    public static void main(String[] args) throws Exception {
        Path file = Path.of("large_text.txt");

        if (!Files.exists(file)) {
            Files.writeString(file, "The quick brown fox jumps over the lazy dog.\n".repeat(100_000));
        }

        long size = Files.size(file);
        long chunk = (size + THREADS - 1) / THREADS;
        long[] parts = new long[THREADS];
        Thread[] threads = new Thread[THREADS];

        for (int i = 0; i < THREADS; i++) {
            int id = i;
            long from = id * chunk;
            long length = Math.min(chunk, size - from);

            threads[i] = new Thread(() -> {
                try {
                    parts[id] = countVowels(file, from, length);
                } catch (IOException e) {
                    System.err.println("thread " + id + ": error " + e.getMessage());
                }
            });
            threads[i].start();
        }

        for (Thread thread : threads) {
            thread.join();
        }

        long total = 0;
        for (long part : parts) {
            total += part;
        }

        System.out.println("file " + file + ": " + size + " bytes, parts: " + THREADS);
        System.out.println("total: " + total);
    }

    private static long countVowels(Path file, long from, long length) throws IOException {
        long count = 0;
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ)) {
            channel.position(from);
            ByteBuffer buffer = ByteBuffer.allocate(BUFFER);
            int read = 1;

            while (length > 0 && read > 0) {
                buffer.clear();
                buffer.limit((int) Math.min(BUFFER, length));
                read = channel.read(buffer);
                int got = Math.max(read, 0); // read может быть -1 если это конец файла

                for (int i = 0; i < got; i++) {
                    // 0xFF = 11111111
                    // маска конвертирует в 8 битное
                    count += VOWEL[buffer.get(i) & 0xFF];
                }
                length -= got;
            }
        }
        return count;
    }
}
