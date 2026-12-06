package com.hy320.telainicial;

import android.os.Bundle;
import android.view.View;

/** Painel lateral "Temas": escolhe o visual (Claro, Vidro, Escuro) e a cor de destaque. */
public class TemasActivity extends Painel {
    private int tema;
    private int cor;

    @Override
    protected void onCreate(Bundle salvo) {
        super.onCreate(salvo);
        tema = Tema.indiceTema(this);
        cor = Tema.indiceCor(this);
        montar(0);
    }

    @Override
    void montar(int focar) {
        lista.removeAllViews();
        lista.addView(titulo("Temas"));

        lista.addView(secao("Estilo"));
        View primeiro = null;
        for (int i = 0; i < Tema.NOMES_TEMAS.length; i++) {
            final int escolha = i;
            String desc = i == Tema.CLARO ? "Fundo branco" : i == Tema.VIDRO ? "Fundo colorido com cartões de vidro" : "Fundo cinza-escuro";
            View linha = opcao(Tema.NOMES_TEMAS[i], desc, null, i == tema ? "✓" : null, v -> aplicar(escolha, cor, idx(v)));
            lista.addView(linha);
            if (primeiro == null) primeiro = linha;
        }

        lista.addView(secao("Cor de destaque"));
        for (int i = 0; i < Tema.CORES.length; i++) {
            final int escolha = i;
            lista.addView(opcao(Tema.NOMES_CORES[i], null, Tema.CORES[i], i == cor ? "✓" : null,
                v -> aplicar(tema, escolha, idx(v))));
        }
        focar(focar, primeiro);
    }

    private void aplicar(int novoTema, int novaCor, int posicao) {
        tema = novoTema;
        cor = novaCor;
        Tema.salvar(this, tema, cor);
        montar(posicao);
    }
}
