package vfe;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Shell shell = new Shell();
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print(shell.getCurrentPath() + "> ");
            if (!scanner.hasNextLine()) break;
            String line = scanner.nextLine().trim();
            if (line.equals("exit")) break;
            if (line.isEmpty()) continue;
            String output = shell.execute(line);
            if (output != null && !output.isEmpty()) {
                System.out.println(output);
            }
        }
        scanner.close();    
    }
}