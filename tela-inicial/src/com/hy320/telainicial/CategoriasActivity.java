package com.hy320.telainicial;

import android.os.Bundle;
import android.view.View;

import java.util.List;

/** Painel lateral "Categorias": criar, renomear, ordenar, apagar e escolher os apps de cada fileira. */
public class CategoriasActivity extends Painel {
    private Tema tema;

    @Override
    protected void onCreate(Bundle salvo) {
        super.onCreate(salvo);
        tema = Tema.atual(this);
        montar(0);
    }

    @Override
    void montar(int focar) {
        lista.removeAllViews();
        lista.addView(titulo("Categorias"));
        lista.addView(dica("Cada categoria é uma fileira da tela inicial. Aperte OK numa categoria para mudar os apps, o nome ou a posição."));

        lista.addView(secao("Suas categorias"));
        List<Categorias.Categoria> cats = Categorias.carregar(this);
        View primeiro = null;
        for (int i = 0; i < cats.size(); i++) {
            final int indice = i;
            int n = cats.get(i).apps.size();
            String desc = n == 0 ? "Vazia" : n == 1 ? "1 app" : n + " apps";
            View linha = opcao(cats.get(i).nome, desc, null, "›", v -> acoes(indice, idx(v)));
            lista.addView(linha);
            if (primeiro == null) primeiro = linha;
        }
        View nova = opcao("+ Nova categoria", null, null, null, v -> criar());
        lista.addView(nova);
        focar(focar, primeiro != null ? primeiro : nova);
    }

    private void criar() {
        Dialogos.pedirNome(this, tema, "Nome da nova categoria", null, nome -> {
            List<Categorias.Categoria> cats = Categorias.carregar(this);
            cats.add(new Categorias.Categoria(nome));
            Categorias.salvar(this, cats);
            int posicao = lista.getChildCount() - 1;
            montar(posicao);
            // Ja pergunta quais apps entram nela.
            Dialogos.appsDaCategoria(this, tema, cats.size() - 1, () -> montar(posicao));
        });
    }

    private void acoes(final int indice, final int posicao) {
        final List<Categorias.Categoria> cats = Categorias.carregar(this);
        if (indice >= cats.size()) return;
        final String nome = cats.get(indice).nome;
        String[] itens = {"Escolher os apps", "Renomear", "Mover para cima", "Mover para baixo", "Apagar categoria"};
        Dialogos.novo(this, tema)
            .setTitle(nome)
            .setItems(itens, (d, qual) -> {
                switch (qual) {
                    case 0:
                        Dialogos.appsDaCategoria(this, tema, indice, () -> montar(posicao));
                        break;
                    case 1:
                        Dialogos.pedirNome(this, tema, "Novo nome", nome, novo -> {
                            cats.get(indice).nome = novo;
                            Categorias.salvar(this, cats);
                            montar(posicao);
                        });
                        break;
                    case 2:
                        if (indice > 0) {
                            cats.add(indice - 1, cats.remove(indice));
                            Categorias.salvar(this, cats);
                            montar(posicao - 1);
                        }
                        break;
                    case 3:
                        if (indice < cats.size() - 1) {
                            cats.add(indice + 1, cats.remove(indice));
                            Categorias.salvar(this, cats);
                            montar(posicao + 1);
                        }
                        break;
                    default:
                        Dialogos.novo(this, tema)
                            .setTitle("Apagar “" + nome + "”?")
                            .setMessage("Os apps continuam instalados e aparecem em Todos os apps.")
                            .setPositiveButton("Apagar", (x, y) -> {
                                cats.remove(indice);
                                Categorias.salvar(this, cats);
                                montar(posicao);
                            })
                            .setNegativeButton("Cancelar", null)
                            .show();
                }
            })
            .show();
    }
}
