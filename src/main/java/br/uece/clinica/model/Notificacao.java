package br.uece.clinica.model;

import java.time.LocalDateTime;

public class Notificacao {
    private final long id;
    private final long usuarioId;
    private final String mensagem;
    private final LocalDateTime criadaEm;
    private boolean lida;

    public Notificacao(long id, long usuarioId, String mensagem, LocalDateTime criadaEm, boolean lida) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.mensagem = mensagem;
        this.criadaEm = criadaEm;
        this.lida = lida;
    }

    public long getId() { return id; }
    public long getUsuarioId() { return usuarioId; }
    public String getMensagem() { return mensagem; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
    public boolean isLida() { return lida; }

    public void marcarComoLida() {
        lida = true;
    }
}
