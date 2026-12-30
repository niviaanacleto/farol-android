package br.familia.farol;

import android.content.Intent;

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
    private final Vault pref;
    private final Updates updates;
    private final InviteScanner scanner=new InviteScanner(this);

    @JavascriptInterface public boolean scanInvite() {
        return open() && applicant==null && pending==null && pref.getString("key","").isEmpty() && scanner.start();
    }
    @JavascriptInterface public boolean hasScan(){return active && scanner.has();}
    @JavascriptInterface public String takeScan(){return open()?scanner.take():"";}
    void dispose(){scanner.discard();}
    volatile boolean active, unlocked;

    Panel(MainActivity h) {
        host = h;
        updates = new Updates(h);
        pref = Vault.at(h);
    }
    private boolean open() { return unlocked && active && pref.ready(); }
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
    // Uma projeção somente para leitura. Nunca devolve a lista de apps, textos,
    // locais, códigos, dados do responsável ou os horários de uso do aparelho.
    @JavascriptInterface public String childStatus() {
        if (unlocked || !active) return "";
        java.util.Calendar clock=java.util.Calendar.getInstance();
        int minute=clock.get(java.util.Calendar.HOUR_OF_DAY)*60 + clock.get(java.util.Calendar.MINUTE);
        return summary(pref, connected(), minute);
    }
    static String summary(Vault v, boolean connected, int minute) {
        if (!v.ready() || !v.contains("hash")) return "";
        boolean allowed=v.getBoolean("consent",false);
        if (!allowed && !v.getBoolean("supervised",false)) return "";
        if (!allowed || !connected) return "off";
        String modes=v.getString("m",Policy.DEFAULTS);
        String hours=v.getString("hours","-");
        int age=v.getInt("age",Policy.DEFAULT_AGE);
        if (!Policy.valid(modes) || !Policy.validTime(hours) || age<1 || age>18) return "review";
        int chats=0,media=0;
        for(int i=0;i<modes.length();i++){
            if(modes.charAt(i)=='0') continue;
            if(i<4) chats++;
            else media++;
        }
        if (media+chats==0) return "none";
        if (media==0) hours="-";
        String state=Policy.paused(hours,minute)?"pause":"on";
        return state+"|"+(modes.indexOf('2')<0?0:age)+"|"+hours+"|"+chats+"|"+media;
    }

    @JavascriptInterface public boolean created() { return pref.contains("hash"); }
    @JavascriptInterface public boolean connected() { return FarolService.connected; }
    @JavascriptInterface public boolean consent() { return pref.getBoolean("consent", false); }
    MainActivity activity(){return host;}
    private volatile android.os.CancellationSignal prompt;
    boolean bioEligible() {
        return android.os.Build.VERSION.SDK_INT>=30 && !consent() && !connected() &&
            !pref.getBoolean("supervised",false) && Devices.count(pref)==0 && Bio.can(host);
    }
    @JavascriptInterface public boolean canUnlock() {
        return active && !unlocked && created() && pref.getBoolean("bio",false) && bioEligible();
    }
    @JavascriptInterface public boolean biometrics(String action) {
        if ("off".equals(action)) {
            if(!open())return false;
            cancelBio();
            return pref.edit().putBoolean("bio",false).commit();
        }
        boolean enable="on".equals(action);
        if (prompt!=null || !bioEligible() || (enable ? !open() : !"unlock".equals(action)||!canUnlock())) return false;
        prompt=new android.os.CancellationSignal();
        host.runOnUiThread(new Bio(this,prompt,enable));
        return true;
    }
    void cancelBio(){
        android.os.CancellationSignal old=prompt;
        prompt=null;
        if(old!=null)old.cancel();
    }
    void bioResult(android.os.CancellationSignal signal,boolean setup,boolean ok) {
        if (prompt!=signal || !active) return;
        prompt=null;
        if(!ok || !bioEligible() || (setup?!open():!canUnlock())) {
            host.refreshAuth("bioDone(false,false)");
            return;
        }
        if(setup) {
            boolean stored=pref.edit().putBoolean("bio",true).commit();
            host.refreshAuth(stored?"bioDone(true,true)":"bioDone(false,false)");
        } else {
            unlocked=true;
            host.refreshAuth("bioDone(true,false)");
        }
    }
    private volatile Devices.Applicant applicant;
    private volatile Exchange pending;
    @JavascriptInterface public boolean available() {return pref.ready();}
    @JavascriptInterface public void lock() {
        unlocked=false; cancelBio(); pending=null;applicant=null;
        Link.EDIT.lock();
        try {pref.devices.cancel();} finally {Link.EDIT.unlock();}
    }
    @JavascriptInterface public String pairing() {
        if(!open())return "";
        Link.EDIT.lock();
        try {
            String local=Route.display(host,false);
            boolean net=pref.getBoolean("online",false);
            String state=pref.devices.status(pref,android.os.SystemClock.elapsedRealtime());
            return (net?"internet":local)+"\n"+state.split("\n",2)[0]+"\n"+pref.getString("ip","")+
                "\n"+(pref.getString("key","").isEmpty()?"":"saved")+"\n"+(net?"internet":"wifi")+
                "\ninternet\n"+local+"\n"+state.substring(state.indexOf('\n')+1);
        } finally {Link.EDIT.unlock();}
    }
    @JavascriptInterface public boolean receiveFailed(){return open() && Link.receiveFailed;}
    @JavascriptInterface public boolean invite(boolean online,boolean viewer) {
        if(!open() || !consent() || !connected() || (!online && Route.local(host,false)==null))return false;
        Link.EDIT.lock();
        try {
            boolean ok=open() && pref.devices.create(pref,online,viewer,android.os.SystemClock.elapsedRealtime());
            if(ok)Link.receiveFailed=false;
            return ok;
        }
        finally {Link.EDIT.unlock();}
    }
    @JavascriptInterface public boolean decide(String code) {
        if(!open() || code==null)return false;
        Link.EDIT.lock();
        try {
            if(code.isEmpty()){pref.devices.cancel();return true;}
            return connected() && open() && pref.devices.approve(pref,code,android.os.SystemClock.elapsedRealtime());
        } finally {Link.EDIT.unlock();}
    }
    @JavascriptInterface public boolean revoke(String id) {
        if(!open() || id==null)return false;
        Link.EDIT.lock();
        try {return open() && pref.devices.revoke(pref,id);}
        finally {Link.EDIT.unlock();}
    }
    @JavascriptInterface public boolean unlink() {
        if(!open())return false;
        pending=null;applicant=null;
        return pref.edit().putString("key","").putString("ip","").commit();
    }
    @JavascriptInterface public String privacy() {
        if(!open())return "";
        return Devices.count(pref)+"\n"+pref.getBoolean("migrated",false)+"\n"+
            pref.getBoolean("bio",false)+"\n"+bioEligible()+"\n"+new Places(pref).list()+"\n"+
            pref.getString("origin","")+"\n"+pref.getLong("changed",0L);
    }
    @JavascriptInterface public boolean clearPlaces() {
        if(!open() || SafetyService.current!=null)return false;
        return pref.edit().putString("p0","").putString("p1","").putString("p2","").commit();
    }
    @JavascriptInterface public boolean dismissMigration() {
        return open() && pref.edit().putBoolean("migrated",false).commit();
    }
    private static final class Exchange implements Runnable {
        final MainActivity host;
        final String ip, key, request;
        final Devices.Applicant joining;
        volatile String result;
        Exchange(MainActivity h,String address,String code,String command,Devices.Applicant a) {
            host=h;ip=address;key=code;request=command;joining=a;
        }
        @Override public void run() {
            if(!request.equals("join")){result=Link.send(host,ip,key,request);return;}
            try {
                String reply=Link.send(host,ip,key,joining.begin());
                if(reply.startsWith("!")){result=reply;return;}
                if(reply.isEmpty()){result="!wifi";return;}
                result=joining.finish(reply,android.os.SystemClock.elapsedRealtime())?"code\n"+joining.code+"\n"+joining.role:"!response";
            } catch(Exception error){result="!response";}
        }
    }
    @JavascriptInterface public boolean request(String ip,String code,String command) {
        if (!open() || pending!=null || ip==null || code==null || command==null || command.length()>3100)return false;
        Devices.Applicant next=null;
        String secret;
        if(command.startsWith("join\n")){
            String name=command.substring(5).trim();
            if(!name.matches("[A-Za-z0-9 _-]{1,24}") || !Devices.invitation(code))return false;
            if(!pref.getString("key","").isEmpty())return false;
            next=new Devices.Applicant(ip,name,android.os.SystemClock.elapsedRealtime());
            applicant=null;
            secret=code;command="join";
        }else if("confirm".equals(command)){
            next=applicant;
            if(next==null || !ip.equals(next.address) || android.os.SystemClock.elapsedRealtime()>=next.deadline)return false;
            secret=next.credential;command="snapshot";
        }else{
            if (!(command.equals("snapshot") || command.startsWith("change\n")) || !ip.equals(pref.getString("ip","")))return false;
            secret=pref.getString("key","");
            if(!Devices.valid(secret))return false;
        }
        Exchange job=new Exchange(host,ip,secret,command,next);
        pending=job;new Thread(job).start();
        return true;
    }
    @JavascriptInterface public String answer() {
        Exchange job=pending;
        if(!open() || job==null)return "";
        String reply=job.result;
        if(reply==null)return "waiting";
        pending=null;
        if(reply.startsWith("!"))return reply;
        if(job.joining!=null && !reply.isEmpty()){
            if(android.os.SystemClock.elapsedRealtime()>=job.joining.deadline)return "!expired";
            if(job.request.equals("join"))applicant=job.joining;
            else {
                if(job.joining!=applicant || !reply.startsWith(applicant.role+"\n"))return "";
                if(!pref.edit().putString("ip",job.ip).putString("key",job.key).commit())return "";
                applicant=null;
            }
        }
        return reply;
    }
    @JavascriptInterface public void cancel(){pending=null;}
    @JavascriptInterface public String read() {
        return open() ? Link.rules(pref) : "";
    }
    @JavascriptInterface public boolean save(String text) {
        return open() && text != null && Link.save(pref,text);
    }
    @JavascriptInterface public boolean enable(boolean value) {
        if (!open()) return false;
        if (!value) return revoke("all") && pref.edit().putBoolean("consent",false).commit();
        return pref.edit().putBoolean("bio",false).putBoolean("supervised",true).putBoolean("consent",true).commit();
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
        return pref.edit().putString("s", salt64).putString("hash", hash).putBoolean("bio",false)
            .putInt("fails", 0).putLong("until", 0L).commit();
    }
    @JavascriptInterface public String enter(String pin, boolean change) {
        if (!pref.ready()) return "Dados protegidos indisponíveis. Feche e reabra o Farol.";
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
            cancelBio();
            unlocked = active;
            return unlocked ? "" : "Volte ao app e tente novamente.";
        } catch (GeneralSecurityException ex) {
            return "Não foi possível validar o PIN neste aparelho.";
        }
    }
}
