package com.hy320.telainicial;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;

/**
 * Painel de imagem em portugues. Fica na lateral direita, sem escurecer o video,
 * e muda os mesmos valores do painel "Picture" do sistema.
 * Setas esquerda/direita mudam o valor; OK tambem avanca nas opcoes; Voltar fecha.
 */
public class ImagemActivity extends Activity {
    private static final int TEXTO = 0xFFFFFFFF;
    private static final int TEXTO_SUAVE = 0xFFC4C7CC;
    private static final int FOCO = 0xFFE8EAED;
    private static final int ESCURO = 0xFF202124;

    private static final String[] MODOS = {"standard", "cinema", "vivid", "game", "computer", "hdr", "custom"};
    private static final String[] MODOS_PT = {"Padrão", "Cinema", "Vívido", "Jogo", "Computador", "HDR", "Personalizado"};
    private static final String[] GAMA = {"1.8", "2.0", "2.1", "2.2", "2.4"};
    private static final String[] TEMPERATURA = {"Padrão", "Fria", "Quente", "Usuário"};
    private static final String[] NIVEL = {"Desligado", "Baixo", "Médio", "Alto"};
    private static final String[] LIGA = {"Desligado", "Ligado"};

    private LinearLayout lista;
    private final ArrayList<Runnable> atualizar = new ArrayList<>();
    private boolean confirmarPadrao;

    @Override
    protected void onCreate(Bundle salvo) {
        super.onCreate(salvo);
        if (!Qualidade.ok() || Qualidade.ler(Qualidade.BRILHO) < 0) {
            abrirOriginal();
            return;
        }
        FrameLayout raiz = new FrameLayout(this);
        View fora = new View(this);
        fora.setOnClickListener(v -> finish());
        raiz.addView(fora, new FrameLayout.LayoutParams(-1, -1));

        ScrollView painel = new ScrollView(this);
        painel.setBackgroundColor(0xFF1E1F22);
        painel.setVerticalScrollBarEnabled(false);
        lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        lista.setPadding(dp(22), dp(28), dp(22), dp(28));
        painel.addView(lista);
        raiz.addView(painel, new FrameLayout.LayoutParams(dp(400), -1, Gravity.END));
        setContentView(raiz);
        montar();
    }

    private void montar() {
        lista.removeAllViews();
        atualizar.clear();
        TextView t = texto("Imagem", 26, TEXTO);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        lista.addView(t);
        lista.addView(dica("◀ ▶ muda o valor   •   Voltar fecha"));

        View primeiro = modo();
        lista.addView(primeiro);

        lista.addView(secao("Ajustes"));
        lista.addView(barra("Luz de fundo", Qualidade.LUZ));
        lista.addView(barra("Brilho", Qualidade.BRILHO));
        lista.addView(barra("Contraste", Qualidade.CONTRASTE));
        lista.addView(barra("Cor", Qualidade.COR));
        lista.addView(barra("Matiz", Qualidade.MATIZ));
        lista.addView(barra("Nitidez", Qualidade.NITIDEZ));
        lista.addView(escolha("Gama", Qualidade.GAMA, GAMA));
        lista.addView(escolha("Temperatura de cor", Qualidade.TEMPERATURA, TEMPERATURA));

        lista.addView(secao("Avançado"));
        lista.addView(escolha("Luz de fundo dinâmica", Qualidade.LUZ_DINAMICA, LIGA));
        lista.addView(escolha("Contraste dinâmico", Qualidade.DCI, NIVEL));
        lista.addView(escolha("Realce do preto", Qualidade.PRETO, NIVEL));
        lista.addView(escolha("Redução de ruído", Qualidade.TNR, NIVEL));
        lista.addView(escolha("Redução de chuvisco", Qualidade.SNR, NIVEL));

        lista.addView(secao("Outros"));
        lista.addView(botaoPadrao());
        lista.addView(botao("Painel original (inglês)", v -> abrirOriginal()));

        primeiro.post(primeiro::requestFocus);
    }

    // ---------- linhas ----------

    private View modo() {
        final ArrayList<String> modos = Qualidade.modos();
        final Linha l = new Linha("Modo de imagem");
        Runnable mostrar = () -> l.valor.setText(nomeModo(Qualidade.modo()));
        mostrar.run();
        atualizar.add(mostrar);
        l.mudar = passo -> {
            if (modos.isEmpty()) return;
            int i = Math.max(0, modos.indexOf(Qualidade.modo()));
            i = (i + passo + modos.size()) % modos.size();
            Qualidade.mudarModo(modos.get(i));
            // Cada modo tem seus proprios valores: atualiza todas as linhas.
            for (Runnable r : atualizar) r.run();
        };
        return l.raiz;
    }

    private View barra(String nome, final int indice) {
        final Linha l = new Linha(nome);
        final View cheio = new View(this);
        final View vazio = new View(this);
        LinearLayout trilho = new LinearLayout(this);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(3));
        g.setColor(0x44FFFFFF);
        trilho.setBackground(g);
        trilho.setClipToOutline(true);
        final GradientDrawable gc = new GradientDrawable();
        gc.setCornerRadius(dp(3));
        gc.setColor(0xFF8AB4F8);
        cheio.setBackground(gc);
        trilho.addView(cheio, new LinearLayout.LayoutParams(0, -1, 1));
        trilho.addView(vazio, new LinearLayout.LayoutParams(0, -1, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(6));
        lp.topMargin = dp(6);
        l.raiz.addView(trilho, lp);
        l.aoFocar = foco -> gc.setColor(foco ? 0xFF1A73E8 : 0xFF8AB4F8);

        final int[] atual = {0};
        Runnable mostrar = () -> {
            int v = Math.max(0, Math.min(100, Qualidade.ler(indice)));
            atual[0] = v;
            l.valor.setText(String.valueOf(v));
            ((LinearLayout.LayoutParams) cheio.getLayoutParams()).weight = Math.max(v, 0.001f);
            ((LinearLayout.LayoutParams) vazio.getLayoutParams()).weight = Math.max(100 - v, 0.001f);
            cheio.requestLayout();
        };
        mostrar.run();
        atualizar.add(mostrar);
        l.repete = true;
        l.mudar = passo -> {
            int v = Math.max(0, Math.min(100, atual[0] + passo));
            if (v == atual[0]) return;
            Qualidade.gravar(indice, v);
            mostrar.run();
        };
        return l.raiz;
    }

    private View escolha(String nome, final int indice, final String[] opcoes) {
        final Linha l = new Linha(nome);
        final int[] atual = {0};
        Runnable mostrar = () -> {
            int v = Qualidade.ler(indice);
            atual[0] = v;
            l.valor.setText(v >= 0 && v < opcoes.length ? opcoes[v] : String.valueOf(v));
        };
        mostrar.run();
        atualizar.add(mostrar);
        l.mudar = passo -> {
            int v = Math.max(0, atual[0]);
            v = (v + passo + opcoes.length) % opcoes.length;
            Qualidade.gravar(indice, v);
            mostrar.run();
        };
        return l.raiz;
    }

    private View botaoPadrao() {
        final Linha l = new Linha("Voltar ao padrão");
        l.valor.setText("");
        l.ok = () -> {
            if (!confirmarPadrao) {
                confirmarPadrao = true;
                l.valor.setText("OK de novo");
                return;
            }
            confirmarPadrao = false;
            l.valor.setText("");
            Qualidade.resetar();
            for (Runnable r : atualizar) r.run();
            Toast.makeText(this, "Imagem voltou ao padrão.", Toast.LENGTH_SHORT).show();
        };
        l.aoFocar = foco -> {
            if (!foco) {
                confirmarPadrao = false;
                l.valor.setText("");
            }
        };
        return l.raiz;
    }

    private View botao(String nome, final View.OnClickListener acao) {
        final Linha l = new Linha(nome);
        l.ok = () -> acao.onClick(l.raiz);
        return l.raiz;
    }

    private interface Passo { void mudar(int passo); }
    private interface Foco { void mudou(boolean foco); }

    /** Uma linha do painel: nome a esquerda, valor a direita, fundo claro quando focada. */
    private final class Linha {
        final LinearLayout raiz = new LinearLayout(ImagemActivity.this);
        final TextView nome;
        final TextView valor;
        Passo mudar;
        Runnable ok;
        Foco aoFocar;
        boolean repete;

        Linha(String texto) {
            raiz.setOrientation(LinearLayout.VERTICAL);
            raiz.setPadding(dp(14), dp(9), dp(14), dp(10));
            raiz.setFocusable(true);
            raiz.setClickable(true);
            final GradientDrawable fundo = new GradientDrawable();
            fundo.setCornerRadius(dp(10));
            fundo.setColor(Color.TRANSPARENT);
            raiz.setBackground(fundo);

            LinearLayout topo = new LinearLayout(ImagemActivity.this);
            topo.setGravity(Gravity.CENTER_VERTICAL);
            nome = texto(texto, 18, TEXTO);
            valor = texto("", 18, TEXTO);
            topo.addView(nome, new LinearLayout.LayoutParams(0, -2, 1f));
            topo.addView(valor);
            raiz.addView(topo);

            raiz.setOnFocusChangeListener((v, foco) -> {
                fundo.setColor(foco ? FOCO : Color.TRANSPARENT);
                nome.setTextColor(foco ? ESCURO : TEXTO);
                valor.setTextColor(foco ? ESCURO : TEXTO);
                valor.setText(seta(valor.getText().toString(), foco && mudar != null));
                if (aoFocar != null) aoFocar.mudou(foco);
            });
            raiz.setOnKeyListener((v, codigo, ev) -> {
                if (ev.getAction() != KeyEvent.ACTION_DOWN) return false;
                if (mudar != null && (codigo == KeyEvent.KEYCODE_DPAD_LEFT || codigo == KeyEvent.KEYCODE_DPAD_RIGHT)) {
                    if (!repete && ev.getRepeatCount() > 0) return true;
                    int passo = codigo == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : -1;
                    // Segurando a seta a barra anda mais rapido.
                    if (repete && ev.getRepeatCount() > 6) passo *= 3;
                    mudar.mudar(passo);
                    valor.setText(seta(valor.getText().toString(), raiz.hasFocus()));
                    return true;
                }
                return false;
            });
            raiz.setOnClickListener(v -> {
                if (ok != null) ok.run();
                else if (mudar != null && !repete) {
                    mudar.mudar(1);
                    valor.setText(seta(valor.getText().toString(), raiz.hasFocus()));
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = dp(2);
            raiz.setLayoutParams(lp);
        }
    }

    /** Mostra "◀ valor ▶" na linha focada, para lembrar que as setas mudam o valor. */
    private static String seta(String s, boolean com) {
        String limpo = s.replace("◀ ", "").replace(" ▶", "");
        if (!com || limpo.isEmpty()) return limpo;
        return "◀ " + limpo + " ▶";
    }

    private static String nomeModo(String m) {
        for (int i = 0; i < MODOS.length; i++) if (MODOS[i].equals(m)) return MODOS_PT[i];
        return m == null || m.isEmpty() ? "?" : m;
    }

    // ---------- texto ----------

    private TextView secao(String s) {
        TextView t = texto(s, 13, TEXTO_SUAVE);
        t.setAllCaps(true);
        t.setLetterSpacing(0.08f);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setPadding(dp(14), dp(18), 0, dp(4));
        return t;
    }

    private TextView dica(String s) {
        TextView t = texto(s, 14, TEXTO_SUAVE);
        t.setPadding(0, dp(4), 0, dp(10));
        return t;
    }

    private TextView texto(String s, int sp, int cor) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(cor);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        return t;
    }

    private int dp(float v) {
        return (int) Bloco.dp(this, v);
    }

    private void abrirOriginal() {
        try {
            Intent i = Atalhos.intent(this, Atalhos.IMAGEM);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "Nao foi possivel abrir o painel de imagem.", Toast.LENGTH_SHORT).show();
        }
        finish();
    }
}
