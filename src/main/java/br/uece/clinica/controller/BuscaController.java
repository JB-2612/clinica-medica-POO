package br.uece.clinica.controller;

import br.uece.clinica.Main;
import br.uece.clinica.model.Avaliacao;
import br.uece.clinica.model.Medico;
import br.uece.clinica.service.ErroClinica;
import br.uece.clinica.service.AgendamentoResult;
import br.uece.clinica.service.ClinicaService;
import javafx.fxml.FXML;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class BuscaController {
    @FXML private TextField pesquisa;
    @FXML private ListView<String> medicos;
    @FXML private Label detalhes, avaliacoesRecentes;
    @FXML private DatePicker dataDesejada;
    private final ClinicaService servico = Main.getServico();
    private List<Medico> medicosExibidos = new ArrayList<>();

    @FXML
    private void initialize() {
        dataDesejada.setValue(LocalDate.now());
        CartaoCell.aplicarEm(medicos);
        pesquisa.textProperty().addListener((obs, antigo, novo) -> buscar());
        medicos.getSelectionModel().selectedIndexProperty().addListener((obs, antigo, novo) -> mostrarDetalhes());
        buscar();
    }

    private void buscar() {
        medicosExibidos = servico.buscarMedicos(pesquisa.getText());
        medicos.getItems().clear();
        for (Medico m : medicosExibidos) {
            double media = servico.mediaDoMedico(m.getId());
            String nota = media == 0 ? "Sem avaliações" : Formatador.nota(media);
            medicos.getItems().add(CartaoCell.texto(m.getNome(),
                    m.getEspecialidade().getNome() + "    •    " + nota));
        }
        if (medicosExibidos.isEmpty()) {
            detalhes.setText("Nenhum médico encontrado para este filtro e plano.");
            avaliacoesRecentes.setText("");
        } else {
            medicos.getSelectionModel().selectFirst();
        }
    }

    private void mostrarDetalhes() {
        int indice = medicos.getSelectionModel().getSelectedIndex();
        if (indice < 0 || indice >= medicosExibidos.size()) return;
        Medico m = medicosExibidos.get(indice);

        String planos = m.getPlanos().isEmpty() ? "Nenhum" : String.join(", ", m.getPlanos());
        detalhes.setText(m.getEspecialidade().getNome() + "  •  Particular a partir de " + Formatador.dinheiro(servico.precoParticular(m))
                + "\nPlanos atendidos: " + planos
                + "\nAvaliação média: " + Formatador.nota(servico.mediaDoMedico(m.getId()))
                + "\nLimite diário: " + servico.limiteDiario(m) + " consulta(s)");

        
        List<Avaliacao> avaliacoes = servico.avaliacoesDoMedico(m.getId());
        if (avaliacoes.isEmpty()) {
            avaliacoesRecentes.setText("Ainda não há avaliações desse profissional.");
            return;
        }
        String texto = "";
        for (int i = 0; i < avaliacoes.size() && i < 3; i++) {
            Avaliacao a = avaliacoes.get(i);
            if (i > 0) texto += "\n\n";
            texto += Formatador.estrelas(a.getEstrelas()) + "  “" + a.getTexto() + "”";
        }
        avaliacoesRecentes.setText(texto);
    }

    @FXML
    private void agendar() {
        try {
            int indice = medicos.getSelectionModel().getSelectedIndex();
            if (indice < 0) throw new ErroClinica("Selecione um médico.");
            AgendamentoResult resultado = servico.agendar(medicosExibidos.get(indice).getId(), dataDesejada.getValue());
            Mensagens.sucesso(resultado.getMensagem());
        } catch (RuntimeException erro) {
            Mensagens.erro(erro);
        }
    }
}
