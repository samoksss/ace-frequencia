/* Funções comuns a todas as telas: menu, chamadas à API, avisos e formatação. */
const App = (() => {
  const PAGINAS = [
    ['index.html', 'bi-exclamation-triangle', 'Painel de Faltosos'],
    ['chamada.html', 'bi-check2-square', 'Chamada'],
    ['historico.html', 'bi-calendar3', 'Histórico'],
    ['turmas.html', 'bi-people', 'Turmas e Matrículas'],
    ['alunos.html', 'bi-person-vcard', 'Alunos'],
  ];
  const DIAS = { MONDAY: 'Segunda', TUESDAY: 'Terça', WEDNESDAY: 'Quarta', THURSDAY: 'Quinta', FRIDAY: 'Sexta', SATURDAY: 'Sábado', SUNDAY: 'Domingo' };
  const ORDEM_DIAS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];
  const TURNOS = { MANHA: 'Manhã', TARDE: 'Tarde', NOITE: 'Noite' };

  function montarLayout() {
    const atual = location.pathname.split('/').pop() || 'index.html';
    const links = PAGINAS.map(([href, icone, nome]) =>
      `<li class="nav-item"><a class="nav-link${href === atual ? ' active' : ''}" href="${href}"><i class="bi ${icone} me-1"></i>${nome}</a></li>`).join('');
    document.body.insertAdjacentHTML('afterbegin', `
      <nav class="navbar navbar-expand-lg navbar-dark navbar-nc mb-4">
        <div class="container-xl">
          <a class="navbar-brand" href="index.html"><i class="bi bi-mortarboard me-2"></i>Frequência · New Center</a>
          <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#menu" aria-label="Abrir menu">
            <span class="navbar-toggler-icon"></span></button>
          <div class="collapse navbar-collapse" id="menu">
            <ul class="navbar-nav ms-auto">${links}
              <li class="nav-item"><a class="nav-link" href="swagger-ui.html" target="_blank"><i class="bi bi-braces me-1"></i>API</a></li>
            </ul>
          </div>
        </div>
      </nav>`);
    document.body.insertAdjacentHTML('beforeend', `
      <footer class="rodape text-center py-3">Sistema Web de Controle de Frequência · ACE 8 · UniCatólica · <strong>dados fictícios</strong></footer>
      <div class="toast-container position-fixed bottom-0 end-0 p-3" id="avisos"></div>`);
  }

  /** Chama a API e devolve o JSON. Em erro, lança {status, mensagem, campos}. */
  async function api(url, { metodo = 'GET', corpo } = {}) {
    let resp;
    try {
      resp = await fetch(url, {
        method: metodo,
        headers: corpo !== undefined ? { 'Content-Type': 'application/json' } : {},
        body: corpo !== undefined ? JSON.stringify(corpo) : undefined,
      });
    } catch (e) {
      throw { status: 0, mensagem: 'Sem conexão com o servidor. Verifique se o sistema está rodando.' };
    }
    const texto = await resp.text();
    const dados = texto ? JSON.parse(texto) : null;
    if (!resp.ok) {
      throw { status: resp.status, mensagem: (dados && dados.mensagem) || `Erro ${resp.status}`, campos: (dados && dados.campos) || {} };
    }
    return dados;
  }

  function aviso(mensagem, tipo = 'success') {
    const id = 'a' + Date.now() + Math.random().toString(16).slice(2);
    const icone = tipo === 'success' ? 'bi-check-circle' : tipo === 'danger' ? 'bi-x-octagon' : 'bi-info-circle';
    document.getElementById('avisos').insertAdjacentHTML('beforeend', `
      <div id="${id}" class="toast align-items-center text-bg-${tipo} border-0" role="alert" aria-live="assertive">
        <div class="d-flex"><div class="toast-body"><i class="bi ${icone} me-2"></i>${esc(mensagem)}</div>
        <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast" aria-label="Fechar"></button></div>
      </div>`);
    const el = document.getElementById(id);
    new bootstrap.Toast(el, { delay: tipo === 'danger' ? 7000 : 3500 }).show();
    el.addEventListener('hidden.bs.toast', () => el.remove());
  }

  function erro(e) { aviso(e && e.mensagem ? e.mensagem : String(e), 'danger'); }

  function esc(t) {
    return String(t ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  }

  /** "2026-11-23" -> "23/11/2026" (ou "23/11" com curta=true) */
  function data(iso, curta = false) {
    if (!iso) return '—';
    const [a, m, d] = iso.slice(0, 10).split('-');
    return curta ? `${d}/${m}` : `${d}/${m}/${a}`;
  }

  function dataHora(iso) {
    if (!iso) return '—';
    return `${data(iso, true)} ${iso.slice(11, 16)}`;
  }

  /** Data local (Brasil) em ISO yyyy-mm-dd. */
  function isoLocal(d) {
    const z = n => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${z(d.getMonth() + 1)}-${z(d.getDate())}`;
  }
  function deIso(iso) { const [a, m, d] = iso.split('-').map(Number); return new Date(a, m - 1, d); }

  function corTexto(hex) {
    const n = parseInt((hex || '#888888').slice(1), 16);
    const lum = (0.299 * (n >> 16) + 0.587 * ((n >> 8) & 255) + 0.114 * (n & 255)) / 255;
    return lum > 0.6 ? '#1f2328' : '#fff';
  }

  function chipCiclo(nome, cor) {
    return `<span class="chip-ciclo" style="background:${esc(cor)};color:${corTexto(cor)}">${esc(nome)}</span>`;
  }

  function badgeNivel(nivel) {
    if (nivel === 'CRITICO') return '<span class="badge badge-critico">CRÍTICO</span>';
    if (nivel === 'ATENCAO') return '<span class="badge badge-atencao">ATENÇÃO</span>';
    return '<span class="badge text-bg-secondary">—</span>';
  }

  /** Turmas ordenadas por dia e hora. */
  async function turmas() {
    const lista = await api('/api/turmas');
    return lista.sort((a, b) => ORDEM_DIAS.indexOf(a.diaSemana) - ORDEM_DIAS.indexOf(b.diaSemana) || a.horaInicio.localeCompare(b.horaInicio));
  }

  function opcoesTurmas(lista, { vazio } = {}) {
    return (vazio ? `<option value="">${esc(vazio)}</option>` : '') +
      lista.map(t => `<option value="${t.id}">${esc(t.nome)}${t.cicloNome ? ' · ' + esc(t.cicloNome) : ''} · ${TURNOS[t.turno]} · ${t.ocupacao}/${t.capacidade}</option>`).join('');
  }

  /** Data mais recente (até hoje) que cai no dia da semana da turma. */
  function ultimaDataDaTurma(diaSemana, base = new Date()) {
    const alvo = (ORDEM_DIAS.indexOf(diaSemana) + 1) % 7; // JS: domingo=0
    const d = new Date(base.getFullYear(), base.getMonth(), base.getDate());
    while (d.getDay() !== alvo) d.setDate(d.getDate() - 1);
    return d;
  }

  function parametros() { return new URLSearchParams(location.search); }

  document.addEventListener('DOMContentLoaded', montarLayout);

  return { api, aviso, erro, esc, data, dataHora, isoLocal, deIso, chipCiclo, badgeNivel, turmas, opcoesTurmas,
    ultimaDataDaTurma, parametros, DIAS, ORDEM_DIAS, TURNOS };
})();
