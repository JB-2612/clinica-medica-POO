package br.uece.clinica.service;


public class AgendamentoResult {
    private final boolean agendada;
    private final String mensagem;

    public AgendamentoResult(boolean agendada, String mensagem) {
        this.agendada = agendada;
        this.mensagem = mensagem;
    }

    public boolean isAgendada() { return agendada; }
    public String getMensagem() { return mensagem; }
}
