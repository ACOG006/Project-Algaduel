package algoduel.bench;

import algoduel.bots.Level;
import algoduel.history.GameRecord;
import algoduel.tournament.CheckersArena;
import algoduel.tournament.TournamentRunner;

import java.util.List;
import java.util.Locale;

/**
 * Time benchmark for the report: the same checkers tournament on 1 thread and on all cores.
 * Run:  java -cp target/classes algoduel.bench.Benchmark [gamesPerPair]
 * With JDK Flight Recorder:
 *   java -XX:StartFlightRecording=filename=algoduel.jfr,settings=profile -cp target/classes algoduel.bench.Benchmark
 */
public final class Benchmark {

    private static final double TIME_FACTOR = 0.05; // bots think 5% of their normal time

    private Benchmark() {
    }

    public static void main(String[] args) throws Exception {
        int gamesPerPair = args.length > 0 ? Integer.parseInt(args[0]) : 3;
        int cores = Runtime.getRuntime().availableProcessors();
        List<Level> levels = List.of(Level.NEWBIE, Level.PRO, Level.MASTER);

        System.out.println("Checkers, levels: " + levels + ", games per pair: " + gamesPerPair + ", cores: " + cores);

        // warm-up so the JIT compiler has already optimised the hot code
        new TournamentRunner(new CheckersArena(), cores, 1, 1, TIME_FACTOR).run(levels);

        System.out.printf(Locale.ROOT, "%-8s %10s %10s %12s%n", "threads", "time ms", "games/s", "heap used MB");
        long singleThreadMillis = 0;
        for (int threads : new int[] {1, cores}) {
            System.gc();
            long start = System.nanoTime();
            List<GameRecord> records = new TournamentRunner(new CheckersArena(), threads, gamesPerPair, 42, TIME_FACTOR).run(levels);
            long millis = (System.nanoTime() - start) / 1_000_000;
            Runtime runtime = Runtime.getRuntime();
            long usedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
            double gamesPerSecond = records.size() * 1000.0 / Math.max(1, millis);
            System.out.printf(Locale.ROOT, "%-8d %10d %10.1f %12d%n", threads, millis, gamesPerSecond, usedMb);
            if (threads == 1) {
                singleThreadMillis = millis;
            } else {
                System.out.printf(Locale.ROOT, "Speed-up with %d threads: %.2fx%n",
                        threads, (double) singleThreadMillis / Math.max(1, millis));
            }
        }
    }
}
