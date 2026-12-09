package br.uece.clinica.model;

import java.time.LocalDate;



public class Espera {
    private final long id;
    private final long medicoId;
    private final long pacienteId;
    private final LocalDate data;

    public Espera(long id, long medicoId, long pacienteId, LocalDate data) {
        this.id = id;
        this.medicoId = medicoId;
        this.pacienteId = pacienteId;
        this.data = data;
    }

    public long getId() { return id; }
    public long getMedicoId() { return medicoId; }
    public long getPacienteId() { return pacienteId; }
    public LocalDate getData() { return data; }
}
