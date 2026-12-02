package org.example;

import org.example.game.ComputerPlayer;
import org.example.game.Game;
import org.example.model.Character;
import org.example.model.GameResult;
import org.example.model.Mage;
import org.example.model.Ranger;
import org.example.model.Warrior;
import org.example.network.Client;
import org.example.network.Server;
import org.example.storage.ResultStore;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Scanner;

public class Main {
    private static final int DEFAULT_PORT = 5050;

    public static void main(String[] args) {

        int port = Integer.getInteger("battle.arena.port", DEFAULT_PORT);
        Path historyPath = Path.of(System.getProperty("battle.arena.history", "data/match-history.txt"));

        try (Server server = new Server(port, new ResultStore(historyPath));
             Scanner scanner = new Scanner(System.in)) {
            server.start();
            System.out.println("Battle Arena-servern kör på port " + server.getPort() + ".");
            runMenu(scanner, server.getPort());
        } catch (IOException exception) {
            System.err.println("Kunde inte starta servern eller hantera historiken: " + exception.getMessage());
        }
    }

    private static void runMenu(Scanner scanner, int port) {
        boolean running = true;
        while (running) {
            System.out.println("\n=== Battle Arena ===");
            System.out.println("1. Spela");
            System.out.println("2. Visa matchhistorik");
            System.out.println("0. Avsluta");
            System.out.print("Val: ");

            String choice = readLine(scanner);
            if (choice == null) {
                running = false;
                continue;
            }
            switch (choice) {
                case "1" -> playMatch(scanner, port);
                case "2" -> showHistory(port);
                case "0" -> running = false;
                default -> System.out.println("Ogiltigt val. Välj 1, 2 eller 0.");
            }
        }
        System.out.println("Tack för att du spelade!");
    }

    private static void playMatch(Scanner scanner, int port) {
        System.out.print("Vad heter du? ");
        String playerName = readNonBlankLine(scanner, "Namnet får inte vara tomt. Försök igen: ");
        if (playerName == null) {
            return;
        }

        Character playerCharacter = chooseCharacter(scanner);
        if (playerCharacter == null) {
            return;
        }

        Character computerCharacter = new ComputerPlayer().chooseCharacter();
        Game game = new Game(playerName, playerCharacter, computerCharacter, new ComputerPlayer());
        GameResult result;
        try {
            result = game.play(scanner, System.out);
        } catch (IllegalStateException exception) {
            System.err.println("Ett fel inträffade under spelet: " + exception.getMessage());
            return;
        }
        System.out.println("Vinnare: " + result.winner() + "!");

        try {
            new Client("localhost", port).saveResult(result);
            System.out.println("Matchresultatet har sparats i historiken.");
        } catch (IOException exception) {
            System.err.println("Matchen är klar, men resultatet kunde inte skickas till servern: " + exception.getMessage());
        }
    }

    private static Character chooseCharacter(Scanner scanner) {
        while (true) {
            System.out.println("\nVälj en karaktär:");
            System.out.println("1. Warrior (120 HP, Defend)");
            System.out.println("2. Mage (90 HP, Heal 15)");
            System.out.println("3. Ranger (105 HP, Precise Shot)");
            System.out.print("Val: ");

            String choice = readLine(scanner);
            if (choice == null) {
                return null;
            }
            switch (choice) {
                case "1" -> {
                    return new Warrior();
                }
                case "2" -> {
                    return new Mage();
                }
                case "3" -> {
                    return new Ranger();
                }
                default -> System.out.println("Ogiltigt val. Välj 1, 2 eller 3.");
            }
        }
    }

    private static void showHistory(int port) {
        try {
            var results = new Client("localhost", port).getHistory();
            if (results.isEmpty()) {
                System.out.println("Det finns inga sparade matcher ännu.");
                return;
            }

            System.out.println("\n=== Matchhistorik ===");
            for (int index = 0; index < results.size(); index++) {
                GameResult result = results.get(index);
                System.out.printf("%d. %s (%s) mot Dator (%s) - vinnare: %s, rundor: %d%n", index + 1, result.playerName(), result.playerCharacter(),
                        result.computerCharacter(), result.winner(), result.rounds());
            }
        } catch (IOException exception) {
            System.err.println("Kunde inte hämta matchhistoriken från servern: " + exception.getMessage());
        }
    }

    private static String readNonBlankLine(Scanner scanner, String errorMessage) {
        while (true) {
            String input = readLine(scanner);
            if (input == null) {
                return null;
            }
            input = input.trim();
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println(errorMessage);
            System.out.print("Försök igen: ");
        }
    }

    private static String readLine(Scanner scanner) {
        if (scanner.hasNextLine()) {
            return scanner.nextLine().trim();
        }
        return null;
    }
}