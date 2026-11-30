public final class ArraySum {

    private static final int SIZE = 100;
    private static final int THREADS = 4;
    private static final int CHUNK = SIZE / THREADS;

    private ArraySum() {
    }

    public static void main(String[] args) throws InterruptedException {
        int[] data = new int[SIZE];
        for (int i = 0; i < SIZE; i++) {
            data[i] = i + 1; // 1..100
        }

        long[] partial = new long[THREADS];
        Thread[] workers = new Thread[THREADS];

        for (int t = 0; t < THREADS; t++) {
            final int index = t;
            final int from = index * CHUNK;
            final int to = from + CHUNK;

            workers[t] = Thread.ofPlatform()
                    .name("s-" + (index + 1))
                    .start(() -> {
                        long sum = 0L;
                        for (int i = from; i < to; i++) {
                            sum += data[i];
                        }
                        partial[index] = sum;
                        System.out.printf("thread %d: ind %d..%d, sum = %d%n",
                                index + 1, from, to - 1, sum);
                    });
        }

        for (Thread worker : workers) {
            worker.join();
        }

        long total = 0L;
        for (long part : partial) {
            total += part;
        }

        System.out.println("total: " + total);
    }
}
