import java.io.*;
import java.util.concurrent.Callable;

public class FileProcessor implements Callable<OutputFormat> {

    private File file;

    public FileProcessor(File file) {
        this.file = file;
    }

    @Override
    public OutputFormat call() throws Exception {

        int lines = 0;
        int words = 0;

        if (file.length() == 0) {
            return new OutputFormat(file.getName(), 0, 0);
        }

        BufferedReader reader = new BufferedReader(new FileReader(file));

        String line;

        while ((line = reader.readLine()) != null) {

            lines++;

            if (!line.trim().isEmpty()) {
                words += line.trim().split("\\s+").length;
            }
        }

        reader.close();

        return new OutputFormat(file.getName(), lines, words);
    }
}