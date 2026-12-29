package br.familia.farol;

import android.content.SharedPreferences;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.InetAddress;
import android.content.Context;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.ServerSocket;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import static java.nio.charset.StandardCharsets.UTF_8;

/** Wi-Fi local ou comunicação autenticada por HTTPS. Não há troca automática de modo. */
final class Link implements Runnable {

    private static final java.util.concurrent.locks.ReentrantLock EDIT = new java.util.concurrent.locks.ReentrantLock();
    private final SharedPreferences p;
    private volatile boolean running = true;
    private final Context host;
    Link(Context context, SharedPreferences pref) { host=context; p = pref; }
    void stop() { running = false; }
    static String fresh(int bytes) {
        byte[] b = new byte[bytes];
        new SecureRandom().nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }
    static String crypt(String data, String key, String context, boolean seal) throws Exception {
        Base64.Decoder d = Base64.getUrlDecoder();
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        if (!seal && data.length() < 39) throw new Exception();
        String iv = seal ? fresh(12) : data.substring(0,16);
        c.init(seal ? Cipher.ENCRYPT_MODE : Cipher.DECRYPT_MODE,
            new SecretKeySpec(d.decode(key),"AES"), new GCMParameterSpec(128,d.decode(iv)));
        c.updateAAD(context.getBytes(UTF_8));
        if (!seal) return new String(c.doFinal(d.decode(data.substring(16))), UTF_8);
        return iv + Base64.getUrlEncoder().withoutPadding().encodeToString(c.doFinal(data.getBytes(UTF_8)));
    }
    static String rules(SharedPreferences pref) {
        return pref.getString("m", Policy.DEFAULTS) + "\n" + pref.getString("hours","-") +
            "\n" + pref.getInt("age",Policy.DEFAULT_AGE) + "\n" + pref.getString("w", "");
    }
    static boolean save(SharedPreferences pref, String text) {
        EDIT.lock();
        try {
            String[] a = text.split("\n", 4);
            if (a.length != 4 || !Policy.valid(a[0]) || !Policy.validTime(a[1]) 
                    || !a[2].matches("[1-9]|1[0-8]") || a[3].length() > 3000)
                return false;
            return pref.edit().putString("rev",fresh(12)).putString("m",a[0]).putString("hours",a[1]).putInt("age",Integer.parseInt(a[2])).putString("w",a[3]).commit();
        } finally { EDIT.unlock(); }
    }
    static boolean reset(SharedPreferences p,boolean start,boolean online) {
        EDIT.lock();
        try {
            return p.edit().putBoolean("online",start && online).putBoolean("vpn",false)
                .putString("rx",start ? fresh(16) : "").commit();
        } finally { EDIT.unlock(); }
    }
    private final Relay relay = new Relay();
    private boolean online() { return p.getBoolean("online",false); }
    private boolean on() { return running && !p.getBoolean("vpn",false) && p.getBoolean("consent",false) && !p.getString("rx","").isEmpty(); }
    private void handle(Socket s) throws Exception {
        if (online()) return;
        if (!on() || !Route.accept(s.getInetAddress(),false) || !s.getLocalAddress().equals(endpoint())) return;
        s.setSoTimeout(5000);
        String key=p.getString("rx",""), nonce=fresh(20);
        DataOutputStream out=new DataOutputStream(s.getOutputStream());
        out.writeUTF(nonce);
        String msg=new DataInputStream(s.getInputStream()).readUTF();
        if (msg.length()>18000) return;
        String req=crypt(msg,key,"Farol-1-request/"+nonce,false);
        if (!on() || !key.equals(p.getString("rx","")) || !s.getLocalAddress().equals(endpoint())) return;
        String result = respond(p,key,req,false);
        if (!result.isEmpty() && on() && !online()) out.writeUTF(crypt(result,key,"Farol-1-reply/"+nonce+"/"+msg,true));
    }
    static String respond(SharedPreferences p,String key,String req,boolean network) {
        EDIT.lock();
        try {
            if (!p.getBoolean("consent",false) || p.getBoolean("vpn",false) || key.isEmpty() ||
                network!=p.getBoolean("online",false) || !key.equals(p.getString("rx",""))) return "";
            String result="";
            if (req.startsWith("change\n")) {
                int cut=req.indexOf('\n',7);
                if (cut>7) {
                    String version=req.substring(7,cut);
                    if (!version.equals(p.getString("rev","initial"))) result="stale";
                    else if (save(p, req.substring(cut+1))) result="ok\n"+p.getString("rev","initial");
                }
            }
            if ("snapshot".equals(req)) result=p.getString("rev","initial")+"\n"+rules(p);
            return result;
        } finally { EDIT.unlock(); }
    }
    private void deliver() throws Exception {
        String key = p.getString("rx","");
        String[] q = relay.receive(key,"rules");
        if (q==null || !on() || !online() || q[1].length()>3100) return;
        String reply = respond(p,key,q[1],true);
        if (!reply.isEmpty() && on() && online() && key.equals(p.getString("rx","")))
            Relay.reply(key,"rules",q[0],reply);
    }
    private InetAddress endpoint() {
        return online() ? null : Route.local(host,false);
    }
    @Override public void run() {
        while (running) {
            ServerSocket server=null;
            try {
                if (on() && online()) deliver();
                else if (on()) {
                    InetAddress here=endpoint();
                    if (here!=null) {
                        server=new ServerSocket(41917,3,here);
                        server.setSoTimeout(1800);
                        while (on() && here.equals(endpoint())) {
                            Socket client=null;
                            try { client=server.accept(); handle(client); } catch(Exception ignored) {}
                            try { if (client!=null) client.close(); } catch(Exception ignored) {}
                        }
                    }
                }
            } catch(Exception ignored) {}
            try {
                if (server!=null) server.close();
                Thread.sleep(on() && online() ? 8000L : 1800L);
            } catch(Exception ignored) {}
        }
    }
    static String send(Context host,String ip,String key,String req) {
        if (Relay.online(ip) && key!=null && key.matches("[a-zA-Z0-9_-]{22}")) return Relay.ask(key,"rules",req);
        return exchange(host,ip,key,req,41917);
    }
    static String exchange(Context host,String ip,String key,String req,int port) {
        if (key==null || !key.matches("[a-zA-Z0-9_-]{22}")) return "";
        String result="";
        if (Route.overlay(ip)) return "";
        Socket s=new Socket();
        try {
            InetAddress dst=Route.target(ip);
            InetAddress own=Route.local(host,Route.overlay(ip));
            if (dst!=null && own!=null && !own.equals(dst)) {
                s.bind(new InetSocketAddress(own,0));
                s.connect(new InetSocketAddress(dst,port),5000);
                s.setSoTimeout(5000);
                DataInputStream in=new DataInputStream(s.getInputStream());
                String nonce=in.readUTF();
                if(nonce.length()==27 && own.equals(Route.local(host,Route.overlay(ip)))) {
                    String msg=crypt(req,key,"Farol-1-request/"+nonce,true);
                    new DataOutputStream(s.getOutputStream()).writeUTF(msg);
                    result=crypt(in.readUTF(),key,"Farol-1-reply/"+nonce+"/"+msg,false);
                }
            }
        } catch(Exception ignored) {}
        try { s.close(); } catch(Exception ignored) {}
        return result;
    }
}
