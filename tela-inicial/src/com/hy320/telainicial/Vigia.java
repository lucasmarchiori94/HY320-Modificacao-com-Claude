package com.hy320.telainicial;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * O botao de configuracao do controle sempre abre o menu azul da HTC (isso esta fixo no sistema).
 * Quando esse menu aparece por cima de um app (um video, a HDMI), este servico volta para o app
 * e abre o painel de imagem por cima dele, para ajustar brilho, cor e gama vendo o video.
 * Na tela inicial o botao continua abrindo o menu da HTC.
 *
 * Precisa de duas permissoes, dadas uma vez pelo computador:
 *   adb shell appops set com.hy320.telainicial GET_USAGE_STATS allow
 *   adb shell appops set com.hy320.telainicial SYSTEM_ALERT_WINDOW allow
 */
public class Vigia extends Service {
    private static final String MENU_HTC = "com.htc.htcsettings";
    private static final String MENU_HTC_ATIVIDADE = "com.htc.activity.HomeActivity";
    private static final long INTERVALO_MS = 400;
    private static final String CANAL = "vigia";

    /** Telas que nao sao "o video": voltar para elas nao faz sentido. */
    private static final Set<String> IGNORAR = new HashSet<>(Arrays.asList(
        MENU_HTC, "com.android.tv.settings", "com.android.systemui", "android",
        "com.android.settings", "com.htc.htcsettings_keda"));

    private final Handler handler = new Handler(Looper.getMainLooper());
    private UsageStatsManager uso;
    private long desde;
    private String anterior;

    private final Runnable olhar = new Runnable() {
        @Override public void run() {
            verificar();
            handler.postDelayed(this, INTERVALO_MS);
        }
    };

    static void iniciar(Context c) {
        try {
            c.startForegroundService(new Intent(c, Vigia.class));
        } catch (Exception e) {
            // Sem o vigia a tela inicial funciona normalmente.
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CANAL, "Atalho de imagem",
            NotificationManager.IMPORTANCE_MIN));
        Notification n = new Notification.Builder(this, CANAL)
            .setSmallIcon(R.drawable.imagem)
            .setContentTitle("Atalho de imagem ativo")
            .build();
        startForeground(1, n);
        uso = getSystemService(UsageStatsManager.class);
        desde = System.currentTimeMillis();
        handler.post(olhar);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(olhar);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void verificar() {
        long agora = System.currentTimeMillis();
        UsageEvents eventos;
        try {
            eventos = uso.queryEvents(desde, agora + 1);
        } catch (Exception e) {
            return;
        }
        if (eventos == null) return;
        UsageEvents.Event ev = new UsageEvents.Event();
        String voltarPara = null;
        while (eventos.getNextEvent(ev)) {
            desde = Math.max(desde, ev.getTimeStamp() + 1);
            if (ev.getEventType() != UsageEvents.Event.ACTIVITY_RESUMED) continue;
            String pacote = ev.getPackageName();
            if (MENU_HTC.equals(pacote) && MENU_HTC_ATIVIDADE.equals(ev.getClassName())) {
                if (anterior != null && !IGNORAR.contains(anterior)
                        && !getPackageName().equals(anterior)) {
                    voltarPara = anterior;
                } else {
                    voltarPara = null;
                }
            } else {
                voltarPara = null;
            }
            anterior = pacote;
        }
        if (voltarPara != null) voltarComPainel(voltarPara);
    }

    private void voltarComPainel(String pacote) {
        Intent app;
        if (Atalhos.SELETOR_PACOTE.equals(pacote)) {
            app = Atalhos.intent(this, Atalhos.HDMI);
        } else {
            PackageManager pm = getPackageManager();
            app = pm.getLeanbackLaunchIntentForPackage(pacote);
            if (app == null) app = pm.getLaunchIntentForPackage(pacote);
        }
        if (app == null) return;
        try {
            app.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(app);
            anterior = pacote;
            // O painel entra depois que o app ja voltou para a frente; antes disso ele fica escondido atras.
            handler.postDelayed(() -> Atalhos.abrirImagem(this), 900);
        } catch (Exception e) {
            // Fica no menu da HTC.
        }
    }
}
