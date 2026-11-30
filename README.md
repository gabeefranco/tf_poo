# TF_POO
Projeto criado automaticamente com:

- Java 25
- Spring Boot 4.1.0
- Vaadin 25.2.1
- Maven

## Executar em modo de desenvolvimento

```bash
mvn spring-boot:run
```

Depois acesse:

```text
http://localhost:8080
```

## Decisões de desenvolvimento

Decisões tomadas pelo grupo ao longo do desenvolvimento, em ordem cronológica (levantadas a partir do histórico de commits).

1. **Formato dos IDs simplificado.** Os IDs passaram de `E001` para `E1` (o mesmo vale para `V`, `I`). Os CSVs foram convertidos com o script `consertar_ids.py`. Com isso, cada cadastro gera o próximo ID só concatenando o prefixo com um contador (`"E" + ++lastId`).
2. **`modalidades_evento.csv` renomeado para `promocoes.csv`.** O arquivo só guarda o desconto e o limite de ingressos promocionais de cada evento, então virou a entidade `Promocao` (com o `CadastroPromocoes`).
3. **Classes `Cadastro*` em vez de `*Controller`.** As classes que guardam e manipulam as coleções (`CadastroEventos`, `CadastroVendas`, `CadastroIngressos`, `CadastroPromocoes`) seguem o padrão de "cadastro" visto em aula. Cada uma mantém uma `List` da sua entidade e gera os IDs.
4. **Herança e polimorfismo nos ingressos.** `Ingresso` é uma classe abstrata com os métodos abstratos `calcularPreco(precoBase)` e `permiteEntradaAntecipada()`. Cada modalidade é uma subclasse com a própria regra:
   - `IngressoInteira`: preço base;
   - `IngressoMeia`: metade do preço base, guarda a justificativa;
   - `IngressoVip`: preço base × 1,5, e é o único com entrada antecipada;
   - `IngressoPromocional`: preço base com o desconto percentual da promoção do evento.

   O `CadastroIngressos` decide qual subclasse instanciar a partir do campo `modalidade`. O resto do sistema (valor total da venda, arrecadação, contagem de entrada antecipada) trabalha só com `Ingresso`.
5. **Records para entidades imutáveis e DTOs.** `Evento`, `Venda` e `Promocao` são `record`s, porque não mudam depois de criados. Os dados de entrada (do CSV ou da tela) chegam aos cadastros como DTOs (`CriarEventoDTO`, `CriarVendaDTO`, `CriarIngressoDTO`, no pacote `dto`) sem ID, e quem gera o ID é o cadastro. Assim, a carga do CSV e a criação pela interface passam pelo mesmo método.
6. **Organização em pacotes.** `entidades`, `cadastros`, `dto`, `consultas` e `ui`.
7. **Interface Vaadin com rotas separadas.** O `MainView` inicial foi trocado por um `LayoutPrincipal` (menu lateral) e por telas próprias: `EventosView` (lista, rota inicial), `EventoView` (detalhe e consultas gerenciais de um evento), `CadastroEventoView`, `VendaView` e `RankingEventosView`.
8. **Classe `Sistema` como ponto central.** `Sistema` cria os cadastros e carrega os CSVs na inicialização (`App.main` chama `Sistema.inicializarSistema()`). As telas e os cadastros acessam uns aos outros pelos getters estáticos de `Sistema`. Assim, o mesmo conjunto de dados fica em memória para toda a aplicação, sem banco de dados.
9. **Consultas de eventos com a interface `MetodoConsultaEventos`.** Cada filtro de eventos é uma classe que implementa `consulta(List<Evento>)`, como `MetodoEventosFuturos` (filtra por local e período) e `MetodoEventosRealizados`. `CadastroEventos.consultaEventos(metodo)` recebe qualquer uma delas, então dá para adicionar um filtro novo sem mexer no cadastro.
10. **Registro de venda em duas fases.** `CadastroVendas.registrarVenda` primeiro valida tudo (evento existe, venda tem ingressos, evento ainda não aconteceu, capacidade, cota de promocionais) e só depois cria a venda e os ingressos. Assim, uma venda inválida não deixa nada pela metade nos cadastros.
11. **Consultas gerenciais com Stream API no `CadastroVendas`.** Arrecadação total, percentual de ocupação, modalidade mais vendida, quantidade com entrada antecipada e arrecadação por modalidade ficam no cadastro, calculadas com streams (`groupingBy`, `reducing`, `filter`, `count`). Os resultados compostos viram records próprios (`ArrecadacaoModalidade`).
12. **Ranking de eventos no `CadastroEventos`.** `getRanking()` ordena os eventos por ingressos vendidos usando stream e devolve uma lista de `EntradaRankingEvento` (posição, evento, quantidade). A `RankingEventosView` só exibe o resultado.
13. **Formatação de valores centralizada.** A classe `ui.Formatos` formata os `BigDecimal` monetários sempre com duas casas decimais no padrão pt-BR. Todas as telas usam a mesma função.
