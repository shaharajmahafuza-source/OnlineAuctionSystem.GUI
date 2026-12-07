import java.io.*;

public class FileManager {

    public static void save(String fileName, String data) {

        try (PrintWriter out =
                     new PrintWriter(new FileWriter(fileName, true))) {

            out.println(data);

        } catch (IOException e) {

            System.out.println("Error writing to file.");
        }
    }
}