package com.hy320.telainicial;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Um cartao 16:9 no estilo Android TV, com o nome do app embaixo. */
final class Bloco extends LinearLayout {
    final String chave;
    private final Tema tema;
    private final FrameLayout cartao;
    private final GradientDrawable moldura;
    private final TextView rotulo;
    private final boolean rotuloSempre;

    Bloco(Context c, Tema tema, String chave, int larguraPx, boolean rotuloSempre) {
        super(c);
        this.chave = chave;
        this.tema = tema;
        this.rotuloSempre = rotuloSempre;
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        setFocusable(true);
        setClickable(true);
        setLongClickable(true);
        setClipChildren(false);
        setClipToPadding(false);

        final float raio = dp(c, tema.vidro ? 14 : 8);
        int altura = larguraPx * 9 / 16;

        cartao = new FrameLayout(c);
        cartao.setBackground(fundo(chave, raio));
        cartao.setClipToOutline(true);
        cartao.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), raio);
            }
        });
        preencherCartao(c, chave, larguraPx, altura);

        // Moldura por cima da imagem: borda fina em repouso, cor de destaque quando em foco.
        moldura = new GradientDrawable();
        moldura.setCornerRadius(raio);
        moldura.setColor(Color.TRANSPARENT);
        moldura.setStroke((int) dp(c, 1), tema.borda);
        cartao.setForeground(moldura);
        addView(cartao, new LayoutParams(larguraPx, altura));

        rotulo = new TextView(c);
        rotulo.setText(Atalhos.nome(c, chave));
        rotulo.setTextColor(tema.textoSuave);
        rotulo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tema.sombra(rotulo);
        rotulo.setSingleLine(true);
        rotulo.setEllipsize(TextUtils.TruncateAt.END);
        rotulo.setGravity(Gravity.CENTER_HORIZONTAL);
        rotulo.setVisibility(rotuloSempre ? VISIBLE : INVISIBLE);
        LayoutParams lp = new LayoutParams(larguraPx, -2);
        lp.topMargin = (int) dp(c, 10);
        addView(rotulo, lp);

        setOnFocusChangeListener((v, temFoco) -> marcar(temFoco));
    }

    private void preencherCartao(Context c, String chave, int w, int h) {
        switch (chave) {
            case Atalhos.HDMI: {
                LinearLayout col = new LinearLayout(c);
                col.setOrientation(VERTICAL);
                col.setGravity(Gravity.CENTER);
                ImageView porta = new ImageView(c);
                porta.setImageResource(R.drawable.hdmi);
                porta.setScaleType(ImageView.ScaleType.FIT_CENTER);
                col.addView(porta, new LayoutParams(w * 40 / 100, h * 36 / 100));
                TextView t = new TextView(c);
                t.setText("HDMI");
                t.setTextColor(Color.WHITE);
                t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                t.setLetterSpacing(0.12f);
                t.setTextSize(TypedValue.COMPLEX_UNIT_PX, h * 0.16f);
                LayoutParams lp = new LayoutParams(-2, -2);
                lp.topMargin = h / 14;
                col.addView(t, lp);
                cartao.addView(col, new FrameLayout.LayoutParams(-1, -1));
                return;
            }
            case Atalhos.TODOS:
                adicionarIcone(c, R.drawable.grade_apps, h * 46 / 100);
                return;
            case Atalhos.CONFIG:
            case Atalhos.CONFIG_ANTIGA:
                adicionarIcone(c, R.drawable.engrenagem, h * 50 / 100);
                return;
            case Atalhos.IMAGEM:
                adicionarIcone(c, R.drawable.imagem, h * 50 / 100);
                return;
            case Atalhos.ADICIONAR: {
                TextView t = new TextView(c);
                t.setText("+");
                t.setTextColor(tema.iconeEspecial);
                t.setTextSize(TypedValue.COMPLEX_UNIT_PX, h * 0.5f);
                t.setGravity(Gravity.CENTER);
                cartao.addView(t, new FrameLayout.LayoutParams(-1, -1));
                return;
            }
            case Atalhos.KICK: {
                TextView t = new TextView(c);
                t.setText("KICK");
                t.setTextColor(Color.BLACK);
                t.setTypeface(Typeface.DEFAULT_BOLD);
                t.setTextSize(TypedValue.COMPLEX_UNIT_PX, h * 0.30f);
                t.setGravity(Gravity.CENTER);
                cartao.addView(t, new FrameLayout.LayoutParams(-1, -1));
                return;
            }
            default:
        }
        Drawable banner = Atalhos.banner(c, chave);
        if (banner != null) {
            ImageView iv = new ImageView(c);
            iv.setScaleType(ImageView.ScaleType.FIT_XY);
            // Copia no tamanho exato do cartao: o original pode ser bem maior e ocupar memoria.
            int fundoBanner = tema.fundoImagem == Color.TRANSPARENT ? Color.WHITE : tema.fundoImagem;
            iv.setImageBitmap(reduzir(banner, w, h, fundoBanner));
            cartao.addView(iv, new FrameLayout.LayoutParams(-1, -1));
            return;
        }
        Drawable icone = Atalhos.icone(c, chave);
        if (icone != null) {
            // Sem banner: monta uma arte que ocupa o cartao todo, com a cor do proprio icone.
            ImageView iv = new ImageView(c);
            iv.setScaleType(ImageView.ScaleType.FIT_XY);
            iv.setImageBitmap(arteCheia(icone, w, h));
            cartao.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        }
    }

    private void adicionarIcone(Context c, int recurso, int lado) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(recurso);
        iv.setColorFilter(tema.iconeEspecial, PorterDuff.Mode.SRC_IN);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        cartao.addView(iv, new FrameLayout.LayoutParams(lado, lado, Gravity.CENTER));
    }

    private Drawable fundo(String chave, float raio) {
        GradientDrawable g;
        switch (chave) {
            case Atalhos.HDMI:
                g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[] {Tema.misturar(tema.destaque, Color.WHITE, 0.25f), Tema.misturar(tema.destaque, Color.BLACK, 0.25f)});
                break;
            case Atalhos.KICK:
                g = new GradientDrawable();
                g.setColor(0xFF53FC18);
                break;
            case Atalhos.TODOS:
            case Atalhos.CONFIG:
            case Atalhos.CONFIG_ANTIGA:
            case Atalhos.IMAGEM:
            case Atalhos.ADICIONAR:
                return tema.fundoCartao(tema.cartaoNeutro, raio);
            default:
                if (tema.vidro) return tema.fundoCartao(tema.cartaoNeutro, raio);
                g = new GradientDrawable();
                g.setColor(tema.fundoImagem);
        }
        g.setCornerRadius(raio);
        return g;
    }

    void atualizarDestaque() {
        marcar(hasFocus() || isFocused());
    }

    private void marcar(boolean temFoco) {
        float escala = temFoco ? 1.1f : 1f;
        cartao.animate().scaleX(escala).scaleY(escala).translationZ(temFoco ? dp(getContext(), 10) : 0)
            .setDuration(130).start();
        int corFoco = tema.vidro ? Color.WHITE : tema.destaque;
        moldura.setStroke((int) dp(getContext(), temFoco ? 3 : 1), temFoco ? corFoco : tema.borda);
        rotulo.setTextColor(temFoco ? tema.texto : tema.textoSuave);
        rotulo.setTypeface(temFoco ? Typeface.create("sans-serif-medium", Typeface.NORMAL) : Typeface.DEFAULT);
        if (!rotuloSempre) rotulo.setVisibility(temFoco ? VISIBLE : INVISIBLE);
    }

    /**
     * Desenha a imagem em um bitmap do tamanho pedido, cortando as sobras como CENTER_CROP.
     * Com fundo solido usa RGB_565 (metade da memoria); com fundo transparente precisa de ARGB_8888.
     */
    private static Bitmap reduzir(Drawable d, int w, int h, int fundo) {
        boolean transparente = Color.alpha(fundo) < 0xFF;
        Bitmap bmp = Bitmap.createBitmap(w, h, transparente ? Bitmap.Config.ARGB_8888 : Bitmap.Config.RGB_565);
        Canvas canvas = new Canvas(bmp);
        if (!transparente) canvas.drawColor(fundo);
        int iw = d.getIntrinsicWidth() > 0 ? d.getIntrinsicWidth() : w;
        int ih = d.getIntrinsicHeight() > 0 ? d.getIntrinsicHeight() : h;
        float escala = Math.max((float) w / iw, (float) h / ih);
        int dw = Math.round(iw * escala);
        int dh = Math.round(ih * escala);
        int x = (w - dw) / 2;
        int y = (h - dh) / 2;
        d.setBounds(x, y, x + dw, y + dh);
        d.draw(canvas);
        return bmp;
    }

    /**
     * Arte 16:9 a partir do icone. Icone adaptativo: a camada de fundo cobre o cartao e o desenho
     * da frente fica grande no meio. Icone comum: o cartao ganha a cor da borda do icone (ou a cor
     * media dele) e o icone fica grande no centro.
     */
    private static Bitmap arteCheia(Drawable d, int w, int h) {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565);
        Canvas cv = new Canvas(bmp);
        if (d instanceof AdaptiveIconDrawable) {
            AdaptiveIconDrawable a = (AdaptiveIconDrawable) d;
            Drawable fundo = a.getBackground();
            Drawable frente = a.getForeground();
            cv.drawColor(Color.WHITE);
            if (fundo != null) {
                // Quadrado da largura do cartao, centralizado: cobre tudo.
                fundo.setBounds(0, (h - w) / 2, w, (h - w) / 2 + w);
                fundo.draw(cv);
            }
            if (frente != null) {
                // A frente tem 108 unidades, das quais so ~66 do meio tem desenho.
                int lado = h * 125 / 100;
                int x = (w - lado) / 2;
                int y = (h - lado) / 2;
                frente.setBounds(x, y, x + lado, y + lado);
                frente.draw(cv);
            }
            return bmp;
        }
        int[] cores = analisar(d);
        int cor = cores[0];
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[] {Tema.misturar(cor, Color.WHITE, 0.12f), Tema.misturar(cor, Color.BLACK, 0.12f)});
        g.setBounds(0, 0, w, h);
        g.draw(cv);
        // Icone quadrado e cheio: quase da altura do cartao (o fundo dele se mistura com o do cartao).
        int lado = cores[1] == 1 ? h * 88 / 100 : h * 70 / 100;
        int x = (w - lado) / 2;
        int y = (h - lado) / 2;
        d.setBounds(x, y, x + lado, y + lado);
        d.draw(cv);
        return bmp;
    }

    /** Devolve {cor de fundo sugerida, 1 se o icone e um quadrado cheio ou 0 se tem transparencia}. */
    private static int[] analisar(Drawable d) {
        final int n = 48;
        Bitmap a = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        d.setBounds(0, 0, n, n);
        d.draw(new Canvas(a));
        int[] px = new int[n * n];
        a.getPixels(px, 0, n, 0, 0, n, n);
        a.recycle();
        long r = 0, gr = 0, b = 0;
        int borda = 0, opacos = 0;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                boolean naBorda = i == 2 || j == 2 || i == n - 3 || j == n - 3;
                if (!naBorda) continue;
                borda++;
                int p = px[i * n + j];
                if (Color.alpha(p) > 200) {
                    opacos++;
                    r += Color.red(p); gr += Color.green(p); b += Color.blue(p);
                }
            }
        }
        if (opacos > borda * 7 / 10) {
            return new int[] {Color.rgb((int) (r / opacos), (int) (gr / opacos), (int) (b / opacos)), 1};
        }
        // Icone recortado (redondo, so o logo): usa a cor media do desenho, um pouco mais escura.
        r = 0; gr = 0; b = 0; opacos = 0;
        for (int p : px) {
            if (Color.alpha(p) > 200) {
                opacos++;
                r += Color.red(p); gr += Color.green(p); b += Color.blue(p);
            }
        }
        if (opacos == 0) return new int[] {0xFF3C4043, 0};
        int media = Color.rgb((int) (r / opacos), (int) (gr / opacos), (int) (b / opacos));
        return new int[] {Tema.misturar(media, Color.BLACK, 0.35f), 0};
    }

    static float dp(Context c, float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }
}
