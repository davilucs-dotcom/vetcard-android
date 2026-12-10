package com.example.vetcard.util;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import com.example.vetcard.MainActivity;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.vetcard.R;
import com.example.vetcard.data.VacinaDao;
import com.example.vetcard.model.VacinaResumo;

import java.util.Calendar;

public final class ReforcoNotificationHelper {

    public static final String CHANNEL_ID = "vetcard_reforcos";
    private static final int NOTIFICATION_ID = 1001;
    private static final int REQUEST_CODE_ALARM = 2001;
    private static final String PREFS_NAME = "vetcard_notif_prefs";
    private static final String KEY_ULTIMO_DIA = "ultimo_dia_notificado";

    private ReforcoNotificationHelper() {
    }

    public static void criarCanal(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Lembretes de reforço",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Alertas diários de vacinas próximas do vencimento ou atrasadas.");
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static boolean temPermissao(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED;
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    public static void agendarVerificacaoDiaria(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        Intent intent = new Intent(context, ReforcoAlarmReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_ALARM,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Calendar alvo = Calendar.getInstance();
        alvo.set(Calendar.HOUR_OF_DAY, 9);
        alvo.set(Calendar.MINUTE, 0);
        alvo.set(Calendar.SECOND, 0);
        alvo.set(Calendar.MILLISECOND, 0);
        if (alvo.getTimeInMillis() <= System.currentTimeMillis()) {
            alvo.add(Calendar.DAY_OF_MONTH, 1);
        }

        alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                alvo.getTimeInMillis(),
                AlarmManager.INTERVAL_DAY,
                pendingIntent
        );
    }

    public static void verificarENotificarSeNecessario(Context context) {
        criarCanal(context);
        if (!temPermissao(context)) {
            return;
        }

        String hojeIso = DateSemaforoUtils.hojeIso();
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (hojeIso.equals(prefs.getString(KEY_ULTIMO_DIA, ""))) {
            return;
        }

        VacinaDao vacinaDao = new VacinaDao(context);
        int[] contadores = vacinaDao.contarPorStatus();
        int atrasadas = contadores[DateSemaforoUtils.STATUS_ATRASADA];
        int proximas = contadores[DateSemaforoUtils.STATUS_PROXIMO];

        if (atrasadas == 0 && proximas == 0) {
            return;
        }

        VacinaResumo proximo = vacinaDao.buscarProximoReforco();
        String titulo = atrasadas > 0
                ? "VetCard: reforço atrasado"
                : "VetCard: reforço próximo";

        StringBuilder corpo = new StringBuilder();
        if (atrasadas > 0 && proximas > 0) {
            corpo.append(atrasadas).append(" atrasada(s) e ").append(proximas).append(" próxima(s).");
        } else if (atrasadas > 0) {
            corpo.append(atrasadas).append(" dose(s) atrasada(s).");
        } else {
            corpo.append(proximas).append(" dose(s) nos próximos 15 dias.");
        }
        if (proximo != null) {
            corpo.append(" Próximo: ")
                    .append(proximo.getNomePet())
                    .append(" — ")
                    .append(proximo.getNomeVacina())
                    .append(" (")
                    .append(DateSemaforoUtils.isoParaBr(proximo.getDataReforcoIso()))
                    .append(").");
        }

        int filtroDestino = atrasadas > 0
                ? DateSemaforoUtils.STATUS_ATRASADA
                : DateSemaforoUtils.STATUS_PROXIMO;

        Intent abrirCarteira = new Intent(context, MainActivity.class);
        abrirCarteira.putExtra(MainActivity.EXTRA_ABA_INICIAL, MainActivity.ABA_CARTEIRA);
        abrirCarteira.putExtra(MainActivity.EXTRA_FILTRO_STATUS, filtroDestino);
        abrirCarteira.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                abrirCarteira,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_vetcard_symbol)
                .setContentTitle(titulo)
                .setContentText(corpo.toString())
                .setStyle(new NotificationCompat.BigTextStyle().bigText(corpo.toString()))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(contentIntent);

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build());
            prefs.edit().putString(KEY_ULTIMO_DIA, hojeIso).apply();
        } catch (SecurityException ignored) {
        }
    }
}