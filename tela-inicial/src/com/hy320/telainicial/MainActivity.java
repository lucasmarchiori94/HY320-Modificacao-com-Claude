package com.hy320.telainicial;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Tela inicial no estilo Android TV. Cada fileira e uma categoria editavel (botao Categorias,
 * ou segurar OK num app).
 */
public class MainActivity extends Activity implements Grade.Acoes {
    private static final Locale PT_BR = new Locale("pt", "BR");

    private Tema tema;
    private TextView hora;
    private TextView data;
    private LinearLayout conteudo;
    /** Para cada fileira na tela, o indice da categoria que ela mostra. */
    private final Map<View, Integer> categoriaDaFileira = new HashMap<>();
    private boolean perguntando;
    private final List<Bloco> blocos = new ArrayList<>();
    private int focado = 0;
    /** Botoes redondos do topo (Imagem, Categorias, Temas, engrenagem). */
    private final List<View> botoesTopo = new ArrayList<>();
    /** Botao do topo que estava em foco ao sair da tela; -1 quando o foco estava num app. */
    private int botaoFocado = -1;
    private int margem;
    private int larguraCartao;

    private final BroadcastReceiver relogio = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { atualizarRelogio(); }
    };

    @Override
    protected void onCreate(Bundle salvo) {
        super.onCreate(salvo);
        Vigia.iniciar(this);
        tema = Tema.atual(this);
        margem = (int) Bloco.dp(this, 56);
        larguraCartao = (int) Bloco.dp(this, 168);

        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setBackground(tema.fundoTela());
        raiz.setPadding(0, (int) Bloco.dp(this, 26), 0, 0);
        raiz.setClipChildren(false);
        raiz.addView(barraDoTopo());

        // As fileiras rolam na vertical; a barra do topo (relogio e botoes) fica parada.
        ScrollView coluna = new Coluna(this);
        coluna.setVerticalScrollBarEnabled(false);
        coluna.setClipToPadding(false);
        coluna.setPadding(0, 0, 0, (int) Bloco.dp(this, 24));
        coluna.setVerticalFadingEdgeEnabled(true);
        coluna.setFadingEdgeLength((int) Bloco.dp(this, 56));
        conteudo = new LinearLayout(this);
        conteudo.setOrientation(LinearLayout.VERTICAL);
        conteudo.setClipChildren(false);
        conteudo.setClipToPadding(false);
        coluna.addView(conteudo);
        raiz.addView(coluna, new LinearLayout.LayoutParams(-1, 0, 1f));

        setContentView(raiz);
    }

    private View barraDoTopo() {
        LinearLayout barra = new LinearLayout(this);
        barra.setOrientation(LinearLayout.HORIZONTAL);
        barra.setGravity(Gravity.CENTER_VERTICAL);
        barra.setPadding(margem, 0, margem, 0);
        // O botao em foco cresce um pouco; sem isso a borda direita dele fica cortada.
        barra.setClipChildren(false);
        barra.setClipToPadding(false);

        TextView inicio = new TextView(this);
        inicio.setText("Início");
        inicio.setTextColor(tema.texto);
        inicio.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        inicio.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        tema.sombra(inicio);
        barra.addView(inicio, new LinearLayout.LayoutParams(0, -2, 1f));

        LinearLayout relogioCol = new LinearLayout(this);
        relogioCol.setOrientation(LinearLayout.VERTICAL);
        relogioCol.setGravity(Gravity.END);
        hora = new TextView(this);
        hora.setTextColor(tema.texto);
        hora.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        tema.sombra(hora);
        relogioCol.addView(hora);
        data = new TextView(this);
        data.setTextColor(tema.textoSuave);
        data.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tema.sombra(data);
        relogioCol.addView(data);
        barra.addView(relogioCol);

        barra.addView(botaoRedondo(R.drawable.imagem, "Imagem",
            v -> Atalhos.abrir(this, Atalhos.IMAGEM), 28));
        barra.addView(botaoRedondo(R.drawable.categorias, "Categorias",
            v -> startActivity(new Intent(this, CategoriasActivity.class)), 14));
        barra.addView(botaoRedondo(R.drawable.paleta, "Temas",
            v -> startActivity(new Intent(this, TemasActivity.class)), 14));
        barra.addView(botaoRedondo(R.drawable.engrenagem, "Configurações do projetor",
            v -> Atalhos.abrir(this, Atalhos.CONFIG_ANTIGA), 14));
        return barra;
    }

    private View botaoRedondo(int icone, String descricao, View.OnClickListener acao, int margemEsqDp) {
        final int lado = (int) Bloco.dp(this, 44);
        final FrameLayout botao = new FrameLayout(this);
        final GradientDrawable circulo = new GradientDrawable();
        circulo.setShape(GradientDrawable.OVAL);
        circulo.setColor(tema.fundoBotao());
        if (tema.vidro) circulo.setStroke((int) Bloco.dp(this, 1), tema.borda);
        botao.setBackground(circulo);
        botao.setFocusable(true);
        botao.setClickable(true);
        botao.setContentDescription(descricao);
        final ImageView iv = new ImageView(this);
        iv.setImageResource(icone);
        iv.setColorFilter(tema.iconeEspecial, PorterDuff.Mode.SRC_IN);
        int i = (int) Bloco.dp(this, 24);
        botao.addView(iv, new FrameLayout.LayoutParams(i, i, Gravity.CENTER));
        final int corFoco = tema.vidro ? 0xFFFFFFFF : tema.destaque;
        final int iconeFoco = tema.vidro ? tema.destaque : 0xFFFFFFFF;
        botao.setOnFocusChangeListener((v, foco) -> {
            circulo.setColor(foco ? corFoco : tema.fundoBotao());
            iv.setColorFilter(foco ? iconeFoco : tema.iconeEspecial, PorterDuff.Mode.SRC_IN);
            botao.animate().scaleX(foco ? 1.12f : 1f).scaleY(foco ? 1.12f : 1f).setDuration(120).start();
        });
        botao.setOnClickListener(acao);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(lado, lado);
        lp.leftMargin = (int) Bloco.dp(this, margemEsqDp);
        botao.setLayoutParams(lp);
        botoesTopo.add(botao);
        return botao;
    }

    private TextView tituloDeSecao(String texto, int margemTopoDp) {
        TextView t = new TextView(this);
        t.setText(texto);
        t.setTextColor(tema.texto);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        tema.sombra(t);
        t.setPadding(margem, (int) Bloco.dp(this, margemTopoDp), margem, 0);
        return t;
    }

    private LinearLayout novaFileira(LinearLayout destino) {
        HorizontalScrollView rolagem = new Fileira(this);
        rolagem.setHorizontalScrollBarEnabled(false);
        rolagem.setClipChildren(false);
        rolagem.setClipToPadding(false);
        int folga = (int) Bloco.dp(this, 14);
        // Folga nas duas pontas: o ultimo cartao para antes da beirada da tela, sem cortar.
        rolagem.setPadding(margem, folga, margem, 0);
        // A borda esmaecida faz a rolagem parar antes da beirada, sem cortar o cartao em foco.
        rolagem.setHorizontalFadingEdgeEnabled(true);
        rolagem.setFadingEdgeLength(margem);
        LinearLayout fileira = new LinearLayout(this);
        fileira.setOrientation(LinearLayout.HORIZONTAL);
        fileira.setClipChildren(false);
        fileira.setClipToPadding(false);
        rolagem.addView(fileira);
        destino.addView(rolagem, new LinearLayout.LayoutParams(-1, -2));
        return fileira;
    }

    /** Rolagem horizontal que reserva espaco nas pontas sem desenhar o esmaecimento. */
    private static final class Fileira extends HorizontalScrollView {
        Fileira(Context c) { super(c); }
        @Override protected int computeScrollDeltaToGetChildRectOnScreen(android.graphics.Rect r) {
            int d = super.computeScrollDeltaToGetChildRectOnScreen(r);
            if (getChildCount() == 0) return d;
            return Grade.folgaNaRolagem(d, r.left, r.right, getScrollX(), getWidth(),
                getPaddingLeft(), getPaddingRight(), getChildAt(0).getWidth());
        }
        @Override public void requestChildFocus(View filho, View focado) {
            super.requestChildFocus(filho, focado);
            if (focado == null) return;
            // Depois da animacao padrao (que encosta o cartao na beirada), corrige para dentro da folga.
            post(() -> {
                if (getChildCount() == 0 || !focado.isAttachedToWindow()) return;
                android.graphics.Rect r = new android.graphics.Rect();
                focado.getDrawingRect(r);
                offsetDescendantRectToMyCoords(focado, r);
                int alvo = Grade.posicaoComFolga(r.left, r.right, getScrollX(), getWidth(),
                    getPaddingLeft(), getPaddingRight(), getChildAt(0).getWidth());
                if (alvo != getScrollX()) smoothScrollTo(alvo, 0);
            });
        }
        @Override public boolean arrowScroll(int direcao) {
            // No ultimo cartao da fileira, seta para o lado nao faz nada (o Android rolaria de volta
            // e cortaria o cartao, ou pularia para outra fileira).
            View atual = findFocus();
            if (atual != null && android.view.FocusFinder.getInstance().findNextFocus(this, atual, direcao) == null) {
                return true;
            }
            return super.arrowScroll(direcao);
        }
        @Override protected float getLeftFadingEdgeStrength() { return 0f; }
        @Override protected float getRightFadingEdgeStrength() { return 0f; }
    }

    /** Rolagem vertical que deixa o titulo da fileira em foco a mostra, sem esmaecer nada. */
    private static final class Coluna extends ScrollView {
        Coluna(Context c) { super(c); }
        @Override public boolean arrowScroll(int direcao) {
            // Na ultima fileira, seta para baixo nao rola de volta para cima. (Para cima segue
            // normal: da primeira fileira o foco sobe para os botoes do topo.)
            View atual = findFocus();
            if (direcao == View.FOCUS_DOWN && atual != null && android.view.FocusFinder.getInstance().findNextFocus(this, atual, direcao) == null) {
                return true;
            }
            return super.arrowScroll(direcao);
        }
        @Override protected float getTopFadingEdgeStrength() { return 0f; }
        @Override protected float getBottomFadingEdgeStrength() { return 0f; }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!tema.assinatura().equals(Tema.atual(this).assinatura())) {
            // O tema mudou na tela de Temas: refaz a tela com as cores novas.
            recreate();
            return;
        }
        atualizarRelogio();
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(relogio, f);
        montar();
        perguntarAppsNovos();
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            unregisterReceiver(relogio);
        } catch (IllegalArgumentException naoRegistrado) {
            // onResume saiu cedo para recriar a tela.
        }
        // Guarda onde o foco estava, para voltar ao mesmo lugar (app ou botao do topo).
        View v = getCurrentFocus();
        if (v instanceof Bloco) {
            focado = blocos.indexOf(v);
            botaoFocado = -1;
        } else if (botoesTopo.contains(v)) {
            botaoFocado = botoesTopo.indexOf(v);
        }
    }

    @Override
    public void onBackPressed() {
        // Na tela inicial o Voltar nao faz nada.
    }

    private void atualizarRelogio() {
        Date agora = new Date();
        hora.setText(new SimpleDateFormat("HH:mm", PT_BR).format(agora));
        String d = new SimpleDateFormat("EEEE, d 'de' MMMM", PT_BR).format(agora);
        data.setText(d.substring(0, 1).toUpperCase(PT_BR) + d.substring(1));
    }

    private void montar() {
        conteudo.removeAllViews();
        categoriaDaFileira.clear();
        blocos.clear();
        List<Categorias.Categoria> cats = Categorias.carregar(this);
        for (int i = 0; i < cats.size(); i++) {
            List<String> apps = disponiveis(cats.get(i).apps);
            // "Todos os apps" fica sempre no fim da primeira fileira.
            if (i == 0) apps.add(Atalhos.TODOS);
            if (apps.isEmpty()) apps.add(Atalhos.ADICIONAR);
            conteudo.addView(tituloDeSecao(cats.get(i).nome, i == 0 ? 14 : 18));
            LinearLayout fileira = novaFileira(conteudo);
            categoriaDaFileira.put(fileira, i);
            blocos.addAll(Grade.fileira(this, fileira, apps, larguraCartao, this));
        }
        if (cats.isEmpty()) {
            conteudo.addView(tituloDeSecao("Apps", 14));
            blocos.addAll(Grade.fileira(this, novaFileira(conteudo),
                new ArrayList<>(Arrays.asList(Atalhos.TODOS)), larguraCartao, this));
        }
        if (botaoFocado >= 0 && botaoFocado < botoesTopo.size()) {
            final View b = botoesTopo.get(botaoFocado);
            b.post(b::requestFocus);
        } else {
            Grade.focar(blocos, focado);
        }
    }

    /** Se apareceu app novo desde a ultima vez, pergunta em qual categoria ele entra. */
    private void perguntarAppsNovos() {
        if (perguntando) return;
        List<String> novos = Categorias.novos(this);
        if (novos.isEmpty()) return;
        perguntando = true;
        Dialogos.appNovo(this, tema, novos.get(0), () -> {
            perguntando = false;
            montar();
            perguntarAppsNovos();
        });
    }

    private List<String> disponiveis(List<String> chaves) {
        List<String> lista = new ArrayList<>();
        for (String s : chaves) {
            if (Atalhos.disponivel(this, s)) lista.add(s);
        }
        return lista;
    }

    private int categoriaDe(Bloco b) {
        Integer i = categoriaDaFileira.get((View) b.getParent());
        return i == null ? -1 : i;
    }

    @Override
    public void abrir(Bloco b) {
        focado = blocos.indexOf(b);
        if (Atalhos.ADICIONAR.equals(b.chave)) {
            Dialogos.appsDaCategoria(this, tema, categoriaDe(b), this::montar);
            return;
        }
        Atalhos.abrir(this, b.chave);
    }

    @Override
    public void opcoes(final Bloco b) {
        final int indice = categoriaDe(b);
        if (indice < 0 || Atalhos.TODOS.equals(b.chave) || Atalhos.ADICIONAR.equals(b.chave)) {
            abrir(b);
            return;
        }
        final List<Categorias.Categoria> cats = Categorias.carregar(this);
        if (indice >= cats.size()) return;
        final List<String> lista = cats.get(indice).apps;
        // Tira da lista os apps que ja nao existem, para mover pela ordem que aparece na tela.
        lista.removeIf(s -> !Atalhos.disponivel(this, s));
        final int pos = lista.indexOf(b.chave);
        if (pos < 0) return;
        String[] itens = {"Mover para a esquerda", "Mover para a direita",
            "Escolher categorias deste app", "Tirar de \u201c" + cats.get(indice).nome + "\u201d"};
        Dialogos.novo(this, tema)
            .setTitle(Atalhos.nome(this, b.chave))
            .setItems(itens, (d, qual) -> {
                int atual = blocos.indexOf(b);
                if (qual == 0 && pos > 0) {
                    lista.add(pos - 1, lista.remove(pos));
                    focado = atual - 1;
                } else if (qual == 1 && pos < lista.size() - 1) {
                    lista.add(pos + 1, lista.remove(pos));
                    focado = atual + 1;
                } else if (qual == 2) {
                    focado = atual;
                    Dialogos.categoriasDoApp(this, tema, b.chave, this::montar);
                    return;
                } else if (qual == 3) {
                    lista.remove(pos);
                    focado = Math.max(0, atual - 1);
                } else {
                    return;
                }
                Categorias.salvar(this, cats);
                montar();
            })
            .show();
    }
}
