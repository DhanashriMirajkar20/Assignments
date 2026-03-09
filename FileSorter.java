import java.io.File;
import java.util.Arrays;
import java.util.Comparator;

public class FileSorter {

    public static File[] sortByName(File[] files) {

        Arrays.sort(files, Comparator.comparing(File::getName));

        return files;
    }

    public static File[] sortByModifiedTime(File[] files) {

        Arrays.sort(files, Comparator.comparingLong(File::lastModified));

        return files;
    }
}