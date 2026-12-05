# 📚 Guia de estudo: Radar CX

Este guia explica **o porquê** de cada parte do projeto, na ordem em que faz sentido estudar (e commitar).
Leia uma etapa, abra os arquivos citados e tente explicar em voz alta: é o melhor treino para entrevista.

---

## Etapa 1: Setup

**Arquivos:** `pom.xml`, `application.properties`, `application-postgres.properties`, `docker-compose.yml`, `RadarCxApplication.java`

- `spring-boot-starter-parent` define versões compatíveis entre si. Por isso quase nenhuma dependência tem `<version>`. As exceções são o springdoc e o OpenPDF, que não são do Spring.
- `spring-boot-starter-webmvc` é o nome novo (Spring Boot 4) do antigo `starter-web`. Além da API, ele serve as telas da pasta `static`.
- **Perfis:** sem perfil, o sistema usa o H2 em memória, que sobe rápido e não precisa instalar nada. Com o perfil `postgres`, o mesmo código usa o PostgreSQL do Docker.
- `${DB_USER:radarcx}`: lê uma variável de ambiente, com valor padrão. Assim a senha não fica fixa no código.
- `open-in-view=false`: a conexão com o banco fecha ao fim do service. Isso obriga a montar a resposta (DTO) dentro da transação, o que é uma boa prática.

```
chore: setup inicial com Spring Boot 4.2, H2, PostgreSQL e Swagger
```

## Etapa 2: Lojas

**Arquivos:** `entity/Loja.java`, `repository/LojaRepository.java`, `dto/LojaRequest.java`, `dto/LojaResponse.java`, `service/LojaService.java`, `controller/LojaController.java`

- **Camadas:** o controller recebe a requisição, o service tem as regras e o repository fala com o banco. Pergunta clássica de entrevista: "onde fica a regra de negócio?" Resposta: no service.
- **DTO como `record`:** a API não expõe a entidade. O `record` é imutável e curto.
- **Query derivada:** `existsByNomeIgnoreCase` vira SQL sozinho, a partir do nome do método.
- Regra: uma loja com reclamações não pode ser excluída, para não perder o histórico.

```
feat: CRUD de lojas
```

## Etapa 3: Reclamações e validação do cadastro

**Arquivos:** `entity/Canal.java`, `entity/GrupoMotivo.java`, `entity/Motivo.java`, `entity/Reclamacao.java`, `dto/ReclamacaoRequest.java`, `dto/ReclamacaoResponse.java`, `service/ReclamacaoService.java`, `controller/ReclamacaoController.java`, `repository/ReclamacaoRepository.java`

- **O enum `Motivo` já sabe o seu grupo.** Para criar um motivo novo, basta acrescentar uma linha. Os relatórios passam a agrupar sozinhos.
- `@Enumerated(EnumType.STRING)` grava `"ONLINE"` no banco, e não 0, 1, 2. Assim, mudar a ordem do enum não estraga os dados antigos.
- **Duas camadas de validação:**
  - **Bean Validation** (`@NotBlank`, `@NotNull`, `@Size`) valida o formato do campo.
  - **`validarCoerencia`** no service valida a regra do negócio: presencial exige loja, falha de sistema só existe online, pedido só em online/iFood.
- **Filtros opcionais** em uma query só: `(:canal IS NULL OR r.canal = :canal)`. Se o filtro vem vazio, a condição fica verdadeira e é ignorada.
- **Paginação** com `Pageable` e um `PaginaResponse` próprio, para o JSON não depender do formato interno do Spring.

```
feat: cadastro de reclamações com validação, filtros e paginação
```

## Etapa 4: Status

**Arquivos:** `entity/StatusReclamacao.java`, `dto/AtualizarStatusRequest.java`, `ReclamacaoService.atualizarStatus`

- `podeAvancarPara` usa a **ordem do enum**: só pode ir para uma etapa que vem depois. Dá para ir de ABERTO direto para RESOLVIDO, porque no SAC quase tudo é resolvido na hora.
- Para resolver é **obrigatório** dizer o que foi feito, e resolvida não muda mais. Isso garante que o histórico é confiável.
- `Clock` injetado: o service pega o "agora" de um relógio que, nos testes, é fixo. Assim os testes não dependem da hora em que rodam.

```
feat: fluxo de status com resolução obrigatória
```

## Etapa 5: Indicadores e análise automática

**Arquivos:** `service/IndicadorService.java`, `dto/Contagem.java`, `dto/LojaContagem.java`, `dto/Alerta.java`, `dto/PainelMensalResponse.java`, `dto/EcommerceResponse.java`, `dto/EvolucaoResponse.java`, `controller/IndicadorController.java`

- **Decisão de projeto:** buscar as reclamações do mês uma vez e contar com **Streams** (`groupingBy`, `counting`). Para o volume de um SAC é rápido e fácil de testar. Com milhões de linhas, o certo seria `GROUP BY` no banco. Vale comentar essa troca na entrevista.
- **Comparação com o mês anterior:** cada `Contagem` traz o número atual e o do mês passado.
- **Análise automática (`analisarSac`):** transforma números em frases (quem lidera, quais lojas concentram, o que subiu, padrão repetido). É o que torna o painel "interpretativo".
- **Alertas:** mesma loja e mesmo motivo `LIMITE_ALERTA` vezes ou mais. O foco é a **causa**, não só o caso.

```
feat: indicadores mensais, análise automática e alertas de repetição
```

## Etapa 6: Fechamento mensal e relatório em PDF

**Arquivos:** `entity/ResumoMensal.java`, `service/ResumoMensalService.java`, `controller/ResumoMensalController.java`, `service/RelatorioPdfService.java`, `controller/RelatorioController.java`

- O **fechamento** guarda o que o sistema não sabe calcular: o total de atendimentos do chatbot, os dias úteis e os textos do CX (destaques e ações). É um "upsert": cria se não existe, atualiza se já existe.
- O **PDF** (OpenPDF) segue a estrutura do relatório mensal: capa, resumo, comparação, motivos com barras, lojas, evolução, análise e planilha. Os números vêm prontos do `IndicadorService`; o `RelatorioPdfService` só desenha.
- O endpoint devolve `byte[]` com `Content-Type: application/pdf`, e o navegador abre o arquivo.

```
feat: fechamento mensal e relatórios SAC e e-commerce em PDF
```

## Etapa 7: Importação de planilha (CSV)

**Arquivos:** `service/ImportacaoCsvService.java`, `dto/ImportacaoResponse.java`, `docs/exemplo-importacao.csv`

- Cada linha passa pelo **mesmo** `ReclamacaoService.criar`, então as regras valem igual ao cadastro manual.
- Uma linha com erro **não derruba as outras**: o erro vai para a lista de retorno.
- Ticket repetido é ignorado, o que evita duplicar ao importar o mesmo arquivo duas vezes.
- O texto é normalizado (sem acento, minúsculo), então "Produto faltando no pedido" e "PRODUTO_FALTANDO" funcionam.

```
feat: importação de reclamações por CSV
```

## Etapa 8: Tratamento de erros

**Arquivos:** `exception/GlobalExceptionHandler.java`, `exception/RegraNegocioException.java`, `exception/RecursoNaoEncontradoException.java`, `dto/ErroResponse.java`

- O `@RestControllerAdvice` centraliza os erros: nenhum `try/catch` nos controllers.
- Cada tipo de erro tem seu código HTTP: 404 (não encontrado), 409 (regra de negócio), 400 (validação ou parâmetro inválido) e 500 (inesperado, sem expor detalhes internos).
- As mensagens vêm em português e a tela mostra direto para o usuário.

```
feat: tratamento global de erros com mensagens claras
```

## Etapa 9: Telas em Vue 3

**Arquivos:** `static/js/app.js`, `static/css/app.css`, `static/*.html`

- O Vue 3 é carregado por CDN: **sem Node e sem build**. O Spring Boot serve os arquivos de `static/`, e você roda tudo com um comando só.
- Cada tela é um pequeno app Vue (`criarApp`), com `data` (estado), `computed` (valores calculados), `methods` (ações) e `mounted` (o que fazer ao abrir).
- As telas só conversam com a API via `fetch`: o front é uma "camada fina" em cima do back-end, que é o mesmo que aparece no Swagger.
- Os gráficos usam Chart.js. O `$nextTick` espera o Vue desenhar o `<canvas>` antes de criar o gráfico.

```
feat: telas em Vue 3 (painel, reclamações, e-commerce, relatórios e lojas)
```

## Etapa 10: Testes

**Arquivos:** `src/test/java/...`

- **Testes de unidade com Mockito:** o banco é trocado por mocks, então dá para testar as regras sem subir o Spring. São rápidos.
- O que é testado: validação do cadastro, fluxo de status, contagens, comparação, alertas, frases da análise, separação do e-commerce, conversão do CSV e geração dos PDFs.
- `Clock.fixed(...)` deixa o "agora" sob controle.

```
test: testes das regras de cadastro, status, indicadores, CSV e PDF
```

## Etapa 11: Dados fictícios e README

**Arquivos:** `config/CargaInicialDados.java`, `README.md`

- A carga de dados cria 10 lojas e cerca de 6 meses de reclamações com uma distribuição realista, para as telas abrirem cheias.
- `new Random(2026)`: a semente fixa faz os números saírem sempre iguais, o que ajuda na apresentação.
- Só roda se o banco estiver vazio, então não duplica no PostgreSQL.

```
docs: README e dados fictícios para demonstração
```

---

## 🎤 Perguntas que podem cair na entrevista

1. **Por que DTO e não devolver a entidade?** Para não expor o banco, controlar o JSON e evitar problemas com relacionamentos LAZY.
2. **Por que a regra fica no service?** Porque o controller pode mudar (REST, tela, CSV), mas a regra é a mesma. A importação CSV reaproveita o `criar` justamente por isso.
3. **Como você testaria algo que depende da data de hoje?** Injetando um `Clock` e usando `Clock.fixed` nos testes.
4. **E se fossem milhões de reclamações?** Contar com `GROUP BY` no banco, criar índice em `data_abertura` e talvez pré-calcular o fechamento do mês.
5. **Por que Vue por CDN e não um projeto separado?** Para manter um projeto só, que roda com um comando. Separar o front (Vite) seria o próximo passo se ele crescesse.
