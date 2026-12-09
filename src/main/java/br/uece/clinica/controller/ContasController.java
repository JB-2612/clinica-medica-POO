package br.uece.clinica.controller;

import br.uece.clinica.Main;
import br.uece.clinica.model.Conta;
import br.uece.clinica.service.ErroClinica;
import br.uece.clinica.service.ClinicaService;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ContasController {
    @FXML private ListView<String> contas;
    @FXML private Label valorPendente;
    private final ClinicaService servico = Main.getServico();
    private List<Conta> contasExibidas = new ArrayList<>();

    @FXML
    private void initialize() {
        CartaoCell.aplicarEm(contas);
        atualizar();
    }

    private void atualizar() {
        contasExibidas = servico.minhasContas();
        contas.getItems().clear();
        BigDecimal pendente = BigDecimal.ZERO;
        for (Conta c : contasExibidas) {
            contas.getItems().add(CartaoCell.texto(
                    "Conta #" + c.getId() + "  •  " + Formatador.dinheiro(c.getValor()),
                    "Consulta #" + c.getConsultaId() + "   •   " + (c.isPaga() ? "PAGA ✓" : "PENDENTE")));
            if (!c.isPaga()) pendente = pendente.add(c.getValor());
        }
        valorPendente.setText(Formatador.dinheiro(pendente));
    }

    @FXML
    private void pagar() {
        try {
            int indice = contas.getSelectionModel().getSelectedIndex();
            if (indice < 0 || indice >= contasExibidas.size()) throw new ErroClinica("Selecione uma conta.");
            servico.pagarConta(contasExibidas.get(indice).getId());
            Mensagens.sucesso("Pagamento simulado registrado com sucesso.");
            atualizar();
            atualizarSeloContasNoPainel();
        } catch (RuntimeException erro) {
            Mensagens.erro(erro);
        }
    }

    private void atualizarSeloContasNoPainel() {
        if (contas.getScene() == null) return;
        Label selo = (Label) contas.getScene().lookup("#seloContas");
        if (selo == null) return;
        int quantidade = servico.contarContasPendentes();
        selo.setText(quantidade > 99 ? "99+" : String.valueOf(quantidade));
        selo.setVisible(quantidade > 0);
        selo.setManaged(quantidade > 0);
    }
}
