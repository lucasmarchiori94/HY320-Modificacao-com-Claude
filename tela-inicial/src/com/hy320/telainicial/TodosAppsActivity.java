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
        // Sem margem lateral na raiz: a grade usa a tela toda e os cartoes da beirada nao sao cortados.
        raiz.setPadding(0, (int) Bloco.dp(this, 32), 0, 0);
        raiz.setBackground(tema.fundoTela());

        TextView titulo = new TextView(this);
        titulo.setText("Todos os apps");
        titulo.setTextColor(tema.texto);
        titulo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        tema.sombra(titulo);
        titulo.setPadding(margem, 0, margem, 0);
        raiz.addView(titulo);

        TextView dica = new TextView(this);
        dica.setText("Segure OK em um app para escolher em quais categorias da tela inicial ele aparece.");
        dica.setTextColor(tema.textoSuave);
        dica.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tema.sombra(dica);
        dica.setPadding(margem, 0, margem, 0);
        raiz.addView(dica);

        // Sem isso o item em destaque (que cresce um pouco) fica cortado na borda.
        raiz.setClipChildren(false);
        raiz.setClipToPadding(false);
        ScrollView rolagem = new Rolagem(this);
        // Sem recorte nos filhos (que cortaria os cartoes na borda da grade); o recorte no limite da
        // rolagem, para a grade nao passar por cima do titulo, fica no dispatchDraw da Rolagem.
        rolagem.setClipChildren(false);
        rolagem.setClipToPadding(false);
        rolagem.setVerticalScrollBarEnabled(false);
        int folga = (int) Bloco.dp(this, 24);
        rolagem.setPadding(margem, folga, margem, folga);
        // A borda esmaecida (invisivel) faz a rolagem parar antes da beirada, com o cartao inteiro a mostra.
        rolagem.setVerticalFadingEdgeEnabled(true);
        rolagem.setFadingEdgeLength((int) Bloco.dp(this, 48));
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

    /** Rolagem que reserva espaco em cima e embaixo sem desenhar o esmaecimento. */
    private static final class Rolagem extends ScrollView {
        Rolagem(android.content.Context c) { super(c); }
        @Override protected void dispatchDraw(android.graphics.Canvas canvas) {
            canvas.save();
            canvas.clipRect(getScrollX(), getScrollY(), getScrollX() + getWidth(), getScrollY() + getHeight());
            super.dispatchDraw(canvas);
            canvas.restore();
        }
        @Override public boolean arrowScroll(int direcao) {
            // Na primeira ou ultima linha, a seta nao rola a grade para longe do item em foco.
            android.view.View atual = findFocus();
            if (atual != null && android.view.FocusFinder.getInstance().findNextFocus(this, atual, direcao) == null) {
                return true;
            }
            return super.arrowScroll(direcao);
        }
        @Override protected int computeScrollDeltaToGetChildRectOnScreen(android.graphics.Rect r) {
            int d = super.computeScrollDeltaToGetChildRectOnScreen(r);
            if (getChildCount() == 0) return d;
            return Grade.folgaNaRolagem(d, r.top, r.bottom, getScrollY(), getHeight(),
                getPaddingTop(), getPaddingBottom(), getChildAt(0).getHeight());
        }
        @Override public void requestChildFocus(android.view.View filho, android.view.View focado) {
            super.requestChildFocus(filho, focado);
            if (focado == null) return;
            post(() -> {
                if (getChildCount() == 0 || !focado.isAttachedToWindow()) return;
                android.graphics.Rect r = new android.graphics.Rect();
                focado.getDrawingRect(r);
                offsetDescendantRectToMyCoords(focado, r);
                int alvo = Grade.posicaoComFolga(r.top, r.bottom, getScrollY(), getHeight(),
                    getPaddingTop(), getPaddingBottom(), getChildAt(0).getHeight());
                if (alvo != getScrollY()) smoothScrollTo(0, alvo);
            });
        }
        @Override protected float getTopFadingEdgeStrength() { return 0f; }
        @Override protected float getBottomFadingEdgeStrength() { return 0f; }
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
