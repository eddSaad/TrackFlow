package com.TrackFlow.notification.senders;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** A mail server for one connection, that gives the chosen answer to one command. An empty answer closes the connection. */
class ScriptedMailServer implements AutoCloseable {

    private final ServerSocket server = new ServerSocket(0);
    private final String command;
    private final String answer;

    ScriptedMailServer(String command, String answer) throws IOException {
        this.command = command;
        this.answer = answer;
        Thread.ofVirtual().start(this::serve);
    }

    int port() {
        return server.getLocalPort();
    }

    private void serve() {
        try (Socket socket = server.accept();
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8)) {
            out.print("220 ready\r\n");
            out.flush();
            String line;
            while ((line = in.readLine()) != null) {
                boolean chosen = line.startsWith(command);
                if (chosen && answer.isEmpty()) {
                    return;
                }
                out.print((chosen ? answer : "250 ok") + "\r\n");
                out.flush();
            }
        } catch (IOException e) {
            // The client closed the connection
        }
    }

    @Override
    public void close() throws IOException {
        server.close();
    }
}
