package voyage;

import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import voyage.ui.console.MenuConsole;

/**
 * Point d'entrée principal de l'application d'organisation des chambres.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);
        int code = new MenuConsole(scanner, System.out).demarrer(args);
        if (code != 0) {
            System.exit(code);
        }
    }
}