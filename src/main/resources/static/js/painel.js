/* Painel de Faltosos: cards de resumo, filtros, lista com telefone em destaque e ações da recepção. */
(() => {
  const { api, aviso, erro, esc, data, dataHora, chipCiclo, badgeNivel, DIAS, ORDEM_DIAS, TURNOS } = App;
  const RESULTADOS = { LEMBRETE_ENVIADO: 'Lembrete enviado', VAI_RETORNAR: 'Vai retornar', SEM_RESPOSTA: 'Sem resposta',
    AVISOU_FALTA: 'Avisou falta', QUER_CANCELAR: 'Quer cancelar' };
  const CANAIS = { WHATSAPP: 'WhatsApp', LIGACAO: 'Ligação', PRESENCIAL: 'Presencial' };
  let faltosos = [];
  let selecionado = null;
  let modalContato, modalCancelar;

  async function carregarResumo() {
    try {
      const r = await api('/api/painel/resumo');
      document.getElementById('c-ativos').textContent = r.alunosAtivos;
      document.getElementById('c-atencao').textContent = r.emAtencao;
      document.getElementById('c-critico').textContent = r.emCritico;
      document.getElementById('c-lotadas').textContent = `${r.turmasLotadas} de ${r.totalTurmas}`;
    } catch (e) { erro(e); }
  }

  async function carregarFiltros() {
    document.getElementById('f-dia').insertAdjacentHTML('beforeend',
      ORDEM_DIAS.slice(0, 6).map(d => `<option value="${d}">${DIAS[d]}</option>`).join(''));
    try {
      const [turmas, ciclos] = await Promise.all([App.turmas(), api('/api/ciclos')]);
      document.getElementById('f-turma').innerHTML = App.opcoesTurmas(turmas, { vazio: 'Todas' });
      document.getElementById('f-ciclo').insertAdjacentHTML('beforeend',
        ciclos.map(c => `<option value="${c.id}">${esc(c.nome)}</option>`).join(''));
    } catch (e) { erro(e); }
  }

  function consulta() {
    const params = new URLSearchParams();
    new FormData(document.getElementById('filtros')).forEach((v, k) => { if (v) params.set(k, v); });
    return params.toString();
  }

  async function carregarLista() {
    const corpo = document.getElementById('lista');
    try {
      const r = await api('/api/faltosos?' + consulta());
      faltosos = r.faltosos;
      document.getElementById('periodo').innerHTML = `<i class="bi bi-calendar-range me-1"></i>Período analisado: ${data(r.de)} a ${data(r.ate)}`;
      document.getElementById('total').textContent = `${r.total} aluno(s)`;
      corpo.innerHTML = faltosos.length ? faltosos.map(linha).join('')
        : '<tr><td colspan="10" class="text-center text-muted py-4"><i class="bi bi-emoji-smile me-1"></i>Nenhum aluno faltoso com esses filtros.</td></tr>';
    } catch (e) {
      corpo.innerHTML = `<tr><td colspan="10" class="text-center text-danger py-4">${esc(e.mensagem)}</td></tr>`;
    }
  }

  function linha(f, i) {
    const contato = f.ultimoContato
      ? `<div class="small">${dataHora(f.ultimoContato.dataHora)} · ${CANAIS[f.ultimoContato.canal]}</div>
         <div class="small text-muted">${RESULTADOS[f.ultimoContato.resultado]}</div>`
      : '<span class="small text-muted">Nenhum</span>';
    return `<tr class="${f.nivel === 'CRITICO' ? 'linha-critico' : 'linha-atencao'}">
      <td>${badgeNivel(f.nivel)}</td>
      <td><div class="fw-semibold">${esc(f.alunoNome)}</div><div class="small text-muted">Matrícula ${esc(f.alunoNumero)} · ${esc(f.cursoNome)}</div></td>
      <td class="text-nowrap"><span class="telefone">${esc(f.telefone)}</span>
        <button class="btn btn-link btn-sm p-0 ms-1 align-baseline" data-acao="copiar" data-i="${i}" title="Copiar telefone" aria-label="Copiar telefone de ${esc(f.alunoNome)}">
          <i class="bi bi-copy"></i></button></td>
      <td class="text-nowrap"><div>${esc(f.turmaNome)}</div><div class="small text-muted">${TURNOS[f.turno]}</div></td>
      <td>${chipCiclo(f.cicloNome, f.cicloCor)}</td>
      <td class="text-center fs-5 fw-bold">${f.faltasConsecutivas}</td>
      <td class="text-center">${f.totalFaltas}</td>
      <td>${data(f.ultimaPresenca)}</td>
      <td>${contato}</td>
      <td class="text-end text-nowrap">
        <a class="btn btn-success btn-sm" href="${esc(f.whatsappLink)}" target="_blank" rel="noopener" title="${esc(f.mensagem)}">
          <i class="bi bi-whatsapp me-1"></i>WhatsApp</a>
        <button class="btn btn-outline-primary btn-sm" data-acao="contato" data-i="${i}" title="Registrar contato"><i class="bi bi-chat-left-text"></i></button>
        <button class="btn btn-outline-danger btn-sm" data-acao="cancelar" data-i="${i}" title="Cancelar matrícula"><i class="bi bi-person-x"></i></button>
      </td></tr>`;
  }

  async function copiar(f) {
    try {
      await navigator.clipboard.writeText(f.telefone);
      aviso(`Telefone de ${f.alunoNome} copiado: ${f.telefone}`);
    } catch {
      aviso(`Telefone: ${f.telefone}`, 'info');
    }
  }

  async function abrirContato(f) {
    selecionado = f;
    document.getElementById('form-contato').reset();
    document.getElementById('contato-aluno').innerHTML =
      `<strong>${esc(f.alunoNome)}</strong> · ${esc(f.turmaNome)} · <span class="telefone fs-6">${esc(f.telefone)}</span>`;
    document.getElementById('contato-resultado').value = f.nivel === 'CRITICO' ? 'SEM_RESPOSTA' : 'LEMBRETE_ENVIADO';
    const hist = document.getElementById('contato-historico');
    hist.innerHTML = '';
    modalContato.show();
    try {
      const lista = await api(`/api/matriculas/${f.matriculaId}/contatos`);
      if (lista.length) {
        hist.innerHTML = '<div class="small fw-semibold mb-1">Contatos anteriores</div><ul class="list-group list-group-flush small">' +
          lista.map(c => `<li class="list-group-item px-0">${dataHora(c.dataHora)} · ${CANAIS[c.canal]} · ${RESULTADOS[c.resultado]}
            ${c.observacao ? `<div class="text-muted">${esc(c.observacao)}</div>` : ''}</li>`).join('') + '</ul>';
      }
    } catch (e) { erro(e); }
  }

  async function salvarContato(ev) {
    ev.preventDefault();
    try {
      await api(`/api/matriculas/${selecionado.matriculaId}/contatos`, { metodo: 'POST', corpo: {
        canal: document.getElementById('contato-canal').value,
        resultado: document.getElementById('contato-resultado').value,
        observacao: document.getElementById('contato-obs').value || null,
      } });
      modalContato.hide();
      aviso(`Contato com ${selecionado.alunoNome} registrado.`);
      carregarLista();
    } catch (e) { erro(e); }
  }

  function abrirCancelar(f) {
    selecionado = f;
    document.getElementById('form-cancelar').reset();
    document.getElementById('cancelar-aluno').innerHTML =
      `Cancelar a matrícula de <strong>${esc(f.alunoNome)}</strong> na turma <strong>${esc(f.turmaNome)}</strong>?`;
    modalCancelar.show();
  }

  async function salvarCancelamento(ev) {
    ev.preventDefault();
    try {
      await api(`/api/matriculas/${selecionado.matriculaId}/cancelamento`, { metodo: 'PATCH',
        corpo: { motivo: document.getElementById('cancelar-motivo').value } });
      modalCancelar.hide();
      aviso(`Matrícula de ${selecionado.alunoNome} cancelada. A vaga foi liberada.`);
      carregarResumo();
      carregarLista();
    } catch (e) { erro(e); }
  }

  document.addEventListener('DOMContentLoaded', () => {
    modalContato = new bootstrap.Modal('#modal-contato');
    modalCancelar = new bootstrap.Modal('#modal-cancelar');
    document.getElementById('filtros').addEventListener('submit', ev => { ev.preventDefault(); carregarLista(); });
    document.getElementById('limpar').addEventListener('click', () => { document.getElementById('filtros').reset(); carregarLista(); });
    document.getElementById('form-contato').addEventListener('submit', salvarContato);
    document.getElementById('form-cancelar').addEventListener('submit', salvarCancelamento);
    document.getElementById('lista').addEventListener('click', ev => {
      const btn = ev.target.closest('button[data-acao]');
      if (!btn) return;
      const f = faltosos[Number(btn.dataset.i)];
      ({ copiar, contato: abrirContato, cancelar: abrirCancelar })[btn.dataset.acao](f);
    });
    carregarResumo();
    carregarFiltros();
    carregarLista();
  });
})();
