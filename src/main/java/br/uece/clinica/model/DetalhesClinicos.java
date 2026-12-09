package br.uece.clinica.model;


public class DetalhesClinicos {
    private final String sintomas;
    private final String diagnostico;
    private final String tratamento;
    private final String medicamentos;
    private final String exames;
    private final String observacoes;

    public DetalhesClinicos(String sintomas, String diagnostico, String tratamento,
                            String medicamentos, String exames, String observacoes) {
        this.sintomas = sintomas;
        this.diagnostico = diagnostico;
        this.tratamento = tratamento;
        this.medicamentos = medicamentos;
        this.exames = exames;
        this.observacoes = observacoes;
    }

    public String getSintomas() { return sintomas; }
    public String getDiagnostico() { return diagnostico; }
    public String getTratamento() { return tratamento; }
    public String getMedicamentos() { return medicamentos; }
    public String getExames() { return exames; }
    public String getObservacoes() { return observacoes; }
}
