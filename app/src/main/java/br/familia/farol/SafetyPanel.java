package br.familia.farol;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.webkit.JavascriptInterface;

/** Na tela sem PIN, só a criança pode pedir ajuda, responder ou interromper a sessão. */
public final class SafetyPanel {
    final MainActivity host;
    final Panel rules;
    SafetyPanel(MainActivity h, Panel p) { host=h; rules=p; }
    @JavascriptInterface public String view() {
        if (!rules.active) return "";
        SafetyService s = SafetyService.current;
        if (s == null) return "idle\n" + SafetyService.message;
        return rules.unlocked ? s.privateView : s.publicView;
    }
    @JavascriptInterface public boolean ready(boolean child) {
        return (Build.VERSION.SDK_INT < 33 || host.checkSelfPermission("android.permission.POST_NOTIFICATIONS")==0)
            && (!child || host.checkSelfPermission("android.permission.ACCESS_FINE_LOCATION")==0);
    }
    volatile int minutes=-1;
    @JavascriptInterface public boolean duration(int value) {
        if (!rules.active || !rules.unlocked || value<0 || value>1440) return false;
        minutes=value;
        return true;
    }
    @JavascriptInterface public String places() {
        if (!rules.active || !rules.unlocked) return "";
        return new Places(host.getSharedPreferences("places",0)).list();
    }
    @JavascriptInterface public void act(String action,String ip,String key,int radius,boolean online) {
        if (rules.active && action != null) host.runOnUiThread(new Task(this,action,ip,key,radius,online));
    }
    private static final class Task implements Runnable {
        final SafetyPanel panel;
        final String action,ip,key;
        final int radius;
        final boolean online;
        Task(SafetyPanel p,String a,String address,String code,int r,boolean mode) {
            panel=p; action=a; ip=address; key=code; radius=r; online=mode;
        }
        @Override public void run() {
            Panel auth=panel.rules;
            if (!auth.active) return;
            MainActivity host=panel.host;
            SafetyService active=SafetyService.current;
            try {
                if (active != null) {
                    if ("end".equals(action) || active.publicView.startsWith("child") &&
                        ("ok".equals(action) || "sos".equals(action) || "video".equals(action))) {
                        active.command(action);
                        if ("video".equals(action)) host.startActivity(new Intent("android.media.action.VIDEO_CAPTURE"));
                        return;
                    }
                    if (!auth.unlocked) return;
                    if ("ask".equals(action) || action.matches("(set|del)[012]")) active.command(action);
                    if ("map".equals(action)) {
                        String[] info = active.privateView.split("\n");
                        if (info.length < 12 || !info[2].equals("on")) return;
                        String[] fields = SafetyLogic.unpack(info[8]);
                        if (fields == null || fields[9].isEmpty() || Integer.parseInt(fields[8]) +
                            Integer.parseInt(info[11]) >= 120000) return;
                        String coords = fields[9].substring(0,fields[9].lastIndexOf(','));
                        host.startActivity(new Intent("android.intent.action.VIEW", Uri.parse("geo:"+coords+"?q="+coords)));
                    }
                    return;
                }
                if (!auth.unlocked) return;
                if ("settings".equals(action)) {
                    host.startActivity(new Intent("android.settings.APPLICATION_DETAILS_SETTINGS",
                        Uri.parse("package:br.familia.farol")));
                    return;
                }
                if (action.matches("del[012]")) {
                    new Places(host.getSharedPreferences("places",0)).set(Integer.parseInt(action.substring(3)),null);
                    return;
                }
                boolean child="child".equals(action);
                if (!child && !"parent".equals(action)) return;
                if (!panel.ready(child)) {
                    if (child && host.checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") != 0)
                        host.requestPermissions(new String[]{"android.permission.ACCESS_COARSE_LOCATION",
                            "android.permission.ACCESS_FINE_LOCATION"},201);
                    else if (Build.VERSION.SDK_INT >= 33)
                        host.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},202);
                    return;
                }
                if (child && panel.minutes<0) return;
                if (child && radius != 0 && radius != 150 && radius != 300 && radius != 500 && radius != 1000) return;
                if (!child && (key == null || !key.matches("[a-zA-Z0-9_-]{22}") || (!Relay.online(ip) && Route.target(ip)==null))) {
                    SafetyService.message="Confira o endereço privado e o código da sessão.";
                    return;
                }
                Intent start=new Intent("start").setClassName(host,"br.familia.farol.SafetyService");
                start.putExtra("minutes",child ? panel.minutes : 0).putExtra("child",child).putExtra("radius",radius).putExtra("online",online);
                if (!child) start.putExtra("ip",ip).putExtra("key",key);
                panel.minutes=-1;
                host.startForegroundService(start);
            } catch (Exception error) {
                android.widget.Toast.makeText(host,"Recurso indisponível. Confira os apps e as permissões.",1).show();
            }
        }
    }
}
