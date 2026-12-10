package com.example.vetcard.util;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ReforcoAlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent != null && Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            ReforcoNotificationHelper.agendarVerificacaoDiaria(context.getApplicationContext());
            return;
        }

        final PendingResult pendingResult = goAsync();
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Context appContext = context.getApplicationContext();
        executor.execute(() -> {
            try {
                ReforcoNotificationHelper.verificarENotificarSeNecessario(appContext);
            } finally {
                pendingResult.finish();
                executor.shutdown();
            }
        });
    }
}