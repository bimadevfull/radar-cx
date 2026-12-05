package br.com.radarcx.exception;

/** Lançada quando uma regra do negócio é violada (ex.: pular etapa). Vira HTTP 409. */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
