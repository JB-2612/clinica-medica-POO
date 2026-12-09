package br.uece.clinica.controller;

import br.uece.clinica.Main;
import br.uece.clinica.model.Avaliacao;
import br.uece.clinica.service.ClinicaService;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import java.util.Locale;


public class AvaliacoesController {
    @FXML private Label nota;
    @FXML private ListView<String> avaliacoes;

    @FXML
    private void initialize() {
        ClinicaService servico = Main.getServico();
        long medicoId = servico.usuarioAtual().getId();
        nota.setText(String.format(Locale.forLanguageTag("pt-BR"), "%.1f / 5,0", servico.mediaDoMedico(medicoId)));
        CartaoCell.aplicarEm(avaliacoes);
        for (Avaliacao a : servico.avaliacoesDoMedico(medicoId)) {
            avaliacoes.getItems().add(CartaoCell.texto(
                    Formatador.estrelas(a.getEstrelas()) + "   •   " + Formatador.dataHora(a.getCriadaEm()), a.getTexto()));
        }
    }
}
