package br.uece.clinica.controller;

import br.uece.clinica.Main;
import br.uece.clinica.model.Consulta;
import br.uece.clinica.model.DetalhesClinicos;
import br.uece.clinica.service.ErroClinica;
import br.uece.clinica.service.ClinicaService;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import java.util.ArrayList;
import java.util.List;


public class AgendaController {
    @FXML private ListView<String> consultas;
    @FXML private Label resumo;
    @FXML private TextArea sintomas, diagnostico, tratamento, observacoes, historicoPaciente;
    @FXML private TextField medicamentos, exames;
    private final ClinicaService servico = Main.getServico();
    private List<Consulta> consultasExibidas = new ArrayList<>();

    @FXML
    private void initialize() {
        CartaoCell.aplicarEm(consultas);
        consultas.getSelectionModel().selectedIndexProperty().addListener((obs, antigo, novo) -> mostrar());
        atualizar();
    }

    private void atualizar() {
        consultasExibidas = servico.minhasConsultas();
        consultas.getItems().clear();
        for (Consulta c : consultasExibidas) {
            consultas.getItems().add(CartaoCell.texto(
                    Formatador.data(c.getData()) + "  •  " + servico.nomePaciente(c.getPacienteId()),
                    "Consulta #" + c.getId() + "    •    " + c.getEstado()));
        }
        mostrar();
    }

    private Consulta selecionada() {
        int indice = consultas.getSelectionModel().getSelectedIndex();
        if (indice < 0 || indice >= consultasExibidas.size()) throw new ErroClinica("Selecione a consulta na agenda.");
        return consultasExibidas.get(indice);
    }

    private void limparFormulario() {
        sintomas.clear();
        diagnostico.clear();
        tratamento.clear();
        medicamentos.clear();
        exames.clear();
        observacoes.clear();
        historicoPaciente.clear();
    }

    private void mostrar() {
        int indice = consultas.getSelectionModel().getSelectedIndex();
        if (indice < 0 || indice >= consultasExibidas.size()) {
            resumo.setText("Selecione uma consulta para atender.");
            limparFormulario();
            return;
        }
        Consulta c = consultasExibidas.get(indice);
        resumo.setText(servico.nomePaciente(c.getPacienteId()) + " • " + Formatador.data(c.getData()) + " • " + c.getEstado());
        DetalhesClinicos d = c.getDetalhes();
        sintomas.setText(d.getSintomas());
        diagnostico.setText(d.getDiagnostico());
        tratamento.setText(d.getTratamento());
        medicamentos.setText(d.getMedicamentos());
        exames.setText(d.getExames());
        observacoes.setText(d.getObservacoes());
        mostrarHistorico(c);
    }

    
    private void mostrarHistorico(Consulta c) {
        try {
            List<Consulta> historico = servico.prontuario(c.getPacienteId());
            if (historico.isEmpty()) {
                historicoPaciente.setText("Nenhuma consulta realizada anteriormente.");
                return;
            }
            String texto = "";
            for (int i = 0; i < historico.size() && i < 6; i++) {
                Consulta anterior = historico.get(i);
                if (i > 0) texto += "\n\n";
                texto += Formatador.data(anterior.getData()) + " — " + servico.nomeMedico(anterior.getMedicoId())
                        + "\nDiagnóstico: " + anterior.getDetalhes().getDiagnostico();
            }
            historicoPaciente.setText(texto);
        } catch (ErroClinica erro) {
            
            historicoPaciente.setText(erro.getMessage());
        }
    }

    @FXML
    private void concluir() {
        try {
            DetalhesClinicos detalhes = new DetalhesClinicos(sintomas.getText(), diagnostico.getText(),
                    tratamento.getText(), medicamentos.getText(), exames.getText(), observacoes.getText());
            servico.realizarConsulta(selecionada().getId(), detalhes);
            Mensagens.sucesso("Consulta realizada e prontuário salvo.");
            atualizar();
        } catch (RuntimeException erro) {
            Mensagens.erro(erro);
        }
    }

    @FXML
    private void cancelar() {
        try {
            servico.cancelarConsulta(selecionada().getId());
            Mensagens.sucesso("Consulta cancelada. A lista de espera foi processada automaticamente.");
            atualizar();
        } catch (RuntimeException erro) {
            Mensagens.erro(erro);
        }
    }
}
