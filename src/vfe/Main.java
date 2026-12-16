package vfe;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

public class Main {
    public static void main(String[] args) throws IOException {
        Shell shell = new Shell();

        try (BufferedReader reader =
                     new BufferedReader(new InputStreamReader(System.in))) {
            while (true) {
                System.out.print(shell.getCurrentPath() + "> ");

                String input = reader.readLine();
                if (input == null) {
                    break;
                }

                String line = input.trim();
                if ("exit".equals(line)) {
                    break;
                }
                if (line.isEmpty()) {
                    continue;
                }

                String output = shell.execute(line);
                if (output != null && !output.isEmpty()) {
                    System.out.println(output);
                }
            }
        }
    }
}