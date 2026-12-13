#  Radar CX

Sistema para **registrar, acompanhar e analisar reclamações de clientes** de uma rede de supermercados, com **painel de análise** e **relatório mensal em PDF** gerado automaticamente.

> Projeto de portfólio criado a partir da minha experiência com **Customer Experience (CX) e SAC**.
> A empresa (**Abimael Supermercados**), as lojas, os clientes e todos os números são **fictícios**.

---

##  A ideia

Em um SAC, as reclamações chegam pelo chatbot e são resolvidas na hora: produto com problema, por exemplo, o cliente volta à loja com o produto e a nota fiscal para troca ou estorno. O trabalho mais demorado vem depois: **contar, agrupar e comparar** tudo isso para montar o relatório mensal à mão.

O Radar CX resolve essa parte:

1. O SAC **cadastra** cada reclamação, e o sistema **valida** o cadastro.
2. Cada reclamação tem status: **Aberto → Em andamento → Resolvido**.
3. O sistema **calcula os indicadores**: por canal, grupo, motivo e loja, além da comparação com o mês anterior e da evolução mês a mês.
4. Ele também **interpreta os números** e escreve frases de análise, como *"Produto faltando no pedido lidera: 15 de 48 reclamações (31,3%)"*.
5. Avisa quando um **padrão se repete**: mesma loja com o mesmo motivo 3 vezes ou mais no mês.
6. Gera os **relatórios em PDF** (SAC e E-commerce) com um clique.

##  Telas

| Tela |  |
|---|---|
| **Painel de análise** | Números do mês, análise automática, alertas, gráficos por canal, grupo, motivo e loja, evolução de 6 meses |
| **Reclamações** | Lista com filtros (mês, loja, canal, motivo, status, busca), paginação e importação de planilha CSV |
| **Cadastro / Detalhe** | Cadastrar, editar e mudar o status, registrando o que foi feito |
| **E-commerce** | Reclamações de pedido x sistema x iFood, assuntos, lojas e ocorrências |
| **Relatórios (PDF)** | Completar o fechamento do mês e gerar os PDFs |
| **Lojas** | Cadastro das lojas |

##  Imagens

### Painel de análise
![Painel de análise](docs/imagens/painel.png)

### Reclamações
![Lista de reclamações](docs/imagens/reclamacoes.png)

### Detalhe e andamento da reclamação
![Detalhe e andamento da reclamação](docs/imagens/detalhe-reclamacao.png)

### Cadastro de reclamação
![Cadastro de reclamação](docs/imagens/nova-reclamacao.png)

### Lojas
![Lojas](docs/imagens/lojas.png)

### Relatório SAC (PDF)
![Relatório SAC em PDF](docs/imagens/relatorio-sac-pdf.png)

### Relatório E-commerce (PDF)
![Relatório E-commerce em PDF](docs/imagens/relatorio-ecommerce-pdf.png)

##  Regras de negócio

**Validação do cadastro**
- Compra **presencial** precisa da **loja**.
- **Falha de sistema** (código/link não recebido, app/site fora do ar) só existe no canal **online** e não tem loja.
- **Número de pedido** só vale para compras **online ou iFood**.
- A data da reclamação não pode estar no futuro.

**Status**
- Só anda para frente: `ABERTO → EM_ANDAMENTO → RESOLVIDO`. Pode ir direto de Aberto para Resolvido, porque no SAC quase tudo se resolve na hora.
- Para resolver, é obrigatório descrever **o que foi feito**.
- Reclamação **resolvida não pode mais ser alterada**.

**Meses**
- **Novembro de 2026** é um mês de **teste**, com dados fictícios, para conferir as telas e os relatórios.
- **Dezembro de 2026** começa **zerado**: é o primeiro mês de uso real. Meses anteriores ficam nos relatórios antigos, fora do sistema.
- O botão **Criar mês** abre o próximo mês (ex.: janeiro de 2027) quando você quiser.
- Só é possível cadastrar ou importar reclamação de um mês que já foi criado.

**Análise**
- Cada motivo pertence a um **grupo**: pedido e entrega, qualidade do produto, atendimento na loja, pagamento ou plataforma online.
- **Alerta de repetição:** mesma loja e mesmo motivo, 3 vezes ou mais no mês.
- **E-commerce:** separa reclamação de *pedido* (entrega, mercadoria, entregador), de *sistema* e do *iFood*.

##  Tecnologias

- **Java 21** e **Spring Boot 4.2**: Spring Web MVC, Spring Data JPA, Bean Validation
- **Vue 3**, **Bootstrap 5** e **Chart.js** nas telas (por CDN, sem build: o próprio Spring Boot serve as páginas)
- **OpenPDF** para gerar os relatórios em PDF
- **H2** (desenvolvimento) e **PostgreSQL 17** (via Docker Compose)
- **springdoc-openapi** (Swagger)
- **JUnit 5, Mockito e AssertJ**
- **Maven** (com Maven Wrapper)
- **jpackage** e **GitHub Actions** para gerar o executável Windows com Java embutido

## 📁 Organização do código

```
src/main/java/br/com/radarcx
├── config/       → relógio, Swagger e carga de dados fictícios
├── controller/   → endpoints REST (/api/...)
├── service/      → regras de negócio, indicadores, análise e PDF
├── repository/   → acesso ao banco (Spring Data JPA)
├── entity/       → tabelas e enums (Canal, Motivo, GrupoMotivo, Status)
├── dto/          → o que entra e sai da API (records)
└── exception/    → erros padronizados (@RestControllerAdvice)

src/main/resources/static → telas em Vue 3 (HTML + JS)
```

## Baixar e usar no Windows (sem instalar nada)

1. Vá em **[Releases](https://github.com/bimadevfull/radar-cx/releases/latest)** e baixe o **`RadarCX-windows.zip`**
2. Descompacte e abra a pasta **RadarCX**
3. Dê dois cliques em **`RadarCX.exe`**: o sistema abre sozinho numa janela própria, como um aplicativo

O Java já vem dentro do pacote. A versão Windows abre com **novembro de 2026 como mês de teste** (dados fictícios) e **dezembro de 2026 zerado**, pronto para o uso. Os dados ficam salvos em `C:\Users\<você>\RadarCX\dados`. Para desligar, feche a janela preta.

> Se o Windows mostrar "O Windows protegeu o computador", clique em **Mais informações → Executar assim mesmo**. Isso acontece porque o programa não tem assinatura digital paga, o que é comum em projetos de estudo.

**Gerar o .exe você mesmo** (com JDK 21): `.\scripts\gerar-exe.ps1`. O resultado fica em `target\RadarCX-windows.zip`. Sempre que o código muda, o GitHub Actions gera e publica o pacote novo automaticamente.

## Como rodar

Pré-requisito: **Java 21**. Não precisa instalar o Maven.

```bash
# Linux / Mac
./mvnw spring-boot:run

# Windows (PowerShell)
.\mvnw.cmd spring-boot:run
```

Abra **http://localhost:8080**. Na primeira vez, o sistema cria lojas e cerca de 6 meses de reclamações fictícias.

| Endereço | O que é |
|---|---|
| http://localhost:8080 | Painel de análise |
| http://localhost:8080/swagger-ui.html | Documentação da API |
| http://localhost:8080/h2-console | Banco H2 (JDBC URL `jdbc:h2:mem:radarcx`, usuário `sa`, sem senha) |

**Com PostgreSQL:**

```bash
docker compose up -d
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

**Testes:**

```bash
./mvnw test
```

##  Exemplos de requisição

```bash
# Cadastrar uma reclamação
curl -X POST http://localhost:8080/api/reclamacoes \
  -H "Content-Type: application/json" \
  -d '{"cliente":"Ana","ticket":"60001","lojaId":1,"canal":"ONLINE","motivo":"PRODUTO_FALTANDO","detalhe":"Arroz 5 kg","numeroPedido":"2109001"}'

# Resolver, dizendo o que foi feito
curl -X PATCH http://localhost:8080/api/reclamacoes/1/status \
  -H "Content-Type: application/json" \
  -d '{"status":"RESOLVIDO","resolucao":"Estorno do item faltante e aviso à separação da loja."}'

# Indicadores e análise de um mês
curl "http://localhost:8080/api/indicadores/painel?ano=2026&mes=11"

# Relatório em PDF
curl -o relatorio-sac.pdf "http://localhost:8080/api/relatorios/sac.pdf?ano=2026&mes=11"
```

Exemplo de erro (regra de negócio):

```json
{
  "status": 409,
  "erro": "Conflict",
  "mensagem": "Reclamação presencial precisa da loja.",
  "caminho": "/api/reclamacoes",
  "campos": []
}
```

## 📄 Importar planilha (CSV)

Na tela **Reclamações → Importar planilha (CSV)**. O arquivo usa colunas separadas por `;`, que é o padrão do Excel em português. Há um exemplo pronto em [`docs/exemplo-importacao.csv`](docs/exemplo-importacao.csv).

```
data;cliente;ticket;loja;canal;motivo;detalhe;pedido
03/11/2026;Ana;60001;Jardim Primavera;Online;Produto faltando no pedido;Arroz 5 kg;2109001
```

Cada linha passa pelas mesmas validações do cadastro. Tickets repetidos são ignorados e as linhas com erro aparecem na tela.
