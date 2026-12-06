package com.hy320.telainicial;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;

/** Cores da tela inicial. O tema e a cor de destaque sao escolhidos em "Temas". */
final class Tema {
    static final int CLARO = 0;
    static final int VIDRO = 1;
    static final int ESCURO = 2;
    static final String[] NOMES_TEMAS = {"Claro", "Vidro", "Escuro"};

    static final String[] NOMES_CORES = {"Azul", "Verde", "Roxo", "Laranja", "Rosa", "Vermelho", "Ciano"};
    static final int[] CORES = {0xFF1A73E8, 0xFF1E8E3E, 0xFF8E24AA, 0xFFF57C00, 0xFFD81B60, 0xFFD93025, 0xFF00ACC1};

    private static final String PREFS = "tela";
    private static final String CHAVE_TEMA = "tema";
    private static final String CHAVE_COR = "cor";

    final int tipo;
    final int destaque;
    final boolean vidro;
    final int texto;
    final int textoSuave;
    final int borda;
    /** Fundo dos cartoes sem imagem propria (Todos os apps, Configuracoes, apps so com icone). */
    final int cartaoNeutro;
    /** Fundo atras de banners e icones. TRANSPARENT no tema Vidro. */
    final int fundoImagem;
    final int iconeEspecial;

    private Tema(int tipo, int indiceCor) {
        this.tipo = tipo;
        this.destaque = CORES[indiceCor];
        this.vidro = tipo == VIDRO;
        switch (tipo) {
            case VIDRO:
                texto = Color.WHITE;
                textoSuave = 0xF0FFFFFF;
                borda = 0x55FFFFFF;
                cartaoNeutro = 0x2EFFFFFF;
                fundoImagem = Color.TRANSPARENT;
                iconeEspecial = Color.WHITE;
                break;
            case ESCURO:
                texto = 0xFFF1F3F4;
                textoSuave = 0xFFC4C7CC;
                borda = 0xFF3C4043;
                cartaoNeutro = 0xFF303134;
                fundoImagem = 0xFF303134;
                iconeEspecial = 0xFFE8EAED;
                break;
            default:
                texto = 0xFF101114;
                textoSuave = 0xFF3C4043;
                borda = 0xFFC8CBD0;
                cartaoNeutro = 0xFFE8EAED;
                fundoImagem = Color.WHITE;
                iconeEspecial = 0xFF3C4043;
        }
    }

    static Tema atual(Context c) {
        SharedPreferences p = prefs(c);
        int t = p.getInt(CHAVE_TEMA, CLARO);
        int cor = p.getInt(CHAVE_COR, 0);
        if (t < 0 || t >= NOMES_TEMAS.length) t = CLARO;
        if (cor < 0 || cor >= CORES.length) cor = 0;
        return new Tema(t, cor);
    }

    static int indiceTema(Context c) { return atual(c).tipo; }

    static int indiceCor(Context c) {
        int cor = prefs(c).getInt(CHAVE_COR, 0);
        return cor >= 0 && cor < CORES.length ? cor : 0;
    }

    static void salvar(Context c, int tema, int cor) {
        prefs(c).edit().putInt(CHAVE_TEMA, tema).putInt(CHAVE_COR, cor).apply();
    }

    /** Identifica a combinacao atual, para a tela saber quando precisa se redesenhar. */
    String assinatura() { return tipo + ":" + destaque; }

    @SuppressWarnings("deprecation")
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_MULTI_PROCESS);
    }

    /** Fundo da tela. So gradientes: nao ocupa memoria com imagens. */
    Drawable fundoTela() {
        switch (tipo) {
            case VIDRO: {
                GradientDrawable base = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[] {misturar(destaque, Color.BLACK, 0.6f), 0xFF0A0E24, misturar(destaque, 0xFF0A0E24, 0.7f)});
                GradientDrawable brilho = new GradientDrawable();
                brilho.setGradientType(GradientDrawable.RADIAL_GRADIENT);
                brilho.setGradientRadius(1100);
                brilho.setGradientCenter(0.85f, 0.1f);
                brilho.setColors(new int[] {comAlfa(misturar(destaque, Color.WHITE, 0.25f), 0x66), Color.TRANSPARENT});
                GradientDrawable brilho2 = new GradientDrawable();
                brilho2.setGradientType(GradientDrawable.RADIAL_GRADIENT);
                brilho2.setGradientRadius(900);
                brilho2.setGradientCenter(0.1f, 0.95f);
                brilho2.setColors(new int[] {0x40B388FF, Color.TRANSPARENT});
                return new LayerDrawable(new Drawable[] {base, brilho, brilho2});
            }
            case ESCURO: {
                GradientDrawable g = new GradientDrawable();
                g.setColor(0xFF202124);
                return g;
            }
            default: {
                GradientDrawable g = new GradientDrawable();
                g.setColor(0xFFF8F9FA);
                return g;
            }
        }
    }

    /** Fundo de um cartao sem imagem (ou atras de um icone). */
    Drawable fundoCartao(int cor, float raio) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(raio);
        if (vidro && Color.alpha(cor) < 0xFF) {
            // Vidro: um pouco mais claro em cima, como luz batendo.
            g.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
            g.setColors(new int[] {0x40FFFFFF, 0x1AFFFFFF});
        } else {
            g.setColor(cor);
        }
        return g;
    }

    /** No tema Vidro o fundo e colorido: uma sombra escura deixa o texto legivel em cima dele. */
    void sombra(android.widget.TextView t) {
        if (vidro) t.setShadowLayer(8f, 0f, 2f, 0xCC000000);
    }

    /** Fundo redondo dos botoes do topo. */
    int fundoBotao() {
        return vidro ? 0x33FFFFFF : cartaoNeutro;
    }

    static int misturar(int a, int b, float t) {
        int r = (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t);
        int g = (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t);
        int bl = (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t);
        return Color.rgb(r, g, bl);
    }

    static int comAlfa(int cor, int alfa) {
        return (cor & 0x00FFFFFF) | (alfa << 24);
    }
}
