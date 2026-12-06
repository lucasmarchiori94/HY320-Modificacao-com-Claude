package com.hy320.telainicial;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** O que aparece na tela inicial, como abrir cada item e onde isso fica salvo. */
final class Atalhos {
    static final String HDMI = "@hdmi";
    static final String KICK = "@kick";
    static final String CONFIG = "@config";
    static final String TODOS = "@todos";
    /** Menu antigo de configuracoes do projetor (o azul, da HTC). */
    static final String CONFIG_ANTIGA = "@config_antiga";
    /** Painel de imagem do sistema: brilho, contraste, cor, nitidez. */
    static final String IMAGEM = "@imagem";
    /** Cartao "+" que aparece numa categoria vazia. */
    static final String ADICIONAR = "@adicionar";

    private static final String SELETOR_PACOTE = "com.softwinner.awsource";
    private static final String SELETOR_ATIVIDADE = "com.softwinner.awsource.MainActivity";
    private static final String TV_BRO = "com.phlox.tvwebbrowser";
    /** App oficial do Kick para TV. O cartao "Kick" abre ele quando estiver instalado. */
    static final String KICK_APP = "com.kick.mobile";
    /** Netflix feita para TV (controle remoto) e a de celular (feita para mouse). */
    static final String NETFLIX_TV = "com.netflix.ninja";
    static final String NETFLIX_CELULAR = "com.netflix.mediaclient";
    private static final String CONFIG_TV = "com.android.tv.settings";
    private static final String HTC_CONFIG = "com.htc.htcsettings";
    private static final String HTC_CONFIG_ATIVIDADE = "com.htc.activity.HomeActivity";
    private static final String PAINEL_IMAGEM =
        "com.android.tv.settings.device.displaysound.aw_displaysound.PictureSettingsActivity";
    static final String PLAY_STORE = "com.android.vending";

    /** Fileiras fixas da tela inicial, abaixo dos favoritos. */
    static final String[] ENTRADAS = {
        HDMI, "com.softwinner.TvdFileManager", "com.yablio.sendfilestotv", CONFIG, PLAY_STORE,
    };
    static final String[] GAMES = {
        "com.valvesoftware.steamlink", "com.limelight", "com.softwinner.miracastReceiver",
    };
    static final String[] LOJAS = {
        PLAY_STORE, "cm.aptoidetv.pt", "com.esaba.downloader",
    };

    /** Ordem inicial. Depois a pessoa muda pela propria tela (segurar OK). */
    private static final String[] PADRAO = {
        // A HDMI fica na fileira "Entradas" da tela inicial.
        "com.google.android.youtube.tv",
        "com.netflix.mediaclient",
        "com.amazon.amazonvideo.livingroom",
        "com.cbs.ca",
        "tv.twitch.android.app",
        KICK,
        "com.valvesoftware.steamlink",
        TV_BRO,
        PLAY_STORE,
    };

    private static final String PREFS = "tela";
    // A lista de todos os apps roda em outro processo; este modo faz cada processo reler o arquivo.
    @SuppressWarnings("deprecation")
    private static final int MODO_PREFS = Context.MODE_MULTI_PROCESS;
    private static final String CHAVE_FIXADOS = "fixados";
    private static final String CHAVE_VERSAO = "versao_fixados";
    private static final String CHAVE_ULTIMO = "ultimo_app";

    private Atalhos() {}

    static List<String> fixados(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, MODO_PREFS);
        String salvo = p.getString(CHAVE_FIXADOS, null);
        List<String> lista = new ArrayList<>();
        if (salvo == null) {
            lista.addAll(Arrays.asList(PADRAO));
        } else if (!salvo.isEmpty()) {
            lista.addAll(Arrays.asList(salvo.split(",")));
        }
        if (p.getInt(CHAVE_VERSAO, 1) < 2) {
            // Versao 2: Configuracoes e HDMI ganharam fileira propria e saem dos favoritos.
            boolean mudou = lista.remove(CONFIG) | lista.remove(HDMI);
            p.edit().putInt(CHAVE_VERSAO, 2).apply();
            if (mudou) salvar(c, lista);
        }
        return lista;
    }

    static void salvar(Context c, List<String> lista) {
        StringBuilder sb = new StringBuilder();
        for (String s : lista) {
            if (sb.length() > 0) sb.append(',');
            sb.append(s);
        }
        SharedPreferences.Editor e = c.getSharedPreferences(PREFS, MODO_PREFS).edit();
        e.putString(CHAVE_FIXADOS, sb.toString());
        e.apply();
    }

    static boolean especial(String chave) {
        return chave.startsWith("@");
    }

    static Intent intent(Context c, String chave) {
        PackageManager pm = c.getPackageManager();
        Intent i;
        switch (chave) {
            case HDMI:
                i = new Intent(Intent.ACTION_MAIN);
                i.setComponent(new ComponentName(SELETOR_PACOTE, SELETOR_ATIVIDADE));
                break;
            case KICK:
                // Com o app Kick de TV instalado, abre ele; sem ele, abre o site no TV Bro.
                i = pm.getLeanbackLaunchIntentForPackage(KICK_APP);
                if (i == null) {
                    i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://kick.com"));
                    if (instalado(pm, TV_BRO)) i.setPackage(TV_BRO);
                }
                break;
            case CONFIG:
                i = new Intent(Settings.ACTION_SETTINGS);
                break;
            case CONFIG_ANTIGA:
                i = new Intent(Intent.ACTION_MAIN);
                i.setComponent(new ComponentName(HTC_CONFIG, HTC_CONFIG_ATIVIDADE));
                break;
            case IMAGEM:
                i = new Intent(Intent.ACTION_MAIN);
                i.setComponent(new ComponentName(CONFIG_TV, PAINEL_IMAGEM));
                break;
            case TODOS:
                return new Intent(c, TodosAppsActivity.class);
            default:
                i = pm.getLeanbackLaunchIntentForPackage(chave);
                if (i == null) i = pm.getLaunchIntentForPackage(chave);
                if (i == null) return null;
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        return i;
    }

    static boolean disponivel(Context c, String chave) {
        if (TODOS.equals(chave) || ADICIONAR.equals(chave)) return true;
        Intent i = intent(c, chave);
        return i != null && i.resolveActivity(c.getPackageManager()) != null;
    }

    static void abrir(Context a, String chave) {
        if (IMAGEM.equals(chave)) {
            abrirImagem(a);
            return;
        }
        Intent i = intent(a, chave);
        if (i == null) {
            Toast.makeText(a, "Este app nao esta mais instalado.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            a.startActivity(i);
            if (!especial(chave) || HDMI.equals(chave) || KICK.equals(chave)) {
                a.getSharedPreferences(PREFS, MODO_PREFS).edit().putString(CHAVE_ULTIMO, chave).apply();
            }
        } catch (Exception e) {
            Toast.makeText(a, "Nao foi possivel abrir.", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Volta para o ultimo app aberto (o video, a HDMI) e abre o painel de imagem por cima dele,
     * para ver o brilho e as cores mudando na hora.
     */
    static void abrirImagem(Context a) {
        final Intent painel = intent(a, IMAGEM);
        String ultimo = a.getSharedPreferences(PREFS, MODO_PREFS).getString(CHAVE_ULTIMO, null);
        Intent app = ultimo != null ? intent(a, ultimo) : null;
        try {
            if (app != null && app.resolveActivity(a.getPackageManager()) != null) {
                a.startActivity(app);
                // O painel entra depois que o app ja voltou para a frente; antes disso ele fica escondido atras.
                final Context ctx = a.getApplicationContext();
                new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                    try {
                        ctx.startActivity(painel);
                    } catch (Exception e) {
                        // Sem painel: pelo menos o app voltou.
                    }
                }, 900);
            } else {
                a.startActivity(painel);
            }
        } catch (Exception e) {
            Toast.makeText(a, "Nao foi possivel abrir o painel de imagem.", Toast.LENGTH_SHORT).show();
        }
    }

    static String nome(Context c, String chave) {
        switch (chave) {
            case HDMI: return "HDMI";
            case KICK: return "Kick";
            case CONFIG: return "Configurações";
            case CONFIG_ANTIGA: return "Configurações do projetor";
            case IMAGEM: return "Imagem";
            case TODOS: return "Todos os apps";
            case NETFLIX_TV: return "Netflix";
            case NETFLIX_CELULAR: return "Netflix (celular)";
            case ADICIONAR: return "Adicionar apps";
            default:
                try {
                    PackageManager pm = c.getPackageManager();
                    ApplicationInfo ai = pm.getApplicationInfo(chave, 0);
                    return pm.getApplicationLabel(ai).toString();
                } catch (Exception e) {
                    return chave;
                }
        }
    }

    /** Banner 16:9 do app, se ele tiver um (apps feitos para TV costumam ter). */
    static Drawable banner(Context c, String chave) {
        if (especial(chave)) return null;
        PackageManager pm = c.getPackageManager();
        try {
            Intent i = pm.getLeanbackLaunchIntentForPackage(chave);
            if (i != null) {
                Drawable d = pm.getActivityBanner(i);
                if (d != null) return d;
            }
            return pm.getApplicationBanner(chave);
        } catch (Exception e) {
            return null;
        }
    }

    static Drawable icone(Context c, String chave) {
        PackageManager pm = c.getPackageManager();
        String pacote = CONFIG.equals(chave) ? CONFIG_TV : chave;
        if (especial(pacote)) return null;
        try {
            return pm.getApplicationIcon(pacote);
        } catch (Exception e) {
            return null;
        }
    }

    /** Todos os apps que abrem pela tela inicial, mais os atalhos especiais, em ordem alfabetica. */
    static List<String> todosOsApps(final Context c) {
        PackageManager pm = c.getPackageManager();
        Set<String> pacotes = new LinkedHashSet<>();
        for (String cat : new String[] {Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            Intent q = new Intent(Intent.ACTION_MAIN).addCategory(cat);
            for (ResolveInfo r : pm.queryIntentActivities(q, 0)) {
                String p = r.activityInfo.packageName;
                // As Configuracoes do sistema ja aparecem como o atalho "Configuracoes".
                if (!p.equals(c.getPackageName()) && !p.equals(CONFIG_TV) && !p.equals(KICK_APP)) pacotes.add(p);
            }
        }
        List<String> lista = new ArrayList<>(pacotes);
        final Collator col = Collator.getInstance(new Locale("pt", "BR"));
        Collections.sort(lista, (a, b) -> col.compare(nome(c, a), nome(c, b)));
        List<String> resultado = new ArrayList<>();
        for (String s : new String[] {HDMI, KICK, CONFIG, CONFIG_ANTIGA, IMAGEM}) {
            if (disponivel(c, s)) resultado.add(s);
        }
        resultado.addAll(lista);
        return resultado;
    }

    private static boolean instalado(PackageManager pm, String pacote) {
        try {
            pm.getApplicationInfo(pacote, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}
