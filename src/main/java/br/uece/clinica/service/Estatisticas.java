package br.uece.clinica.service;

import java.util.List;


public class Estatisticas {
    private final String melhorMedico;
    private final String especialidadeMaisProcurada;
    private final long consultasRealizadas;
    private final double mediaGeral;
    private final List<ContagemMedico> porMedico;

    public Estatisticas(String melhorMedico, String especialidadeMaisProcurada, long consultasRealizadas,
                        double mediaGeral, List<ContagemMedico> porMedico) {
        this.melhorMedico = melhorMedico;
        this.especialidadeMaisProcurada = especialidadeMaisProcurada;
        this.consultasRealizadas = consultasRealizadas;
        this.mediaGeral = mediaGeral;
        this.porMedico = porMedico;
    }

    public String getMelhorMedico() { return melhorMedico; }
    public String getEspecialidadeMaisProcurada() { return especialidadeMaisProcurada; }
    public long getConsultasRealizadas() { return consultasRealizadas; }
    public double getMediaGeral() { return mediaGeral; }
    public List<ContagemMedico> getPorMedico() { return porMedico; }
}
