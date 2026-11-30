import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

public class Locking {

    private static final int THREADS = 4;
    private static final int N = 100_000;

    public static void main(String[] args) throws InterruptedException {
        step1Lock();
        step2Monitor();
        step3Mutex();
        step4Semaphore();
        step5Deadlock();
    }

    // 1 
    // critical lock protects counter
    private static void step1Lock() throws InterruptedException {
        Object lock = new Object();
        long[] counter = {0};

        Thread[] threads = new Thread[THREADS];
        for (int i = 0; i < THREADS; i++) {
            threads[i] = new Thread(() -> {
                for (int k = 0; k < N; k++) {
                    synchronized (lock) {
                        counter[0]++;
                    }
                }
            });
        }
        run(threads);
        System.out.println("1: lock: " + counter[0] + " of " + (long) THREADS * N);
    }

    private static class Counter {
        private long value;


        // synchronized capturing this (Counter)

        synchronized void inc() {
            value++;
        }

        // recursive self monitor usage 
        synchronized int depth(int n) {
            return n == 0 ? 0 : 1 + depth(n - 1);
        }

        long get() {
            return value;
        }
    }

    // 2
    // monitor
    private static void step2Monitor() throws InterruptedException {
        Counter counter = new Counter();
        Thread[] threads = new Thread[THREADS];
        for (int i = 0; i < THREADS; i++) {
            threads[i] = new Thread(() -> {
                for (int k = 0; k < N; k++) {
                    counter.inc();
                }
            });
        }
        run(threads);
        System.out.println("monittor: " + counter.get() + " of " + (long) THREADS * N + ", depth: " + counter.depth(3));
    }

    // 3 
    // mutex
    private static void step3Mutex() throws InterruptedException {
        ReentrantLock mutex = new ReentrantLock();
        long[] counter = {0};

        Thread[] threads = new Thread[THREADS];
        for (int i = 0; i < THREADS; i++) {
            threads[i] = new Thread(() -> {
                for (int k = 0; k < N; k++) {
                    mutex.lock();
                    try {
                        counter[0]++;
                    } finally {
                        mutex.unlock();
                    }
                }
            });
        }
        run(threads);
        System.out.println("mutex: " + counter[0] + " of " + (long) THREADS * N);
    }

    // 4
    // semaphore
    private static void step4Semaphore() throws InterruptedException {
        Semaphore semaphore = new Semaphore(2);
        AtomicInteger active = new AtomicInteger();

        Thread[] threads = new Thread[6];
        for (int i = 0; i < threads.length; i++) {
            int id = i + 1;
            threads[i] = new Thread(() -> {
                try {
                    semaphore.acquire();
                    try {
                        System.out.println("thread " + id + " is active, total active: " + active.incrementAndGet());
                        Thread.sleep(200);
                    } finally {
                        active.decrementAndGet();
                        semaphore.release();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        run(threads);
        System.out.println("semaphore: 2 allowed, odd waits");
    }

    // 5
    // deadlock
    private static void step5Deadlock() throws InterruptedException {
        Object a = new Object();
        Object b = new Object();

        Thread first = new Thread(() -> {
            synchronized (a) {
                sleep();
                synchronized (b) {
                    System.out.println("thread 1 end");
                }
            }
        });
        Thread second = new Thread(() -> {
            synchronized (b) {
                sleep();
                synchronized (a) {
                    System.out.println("thread 2 end");
                }
            }
        });
        // set daemon, otherwise it cant be stopped by jvm
        first.setDaemon(true);
        second.setDaemon(true);

        first.start();
        second.start();

        first.join(1000);
        second.join(1000);
        System.out.println("deadlock: both stuck = " + (first.isAlive() && second.isAlive()));
    }

    private static void run(Thread[] threads) throws InterruptedException {
        for (Thread thread : threads) {
            thread.start();
        }
        for (Thread thread : threads) {
            thread.join();
        }
    }

    private static void sleep() {
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
