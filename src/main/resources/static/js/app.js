/*
 * Código compartilhado pelas telas do Radar CX.
 *
 * Cada tela é uma página HTML com um pequeno app Vue 3. O Vue é carregado por CDN,
 * então não precisa de Node nem de build: o próprio Spring Boot entrega os arquivos.
 * As telas só conversam com a API (/api/...) usando fetch.
 */

// ---------------------------------------------------------------- chamadas à API

/** Faz a requisição e, se der erro, lança a mensagem que o back-end mandou. */
async function api(metodo, url, corpo) {
  const opcoes = { method: metodo, headers: {} };
  if (corpo instanceof FormData) {
    opcoes.body = corpo; // upload de arquivo: o navegador monta o cabeçalho sozinho
  } else if (corpo !== undefined) {
    opcoes.headers['Content-Type'] = 'application/json';
    opcoes.body = JSON.stringify(corpo);
  }
  const resposta = await fetch(url, opcoes);
  if (resposta.status === 204) return null;
  const dados = await resposta.json().catch(() => null);
  if (!resposta.ok) {
    let mensagem = (dados && dados.mensagem) || 'Erro ' + resposta.status;
    if (dados && dados.campos && dados.campos.length) {
      mensagem += ' ' + dados.campos.map(c => c.mensagem).join(' ');
    }
    throw new Error(mensagem);
  }
  return dados;
}

const apiGet = url => api('GET', url);

// ---------------------------------------------------------------- formatação

function fmtData(iso) {
  if (!iso) return '—';
  return new Date(iso).toLocaleDateString('pt-BR', { day: '2-digit', month: '2-digit' });
}

function fmtDataHora(iso) {
  if (!iso) return '—';
  const d = new Date(iso);
  return d.toLocaleDateString('pt-BR') + ' ' + d.toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' });
}

function fmtNumero(valor, casas = 1) {
  if (valor === null || valor === undefined) return '—';
  return Number(valor).toLocaleString('pt-BR', { minimumFractionDigits: 0, maximumFractionDigits: casas });
}

/** Classe CSS da etiqueta de status. */
function classeStatus(status) {
  return { ABERTO: 'b-azul', EM_ANDAMENTO: 'b-laranja', RESOLVIDO: 'b-verde' }[status] || 'b-cinza';
}

// ---------------------------------------------------------------- mês de referência

const NOMES_MESES = ['Janeiro', 'Fevereiro', 'Março', 'Abril', 'Maio', 'Junho', 'Julho', 'Agosto',
  'Setembro', 'Outubro', 'Novembro', 'Dezembro'];

// Meses de trabalho criados no sistema ([{ valor: '2026-12', nome: 'Dezembro de 2026' }, ...]).
// Vêm da API quando a tela abre (ver criarApp).
let MESES = [];

/** Meses para os campos de seleção, do mais novo para o mais antigo. */
function ultimosMeses() {
  return MESES.slice();
}

/** Nome do próximo mês a ser criado ("Janeiro de 2027"), a partir do último mês criado. */
function nomeProximoMes() {
  if (!MESES.length) return 'o primeiro mês';
  const { ano, mes } = lerMes(MESES[0].valor);
  const proximo = new Date(ano, mes, 1); // mes já é 1-12, então isto é o mês seguinte
  return NOMES_MESES[proximo.getMonth()] + ' de ' + proximo.getFullYear();
}

/** Cria o próximo mês (ex.: depois de dezembro, cria janeiro) e recarrega a tela. */
async function criarMes() {
  if (!confirm(`Criar o mês ${nomeProximoMes()}?\n\nMeses já criados: ${MESES.map(m => m.nome).join(', ')}`)) return;
  try {
    const novo = await api('POST', '/api/meses');
    avisar(`${novo.nome} criado.`);
    setTimeout(() => location.reload(), 800);
  } catch (e) {
    avisar(e.message, 'erro');
  }
}

/** "2026-12" -> { ano: 2026, mes: 12 } */
function lerMes(valor) {
  if (!valor) return { ano: null, mes: null };
  const [ano, mes] = valor.split('-').map(Number);
  return { ano, mes };
}

// ---------------------------------------------------------------- gráficos (Chart.js)

const CORES = { azul: '#2155CD', laranja: '#E07B14', cinza: '#A3ADBD', verde: '#1E7A46' };
const _graficos = {};

/** Cria ou recria um gráfico no <canvas id="...">. */
function desenharGrafico(id, config) {
  if (_graficos[id]) _graficos[id].destroy();
  config.options = Object.assign({ responsive: true, maintainAspectRatio: false, animation: false }, config.options || {});
  _graficos[id] = new Chart(document.getElementById(id), config);
}

/** Barras horizontais a partir de uma lista de Contagem do back-end. */
function graficoBarras(id, contagens, cor = CORES.azul) {
  desenharGrafico(id, {
    type: 'bar',
    data: {
      labels: contagens.map(c => c.descricao),
      datasets: [{ label: 'Reclamações', data: contagens.map(c => c.quantidade), backgroundColor: cor, borderRadius: 6, maxBarThickness: 22 }]
    },
    options: { indexAxis: 'y', plugins: { legend: { display: false } },
      scales: { x: { beginAtZero: true, ticks: { precision: 0 } }, y: { grid: { display: false } } } }
  });
}

/** Barras empilhadas por loja: online x presencial x outros. */
function graficoLojas(id, lojas) {
  desenharGrafico(id, {
    type: 'bar',
    data: {
      labels: lojas.map(l => l.loja),
      datasets: [
        { label: 'Online / iFood', data: lojas.map(l => l.online), backgroundColor: CORES.azul, borderRadius: 4, maxBarThickness: 22 },
        { label: 'Presencial', data: lojas.map(l => l.presencial), backgroundColor: CORES.laranja, borderRadius: 4, maxBarThickness: 22 },
        { label: 'Outros', data: lojas.map(l => l.outros), backgroundColor: CORES.cinza, borderRadius: 4, maxBarThickness: 22 }
      ]
    },
    options: { indexAxis: 'y', plugins: { legend: { position: 'bottom' } },
      scales: { x: { stacked: true, ticks: { precision: 0 } }, y: { stacked: true, grid: { display: false } } } }
  });
}

// ---------------------------------------------------------------- montagem das telas

// Ícones em SVG (traço simples), usados no menu
const ICONES = {
  radar: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2" stroke-linecap="round" aria-hidden="true"><circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="5"/><path d="M12 12l6-6"/></svg>',
  painel: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true"><path d="M4 20V10M10 20V4M16 20v-7M22 20H2"/></svg>',
  reclamacoes: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/><path d="M8 9h8M8 13h5"/></svg>',
  ecommerce: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true"><circle cx="9" cy="20" r="1.5"/><circle cx="18" cy="20" r="1.5"/><path d="M2 3h3l2.5 12h11L21 7H6"/></svg>',
  relatorio: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true"><path d="M14 3H6a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V9z"/><path d="M14 3v6h6M8 13h8M8 17h5"/></svg>',
  lojas: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true"><path d="M3 9l1.5-5h15L21 9M3 9v11h18V9M3 9h18M9 20v-6h6v6"/></svg>'
};

const PAGINAS = [
  { id: 'painel', href: 'index.html', nome: 'Painel de análise', secao: 'Análise' },
  { id: 'ecommerce', href: 'ecommerce.html', nome: 'E-commerce', secao: 'Análise' },
  { id: 'relatorio', href: 'relatorio.html', nome: 'Relatórios (PDF)', secao: 'Análise' },
  { id: 'reclamacoes', href: 'reclamacoes.html', nome: 'Reclamações', secao: 'Atendimento' },
  { id: 'lojas', href: 'lojas.html', nome: 'Lojas', secao: 'Atendimento' }
];

/** Monta o menu lateral, agrupando as páginas por seção e marcando a página atual. */
function montarMenu(paginaAtual) {
  let html = `
    <a class="marca" href="index.html">
      <span class="marca-icone">${ICONES.radar}</span>
      <span><span class="marca-nome">Radar CX</span><br><span class="marca-empresa">Abimael Supermercados</span></span>
    </a>`;
  let secaoAtual = '';
  for (const p of PAGINAS) {
    if (p.secao !== secaoAtual) {
      secaoAtual = p.secao;
      html += `<div class="secao">${p.secao}</div>`;
    }
    html += `<a class="nav-item ${p.id === paginaAtual ? 'ativo' : ''}" href="${p.href}"
               ${p.id === paginaAtual ? 'aria-current="page"' : ''}>${ICONES[p.id]}${p.nome}</a>`;
  }
  html += `
    <div class="rodape-menu">
      <a href="/swagger-ui.html" target="_blank">Documentação da API</a><br>
      Projeto de portfólio · dados fictícios
    </div>`;
  document.getElementById('menu').innerHTML = html;
}

/** Visual padrão dos gráficos: mesma fonte e cores discretas em todas as telas. */
function configurarGraficos() {
  if (!window.Chart) return;
  Chart.defaults.font.family = 'Inter, system-ui, sans-serif';
  Chart.defaults.font.size = 12;
  Chart.defaults.color = '#5B6678';
  Chart.defaults.borderColor = '#EEF1F5';
  Chart.defaults.plugins.legend.labels.usePointStyle = true;
  Chart.defaults.plugins.legend.labels.boxWidth = 8;
  Chart.defaults.plugins.tooltip.backgroundColor = '#101828';
  Chart.defaults.plugins.tooltip.padding = 10;
  Chart.defaults.plugins.tooltip.cornerRadius = 8;
}

/**
 * Deixa os números e os textos entre aspas em negrito nas frases de análise.
 * O texto é escapado antes, para nada virar HTML por engano.
 */
function destacar(frase) {
  const seguro = frase.replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
  return seguro
    .replace(/&quot;(.+?)&quot;/g, '<strong>"$1"</strong>')
    .replace(/(\d+(?:,\d+)?%?)/g, '<strong>$1</strong>');
}

/**
 * Cria o app Vue da página: monta o menu, configura os gráficos e deixa as funções
 * de formatação disponíveis nos templates.
 */
async function criarApp(paginaAtual, definicao) {
  montarMenu(paginaAtual);
  configurarGraficos();
  try {
    MESES = await apiGet('/api/meses');
  } catch (e) {
    avisar('Não foi possível carregar os meses: ' + e.message, 'erro');
  }
  const app = Vue.createApp(definicao);
  // Assim os templates podem usar {{ fmtDataHora(...) }}, classeStatus(...), destacar(...) etc.
  Object.assign(app.config.globalProperties, { fmtData, fmtDataHora, fmtNumero, classeStatus, destacar, avisar, criarMes, nomeProximoMes });
  app.mount('#app');
  return app;
}
/** Mensagem rápida no canto da tela. tipo: 'ok' ou 'erro'. */
function avisar(mensagem, tipo = 'ok') {
  let caixa = document.getElementById('avisos');
  if (!caixa) {
    caixa = document.createElement('div');
    caixa.id = 'avisos';
    document.body.appendChild(caixa);
  }
  const item = document.createElement('div');
  item.className = 'aviso ' + tipo;
  item.setAttribute('role', 'status');
  item.textContent = mensagem;
  caixa.appendChild(item);
  setTimeout(() => item.remove(), tipo === 'erro' ? 7000 : 3500);
}
