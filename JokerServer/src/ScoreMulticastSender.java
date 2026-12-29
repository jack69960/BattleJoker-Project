import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;

public class ScoreMulticastSender {

    private final DatagramSocket socket;
    private final InetAddress group;
    private final int port = 15557;

    private final Thread senderThread;

    public ScoreMulticastSender() throws IOException {
        group = InetAddress.getByName("239.255.10.10");
        socket = new DatagramSocket();

        senderThread = new Thread(() -> {
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    sendTop10();
                    Thread.sleep(3000);
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            } finally {
                socket.close();
            }
        }, "score-multicast-sender");
        senderThread.setDaemon(true);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            senderThread.interrupt();
            socket.close();
        }));
        senderThread.start();

        System.out.println("Multicast scoreboard started: every 3 seconds.");
    }

    private void sendTop10() {
        try {
            ArrayList<HashMap<String, String>> scores;


            synchronized (JokerServer.lockObject) {
                scores = Database.getScores();
            }

            String message = "Historical Top 10\n";
            message += "Rank | Name | Score | Level | Time\n";

            if (scores.isEmpty()) {
                message += "No historical scores yet.\n";
            } else {
                int rank = 1;

                for (HashMap<String, String> row : scores) {
                    String name = row.get("name");

                    if (name == null || name.trim().isEmpty()) {
                        name = "Unknown";
                    }

                    message += rank + " | "
                            + name + " | "
                            + row.get("score") + " | "
                            + row.get("level") + " | "
                            + row.get("time") + "\n";

                    rank++;
                }
            }

            byte[] data =
                    message.getBytes(StandardCharsets.UTF_8);


            if (data.length > 4096) {
                System.out.println(
                        "Top 10 message exceeds receiver buffer."
                );
                return;
            }

            DatagramPacket packet = new DatagramPacket(
                    data,
                    data.length,
                    group,
                    port
            );

            socket.send(packet);

        } catch (Exception ex) {
            System.out.println(
                    "Cannot multicast Top 10: " + ex.getMessage()
            );
        }
    }
}