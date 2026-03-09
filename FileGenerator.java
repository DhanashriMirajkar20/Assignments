import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

public class FileGenerator {

    public static void main(String[] args) throws IOException {

        File folder = new File("files");

        if (!folder.exists()) {
            folder.mkdir();
        }

        generateFiles("files", 100);

        System.out.println("Files generated successfully.");
    }

   

    public static void generateFiles(String directoryPath, int count) {
        File directory = new File(directoryPath);
        if (!directory.exists()) {
            directory.mkdirs();  // Create the directory if it doesn't exist
        }
        for (int i = 1; i <= count; i++) {
            String fileName = directoryPath + File.separator + "file" + i + ".txt";
            try {
                File file = new File(fileName);
                if (file.createNewFile()) {
                    // Write sample content to the file
                    try (FileWriter writer = new FileWriter(file)) {
                        writer.write("This is file " + i + ".\n");
                        writer.write("Line 2: Sample content.\n");
                        writer.write("Line 3: More sample text.\n");
                    }
                    System.out.println("File created and content written: " + fileName);
                } else {
                    System.out.println("File already exists: " + fileName);
                }
            } catch (IOException e) {
                System.out.println("An error occurred while creating or writing to " + fileName);
                e.printStackTrace();
            }
        }
    }
}