package org.example.network;

import org.example.model.GameResult;
import org.example.storage.ResultStore;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class Client {
    private final String host;
    private final int port;

    public Client(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public void saveResult(GameResult result) throws IOException {
        try (Socket socket = connect();
             BufferedReader input = reader(socket);
             PrintWriter output = writer(socket)) {
            output.println("SAVE\t" + ResultStore.encode(result));
            String response = input.readLine();
            if (!"OK".equals(response)) {
                throw serverError(response);
            }
        }
    }

    public List<GameResult> getHistory() throws IOException {
        try (Socket socket = connect();
             BufferedReader input = reader(socket);
             PrintWriter output = writer(socket)) {
            output.println("HISTORY");
            String response = input.readLine();
            if (!"HISTORY".equals(response)) {
                throw serverError(response);
            }

            List<GameResult> results = new ArrayList<>();
            String line;
            while ((line = input.readLine()) != null) {
                results.add(ResultStore.decode(line));
            }
            return List.copyOf(results);
        }
    }

    private Socket connect() throws IOException {
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(host, port), 3000);
            socket.setSoTimeout(5000);
            return socket;
        } catch (IOException exception) {
            socket.close();
            throw new IOException("Kunde inte ansluta till servern på " + host + ":" + port, exception);
        }
    }

    private BufferedReader reader(Socket socket) throws IOException {
        return new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
    }

    private PrintWriter writer(Socket socket) throws IOException {
        return new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
    }

    private IOException serverError(String response) {
        if (response == null) {
            return new IOException("Servern stängde anslutningen utan att svara.");
        }
        if (response.startsWith("ERROR\t")) {
            return new IOException(response.substring("ERROR\t".length()));
        }
        return new IOException("Ogiltigt svar från servern: " + response);
    }
}
