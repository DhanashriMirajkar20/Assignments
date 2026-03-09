import java.io.*;
import java.util.concurrent.Callable;

class FileProcessor implements Callable<OutputFormat> {

    private File file;

    public FileProcessor(File file) {
        this.file = file;
    }

    @Override
    public OutputFormat call() throws Exception {

        int lineCount = 0;
        int wordCount = 0;

        BufferedReader reader = new BufferedReader(new FileReader(file));
        String line;

        while ((line = reader.readLine()) != null) {
            lineCount++;

            if (!line.trim().isEmpty()) {
                wordCount += line.trim().split("\\s+").length;
            }
        }

        reader.close();

        return new OutputFormat(file.getName(), lineCount, wordCount);
    }
}