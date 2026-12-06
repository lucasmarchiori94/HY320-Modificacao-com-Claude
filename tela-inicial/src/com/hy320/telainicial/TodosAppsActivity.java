package com.hy320.telainicial;

import android.app.Activity;
import android.os.Bundle;
import android.util.TypedValue;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** Lista de todos os apps instalados. OK abre; segurar OK escolhe as categorias do app. */
public class TodosAppsActivity extends Activity implements Grade.Acoes {
    private Tema tema;

    @Override
    protected void onCreate(Bundle salvo) {
        super.onCreate(salvo);
        int margem = (int) Bloco.dp(this, 56);
        tema = Tema.atual(this);

        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setPadding(margem, (int) Bloco.dp(this, 32), margem, 0);
        raiz.setBackground(tema.fundoTela());

        TextView titulo = new TextView(this);
        titulo.setText("Todos os apps");
        titulo.setTextColor(tema.texto);
        titulo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        tema.sombra(titulo);
        raiz.addView(titulo);

        TextView dica = new TextView(this);
        dica.setText("Segure OK em um app para escolher em quais categorias da tela inicial ele aparece.");
        dica.setTextColor(tema.textoSuave);
        dica.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tema.sombra(dica);
        raiz.addView(dica);

        // Sem isso o item em destaque (que cresce um pouco) fica cortado na borda.
        raiz.setClipChildren(false);
        raiz.setClipToPadding(false);
        ScrollView rolagem = new ScrollView(this);
        // Recorta no proprio limite (inclui a folga de cima), para a grade nao passar por cima do titulo.
        rolagem.setClipChildren(true);
        rolagem.setClipToPadding(false);
        rolagem.setVerticalScrollBarEnabled(false);
        int folga = (int) Bloco.dp(this, 16);
        rolagem.setPadding(0, folga, 0, folga * 2);
        LinearLayout grade = new LinearLayout(this);
        grade.setOrientation(LinearLayout.VERTICAL);
        grade.setClipChildren(false);
        grade.setClipToPadding(false);
        rolagem.addView(grade);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 0, 1f);
        lp.topMargin = (int) Bloco.dp(this, 8);
        raiz.addView(rolagem, lp);

        setContentView(raiz);

        int largura = getResources().getDisplayMetrics().widthPixels - 2 * margem;
        List<Bloco> blocos = Grade.preencher(this, grade, Atalhos.todosOsApps(this), 6, largura, this);
        Grade.focar(blocos, null);
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Nao fica guardada na memoria depois de sair.
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Esta tela roda num processo so dela (":todos"); encerrar o processo devolve toda a memoria
        // das imagens dos apps, em vez de deixar o cache grafico preso.
        android.os.Process.killProcess(android.os.Process.myPid());
    }

    @Override
    public void abrir(Bloco b) {
        Atalhos.abrir(this, b.chave);
    }

    @Override
    public void opcoes(final Bloco b) {
        Dialogos.categoriasDoApp(this, tema, b.chave,
            () -> Toast.makeText(this, "Categorias salvas.", Toast.LENGTH_SHORT).show());
    }
}
