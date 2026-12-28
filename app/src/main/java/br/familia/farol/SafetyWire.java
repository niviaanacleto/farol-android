package br.familia.farol;

import android.os.SystemClock;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;

/** Canal independente, temporário. Nenhum comando de controle de sensores. */
final class SafetyWire implements Runnable {
    final SafetyService owner;
    final String peer, key;
    final boolean vpn;
    final long end;
    volatile boolean running = true;
    volatile String status = "";
    volatile String request = "watch3|0|0";
    private volatile ServerSocket server;
    private volatile Socket socket;

    SafetyWire(SafetyService host, String ip, String code, boolean overlay, long until) {
        owner = host;
        peer = ip;
        key = code;
        vpn = overlay;
        end = until;
    }
    void close() {
        running = false;
        try { if (server != null) server.close(); } catch (Exception ignored) {}
        try { if (socket != null) socket.close(); } catch (Exception ignored) {}
    }
    private boolean live() { return running && SystemClock.elapsedRealtime() < end; }
    private void receive(Socket client, InetAddress local) throws Exception {
        if (!Route.accept(client.getInetAddress(), vpn) || !local.equals(client.getLocalAddress())) return;
        client.setSoTimeout(3000);
        String nonce = Link.fresh(20);
        DataOutputStream out = new DataOutputStream(client.getOutputStream());
        out.writeUTF(nonce);
        String msg = new DataInputStream(client.getInputStream()).readUTF();
        if (msg.length() > 512) return;
        String cmd = Link.crypt(msg, key, "Farol-1-request/" + nonce, false);
        if (!cmd.matches("watch3\\|[0-9]{1,8}\\|[0-9]{1,8}") || !live()
            || !local.equals(Route.local(owner, vpn)) || status.isEmpty()) return;
        String reply = Link.crypt(status, key, "Farol-1-reply/" + nonce + "/" + msg, true);
        if (live()) {
            out.writeUTF(reply);
            owner.post(cmd);
        }
    }
    private void listen() throws Exception {
        InetAddress local = Route.local(owner, vpn);
        if (local == null) return;
        server = new ServerSocket(41918, 3, local);
        server.setSoTimeout(2000);
        while (live() && local.equals(Route.local(owner, vpn))) {
            try {
                socket = server.accept();
                receive(socket, local);
            } catch (Exception ignored) {}
            try { if (socket != null) socket.close(); } catch (Exception ignored) {}
        }
    }
    @Override public void run() {
        while (live()) {
            if (peer.isEmpty()) {
                try { listen(); } catch (Exception ignored) {}
                try { if (server != null) server.close(); } catch (Exception ignored) {}
            } else {
                String packet = Link.exchange(owner, peer, key, request, 41918);
                if (live() && !packet.isEmpty()) owner.post(packet);
            }
            try { Thread.sleep(peer.isEmpty() ? 2000L : 6000L); } catch (InterruptedException stop) { return; }
        }
    }
}
