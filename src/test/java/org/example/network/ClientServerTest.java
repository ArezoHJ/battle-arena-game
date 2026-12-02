package org.example.network;

import org.example.model.GameResult;
import org.example.storage.ResultStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClientServerTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void clientCanSaveAndReadMultipleResultsThroughServer() throws IOException {
        ResultStore store = new ResultStore(temporaryDirectory.resolve("history/matches.txt"));
        try (Server server = new Server(0, store)) {
            server.start();
            Client client = new Client("localhost", server.getPort());
            GameResult first = new GameResult("Åsa\tTest", "Mage", "Ranger", "Åsa\tTest", 4);
            GameResult second = new GameResult("Alex", "Warrior", "Mage", "Dator", 7);

            client.saveResult(first);
            client.saveResult(second);

            assertEquals(List.of(first, second), client.getHistory());
        }
    }
}
