package br.uece.clinica.controller;

import br.uece.clinica.Main;
import br.uece.clinica.model.Notificacao;
import br.uece.clinica.service.ErroClinica;
import br.uece.clinica.service.ClinicaService;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import java.util.ArrayList;
import java.util.List;

public class NotificacoesController {
    @FXML private ListView<String> avisos;
    private final ClinicaService servico = Main.getServico();
    private List<Notificacao> avisosExibidos = new ArrayList<>();

    @FXML
    private void initialize() {
        CartaoCell.aplicarEm(avisos);
        atualizar();
    }

    private void atualizar() {
        avisosExibidos = servico.minhasNotificacoes();
        avisos.getItems().clear();
        for (Notificacao n : avisosExibidos) {
            String situacao = n.isLida() ? "Lida" : "● Nova notificação";
            avisos.getItems().add(CartaoCell.texto(situacao + "  •  " + Formatador.dataHora(n.getCriadaEm()), n.getMensagem()));
        }
        atualizarSeloNoPainel();
    }

    private void atualizarSeloNoPainel() {
        if (avisos.getScene() == null) return;
        Label selo = (Label) avisos.getScene().lookup("#seloNotificacoes");
        if (selo == null) return;
        int quantidade = servico.contarNotificacoesNaoLidas();
        selo.setText(quantidade > 99 ? "99+" : String.valueOf(quantidade));
        selo.setVisible(quantidade > 0);
        selo.setManaged(quantidade > 0);
    }

    @FXML
    private void marcarLida() {
        try {
            int indice = avisos.getSelectionModel().getSelectedIndex();
            if (indice < 0 || indice >= avisosExibidos.size()) throw new ErroClinica("Selecione a notificação.");
            servico.marcarComoLida(avisosExibidos.get(indice).getId());
            atualizar();
        } catch (RuntimeException erro) {
            Mensagens.erro(erro);
        }
    }
}
