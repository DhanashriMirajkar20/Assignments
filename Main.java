import java.io.File;
import java.util.*;
import java.util.concurrent.*;

public class Main {

    public static void main(String[] args) throws Exception {

        String directoryPath = "files";

        // Generate files automatically
        FileGenerator.generateFiles(directoryPath, 5);

        File folder = new File(directoryPath);

        File[] files = folder.listFiles((dir, name) -> name.endsWith(".txt"));

        if (files == null || files.length == 0) {
            System.out.println("No files found.");
            return;
        }

        System.out.println("===== SINGLE THREAD EXECUTION =====");
        runSingleThread(files);

        System.out.println("\n===================================\n");

        System.out.println("===== PARALLEL EXECUTION (4 THREADS) =====");
        runParallel(files, 4);
    }

    // SINGLE THREAD LOGIC
    public static void runSingleThread(File[] files) throws Exception {

        long start = System.currentTimeMillis();

        int totalLines = 0;
        int totalWords = 0;

        for (File file : files) {

            FileProcessor processor = new FileProcessor(file);
            OutputFormat result = processor.call();

            System.out.println("File: " + result.FileName);
            System.out.println("Lines: " + result.LineCount);
            System.out.println("Words: " + result.WordCount);
            System.out.println();

            totalLines += result.LineCount;
            totalWords += result.WordCount;
        }

        long end = System.currentTimeMillis();

        printSummary(files.length, totalLines, totalWords, end - start);
    }

    // PARALLEL PROCESSING
    public static void runParallel(File[] files, int threadCount) throws Exception {

        long start = System.currentTimeMillis();

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        List<Future<OutputFormat>> futures = new ArrayList<>();

        for (File file : files) {
            futures.add(executor.submit(new FileProcessor(file)));
        }

        int totalLines = 0;
        int totalWords = 0;

        for (Future<OutputFormat> future : futures) {

            OutputFormat result = future.get();

            System.out.println("File: " + result.FileName);
            System.out.println("Lines: " + result.LineCount);
            System.out.println("Words: " + result.WordCount);
            System.out.println();

            totalLines += result.LineCount;
            totalWords += result.WordCount;
        }

        executor.shutdown();

        long end = System.currentTimeMillis();

        printSummary(files.length, totalLines, totalWords, end - start);
    }

    public static void printSummary(int totalFiles, int lines, int words, long time) {

        System.out.println("Summary");
        System.out.println("-----------------------");
        System.out.println("Total Files: " + totalFiles);
        System.out.println("Total Lines: " + lines);
        System.out.println("Total Words: " + words);
        System.out.println("Execution Time: " + time + " ms");
    }
}