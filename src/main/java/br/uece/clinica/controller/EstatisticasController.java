package br.uece.clinica.controller;

import br.uece.clinica.Main;
import br.uece.clinica.service.ContagemMedico;
import br.uece.clinica.service.Estatisticas;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;

public class EstatisticasController {
    @FXML private Label total, media, melhorMedico, maisProcurada;
    @FXML private ListView<String> porMedico;

    @FXML
    private void initialize() {
        Estatisticas e = Main.getServico().estatisticas();
        total.setText(String.valueOf(e.getConsultasRealizadas()));
        media.setText(Formatador.nota(e.getMediaGeral()));
        melhorMedico.setText(e.getMelhorMedico());
        maisProcurada.setText(e.getEspecialidadeMaisProcurada());
        CartaoCell.aplicarEm(porMedico);
        for (ContagemMedico c : e.getPorMedico()) {
            porMedico.getItems().add(CartaoCell.texto(c.getNome(), c.getQuantidade() + " consulta(s) realizada(s)"));
        }
    }
}
