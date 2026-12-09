package br.uece.clinica.controller;

import br.uece.clinica.Main;
import br.uece.clinica.model.Consulta;
import br.uece.clinica.model.Espera;
import br.uece.clinica.service.ErroClinica;
import br.uece.clinica.service.ClinicaService;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import java.util.ArrayList;
import java.util.List;


public class ConsultasController {
    @FXML private ListView<String> consultas, esperas;
    @FXML private ComboBox<Integer> estrelas;
    @FXML private TextArea comentario;
    @FXML private Label detalhe;
    private final ClinicaService servico = Main.getServico();
    private List<Consulta> consultasExibidas = new ArrayList<>();
    private List<Espera> esperasExibidas = new ArrayList<>();

    @FXML
    private void initialize() {
        estrelas.getItems().addAll(1, 2, 3, 4, 5);
        estrelas.setValue(5);
        CartaoCell.aplicarEm(consultas);
        CartaoCell.aplicarEm(esperas);
        consultas.getSelectionModel().selectedIndexProperty().addListener((obs, antigo, novo) -> mostrarDetalhe());
        atualizar();
    }

    private void atualizar() {
        consultasExibidas = servico.minhasConsultas();
        consultas.getItems().clear();
        for (Consulta c : consultasExibidas) {
            String avaliada = servico.temAvaliacao(c.getId()) ? "    •    Avaliada" : "";
            consultas.getItems().add(CartaoCell.texto(
                    Formatador.data(c.getData()) + "  •  " + servico.nomeMedico(c.getMedicoId()),
                    "#" + c.getId() + "    •    " + c.getEstado().name() + avaliada));
        }
        esperasExibidas = servico.minhasEsperas();
        esperas.getItems().clear();
        for (Espera e : esperasExibidas) {
            esperas.getItems().add(CartaoCell.texto(
                    Formatador.data(e.getData()) + "  •  " + servico.nomeMedico(e.getMedicoId()),
                    "Na lista de espera  •  Inscrição #" + e.getId()));
        }
        mostrarDetalhe();
    }

    private void mostrarDetalhe() {
        int indice = consultas.getSelectionModel().getSelectedIndex();
        if (indice < 0 || indice >= consultasExibidas.size()) {
            detalhe.setText("Selecione uma consulta.");
            return;
        }
        Consulta c = consultasExibidas.get(indice);
        detalhe.setText("Situação: " + c.getEstado()
                + "\nData: " + Formatador.data(c.getData())
                + "\nProfissional: " + servico.nomeMedico(c.getMedicoId()));
    }

    private Consulta consultaSelecionada() {
        int indice = consultas.getSelectionModel().getSelectedIndex();
        if (indice < 0 || indice >= consultasExibidas.size()) throw new ErroClinica("Selecione uma consulta da lista.");
        return consultasExibidas.get(indice);
    }

    @FXML
    private void cancelar() {
        try {
            servico.cancelarConsulta(consultaSelecionada().getId());
            Mensagens.sucesso("Consulta cancelada. Se havia alguém na espera, a vaga já foi oferecida.");
            atualizar();
        } catch (RuntimeException erro) {
            Mensagens.erro(erro);
        }
    }

    @FXML
    private void enviarAvaliacao() {
        try {
            servico.avaliarConsulta(consultaSelecionada().getId(), estrelas.getValue(), comentario.getText());
            Mensagens.sucesso("Avaliação registrada. Obrigado!");
            comentario.clear();
            atualizar();
        } catch (RuntimeException erro) {
            Mensagens.erro(erro);
        }
    }

    @FXML
    private void sairDaEspera() {
        try {
            int indice = esperas.getSelectionModel().getSelectedIndex();
            if (indice < 0 || indice >= esperasExibidas.size())
                throw new ErroClinica("Selecione uma inscrição na lista de espera.");
            servico.sairDaEspera(esperasExibidas.get(indice).getId());
            Mensagens.sucesso("Você saiu da lista de espera.");
            atualizar();
        } catch (RuntimeException erro) {
            Mensagens.erro(erro);
        }
    }
}
