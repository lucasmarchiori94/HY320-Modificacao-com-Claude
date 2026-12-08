package com.hy320.telainicial;

import java.lang.reflect.Method;
import java.util.ArrayList;

/**
 * Conversa com o servico de imagem do projetor (o mesmo que o painel "Picture" usa):
 * vendor.aw.homlet.tvsystem.tvserver@1.0::ITvServer, pelo HwBinder do Android.
 * As classes HwBinder/HwParcel nao fazem parte do SDK publico, por isso vao por reflexao.
 * Se algo falhar, ok() devolve false e a tela inicial abre o painel original em ingles.
 */
final class Qualidade {
    private static final String SERVICO = "vendor.aw.homlet.tvsystem.tvserver@1.0::ITvServer";

    // Codigos das chamadas (tirados do proprio painel do sistema).
    private static final int SET_PQ = 97, GET_PQ = 98, SET_MODO = 99, GET_MODO = 100,
        LISTA_MODOS = 102, RESETAR = 103;

    // Indices de cada ajuste.
    static final int BRILHO = 1, CONTRASTE = 2, COR = 3, MATIZ = 4, NITIDEZ = 5, LUZ = 6,
        TNR = 7, SNR = 8, DCI = 9, PRETO = 10, GAMA = 11, TEMPERATURA = 12, LUZ_DINAMICA = 13;

    private static Object binder;
    private static Class<?> parcelClasse;
    private static Method transact, escreverToken, escreverInt, escreverTexto, lerInt, lerTexto,
        lerLista, verificar;

    private Qualidade() {}

    static synchronized boolean ok() {
        if (binder != null) return true;
        try {
            Class<?> hw = Class.forName("android.os.HwBinder");
            parcelClasse = Class.forName("android.os.HwParcel");
            Class<?> ihw = Class.forName("android.os.IHwBinder");
            binder = hw.getMethod("getService", String.class, String.class).invoke(null, SERVICO, "default");
            transact = ihw.getMethod("transact", int.class, parcelClasse, parcelClasse, int.class);
            escreverToken = parcelClasse.getMethod("writeInterfaceToken", String.class);
            escreverInt = parcelClasse.getMethod("writeInt32", int.class);
            escreverTexto = parcelClasse.getMethod("writeString", String.class);
            lerInt = parcelClasse.getMethod("readInt32");
            lerTexto = parcelClasse.getMethod("readString");
            lerLista = parcelClasse.getMethod("readStringVector");
            verificar = parcelClasse.getMethod("verifySuccess");
            return binder != null;
        } catch (Throwable e) {
            binder = null;
            return false;
        }
    }

    private static Object chamar(int codigo, Object... args) throws Exception {
        Object pedido = parcelClasse.newInstance();
        escreverToken.invoke(pedido, SERVICO);
        for (Object a : args) {
            if (a instanceof Integer) escreverInt.invoke(pedido, a);
            else escreverTexto.invoke(pedido, a);
        }
        Object resposta = parcelClasse.newInstance();
        transact.invoke(binder, codigo, pedido, resposta, 0);
        verificar.invoke(resposta);
        return resposta;
    }

    static int ler(int indice) {
        try {
            return (Integer) lerInt.invoke(chamar(GET_PQ, indice));
        } catch (Throwable e) {
            return -1;
        }
    }

    static boolean gravar(int indice, int valor) {
        try {
            chamar(SET_PQ, indice, valor);
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    static String modo() {
        try {
            return (String) lerTexto.invoke(chamar(GET_MODO));
        } catch (Throwable e) {
            return "";
        }
    }

    @SuppressWarnings("unchecked")
    static ArrayList<String> modos() {
        try {
            return (ArrayList<String>) lerLista.invoke(chamar(LISTA_MODOS));
        } catch (Throwable e) {
            return new ArrayList<>();
        }
    }

    static boolean mudarModo(String nome) {
        try {
            chamar(SET_MODO, nome);
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    static boolean resetar() {
        try {
            chamar(RESETAR);
            return true;
        } catch (Throwable e) {
            return false;
        }
    }
}
