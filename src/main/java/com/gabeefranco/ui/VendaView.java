package com.gabeefranco.ui;

import java.util.ArrayList;
import java.util.List;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.gabeefranco.Sistema;
import com.gabeefranco.dto.CriarIngressoDTO;
import com.gabeefranco.entidades.Evento;
import com.gabeefranco.entidades.Ingresso;
import com.gabeefranco.entidades.Promocao;
import com.gabeefranco.entidades.IngressoInteira;
import com.gabeefranco.entidades.IngressoMeia;
import com.gabeefranco.entidades.IngressoPromocional;
import com.gabeefranco.entidades.IngressoVip;
import com.gabeefranco.entidades.Venda;
import com.gabeefranco.consultas.MetodoEventosFuturos;
import com.gabeefranco.dto.CriarVendaDTO;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;

/** Funcionalidades 3 e 4: venda com vários ingressos (cesta), validada como um todo. */
@Route(value = "nova-venda", layout = LayoutPrincipal.class)
@PageTitle("Nova venda")
public class VendaView extends VerticalLayout {

    // Estado da tela: ingressos escolhidos, ainda não registrados
    private final List<CriarIngressoDTO> cesta = new ArrayList<>();

    // Cabeçalho da venda
    private final ComboBox<Evento> evento = new ComboBox<>("Evento");
    private final TextField comprador = new TextField("Nome do comprador");
    private final Span infoEvento = new Span();

    // Formulário de um ingresso
    private final ComboBox<String> modalidade = new ComboBox<>("Modalidade");
    private final TextField participanteNome = new TextField("Nome do participante");
    private final TextField participanteCpf = new TextField("CPF (11 dígitos)");
    private final TextField justificativa = new TextField("Justificativa (meia-entrada)");
    private final Button incluir = new Button("Incluir ingresso", VaadinIcon.PLUS.create());

    // Cesta e resumo
    private final Grid<CriarIngressoDTO> gridCesta = new Grid<>(CriarIngressoDTO.class, false);
    private final Span resumo = new Span("Nenhum ingresso na venda");
    private final Button confirmar = new Button("Confirmar venda");
    private final Button descartar = new Button("Descartar tudo");

    public VendaView() {
        configurarComponentes();
        registrarOuvintes();
        montarTela();
    }

    private void configurarComponentes() {
        evento.setItemLabelGenerator(Evento::titulo);
        evento.setWidth("350px");
        evento.setItems(Sistema.getCadastroEventos().consultaEventos(new MetodoEventosFuturos(null, null, null)));

        modalidade.setItems("INTEIRA", "MEIA_ENTRADA", "VIP", "PROMOCIONAL");
        participanteCpf.setMaxLength(11);
        participanteNome.setValueChangeMode(ValueChangeMode.EAGER);
        participanteCpf.setValueChangeMode(ValueChangeMode.EAGER);
        justificativa.setValueChangeMode(ValueChangeMode.EAGER);
        comprador.setValueChangeMode(ValueChangeMode.EAGER);
        participanteCpf.setAllowedCharPattern("[0-9]");
        justificativa.setVisible(false);

        gridCesta.addColumn(CriarIngressoDTO::modalidade).setHeader("Modalidade").setAutoWidth(true);
        gridCesta.addColumn(CriarIngressoDTO::nomeParticipante).setHeader("Participante").setAutoWidth(true);
        gridCesta.addColumn(CriarIngressoDTO::cpfParticipante).setHeader("CPF").setAutoWidth(true);
        gridCesta.addColumn(CriarIngressoDTO::justificativa).setHeader("Justificativa").setAutoWidth(true);
        gridCesta.addColumn(dto -> Formatos.moeda(calcularPreco(dto))).setHeader("Preço (R$)").setAutoWidth(true);
        // TODO: coluna "Preço" com o preço calculado polimorficamente (Ingresso.calcularPreco).
        gridCesta.addComponentColumn(item -> {
            Button remover = new Button(VaadinIcon.TRASH.create(), e -> remover(item));
            remover.addThemeVariants(ButtonVariant.SMALL, ButtonVariant.TERTIARY, ButtonVariant.ERROR);
            return remover;
        }).setHeader("Remover");

        incluir.setEnabled(false);
        confirmar.addThemeVariants(ButtonVariant.PRIMARY);
        confirmar.setEnabled(false);
        descartar.setEnabled(false);
    }

    private void registrarOuvintes() {
        evento.addValueChangeListener(e -> mostrarInfoEvento(e.getValue()));
        modalidade.addValueChangeListener(e -> justificativa.setVisible("MEIA_ENTRADA".equals(e.getValue())));
        incluir.addClickListener(e -> incluir());
        confirmar.addClickListener(e -> pedirConfirmacao());
        descartar.addClickListener(e -> descartar());
        // Os ingressos da cesta são do evento escolhido: trocar o evento descarta a cesta
        evento.addValueChangeListener(e -> descartar());
        modalidade.addValueChangeListener(e -> atualizarBotoes());
        participanteNome.addValueChangeListener(e -> atualizarBotoes());
        participanteCpf.addValueChangeListener(e -> atualizarBotoes());
        justificativa.addValueChangeListener(e -> atualizarBotoes());
        comprador.addValueChangeListener(e -> atualizarBotoes());
    }   

    private void montarTela() {
        HorizontalLayout cabecalho = new HorizontalLayout(evento, comprador);
        cabecalho.setDefaultVerticalComponentAlignment(Alignment.BASELINE);

        HorizontalLayout formIngresso = new HorizontalLayout(modalidade, participanteNome, participanteCpf,
                justificativa, incluir);
        formIngresso.setDefaultVerticalComponentAlignment(Alignment.BASELINE);

        add(new H2("Nova venda"), cabecalho, infoEvento,
                new H3("Ingressos"), formIngresso,
                gridCesta, resumo, new HorizontalLayout(descartar, confirmar));
    }

    private void mostrarInfoEvento(Evento selecionado) {
        if (selecionado == null) {
            infoEvento.setText("");
            return;
        }

        int vendidos = 0;
        int promocionaisVendidos = 0;
        for (Venda v : Sistema.getCadastroVendas().getVendas(selecionado.id())) {
            for (Ingresso i : Sistema.getCadastroIngressos().getIngressos(v.id())) {
                vendidos++;
                if (i.getModalidade().equalsIgnoreCase("Promocional")) {
                    promocionaisVendidos++;
                }
            }
        }

        String texto = "Vagas disponíveis: " + (selecionado.capacidade() - vendidos);

        Promocao promocao = Sistema.getCadastroPromocoes().getPromocaoPorEvento(selecionado.id());
        if (promocao != null) {
            texto += " | Promocionais disponíveis: " + (promocao.limitePromocional() - promocionaisVendidos);
        }

        if (selecionado.data().isBefore(LocalDate.now())) {
            texto += " Evento já realizado";
        }
        infoEvento.setText(texto);
    }

    private void incluir() {
        String cpf = participanteCpf.getValue();
        for (CriarIngressoDTO i : cesta) {
            if (i.cpfParticipante().equals(cpf)) {
                Notification.show("CPF já incluído nesta venda", 5000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.ERROR);
                return;
            }
        }

        if ("PROMOCIONAL".equals(modalidade.getValue())
                && Sistema.getCadastroPromocoes().getPromocaoPorEvento(evento.getValue().id()) == null) {
            Notification.show("Este evento não tem ingressos promocionais", 5000, Notification.Position.MIDDLE)
                    .addThemeVariants(NotificationVariant.ERROR);
            return;
        }

        String textoJustificativa = "MEIA_ENTRADA".equals(modalidade.getValue()) ? justificativa.getValue() : null;
        CriarIngressoDTO ingresso = new CriarIngressoDTO(null, modalidade.getValue(),
                participanteNome.getValue(), cpf, textoJustificativa);
        cesta.add(ingresso);

        // Limpa só os dados do participante, para incluir o próximo
        participanteNome.clear();
        participanteCpf.clear();
        justificativa.clear();
        atualizarTela();
    }

    private void remover(CriarIngressoDTO item) {
        cesta.remove(item);
        atualizarTela();
    }

    private void descartar() {
        cesta.clear();
        atualizarTela();
    }

    private void pedirConfirmacao() {
        Dialog dialogo = new Dialog();
        dialogo.setHeaderTitle("Confirmar venda");
        dialogo.add(new Paragraph("Comprador: " + comprador.getValue()));
        dialogo.add(new Paragraph("Evento: " + evento.getValue().titulo()));
        dialogo.add(new Paragraph("Quantidade de ingressos: " + cesta.size()));
        dialogo.add(new Paragraph("Valor total: R$ " + Formatos.moeda(calcularTotalCesta())));
        Button sim = new Button("Confirmar", e -> {
            dialogo.close();
            registrar();
        });
        sim.addThemeVariants(ButtonVariant.PRIMARY);
        Button nao = new Button("Voltar", e -> dialogo.close());
        dialogo.getFooter().add(nao, sim);
        dialogo.open();
    }

    private void registrar() {
        CriarVendaDTO venda = new CriarVendaDTO(evento.getValue().id(), comprador.getValue(), LocalDateTime.now());
        try {
            Sistema.getCadastroVendas().registrarVenda(venda, cesta);
            Notification.show("Venda registrada com sucesso", 4000, Notification.Position.TOP_CENTER);
            cesta.clear();
            comprador.clear();
            mostrarInfoEvento(evento.getValue());
        } catch (IllegalArgumentException | IllegalStateException ex) {
            Notification.show(ex.getMessage(), 5000, Notification.Position.TOP_CENTER);
        }
        atualizarTela();
    }

    private void atualizarTela() {
        gridCesta.setItems(cesta);
        atualizarBotoes();
        if (cesta.isEmpty()) {
            resumo.setText("Nenhum ingresso na venda");
        } else {
            resumo.setText(cesta.size() + " ingresso(s) na venda - Total: R$ " + Formatos.moeda(calcularTotalCesta()));
        }
    }
    private BigDecimal calcularPreco(CriarIngressoDTO dto) {
        Evento e = evento.getValue();
        Ingresso ingresso;

        switch (dto.modalidade()) {
            case "INTEIRA" -> ingresso = new IngressoInteira(null, null, dto.nomeParticipante(), dto.cpfParticipante());
            case "VIP" -> ingresso = new IngressoVip(null, null, dto.nomeParticipante(), dto.cpfParticipante());
            case "MEIA_ENTRADA" -> ingresso = new IngressoMeia(null, null, dto.nomeParticipante(), dto.cpfParticipante(), dto.justificativa());
            case "PROMOCIONAL" -> {
                Promocao promocao = Sistema.getCadastroPromocoes().getPromocaoPorEvento(e.id());
                ingresso = new IngressoPromocional(null, null, dto.nomeParticipante(), dto.cpfParticipante(), promocao.descontoPromocionalPercentual());
            }
            default -> throw new IllegalArgumentException("Modalidade inválida");
        }

        return ingresso.calcularPreco(e.precoBase());
    }
    private void atualizarBotoes() {
        boolean formularioOk = evento.getValue() != null
                && modalidade.getValue() != null
                && !participanteNome.getValue().isBlank()
                && participanteCpf.getValue().length() == 11;

        if ("MEIA_ENTRADA".equals(modalidade.getValue())) {
            formularioOk = formularioOk && !justificativa.getValue().isBlank();
        }

        incluir.setEnabled(formularioOk);

        boolean temItens = !cesta.isEmpty();
        confirmar.setEnabled(temItens && !comprador.getValue().isBlank());
        descartar.setEnabled(temItens);
    }
    private BigDecimal calcularTotalCesta() {
        BigDecimal total = BigDecimal.ZERO;
        for (CriarIngressoDTO dto : cesta) {
            total = total.add(calcularPreco(dto));
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }
}
