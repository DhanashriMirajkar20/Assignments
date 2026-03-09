import java.io.File;
import java.util.*;
import java.util.concurrent.*;

public class Main {

    public static void main(String[] args) throws Exception {

        String directoryPath = "files";
        File folder = new File(directoryPath);

        File[] files = folder.listFiles((dir, name) -> name.endsWith(".txt"));

        if (files == null || files.length == 0) {
            System.out.println("No files found.");
            return;
        }

        // RUN WITH 1 THREAD
        runProcessing(files, 1);

        System.out.println("\n--------------------------------\n");

        // RUN WITH 4 THREADS
        runProcessing(files, 4);
    }

    public static void runProcessing(File[] files, int threadCount) throws Exception {

        long start = System.currentTimeMillis();

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        List<Future<OutputFormat>> futures = new ArrayList<>();

        System.out.println("Processing using " + threadCount + " thread(s)...\n");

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

        System.out.println("Summary");
        System.out.println("-----------------------");
        System.out.println("Total Files: " + files.length);
        System.out.println("Total Lines: " + totalLines);
        System.out.println("Total Words: " + totalWords);
        System.out.println("Execution Time: " + (end - start) + " ms");
    }
}