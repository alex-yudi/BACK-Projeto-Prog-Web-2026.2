package br.edu.ufersa.pw.bairro.shared.exception;

public class ServicoExternoIndisponivelException extends NegocioException {
    private static final long serialVersionUID = 1L;

    public ServicoExternoIndisponivelException(String mensagem) {
        super(mensagem);
    }
}
