package br.uece.clinica.controller;

import br.uece.clinica.Main;
import br.uece.clinica.model.Consulta;
import br.uece.clinica.model.DetalhesClinicos;
import br.uece.clinica.model.Paciente;
import br.uece.clinica.service.ClinicaService;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import java.util.ArrayList;
import java.util.List;


public class ProntuariosController {
    @FXML private HBox painelPaciente;
    @FXML private ComboBox<Paciente> pacientes;
    @FXML private ListView<String> registros;
    @FXML private TextArea detalhes;
    private final ClinicaService servico = Main.getServico();
    private List<Consulta> registrosExibidos = new ArrayList<>();

    @FXML
    private void initialize() {
        boolean medico = servico.ehMedico();
        painelPaciente.setVisible(medico);
        painelPaciente.setManaged(medico);
        CartaoCell.aplicarEm(registros);
        registros.getSelectionModel().selectedIndexProperty().addListener((obs, antigo, novo) -> mostrarRegistro());
        if (medico) {
            pacientes.getItems().addAll(servico.pacientesAutorizados());
            if (!pacientes.getItems().isEmpty()) pacientes.setValue(pacientes.getItems().get(0));
        }
        carregar();
    }

    @FXML
    private void carregar() {
        registrosExibidos = new ArrayList<>();
        if (!servico.ehMedico()) {
            registrosExibidos = servico.prontuario(servico.usuarioAtual().getId());
        } else if (pacientes.getValue() != null) {
            registrosExibidos = servico.prontuario(pacientes.getValue().getId());
        }
        registros.getItems().clear();
        for (Consulta c : registrosExibidos) {
            registros.getItems().add(CartaoCell.texto(
                    Formatador.data(c.getData()) + "  •  " + servico.nomeMedico(c.getMedicoId()),
                    "Diagnóstico: " + c.getDetalhes().getDiagnostico() + "    •    " + Formatador.dinheiro(c.getValorCobrado())));
        }
        detalhes.clear();
    }

    private void mostrarRegistro() {
        int indice = registros.getSelectionModel().getSelectedIndex();
        if (indice < 0 || indice >= registrosExibidos.size()) return;
        Consulta c = registrosExibidos.get(indice);
        DetalhesClinicos d = c.getDetalhes();
        detalhes.setText("CONSULTA #" + c.getId()
                + "\n" + Formatador.data(c.getData()) + " • " + servico.nomeMedico(c.getMedicoId())
                + "\n\nSINTOMAS\n" + d.getSintomas()
                + "\n\nDIAGNÓSTICO\n" + d.getDiagnostico()
                + "\n\nTRATAMENTO\n" + d.getTratamento()
                + "\n\nMEDICAMENTOS\n" + d.getMedicamentos()
                + "\n\nEXAMES SOLICITADOS\n" + d.getExames()
                + "\n\nOBSERVAÇÕES\n" + d.getObservacoes()
                + "\n\nVALOR DA CONSULTA\n" + Formatador.dinheiro(c.getValorCobrado()));
    }
}
