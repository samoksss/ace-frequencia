/* Chamada digital por turma e data: 1ª e 2ª hora, "todos presentes", salvar e corrigir. */
(() => {
  const { api, aviso, esc, data, dataHora, chipCiclo, isoLocal, deIso } = App;
  let turmas = [];
  let chamada = null;
  let marcacoes = new Map();
  let alterado = false;

  const $ = id => document.getElementById(id);
  const turmaAtual = () => turmas.find(t => String(t.id) === $('turma').value);

  function resultado(h1, h2) {
    if (h1 === 'FALTA' && h2 === 'FALTA') return '<span class="badge text-bg-danger">Falta</span>';
    if (h1 === 'FALTA' || h2 === 'FALTA') return '<span class="badge text-bg-warning">Parcial</span>';
    return '<span class="badge text-bg-success">Presente</span>';
  }

  function botaoHora(id, hora, valor, desabilitado) {
    const presente = valor === 'PRESENTE';
    return `<button class="btn btn-sm btn-hora ${presente ? 'presente' : 'falta'}" data-id="${id}" data-hora="${hora}"
      ${desabilitado ? 'disabled' : ''} aria-pressed="${!presente}" aria-label="${hora === 'h1' ? '1ª' : '2ª'} hora: ${presente ? 'presente' : 'falta'}">
      <i class="bi ${presente ? 'bi-check-lg' : 'bi-x-lg'} me-1"></i>${presente ? 'Presente' : 'Falta'}</button>`;
  }

  function render() {
    const linhas = chamada.alunos.map((a, i) => {
      const m = marcacoes.get(a.matriculaId);
      const cancelada = a.statusMatricula !== 'ATIVA';
      return `<tr class="${cancelada ? 'text-muted' : ''}">
        <td class="text-muted small">${i + 1}</td>
        <td><div class="fw-semibold">${esc(a.alunoNome)}${cancelada ? ' <span class="badge text-bg-secondary">matrícula cancelada</span>' : ''}</div>
            <div class="small text-muted">Matrícula ${esc(a.alunoNumero)}</div></td>
        <td>${chipCiclo(a.cicloNome, a.cicloCor)}</td>
        <td class="text-center">${botaoHora(a.matriculaId, 'h1', m.h1, cancelada)}</td>
        <td class="text-center">${botaoHora(a.matriculaId, 'h2', m.h2, cancelada)}</td>
        <td>${resultado(m.h1, m.h2)}</td></tr>`;
    }).join('');
    $('alunos').innerHTML = linhas || '<tr><td colspan="6" class="text-center text-muted py-4">Nenhum aluno ativo nesta turma.</td></tr>';
    const valores = [...marcacoes.values()];
    const faltas = valores.filter(m => m.h1 === 'FALTA' && m.h2 === 'FALTA').length;
    const parciais = valores.filter(m => (m.h1 === 'FALTA') !== (m.h2 === 'FALTA')).length;
    $('contagem').textContent = `${valores.length} aluno(s) · ${valores.length - faltas - parciais} presente(s) · ${parciais} parcial(is) · ${faltas} falta(s)`;
    renderStatus();
  }

  function renderStatus() {
    let html;
    if (alterado) html = '<span class="badge text-bg-warning"><i class="bi bi-pencil me-1"></i>Alterações não salvas</span>';
    else if (chamada.salva) {
      const ultima = chamada.alunos.map(a => a.atualizadoEm).filter(Boolean).sort().pop();
      html = `<span class="badge text-bg-success"><i class="bi bi-cloud-check me-1"></i>Salva${ultima ? ' · última alteração ' + dataHora(ultima) : ''}</span>`;
    } else html = '<span class="badge text-bg-secondary"><i class="bi bi-file-earmark me-1"></i>Chamada nova (ainda não salva)</span>';
    $('status').innerHTML = html;
  }

  async function carregar() {
    const t = turmaAtual();
    if (!t || !$('data').value) return;
    history.replaceState(null, '', `?turma=${t.id}&data=${$('data').value}`);
    $('ver-historico').href = `historico.html?turma=${t.id}&mes=${$('data').value.slice(0, 7)}`;
    $('erro').classList.add('d-none');
    try {
      chamada = await api(`/api/turmas/${t.id}/chamadas/${$('data').value}`);
      marcacoes = new Map(chamada.alunos.map(a => [a.matriculaId, { h1: a.primeiraHora, h2: a.segundaHora }]));
      alterado = false;
      $('titulo').textContent = `${chamada.turmaNome} · ${data(chamada.data)}`;
      $('painel-chamada').classList.remove('d-none');
      render();
    } catch (e) {
      $('painel-chamada').classList.add('d-none');
      $('erro').innerHTML = `<i class="bi bi-exclamation-triangle me-1"></i>${esc(e.mensagem)}`;
      $('erro').classList.remove('d-none');
    }
  }

  function dataPadrao() {
    const t = turmaAtual();
    if (t) $('data').value = isoLocal(App.ultimaDataDaTurma(t.diaSemana));
  }

  function moverSemana(delta) {
    if (!$('data').value) return;
    const d = deIso($('data').value);
    d.setDate(d.getDate() + 7 * delta);
    $('data').value = isoLocal(d);
    carregar();
  }

  async function salvar() {
    const t = turmaAtual();
    const registros = chamada.alunos.filter(a => a.statusMatricula === 'ATIVA').map(a => {
      const m = marcacoes.get(a.matriculaId);
      return { matriculaId: a.matriculaId, primeiraHora: m.h1, segundaHora: m.h2 };
    });
    $('salvar').disabled = true;
    try {
      chamada = await api(`/api/turmas/${t.id}/chamadas/${$('data').value}`, { metodo: 'PUT', corpo: { registros } });
      marcacoes = new Map(chamada.alunos.map(a => [a.matriculaId, { h1: a.primeiraHora, h2: a.segundaHora }]));
      alterado = false;
      render();
      aviso(`Chamada de ${chamada.turmaNome} em ${data(chamada.data)} salva.`);
    } catch (e) { App.erro(e); } finally { $('salvar').disabled = false; }
  }

  window.addEventListener('beforeunload', ev => { if (alterado) { ev.preventDefault(); ev.returnValue = ''; } });

  document.addEventListener('DOMContentLoaded', async () => {
    try { turmas = await App.turmas(); } catch (e) { App.erro(e); return; }
    $('turma').innerHTML = App.opcoesTurmas(turmas);
    const p = App.parametros();
    if (p.get('turma')) $('turma').value = p.get('turma');
    if (p.get('data')) $('data').value = p.get('data'); else dataPadrao();
    $('data').max = isoLocal(new Date());

    $('turma').addEventListener('change', () => { dataPadrao(); carregar(); });
    $('data').addEventListener('change', carregar);
    $('semana-anterior').addEventListener('click', () => moverSemana(-1));
    $('semana-seguinte').addEventListener('click', () => moverSemana(1));
    $('salvar').addEventListener('click', salvar);
    $('todos-presentes').addEventListener('click', () => {
      chamada.alunos.filter(a => a.statusMatricula === 'ATIVA').forEach(a => marcacoes.set(a.matriculaId, { h1: 'PRESENTE', h2: 'PRESENTE' }));
      alterado = true;
      render();
    });
    $('alunos').addEventListener('click', ev => {
      const btn = ev.target.closest('button[data-hora]');
      if (!btn) return;
      const m = marcacoes.get(Number(btn.dataset.id));
      m[btn.dataset.hora] = m[btn.dataset.hora] === 'PRESENTE' ? 'FALTA' : 'PRESENTE';
      alterado = true;
      render();
    });
    carregar();
  });
})();
