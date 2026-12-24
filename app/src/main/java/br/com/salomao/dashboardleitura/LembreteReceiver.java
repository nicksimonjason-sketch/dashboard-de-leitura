package br.com.salomao.dashboardleitura;

import android.app.*;
import android.content.*;
import android.os.Build;
import java.text.SimpleDateFormat;
import java.util.*;

/** Lembrete diário: só aparece se a meta do dia ainda não foi cumprida. */
public class LembreteReceiver extends BroadcastReceiver {
    private static final String CANAL = "lembrete", TOCAR = "br.com.salomao.dashboardleitura.LEMBRETE";

    /** Agenda o próximo, ou cancela se estiver desligado. "lembrete" guarda minutos desde 0h; -1 = desligado. */
    static void agendar(Context c) {
        int minutos = prefs(c).getInt("lembrete", -1);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent p = PendingIntent.getBroadcast(c, 1, new Intent(c, LembreteReceiver.class).setAction(TOCAR),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.cancel(p);
        if (minutos >= 0) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, Logica.proximoLembrete(minutos, Calendar.getInstance()), p);
    }
    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("dashboard_leitura", Context.MODE_PRIVATE); }

    @Override public void onReceive(Context c, Intent i) {
        if (TOCAR.equals(i.getAction())) avisar(c);
        agendar(c); // também depois de reiniciar, atualizar o app ou mudar o relógio
    }

    private static void avisar(Context c) {
        if (prefs(c).getInt("lembrete", -1) < 0) return;
        int feitos = Logica.minutosNoDia(prefs(c).getString("sessions", ""), new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()));
        if (feitos >= 30) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(CANAL, "Lembrete de leitura", NotificationManager.IMPORTANCE_DEFAULT));
            b = new Notification.Builder(c, CANAL);
        } else b = new Notification.Builder(c).setDefaults(Notification.DEFAULT_ALL);
        PendingIntent abrir = PendingIntent.getActivity(c, 2, new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        nm.notify(1, b.setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle("Hora da leitura")
                .setContentText(feitos == 0 ? "Que tal uma sessão de 10 minutos?" : "Faltam " + (30 - feitos) + " minutos para a meta de hoje.")
                .setContentIntent(abrir).setAutoCancel(true).build());
    }
}
