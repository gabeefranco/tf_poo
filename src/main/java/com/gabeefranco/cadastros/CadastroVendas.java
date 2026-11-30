package com.gabeefranco.cadastros;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.math.BigDecimal;

import com.gabeefranco.Sistema;
import com.gabeefranco.dto.CriarIngressoDTO;
import com.gabeefranco.dto.CriarVendaDTO;
import com.gabeefranco.entidades.ArrecadacaoModalidade;
import com.gabeefranco.entidades.Evento;
import com.gabeefranco.entidades.Ingresso;
import com.gabeefranco.entidades.Promocao;
import com.gabeefranco.entidades.Venda;


public class CadastroVendas {
  private List<Venda> vendas;
  private Long lastId = 0L;

  public CadastroVendas() {
    vendas = new ArrayList<>();
  }
  
  public Venda criarVenda(CriarVendaDTO dto) {
    String id = "V" + ++lastId;
    Venda v = new Venda(id, dto.eventoId(), dto.comprador(), dto.dataHora());
    vendas.add(v);
    return v;
  }

  public List<Venda> getVendas(String eventoId) {
    return vendas.stream().filter(v -> v.eventoId().equals(eventoId)).toList();
  }

  public Venda getVendaPorId(String vendaId) {
    for(Venda v : vendas) {
      if(v.id().equals(vendaId)) {
        return v;
      }
    }

    return null;
  }

  public BigDecimal getValorTotal(String vendaId) {
    Venda venda = getVendaPorId(vendaId);
    if (venda == null) {
        throw new IllegalArgumentException("Venda não encontrada");
    }
    Evento evento = Sistema.getCadastroEventos().getEventoPorId(venda.eventoId());

    BigDecimal total = BigDecimal.ZERO;
    for (Ingresso i : Sistema.getCadastroIngressos().getIngressos(vendaId)) {
        total = total.add(i.calcularPreco(evento.precoBase()));
    }
    return total;
  }

  public List<Ingresso> getIngressosDoEvento(String eventoId) {
    List<Ingresso> resultado = new ArrayList<>();
    for (Venda v : getVendas(eventoId)) {
      resultado.addAll(Sistema.getCadastroIngressos().getIngressos(v.id()));
    }
    return resultado;
  }

  public int getQuantidadeVendida(String eventoId) {
    return getIngressosDoEvento(eventoId).size();
  }

  public BigDecimal getArrecadacaoTotal(String eventoId) {
    return getVendas(eventoId).stream()
        .map(v -> getValorTotal(v.id()))
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  public double getPercentualOcupacao(Evento evento) {
    return getQuantidadeVendida(evento.id()) * 100.0 / evento.capacidade();
  }

  public String getModalidadeMaisVendida(String eventoId) {
    Map<String, Long> porModalidade = getIngressosDoEvento(eventoId).stream()
        .collect(Collectors.groupingBy(Ingresso::getModalidade, Collectors.counting()));
    return porModalidade.entrySet().stream()
        .max(Map.Entry.comparingByValue())
        .map(Map.Entry::getKey)
        .orElse("Nenhuma venda");
  }

  public long getQuantidadeEntradaAntecipada(String eventoId) {
    return getIngressosDoEvento(eventoId).stream()
        .filter(Ingresso::permiteEntradaAntecipada)
        .count();
  }

  public List<ArrecadacaoModalidade> getArrecadacaoPorModalidade(Evento evento) {
    Map<String, BigDecimal> porModalidade = getIngressosDoEvento(evento.id()).stream()
        .collect(Collectors.groupingBy(Ingresso::getModalidade,
            Collectors.reducing(BigDecimal.ZERO, i -> i.calcularPreco(evento.precoBase()), BigDecimal::add)));
    return porModalidade.entrySet().stream()
        .map(e -> new ArrecadacaoModalidade(e.getKey(), e.getValue()))
        .toList();
  }

  public Venda registrarVenda(CriarVendaDTO dto, List<CriarIngressoDTO> ingressos) {
    // ---------- FASE 1: validar (nada é criado ainda) ----------
    Evento evento = Sistema.getCadastroEventos().getEventoPorId(dto.eventoId());
    if (evento == null) {
        throw new IllegalArgumentException("Evento não encontrado");
    }
    if (ingressos.isEmpty()) {
        throw new IllegalArgumentException("A venda não tem ingressos");
    }
    if (evento.data().isBefore(LocalDate.now())) {
        throw new IllegalStateException("Evento já realizado");
    }

    int vendidos = 0;
    int promocionaisVendidos = 0;
    for (Venda v : getVendas(evento.id())) {
        for (Ingresso i : Sistema.getCadastroIngressos().getIngressos(v.id())) {
            vendidos++;
            if (i.getModalidade().equalsIgnoreCase("Promocional")) {
                promocionaisVendidos++;
            }
        }
    }

    int novosPromocionais = 0;
    for (CriarIngressoDTO i : ingressos) {
        if ("PROMOCIONAL".equals(i.modalidade())) {
            novosPromocionais++;
        }
    }

    if (vendidos + ingressos.size() > evento.capacidade()) {
        throw new IllegalStateException("Capacidade do evento excedida");
    }

    if (novosPromocionais > 0) {
        Promocao promocao = Sistema.getCadastroPromocoes().getPromocaoPorEvento(evento.id());
        if (promocao == null) {
            throw new IllegalStateException("Este evento não tem ingressos promocionais");
        }
        if (promocionaisVendidos + novosPromocionais > promocao.limitePromocional()) {
            throw new IllegalStateException("Cota de ingressos promocionais excedida");
        }
    }

      // ---------- FASE 2: criar (só chega aqui se tudo passou) ----------
      Venda venda = criarVenda(dto);
      for (CriarIngressoDTO i : ingressos) {
          CriarIngressoDTO comVenda = new CriarIngressoDTO(venda.id(), i.modalidade(),
                  i.nomeParticipante(), i.cpfParticipante(), i.justificativa());
          Sistema.getCadastroIngressos().criarIngresso(comVenda);
      }
      return venda;
  }
}
