package br.familia.farol;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Indicador independente da notificação de compartilhamento SOS. */
final class Notice {
    private Notice() {}
    private static NotificationManager service(Context context) {
        return (NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
    }
    static boolean ready(Context context) {
        try {
            NotificationManager n = service(context);
            n.createNotificationChannel(new NotificationChannel("guard", "Controle parental", 2));
            return n.areNotificationsEnabled() && n.getNotificationChannel("guard").getImportance() > 0
                && (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission("android.permission.POST_NOTIFICATIONS")==0);
        } catch (RuntimeException unavailable) { return false; }
    }
    static boolean show(Context context) {
        if (!ready(context)) return false;
        try {
            Intent open = new Intent("br.familia.farol.GUARD").setClassName(context,"br.familia.farol.MainActivity");
            open.addFlags(0x24000000);
            PendingIntent tap = PendingIntent.getActivity(context,23,open,PendingIntent.FLAG_IMMUTABLE);
            Notification status = new Notification.Builder(context,"guard")
                .setSmallIcon(R.drawable.ic_aviso)
                .setContentTitle("Farol • Controle parental ativo")
                .setContentText("Filtros e limites em uso. Toque para abrir o Farol.")
                .setOnlyAlertOnce(true).setOngoing(true).setShowWhen(false)
                .setContentIntent(tap).setVisibility(Notification.VISIBILITY_PUBLIC).build();
            service(context).notify(430,status);
            return true;
        } catch (RuntimeException unavailable) { return false; }
    }
    static void clear(Context context) {
        try { service(context).cancel(430); } catch (RuntimeException ignored) {}
    }
}
