/* Turmas com ocupação (RN01/RN02), alunos ativos, matrícula com as regras e cancelamento com motivo. */
(() => {
  const { api, aviso, esc, data, chipCiclo, DIAS, ORDEM_DIAS, TURNOS } = App;
  const $ = id => document.getElementById(id);
  let turmas = [];
  let turmaSel = null;
  let matriculas = [];
  let cancelando = null;
  let modalMatricula, modalCancelar, modalTurma;

  function barra(valor, max, cor) {
    const pct = Math.round(100 * valor / max);
    return `<div class="progress" role="progressbar" aria-valuenow="${valor}" aria-valuemin="0" aria-valuemax="${max}">
      <div class="progress-bar ${cor}" style="width:${pct}%"></div></div>`;
  }

  function renderTurmas() {
    $('cards-turmas').innerHTML = turmas.map(t => {
      const corOcup = t.lotada ? 'bg-danger' : t.ocupacao >= 17 ? 'bg-warning' : 'bg-success';
      const corAv = t.avancados >= t.limiteAvancados ? 'bg-danger' : 'bg-info';
      return `<div class="col-12 col-sm-6 col-lg-3">
        <div class="card card-turma shadow-sm h-100 ${turmaSel && turmaSel.id === t.id ? 'selecionada' : ''}">
          <div class="card-body">
            <div class="d-flex justify-content-between align-items-start mb-2">
              <div><div class="fw-bold fs-5">${esc(t.nome)}</div><div class="small text-muted">${TURNOS[t.turno]}</div>
                <div class="mt-1">${t.cicloNome ? chipCiclo(t.cicloNome, t.cicloCor) : '<span class="small text-muted">sem alunos (aceita ciclo novo)</span>'}</div></div>
              ${t.lotada ? '<span class="badge text-bg-danger">Lotada</span>' : `<span class="badge text-bg-light border">${t.vagas} vaga(s)</span>`}
            </div>
            <div class="small d-flex justify-content-between"><span>Alunos</span><strong>${t.ocupacao}/${t.capacidade}</strong></div>
            ${barra(t.ocupacao, t.capacidade, corOcup)}
            <div class="small d-flex justify-content-between mt-2"><span>Cursos avançados</span><strong>${t.avancados}/${t.limiteAvancados}</strong></div>
            ${barra(t.avancados, t.limiteAvancados, corAv)}
          </div>
          <div class="card-footer bg-white border-0 pt-0">
            <button class="btn btn-outline-primary btn-sm w-100" data-turma="${t.id}"><i class="bi bi-people me-1"></i>Ver alunos</button>
          </div>
        </div></div>`;
    }).join('') || '<div class="col-12 text-muted">Nenhuma turma cadastrada.</div>';
  }

  async function carregarTurmas() {
    turmas = await App.turmas();
    if (turmaSel) turmaSel = turmas.find(t => t.id === turmaSel.id) || null;
    renderTurmas();
  }

  async function selecionar(id) {
    turmaSel = turmas.find(t => t.id === id);
    renderTurmas();
    history.replaceState(null, '', `?turma=${id}`);
    $('painel-alunos').classList.remove('d-none');
    $('titulo-turma').textContent = turmaSel.nome;
    $('ocupacao-turma').textContent = `${turmaSel.resumoOcupacao} · ${TURNOS[turmaSel.turno]}${turmaSel.cicloNome ? ' · ciclo ' + turmaSel.cicloNome : ''}`;
    $('link-chamada').href = `chamada.html?turma=${id}`;
    try {
      matriculas = await api(`/api/turmas/${id}/matriculas`);
      $('alunos-turma').innerHTML = matriculas.map((m, i) => `<tr>
        <td><div class="fw-semibold">${esc(m.alunoNome)}</div><div class="small text-muted">Matrícula ${esc(m.alunoNumero)}</div></td>
        <td class="text-nowrap">${esc(m.telefone)}</td>
        <td>${esc(m.cursoNome)} ${m.categoria === 'AVANCADO' ? '<span class="badge text-bg-info">avançado</span>' : ''}</td>
        <td>${chipCiclo(m.cicloNome, m.cicloCor)}</td>
        <td>${data(m.dataInicio)}</td><td>${data(m.dataPrevistaTermino)}</td>
        <td class="text-end"><button class="btn btn-outline-danger btn-sm" data-cancelar="${i}" title="Cancelar matrícula"><i class="bi bi-person-x"></i></button></td>
      </tr>`).join('') || '<tr><td colspan="7" class="text-center text-muted py-4">Nenhum aluno ativo nesta turma.</td></tr>';
    } catch (e) { App.erro(e); }
    $('painel-alunos').scrollIntoView({ behavior: 'smooth', block: 'start' });
  }

  async function abrirMatricula() {
    $('form-matricula').reset();
    $('erro-matricula').classList.add('d-none');
    $('titulo-matricula').textContent = `Matricular aluno · ${turmaSel.nome} (${turmaSel.resumoOcupacao})`;
    try {
      const [cursos, ciclos] = await Promise.all([api('/api/cursos'), api('/api/ciclos')]);
      $('m-curso').innerHTML = cursos.map(c => `<option value="${c.id}">${esc(c.nome)}${c.categoria === 'AVANCADO' ? ' (avançado)' : ''}${c.rapido ? ' · rápido' : ''}</option>`).join('');
      $('m-ciclo').innerHTML = ciclos.map(c => `<option value="${c.id}">${esc(c.nome)}${c.aceitaMatriculas ? '' : ' (encerrando, não aceita matrículas)'}${c.id === turmaSel.cicloId ? ' · ciclo desta turma' : ''}</option>`).join('');
      if (turmaSel.cicloId) $('m-ciclo').value = String(turmaSel.cicloId); // RN12: a turma já tem cor
    } catch (e) { App.erro(e); }
    modalMatricula.show();
  }

  let buscaPendente;
  function buscarAlunos() {
    clearTimeout(buscaPendente);
    buscaPendente = setTimeout(async () => {
      const termo = $('m-aluno').value.trim();
      if (termo.length < 2) return;
      try {
        const lista = await api('/api/alunos?busca=' + encodeURIComponent(termo));
        $('lista-alunos').innerHTML = lista.slice(0, 15).map(a => `<option value="${esc(a.numeroMatricula)}">${esc(a.nome)}</option>`).join('');
      } catch { /* busca é só ajuda; erros aparecem ao salvar */ }
    }, 250);
  }

  async function matricular(ev) {
    ev.preventDefault();
    $('erro-matricula').classList.add('d-none');
    try {
      const m = await api('/api/matriculas', { metodo: 'POST', corpo: {
        alunoNumero: $('m-aluno').value.trim(), turmaId: turmaSel.id,
        cursoId: Number($('m-curso').value), cicloId: Number($('m-ciclo').value),
        dataInicio: $('m-inicio').value || null } });
      modalMatricula.hide();
      aviso(`${m.alunoNome} matriculado(a) em ${m.turmaNome}.`);
      await carregarTurmas();
      selecionar(turmaSel.id);
    } catch (e) {
      const regra = e.campos && e.campos.regra ? `<span class="badge text-bg-light text-danger border me-2">${esc(e.campos.regra)}</span>` : '';
      $('erro-matricula').innerHTML = `${regra}<i class="bi bi-slash-circle me-1"></i>${esc(e.mensagem)}`;
      $('erro-matricula').classList.remove('d-none');
    }
  }

  async function cancelar(ev) {
    ev.preventDefault();
    try {
      await api(`/api/matriculas/${cancelando.id}/cancelamento`, { metodo: 'PATCH', corpo: { motivo: $('cancelar-motivo').value } });
      modalCancelar.hide();
      aviso(`Matrícula de ${cancelando.alunoNome} cancelada. A vaga foi liberada.`);
      await carregarTurmas();
      selecionar(turmaSel.id);
    } catch (e) { App.erro(e); }
  }

  async function novaTurma(ev) {
    ev.preventDefault();
    $('erro-turma').classList.add('d-none');
    try {
      const t = await api('/api/turmas', { metodo: 'POST', corpo: { diaSemana: $('t-dia').value, horaInicio: $('t-inicio').value, horaFim: $('t-fim').value } });
      modalTurma.hide();
      aviso(`Turma ${t.nome} cadastrada.`);
      await carregarTurmas();
      selecionar(t.id);
    } catch (e) {
      $('erro-turma').textContent = e.mensagem;
      $('erro-turma').classList.remove('d-none');
    }
  }

  document.addEventListener('DOMContentLoaded', async () => {
    modalMatricula = new bootstrap.Modal('#modal-matricula');
    modalCancelar = new bootstrap.Modal('#modal-cancelar');
    modalTurma = new bootstrap.Modal('#modal-turma');
    $('t-dia').innerHTML = ORDEM_DIAS.slice(0, 6).map(d => `<option value="${d}">${DIAS[d]}</option>`).join('');
    $('cards-turmas').addEventListener('click', ev => {
      const b = ev.target.closest('button[data-turma]');
      if (b) selecionar(Number(b.dataset.turma));
    });
    $('alunos-turma').addEventListener('click', ev => {
      const b = ev.target.closest('button[data-cancelar]');
      if (!b) return;
      cancelando = matriculas[Number(b.dataset.cancelar)];
      $('form-cancelar').reset();
      $('cancelar-aluno').innerHTML = `Cancelar a matrícula de <strong>${esc(cancelando.alunoNome)}</strong> em <strong>${esc(cancelando.turmaNome)}</strong>?`;
      modalCancelar.show();
    });
    $('abrir-matricula').addEventListener('click', abrirMatricula);
    $('m-aluno').addEventListener('input', buscarAlunos);
    $('form-matricula').addEventListener('submit', matricular);
    $('form-cancelar').addEventListener('submit', cancelar);
    $('form-turma').addEventListener('submit', novaTurma);
    try {
      await carregarTurmas();
      const p = App.parametros().get('turma');
      if (p) selecionar(Number(p));
    } catch (e) { App.erro(e); }
  });
})();
