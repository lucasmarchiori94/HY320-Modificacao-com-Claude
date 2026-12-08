package com.hy320.telainicial;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.List;

/** Monta fileiras (tela inicial) e grades (todos os apps) de blocos. */
final class Grade {
    interface Acoes {
        void abrir(Bloco b);
        void opcoes(Bloco b);
    }

    private Grade() {}

    /**
     * Ajuste da rolagem ao focar um cartao. O Android encosta o item na beirada da tela e ignora a
     * folga (padding) da rolagem; aqui o item para dentro da folga, com espaco para crescer sem corte.
     * Valores no eixo da rolagem: inicio/fim do item, posicao atual, tamanho da rolagem, folgas e
     * tamanho do conteudo.
     */
    /**
     * Posicao de rolagem em que o item fica inteiro dentro da folga, mexendo o minimo a partir de
     * "rolado". Usada depois que o foco muda, por cima da animacao do Android (que encosta na borda).
     */
    static int posicaoComFolga(int itemIni, int itemFim, int rolado, int tamanho,
                               int folgaIni, int folgaFim, int conteudo) {
        int min = itemFim - (tamanho - folgaFim);
        int max = itemIni - folgaIni;
        int s = Math.max(min, Math.min(rolado, max));
        int limite = Math.max(0, conteudo - (tamanho - folgaIni - folgaFim));
        return Math.max(0, Math.min(s, limite));
    }

    static int folgaNaRolagem(int delta, int itemIni, int itemFim, int rolado, int tamanho,
                              int folgaIni, int folgaFim, int conteudo) {
        int visIni = rolado + delta + folgaIni;
        int visFim = rolado + delta + tamanho - folgaFim;
        if (itemFim > visFim) delta += itemFim - visFim;
        else if (itemIni < visIni) delta -= visIni - itemIni;
        int max = Math.max(0, conteudo - (tamanho - folgaIni - folgaFim));
        return Math.max(-rolado, Math.min(delta, max - rolado));
    }

    /** Uma fileira horizontal, como no Android TV. O nome so aparece no item em foco. */
    static List<Bloco> fileira(Context c, LinearLayout destino, List<String> chaves, int larguraPx, Acoes acoes) {
        destino.removeAllViews();
        int espaco = (int) Bloco.dp(c, 18);
        Tema tema = Tema.atual(c);
        List<Bloco> blocos = new ArrayList<>();
        for (int i = 0; i < chaves.size(); i++) {
            Bloco b = novo(c, tema, chaves.get(i), larguraPx, false, acoes);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            if (i > 0) lp.leftMargin = espaco;
            destino.addView(b, lp);
            blocos.add(b);
        }
        return blocos;
    }

    /** Grade com varias linhas e o nome sempre visivel. */
    static List<Bloco> preencher(Context c, LinearLayout destino, List<String> chaves, int colunas,
                                 int larguraDisponivelPx, Acoes acoes) {
        destino.removeAllViews();
        int espaco = (int) Bloco.dp(c, 20);
        int largura = (larguraDisponivelPx - espaco * (colunas - 1)) / colunas;
        Tema tema = Tema.atual(c);
        List<Bloco> blocos = new ArrayList<>();
        LinearLayout linha = null;
        for (int i = 0; i < chaves.size(); i++) {
            if (i % colunas == 0) {
                linha = new LinearLayout(c);
                linha.setOrientation(LinearLayout.HORIZONTAL);
                linha.setClipChildren(false);
                linha.setClipToPadding(false);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                if (i > 0) lp.topMargin = (int) Bloco.dp(c, 14);
                destino.addView(linha, lp);
            }
            Bloco b = novo(c, tema, chaves.get(i), largura, true, acoes);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            if (i % colunas != 0) lp.leftMargin = espaco;
            linha.addView(b, lp);
            blocos.add(b);
        }
        return blocos;
    }

    private static Bloco novo(Context c, Tema tema, String chave, int largura, boolean rotuloSempre,
                              final Acoes acoes) {
        final Bloco b = new Bloco(c, tema, chave, largura, rotuloSempre);
        b.setOnClickListener(v -> acoes.abrir(b));
        b.setOnLongClickListener(v -> { acoes.opcoes(b); return true; });
        return b;
    }

    static void focar(List<Bloco> blocos, String chave) {
        if (blocos.isEmpty()) return;
        int indice = 0;
        if (chave != null) {
            for (int i = 0; i < blocos.size(); i++) {
                if (blocos.get(i).chave.equals(chave)) { indice = i; break; }
            }
        }
        focar(blocos, indice);
    }

    /** Foca pela posicao: a mesma chave pode aparecer em mais de uma fileira. */
    static void focar(List<Bloco> blocos, int indice) {
        if (blocos.isEmpty()) return;
        if (indice < 0 || indice >= blocos.size()) indice = 0;
        final View escolhido = blocos.get(indice);
        // Pede o foco depois que a tela termina de se montar; antes disso ele se perde.
        escolhido.post(() -> {
            escolhido.requestFocus();
            if (escolhido instanceof Bloco) ((Bloco) escolhido).atualizarDestaque();
        });
    }
}
