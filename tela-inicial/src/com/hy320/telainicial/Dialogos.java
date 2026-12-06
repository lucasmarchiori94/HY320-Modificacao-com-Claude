package com.hy320.telainicial;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputType;
import android.util.TypedValue;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Janelas de escolha usadas pela tela inicial, pela lista de apps e pelo painel de categorias. */
final class Dialogos {
    interface ComTexto { void ok(String texto); }

    private Dialogos() {}

    static int estilo(Tema t) {
        return t.tipo == Tema.CLARO
            ? android.R.style.Theme_Material_Light_Dialog_Alert
            : android.R.style.Theme_Material_Dialog_Alert;
    }

    static AlertDialog.Builder novo(Activity a, Tema t) {
        return new AlertDialog.Builder(a, estilo(t));
    }

    /** Caixa para digitar um nome (abre o teclado da tela ao apertar OK no campo). */
    static void pedirNome(Activity a, Tema t, String titulo, String inicial, final ComTexto acao) {
        final EditText campo = new EditText(a);
        campo.setSingleLine(true);
        campo.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        campo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        if (inicial != null) {
            campo.setText(inicial);
            campo.setSelection(inicial.length());
        }
        FrameLayout caixa = new FrameLayout(a);
        int p = (int) Bloco.dp(a, 24);
        caixa.setPadding(p, p / 2, p, 0);
        caixa.addView(campo);
        AlertDialog d = novo(a, t)
            .setTitle(titulo)
            .setView(caixa)
            .setPositiveButton("Salvar", (x, y) -> {
                String nome = campo.getText().toString().trim();
                if (nome.isEmpty()) {
                    Toast.makeText(a, "O nome ficou vazio.", Toast.LENGTH_SHORT).show();
                } else {
                    acao.ok(nome);
                }
            })
            .setNegativeButton("Cancelar", null)
            .create();
        d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        d.show();
        campo.requestFocus();
    }

    /** Marca em quais categorias um app aparece (pode ser mais de uma). */
    static void categoriasDoApp(final Activity a, final Tema t, final String chave, final Runnable depois) {
        final List<Categorias.Categoria> lista = Categorias.carregar(a);
        final boolean[] marcadas = new boolean[lista.size()];
        for (int i = 0; i < marcadas.length; i++) marcadas[i] = lista.get(i).apps.contains(chave);
        novo(a, t)
            .setTitle("Categorias de " + Atalhos.nome(a, chave))
            .setMultiChoiceItems(Categorias.nomes(lista), marcadas, (d, qual, sim) -> marcadas[qual] = sim)
            .setPositiveButton("Salvar", (d, x) -> {
                for (int i = 0; i < marcadas.length; i++) {
                    List<String> apps = lista.get(i).apps;
                    if (marcadas[i] && !apps.contains(chave)) apps.add(chave);
                    if (!marcadas[i]) apps.remove(chave);
                }
                Categorias.salvar(a, lista);
                if (depois != null) depois.run();
            })
            .setNeutralButton("Nova categoria", (d, x) -> pedirNome(a, t, "Nome da nova categoria", null, nome -> {
                List<Categorias.Categoria> atual = Categorias.carregar(a);
                Categorias.Categoria cat = new Categorias.Categoria(nome);
                cat.apps.add(chave);
                atual.add(cat);
                Categorias.salvar(a, atual);
                if (depois != null) depois.run();
            }))
            .setNegativeButton("Cancelar", null)
            .show();
    }

    /** Marca quais apps ficam dentro de uma categoria. */
    static void appsDaCategoria(final Activity a, final Tema t, final int indice, final Runnable depois) {
        final List<Categorias.Categoria> lista = Categorias.carregar(a);
        if (indice < 0 || indice >= lista.size()) return;
        final Categorias.Categoria cat = lista.get(indice);
        final List<String> todos = Atalhos.todosOsApps(a);
        // Apps da categoria que nao aparecem na lista geral (ex.: Kick pelo navegador) tambem entram.
        for (String s : cat.apps) if (!todos.contains(s) && Atalhos.disponivel(a, s)) todos.add(0, s);
        String[] nomes = new String[todos.size()];
        final boolean[] marcados = new boolean[todos.size()];
        for (int i = 0; i < nomes.length; i++) {
            nomes[i] = Atalhos.nome(a, todos.get(i));
            marcados[i] = cat.apps.contains(todos.get(i));
        }
        novo(a, t)
            .setTitle("Apps em “" + cat.nome + "”")
            .setMultiChoiceItems(nomes, marcados, (d, qual, sim) -> marcados[qual] = sim)
            .setPositiveButton("Salvar", (d, x) -> {
                List<String> novaOrdem = new ArrayList<>();
                // Mantem a ordem de quem ja estava; os novos vao para o fim.
                for (String s : cat.apps) {
                    int i = todos.indexOf(s);
                    if (i < 0 || marcados[i]) novaOrdem.add(s);
                }
                for (int i = 0; i < marcados.length; i++) {
                    if (marcados[i] && !novaOrdem.contains(todos.get(i))) novaOrdem.add(todos.get(i));
                }
                cat.apps.clear();
                cat.apps.addAll(novaOrdem);
                Categorias.salvar(a, lista);
                if (depois != null) depois.run();
            })
            .setNegativeButton("Cancelar", null)
            .show();
    }

    /** Pergunta onde colocar um app que acabou de ser instalado. */
    static void appNovo(final Activity a, final Tema t, final String pacote, final Runnable depois) {
        final List<Categorias.Categoria> lista = Categorias.carregar(a);
        final String[] nomes = Categorias.nomes(lista);
        String[] itens = new String[nomes.length + 2];
        System.arraycopy(nomes, 0, itens, 0, nomes.length);
        itens[nomes.length] = "Criar categoria nova…";
        itens[nomes.length + 1] = "Agora não (fica em Todos os apps)";
        AlertDialog d = novo(a, t)
            .setTitle("App novo: " + Atalhos.nome(a, pacote) + "\nEm qual categoria colocar?")
            .setItems(itens, (x, qual) -> {
                Categorias.marcarConhecido(a, pacote);
                if (qual < nomes.length) {
                    if (!lista.get(qual).apps.contains(pacote)) lista.get(qual).apps.add(pacote);
                    Categorias.salvar(a, lista);
                    if (depois != null) depois.run();
                } else if (qual == nomes.length) {
                    pedirNome(a, t, "Nome da nova categoria", null, nome -> {
                        List<Categorias.Categoria> atual = Categorias.carregar(a);
                        Categorias.Categoria cat = new Categorias.Categoria(nome);
                        cat.apps.add(pacote);
                        atual.add(cat);
                        Categorias.salvar(a, atual);
                        if (depois != null) depois.run();
                    });
                } else if (depois != null) {
                    depois.run();
                }
            })
            .create();
        // Voltar tambem conta como "agora nao", para nao perguntar de novo sem parar.
        d.setOnCancelListener(x -> {
            Categorias.marcarConhecido(a, pacote);
            if (depois != null) depois.run();
        });
        d.show();
    }
}
