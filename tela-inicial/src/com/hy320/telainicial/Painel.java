package com.hy320.telainicial;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Painel lateral escuro (Temas, Categorias), no jeito dos paineis do Android TV. */
abstract class Painel extends Activity {
    static final int TEXTO = 0xFFFFFFFF;
    static final int TEXTO_SUAVE = 0xFFC4C7CC;
    private static final int FOCO = 0xFFE8EAED;

    LinearLayout lista;

    @Override
    protected void onCreate(Bundle salvo) {
        super.onCreate(salvo);
        FrameLayout raiz = new FrameLayout(this);
        // Escurece um pouco o que esta atras, para o painel se destacar.
        raiz.setBackgroundColor(0x66000000);
        View fora = new View(this);
        fora.setOnClickListener(v -> finish());
        raiz.addView(fora, new FrameLayout.LayoutParams(-1, -1));

        ScrollView painel = new ScrollView(this);
        painel.setBackgroundColor(0xFC1E1F22);
        painel.setVerticalScrollBarEnabled(false);
        lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        int p = dp(28);
        lista.setPadding(p, dp(40), p, dp(32));
        painel.addView(lista);
        raiz.addView(painel, new FrameLayout.LayoutParams(dp(420), -1, Gravity.END));
        setContentView(raiz);
    }

    /** Refaz o conteudo e devolve o foco para a linha na posicao pedida. */
    abstract void montar(int focar);

    void focar(int posicao, View padrao) {
        View alvo = posicao > 0 && posicao < lista.getChildCount() ? lista.getChildAt(posicao) : null;
        if (alvo == null || !alvo.isFocusable()) alvo = padrao;
        if (alvo == null) return;
        final View f = alvo;
        f.post(f::requestFocus);
    }

    int idx(View v) {
        return lista.indexOfChild(v);
    }

    TextView titulo(String s) {
        TextView t = texto(s, 28, TEXTO);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    TextView secao(String s) {
        TextView t = texto(s, 14, TEXTO_SUAVE);
        t.setAllCaps(true);
        t.setLetterSpacing(0.08f);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setPadding(dp(12), dp(26), 0, dp(8));
        return t;
    }

    TextView dica(String s) {
        TextView t = texto(s, 15, TEXTO_SUAVE);
        t.setPadding(0, dp(8), 0, 0);
        t.setLineSpacing(0, 1.15f);
        return t;
    }

    View opcao(String nome, String descricao, Integer amostra, String marca, View.OnClickListener acao) {
        final LinearLayout linha = new LinearLayout(this);
        linha.setOrientation(LinearLayout.HORIZONTAL);
        linha.setGravity(Gravity.CENTER_VERTICAL);
        linha.setPadding(dp(14), dp(12), dp(14), dp(12));
        linha.setFocusable(true);
        linha.setClickable(true);
        final GradientDrawable fundo = new GradientDrawable();
        fundo.setCornerRadius(dp(10));
        fundo.setColor(Color.TRANSPARENT);
        linha.setBackground(fundo);

        if (amostra != null) {
            View bola = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(amostra);
            g.setStroke(dp(2), 0x88FFFFFF);
            bola.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(28), dp(28));
            lp.rightMargin = dp(16);
            linha.addView(bola, lp);
        }

        LinearLayout textos = new LinearLayout(this);
        textos.setOrientation(LinearLayout.VERTICAL);
        final TextView t = texto(nome, 20, TEXTO);
        textos.addView(t);
        final TextView d = descricao != null ? texto(descricao, 15, TEXTO_SUAVE) : null;
        if (d != null) textos.addView(d);
        linha.addView(textos, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView m = texto(marca != null ? marca : "", 22, TEXTO);
        linha.addView(m);

        linha.setOnFocusChangeListener((v, foco) -> {
            fundo.setColor(foco ? FOCO : Color.TRANSPARENT);
            t.setTextColor(foco ? 0xFF202124 : TEXTO);
            m.setTextColor(foco ? 0xFF202124 : TEXTO);
            if (d != null) d.setTextColor(foco ? 0xFF3C4043 : TEXTO_SUAVE);
        });
        linha.setOnClickListener(acao);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(2);
        linha.setLayoutParams(lp);
        return linha;
    }

    TextView texto(String s, int sp, int cor) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(cor);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        return t;
    }

    int dp(float v) {
        return (int) Bloco.dp(this, v);
    }
}
