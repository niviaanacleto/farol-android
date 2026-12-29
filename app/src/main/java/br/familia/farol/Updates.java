package br.familia.farol;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONArray;
import org.json.JSONObject;

/** Só consulta metadados públicos. O navegador é aberto por uma ação explícita com PIN. */
final class Updates implements Runnable {
    static final String BASE = "https://github.com/niviaanacleto/farol-android/releases/";
    static final String FEED = "https://api.github.com/repos/niviaanacleto/farol-android/releases?per_page=30";
    private static final AtomicBoolean BUSY = new AtomicBoolean();
    private final SharedPreferences prefs;
    private final String installed;
    Updates(MainActivity host) {
        prefs=host.getSharedPreferences("updates",0);
        String current="";
        try {
            current=host.getPackageManager().getPackageInfo(host.getPackageName(),0).versionName;
        } catch (Exception ignored) {}
        installed=valid(current)?current:"";
    }

    static boolean valid(String s) {
        return s!=null && s.matches("(0|[1-9][0-9]{0,5})([.](0|[1-9][0-9]{0,5})){2}(-(alpha|beta|rc)[.](0|[1-9][0-9]{0,5}))?");
    }
    private static int channel(String[] a) {
        if (a.length==3) return 4;
        if (a[3].equals("rc")) return 3;
        return a[3].equals("beta")?2:1;
    }
    static boolean newer(String proposed,String current) {
        if (!valid(proposed)||!valid(current)) return false;
        String[] a=proposed.split("[.-]"),b=current.split("[.-]");
        for (int i=0;i<3;i++) {
            int x=Integer.parseInt(a[i]), y=Integer.parseInt(b[i]);
            if (x!=y) return x>y;
        }
        if (channel(a)!=channel(b)) return channel(a)>channel(b);
        return a.length==5 && Integer.parseInt(a[4])>Integer.parseInt(b[4]);
    }
    static boolean allowed(String tag,String title,boolean draft,boolean preview,String current) {
        if (draft || !valid(current) || tag==null || !tag.startsWith("v") || !valid(tag.substring(1))) return false;
        if (tag.equals("v0.4.0-alpha.1") || ((preview || tag.contains("-")) && !current.contains("-"))) return false;
        String name=title.toLowerCase(Locale.ROOT);
        return !name.contains("não instalar") && !name.contains("nao instalar") &&
            !name.contains("retirada") && !name.contains("revogada") && !name.contains("do not install");
    }
    static boolean official(String version,String file,String state,String url) {
        return valid(version) && ("Farol-"+version+".apk").equals(file) && "uploaded".equals(state)
            && (BASE+"download/v"+version+"/"+file).equals(url);
    }
    static String select(String json,String current) throws Exception {
        JSONArray releases=new JSONArray(json);
        String best="";
        for (int i=0;i<releases.length();i++) {
            JSONObject r=releases.getJSONObject(i);
            String tag=r.optString("tag_name","");
            if (!allowed(tag,r.optString("name",""),r.optBoolean("draft",true),
                r.optBoolean("prerelease",true),current)) continue;
            String version=tag.substring(1);
            if (!best.isEmpty() && !newer(version,best)) continue;
            JSONArray assets=r.getJSONArray("assets");
            for (int k=0;k<assets.length();k++) {
                JSONObject item=assets.getJSONObject(k);
                if (official(version,item.optString("name",""),item.optString("state",""),
                    item.optString("browser_download_url","")) && item.optInt("size",0)>0) {
                    best=version;
                    break;
                }
            }
        }
        if (best.isEmpty()) throw new Exception();
        return best;
    }
    static String fetch() throws Exception {
        HttpsURLConnection connection=(HttpsURLConnection)new URL(FEED).openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(6500);
        connection.setReadTimeout(8500);
        connection.setUseCaches(false);
        connection.setRequestProperty("User-Agent","Farol-Android");
        connection.setRequestProperty("Accept","application/vnd.github+json");
        try {
            if (connection.getResponseCode()!=200) throw new Exception();
            InputStream stream=connection.getInputStream();
            ByteArrayOutputStream data=new ByteArrayOutputStream();
            byte[] block=new byte[4096];
            int n=stream.read(block);
            while(n!=-1) {
                if (data.size()+n>1048576) throw new Exception();
                data.write(block,0,n);
                n=stream.read(block);
            }
            stream.close();
            return new String(data.toByteArray(),StandardCharsets.UTF_8);
        } finally { connection.disconnect(); }
    }
    static boolean due(long now,long last,boolean automatic,boolean force,boolean failed) {
        if (!force && !automatic) return false;
        long wait=force ? 10000L : failed ? 3600000L : 86400000L;
        return last<=0 || now<last || now-last>=wait;
    }
    private boolean sameBuild() { return installed.equals(prefs.getString("build","")); }
    private boolean automatic() { return prefs.getBoolean("auto",true); }
    void auto(boolean enabled) {
        prefs.edit().putBoolean("auto",enabled).commit();
        if (enabled) check(false);
    }
    boolean check(boolean force) {
        if (installed.isEmpty() || !BUSY.compareAndSet(false,true)) return false;
        long last=sameBuild()?prefs.getLong("attempt",0L):0L;
        if (!due(System.currentTimeMillis(),last,automatic(),force,prefs.getBoolean("failed",false))) {
            BUSY.set(false);
            return false;
        }
        new Thread(this,"Farol-updates").start();
        return true;
    }
    @Override public void run() {
        try { record(); } finally { BUSY.set(false); }
    }
    private void record() {
        try {
            String latest=select(fetch(),installed);
            long now=System.currentTimeMillis();
            prefs.edit().putString("build",installed).putString("latest",latest).putLong("attempt",now)
                .putLong("success",now).putBoolean("failed",false).commit();
        } catch(Exception ignored) {
            prefs.edit().putString("build",installed).putString("latest","").putBoolean("failed",true)
                .putLong("attempt",System.currentTimeMillis()).commit();
        }
    }
    private String available() {
        if (!sameBuild() || prefs.getBoolean("failed",false) || BUSY.get()) return "";
        String version=prefs.getString("latest","");
        long age=System.currentTimeMillis()-prefs.getLong("success",0L);
        return age>=0 && age<=86400000L && newer(version,installed)?version:"";
    }
    String status() {
        String version=available();
        String state="idle";
        if (BUSY.get()) state="busy";
        else if (installed.isEmpty() || (sameBuild() && prefs.getBoolean("failed",false))) state="error";
        else if (!version.isEmpty()) state="new";
        else if (sameBuild() && !newer(prefs.getString("latest",""),installed)) state="ok";
        return installed+"\n"+state+"\n"+version+"\n"+prefs.getLong("success",0L)+"\n"+automatic();
    }
    void open(MainActivity host) {
        String version=available();
        if (version.isEmpty()) return;
        try {
            host.startActivity(new Intent("android.intent.action.VIEW",Uri.parse(BASE+"tag/v"+version)));
        } catch(Exception error) {
            android.widget.Toast.makeText(host,"Não foi possível abrir o navegador.",1).show();
        }
    }
}
