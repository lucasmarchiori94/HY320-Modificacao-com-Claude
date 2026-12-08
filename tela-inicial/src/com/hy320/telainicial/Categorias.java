package com.hy320.telainicial;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * As fileiras da tela inicial: cada categoria tem um nome e uma lista de apps, tudo editavel.
 * Fica salvo como JSON nas preferencias "tela".
 */
final class Categorias {
    static final class Categoria {
        String nome;
        final List<String> apps = new ArrayList<>();
        Categoria(String nome) { this.nome = nome; }
    }

    private static final String PREFS = "tela";
    private static final String CHAVE = "categorias";
    private static final String CHAVE_CONHECIDOS = "apps_conhecidos";

    private Categorias() {}

    @SuppressWarnings("deprecation")
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_MULTI_PROCESS);
    }

    static List<Categoria> carregar(Context c) {
        String salvo = prefs(c).getString(CHAVE, null);
        List<Categoria> lista = new ArrayList<>();
        if (salvo != null) {
            try {
                JSONArray arr = new JSONArray(salvo);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    Categoria cat = new Categoria(o.getString("nome"));
                    JSONArray apps = o.getJSONArray("apps");
                    for (int j = 0; j < apps.length(); j++) cat.apps.add(apps.getString(j));
                    lista.add(cat);
                }
                trocarNetflix(c, lista);
                voltarNetflixCelular(c, lista);
                return lista;
            } catch (Exception e) {
                lista.clear();
            }
        }
        // Primeira vez: as quatro fileiras que ja existiam viram categorias editaveis.
        lista.add(nova("Apps favoritos", Atalhos.fixados(c)));
        lista.add(nova("Entradas e sistema", Arrays.asList(Atalhos.ENTRADAS)));
        lista.add(nova("Games e transmissão", Arrays.asList(Atalhos.GAMES)));
        lista.add(nova("Lojas", Arrays.asList(Atalhos.LOJAS)));
        salvar(c, lista);
        return lista;
    }

    /**
     * Uma vez so: com a Netflix de TV instalada, ela toma o lugar da Netflix de celular nos
     * favoritos, e a de celular vai para o fim da fileira.
     */
    private static void trocarNetflix(Context c, List<Categoria> lista) {
        SharedPreferences p = prefs(c);
        if (lista.isEmpty() || p.getBoolean("netflix_tv_trocada", false)) return;
        List<String> fav = lista.get(0).apps;
        int antiga = fav.indexOf(Atalhos.NETFLIX_CELULAR);
        if (antiga < 0 || !Atalhos.disponivel(c, Atalhos.NETFLIX_TV)) return;
        fav.remove(Atalhos.NETFLIX_TV);
        fav.set(antiga, Atalhos.NETFLIX_TV);
        fav.add(Atalhos.NETFLIX_CELULAR);
        salvar(c, lista);
        p.edit().putBoolean("netflix_tv_trocada", true).commit();
    }

    /**
     * Se a Netflix de TV foi removida (este projetor nao e certificado e ela da erro -13), a de
     * celular volta para o lugar que era dela em cada categoria.
     */
    private static void voltarNetflixCelular(Context c, List<Categoria> lista) {
        if (Atalhos.disponivel(c, Atalhos.NETFLIX_TV)) return;
        boolean mudou = false;
        for (Categoria cat : lista) {
            int tv = cat.apps.indexOf(Atalhos.NETFLIX_TV);
            if (tv < 0) continue;
            cat.apps.remove(Atalhos.NETFLIX_CELULAR);
            tv = cat.apps.indexOf(Atalhos.NETFLIX_TV);
            cat.apps.set(tv, Atalhos.NETFLIX_CELULAR);
            mudou = true;
        }
        if (mudou) salvar(c, lista);
    }

    private static Categoria nova(String nome, List<String> apps) {
        Categoria cat = new Categoria(nome);
        cat.apps.addAll(apps);
        return cat;
    }

    static void salvar(Context c, List<Categoria> lista) {
        JSONArray arr = new JSONArray();
        try {
            for (Categoria cat : lista) {
                JSONObject o = new JSONObject();
                o.put("nome", cat.nome);
                o.put("apps", new JSONArray(cat.apps));
                arr.put(o);
            }
        } catch (Exception e) {
            return;
        }
        prefs(c).edit().putString(CHAVE, arr.toString()).commit();
    }

    /** Nomes das categorias, para listas de escolha. */
    static String[] nomes(List<Categoria> lista) {
        String[] n = new String[lista.size()];
        for (int i = 0; i < n.length; i++) n[i] = lista.get(i).nome;
        return n;
    }

    /** Pacotes que abrem pela tela inicial (sem ordenar: e rapido). */
    static Set<String> instalados(Context c) {
        PackageManager pm = c.getPackageManager();
        Set<String> pacotes = new HashSet<>();
        for (String cat : new String[] {Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            Intent q = new Intent(Intent.ACTION_MAIN).addCategory(cat);
            for (ResolveInfo r : pm.queryIntentActivities(q, 0)) pacotes.add(r.activityInfo.packageName);
        }
        pacotes.remove(c.getPackageName());
        // O app do Kick ja aparece pelo cartao "Kick".
        pacotes.remove(Atalhos.KICK_APP);
        return pacotes;
    }

    /**
     * Apps instalados desde a ultima vez que a tela inicial olhou. Na primeira vez so anota
     * o que ja existe e nao devolve nada.
     */
    static List<String> novos(Context c) {
        SharedPreferences p = prefs(c);
        Set<String> agora = instalados(c);
        Set<String> conhecidos = p.getStringSet(CHAVE_CONHECIDOS, null);
        List<String> novos = new ArrayList<>();
        if (conhecidos == null) {
            p.edit().putStringSet(CHAVE_CONHECIDOS, agora).apply();
            return novos;
        }
        for (String s : agora) if (!conhecidos.contains(s)) novos.add(s);
        // Apps desinstalados saem da lista de conhecidos (se voltarem, perguntamos de novo).
        if (!novos.isEmpty() || !agora.containsAll(conhecidos)) {
            Set<String> manter = new HashSet<>(conhecidos);
            manter.retainAll(agora);
            p.edit().putStringSet(CHAVE_CONHECIDOS, manter).apply();
        }
        return novos;
    }

    static void marcarConhecido(Context c, String pacote) {
        SharedPreferences p = prefs(c);
        Set<String> s = new HashSet<>(p.getStringSet(CHAVE_CONHECIDOS, new HashSet<String>()));
        s.add(pacote);
        p.edit().putStringSet(CHAVE_CONHECIDOS, s).apply();
    }
}
