package br.familia.farol;

import android.content.Intent;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class Panel implements Runnable {
    private final MainActivity host;
    private final SharedPreferences pref;
    private final Updates updates;
    volatile boolean active, unlocked;

    Panel(MainActivity h) {
        host = h;
        updates = new Updates(h);
        pref = h.getSharedPreferences("rules", 0);
        // Uma atualização nunca inscreve uma chave antiga na internet.
        if (pref.getBoolean("vpn",false)) pref.edit().putBoolean("vpn",false).putString("rx","").commit();
        if (Route.overlay(pref.getString("ip",""))) pref.edit().putString("ip","").putString("key","").commit();
    }
    private boolean open() { return unlocked && active; }
    @JavascriptInterface public String updateStatus() { return open() ? updates.status() : ""; }
    @JavascriptInterface public boolean checkUpdates(boolean manual) { return open() && updates.check(manual); }
    @JavascriptInterface public void automaticUpdates(boolean enabled) {
        if (open()) updates.auto(enabled);
    }
    @JavascriptInterface public void showRelease() {
        if (open()) host.runOnUiThread(new Release(this));
    }
    private static final class Release implements Runnable {
        final Panel panel;
        Release(Panel p) { panel=p; }
        @Override public void run() {
            if (panel.active && panel.unlocked) panel.updates.open(panel.host);
        }
    }
    @JavascriptInterface public boolean created() { return pref.contains("hash"); }
    @JavascriptInterface public boolean connected() { return FarolService.connected; }
    @JavascriptInterface public boolean consent() { return pref.getBoolean("consent", false); }
    @JavascriptInterface public void lock() { unlocked = false; pending = null; }
    @JavascriptInterface public String pairing() {
        if (!open()) return "";
        boolean online = pref.getBoolean("online",false);
        String local = Route.display(host,false);
        return (online ? "internet" : local) + "\n" + pref.getString("rx","") + "\n" + pref.getString("ip","")
            + "\n" + pref.getString("key","") + "\n" + (online ? "internet" : "wifi")
            + "\ninternet\n" + local;
    }
    @JavascriptInterface public boolean receive(boolean start, boolean online) {
        if (!open()) return false;
        if (start && (!consent() || !connected() || (!online && Route.local(host,false)==null))) return false;
        return Link.reset(pref,start,online);
    }
    @JavascriptInterface public void unlink() {
        if (open()) pref.edit().putString("key","").putString("ip","").commit();
    }
    private volatile Exchange pending;
    private static final class Exchange implements Runnable {
        final MainActivity host;
        final String ip, key, request;
        volatile String result;
        Exchange(MainActivity h, String address, String code, String command) {
            host=h;
            ip=address;
            key=code;
            request=command;
        }
        @Override public void run() {
            result = Link.send(host,ip,key,request);
        }
    }
    @JavascriptInterface public boolean request(String ip, String key, String command) {
        if (!open() || pending!=null || ip==null || key==null || command==null || command.length()>3100
                || !(command.equals("snapshot") || command.startsWith("change\n"))) return false;
        Exchange job=new Exchange(host,ip,key,command);
        pending=job;
        new Thread(job).start();
        return true;
    }
    @JavascriptInterface public String answer() {
        Exchange job=pending;
        if (!open() || job==null) return "";
        String reply=job.result;
        if (reply==null) return "waiting";
        pending=null;
        if ("snapshot".equals(job.request) && !reply.isEmpty())
            pref.edit().putString("ip",job.ip).putString("key",job.key).commit();
        return reply;
    }
    @JavascriptInterface public void cancel() { pending=null; }
    @JavascriptInterface public String read() {
        return open() ? Link.rules(pref) : "";
    }
    @JavascriptInterface public boolean save(String text) {
        return open() && text != null && Link.save(pref,text);
    }
    @JavascriptInterface public boolean enable(boolean value) {
        if (!open()) return false;
        if (!value) return Link.reset(pref,false,false) && pref.edit().putBoolean("consent",false).commit();
        return pref.edit().putBoolean("consent",true).commit();
    }
    @JavascriptInterface public void settings() {
        if (open()) host.runOnUiThread(this);
    }
    @Override public void run() {
        if (open()) host.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
    }
    private static byte[] derive(String pin, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec k = new PBEKeySpec(pin.toCharArray(), salt, 210000, 256);
        byte[] check = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(k).getEncoded();
        k.clearPassword();
        return check;
    }
    private boolean storePin(String pin) throws GeneralSecurityException {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        String salt64 = Base64.getEncoder().encodeToString(salt);
        String hash = Base64.getEncoder().encodeToString(derive(pin, salt));
        return pref.edit().putString("s", salt64).putString("hash", hash)
            .putInt("fails", 0).putLong("until", 0L).commit();
    }
    @JavascriptInterface public String enter(String pin, boolean change) {
        if (!active || pin == null || !pin.matches("[0-9]{6}")) return "Use seis números.";
        if (change && !open()) return "Entre novamente.";
        long now = System.currentTimeMillis();
        if (pref.getLong("until", 0L) > now) return "Aguarde um minuto antes de tentar novamente.";
        try {
            if (!created() || change) {
                if (!storePin(pin)) return "Não foi possível salvar o PIN.";
            } else {
                byte[] salt = Base64.getDecoder().decode(pref.getString("s",""));
                byte[] check = Base64.getDecoder().decode(pref.getString("hash",""));
                if (!MessageDigest.isEqual(check, derive(pin, salt))) {
                    unlocked = false;
                    int n = pref.getInt("fails",0) + 1;
                    if (n >= 5) {
                        pref.edit().putLong("until", now+60000L).putInt("fails",0).commit();
                        return "Muitas tentativas. Aguarde um minuto.";
                    }
                    pref.edit().putInt("fails", n).commit();
                    return "PIN incorreto.";
                }
                pref.edit().putInt("fails", 0).putLong("until", 0L).commit();
            }
            unlocked = active;
            return unlocked ? "" : "Volte ao app e tente novamente.";
        } catch (GeneralSecurityException ex) {
            return "Não foi possível validar o PIN neste aparelho.";
        }
    }
}
