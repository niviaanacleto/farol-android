package br.familia.farol;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.SystemClock;

/** Sessão iniciada localmente. Estado mutável confinado à fila principal do Android. */
public final class SafetyService extends Service implements SensorEventListener, LocationListener, Runnable {
    static volatile SafetyService current;
    static volatile String message = "";
    volatile String publicView = "", privateView = "";
    private final Handler main = new Handler();
    private NotificationManager notices;
    private SensorManager sensors;
    private LocationManager locations;
    private Location center, latestPoint;
    private Places places;
    private long remoteEnd, started;
    private SafetyWire wire;
    private SafetyLogic logic;
    private boolean child, accelerometer;
    private int radius, battery = -1, ask, confirmed;
    private String coordinate = "", recent = "", remote = "";
    private long update, poll, lastAsk, remoteTime;
    private String[] previous;

    @Override public IBinder onBind(Intent i) { return null; }
    private static long now() { return SystemClock.elapsedRealtime(); }
    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (current == this) {
            if (i != null && "stop".equals(i.getAction())) end("Sessão encerrada neste celular.");
            return START_NOT_STICKY;
        }
        if (i == null || !"start".equals(i.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        try {
            child = i.getBooleanExtra("child",false);
            radius = i.getIntExtra("radius",0);
            String ip = child ? "" : i.getStringExtra("ip");
            String key = child ? Link.fresh(16) : i.getStringExtra("key");
            boolean online = child ? i.getBooleanExtra("online",false) : Relay.online(ip);
            notices = (NotificationManager)getSystemService("notification");
            notices.createNotificationChannel(new NotificationChannel("session","Sessão Farol SOS",2));
            notices.createNotificationChannel(new NotificationChannel("danger","Alertas de segurança",4));
            Notification n = ongoing();
            if (Build.VERSION.SDK_INT >= 29) startForeground(501,n,child ? 8 : 1);
            else startForeground(501,n);
            current = this;
            message = "";
            if (!allowed()) { end("Ative as notificações e os canais do Farol antes de iniciar."); return START_NOT_STICKY; }
            long start = now();
            started = start;
            int duration = i.getIntExtra("minutes",60);
            logic = new SafetyLogic(start,duration);
            wire = new SafetyWire(this,ip,key,online,duration==0 ? 0 : start+logic.left(start));
            if (child) places=new Places(getSharedPreferences("places",0));
            if (child) observe();
            run();
            if (current == this) new Thread(wire).start();
        } catch (RuntimeException error) { end("Não foi possível iniciar. Confira as permissões e a localização."); }
        return START_NOT_STICKY;
    }
    private boolean allowed() {
        return notices.areNotificationsEnabled() && notices.getNotificationChannel("session").getImportance() > 0
            && notices.getNotificationChannel("danger").getImportance() > 0
            && (!child || checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == 0);
    }
    private Notification.Builder builder(String channel, String title, String text) {
        Intent show = new Intent("br.familia.farol.SOS").setClassName(this,"br.familia.farol.MainActivity");
        show.addFlags(0x24000000);
        PendingIntent tap = PendingIntent.getActivity(this, 9, show, PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,channel).setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title).setContentText(text).setContentIntent(tap)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setShowWhen(true);
    }
    private Notification ongoing() {
        Intent stop = new Intent("stop").setClassName(this,"br.familia.farol.SafetyService");
        PendingIntent action = PendingIntent.getService(this,10,stop,PendingIntent.FLAG_IMMUTABLE);
        return builder("session",child ? "Farol SOS • Compartilhando localização" : "Farol SOS • Acompanhamento ativo",
            child ? "Abra para pedir ajuda ou responder." : "Abra o Farol para ver os dados da sessão.")
            .setOngoing(true).setOnlyAlertOnce(true).addAction(0,"Encerrar",action).build();
    }
    private void alert(String text, int id) {
        if (text.isEmpty()) return;
        recent = text;
        try {
            notices.notify(id,builder("danger","Farol SOS",text).setAutoCancel(true)
                .setStyle(new Notification.BigTextStyle().bigText(text)).build());
        } catch (RuntimeException ignored) {}
    }
    private void observe() {
        sensors = (SensorManager)getSystemService("sensor");
        Sensor s = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        accelerometer = s != null && sensors.registerListener(this,s,SensorManager.SENSOR_DELAY_GAME);
        locations = (LocationManager)getSystemService("location");
        subscribe("gps");
        subscribe("network");
    }
    private void subscribe(String provider) {
        try { locations.requestLocationUpdates(provider,5000L,0f,this); }
        catch (IllegalArgumentException unavailable) {}
    }
    @Override public void onSensorChanged(SensorEvent event) {
        if (current != this) return;
        long stamp = event.timestamp / 1000000L;
        if (stamp > now() || now() - stamp > 1500) return;
        float[] v = event.values;
        if (logic.motion(stamp, v[0]*v[0] + v[1]*v[1] + v[2]*v[2])) {
            alert("O celular caiu? Abra o Farol e toque em Estou bem em até 30 segundos.",502);
            publish();
        }
    }
    @Override public void onAccuracyChanged(Sensor s,int accuracy) {}
    @Override public void onLocationChanged(Location point) {
        if (current != this) return;
        long stamp = point.getElapsedRealtimeNanos() / 1000000L;
        if (!logic.usable(stamp,now(),point.getAccuracy())) return;
        if (center == null) center = new Location(point);
        alert(logic.position(stamp, point.distanceTo(center), point.getAccuracy()+center.getAccuracy(), radius),503);
        latestPoint = new Location(point);
        alert(places.update(stamp,point,radius),512);
        coordinate = point.getLatitude() + "," + point.getLongitude() + "," + Math.round(point.getAccuracy());
        publish();
    }
    @Override public void onProviderEnabled(String provider) {}
    @Override public void onProviderDisabled(String provider) {}
    @Override public void onStatusChanged(String provider,int state,Bundle bundle) {}

    private static final class Delivery implements Runnable {
        final SafetyService owner;
        final String data;
        Delivery(SafetyService service,String packet) { owner=service; data=packet; }
        @Override public void run() {
            if (current == owner && owner.logic.left(now()) > 0) owner.accept(data);
        }
    }
    void post(String data) { main.post(new Delivery(this,data)); }
    private void accept(String packet) {
        long t = now();
        if (child) {
            String[] a = packet.split("\\|");
            int number = Integer.parseInt(a[1]);
            if (number > logic.requests) {
                logic.requests = number;
                alert("Seu responsável pediu uma resposta. Abra o Farol para responder.",504);
            }
            confirmed = Integer.parseInt(a[2]);
        } else {
            String[] next = SafetyLogic.unpack(packet);
            if (next == null) return;
            remote = packet;
            remoteTime = t;
            String[] old = previous;
            previous = next;
            int left = Integer.parseInt(next[11]);
            if (left!=Integer.MAX_VALUE && remoteEnd==0) remoteEnd=t+left;
            if (next.length==18) {
                if (SafetyLogic.changed(old,next,15)) alert(Places.describe(next[16]),512);
                if (SafetyLogic.changed(old,next,17)) alert("O celular chegou a 20% de bateria ou menos.",513);
            }
            if (SafetyLogic.changed(old,next,4)) alert("Houve uma interrupção da localização.",505);
            if (SafetyLogic.changed(old,next,3)) alert("Houve uma saída da área segura.",506);
            if (SafetyLogic.changed(old,next,5)) alert("A criança respondeu “Estou bem”.",507);
            if (SafetyLogic.changed(old,next,2)) alert("Possível queda do celular. Entre em contato.",508);
            if (SafetyLogic.changed(old,next,1)) alert("Pedido de ajuda recebido. Entre em contato agora.",509);
            ask = Math.max(ask,Integer.parseInt(next[6]));
            wire.request = "watch3|" + ask + "|" + next[1];
        }
        alert(logic.heard(t),510);
        publish();
    }
    void command(String action) {
        if ("end".equals(action)) { end("Sessão encerrada neste celular."); return; }
        if (logic.left(now()) <= 0) return;
        if (child && action.matches("(set|del)[012]")) {
            boolean save=action.startsWith("set");
            if (save && (latestPoint==null || now()-logic.fix>20000 || radius==0))
                recent="Escolha um raio e aguarde uma posição recente."; 
            else recent=places.set(Integer.parseInt(action.substring(3)),save ? latestPoint : null);
        }
        if (child && ("sos".equals(action) || "video".equals(action))) {
            logic.calls++;
            recent = "Pedido registrado. Aguarde a confirmação do aparelho.";
        }
        if (child && "ok".equals(action)) {
            if (logic.cancel(now())) notices.cancel(502);
            logic.replies++;
            notices.cancel(504);
            recent = "Resposta registrada neste celular.";
        }
        if (!child && "ask".equals(action) && previous != null && !logic.disconnected
            && (lastAsk == 0 || now()-lastAsk >= 20000)) {
            ask++;
            lastAsk = now();
            wire.request = "watch3|" + ask + "|" + previous[1];
            recent = "Solicitação em fila para a próxima conexão.";
        }
        publish();
    }
    @Override public void run() {
        if (current != this) return;
        long t = now();
        if (logic.left(t) <= 0 || (remoteEnd>0 && t>=remoteEnd)) { end("A duração escolhida terminou."); return; }
        if (!child && logic.disconnected && t - (logic.contact < 0 ? started : logic.contact) >= 180000L) {
            end("Acompanhamento encerrado após três minutos sem contato. Confira o código e a rede."); return;
        }
        if (t >= poll) {
            if (!allowed()) { end("Permissão de localização ou de notificações indisponível."); return; }
            if (child) {
                BatteryManager b=(BatteryManager)getSystemService("batterymanager");
                int value = b == null ? -1 : b.getIntProperty(4);
                battery = value > 100 || value < 0 ? -1 : value;
                if (logic.lowBattery(battery)) alert("Bateria em 20% ou menos.",513);
            }
            poll = t + 10000;
        }
        if (child) {
            String note = logic.tick(t);
            if (logic.deadline == 0 && !note.isEmpty()) notices.cancel(502);
            alert(note,511);
        }
        alert(logic.checkLink(t),510);
        publish();
        main.postDelayed(this,1000L);
    }
    private void publish() {
        long t = now();
        if (t >= update) {
            update = t + 10000;
            if (child) address = wire.online ? "internet" : Route.display(this,false);
        }
        String state = logic.disconnected ? "off" : logic.contact < 0 ? "wait" : "on";
        int remaining=remoteEnd>0 ? (int)Math.max(0L,remoteEnd-t) : logic.left(t);
        String info = (child ? "child" : "parent") + "\n" + remaining + "\n" + state + "\n"
            + logic.until(t) + "\n" + (logic.contact < 0 ? -1 : (int)(t-logic.contact));
        publicView = info + "\n" + (child ? logic.calls + "\n" + confirmed + "\n" + recent : "");
        if (child) wire.status = logic.packet(t,coordinate,battery,accelerometer,radius) + places.packet()+"|"+logic.warnings;
        privateView = info + "\n" + (child ? address : wire.peer) + "\n" + (child ? wire.key : "")
            + "\n" + recent + "\n" + (child ? wire.status : remote) + "\n" + confirmed + "\n" + ask
            + "\n" + (child ? 0 : (int)(t-remoteTime));
    }
    private String address = "";
    private void end(String reason) {
        message = reason;
        if (current == this) current = null;
        if (wire != null) wire.close();
        main.removeCallbacks(this);
        if (sensors != null) sensors.unregisterListener(this);
        if (locations != null) locations.removeUpdates(this);
        if (notices != null) { notices.cancel(502); notices.cancel(504); }
        publicView = ""; privateView = ""; remote = ""; coordinate = "";
        center = null; latestPoint=null; places=null;
        previous = null;
        stopForeground(true);
        stopSelf();
    }
    @Override public void onTimeout(int id,int type) { end("O Android encerrou a sincronização."); }
    @Override public void onDestroy() {
        if (current == this) end("O Android interrompeu a sessão.");
        super.onDestroy();
    }
}
