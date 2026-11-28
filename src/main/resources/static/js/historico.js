/* Histórico em grade (como a planilha): linhas = alunos, colunas = datas, cada célula = 1ª e 2ª hora. */
(() => {
  const { api, esc, data, chipCiclo, isoLocal } = App;
  const $ = id => document.getElementById(id);
  const MESES = ['jan', 'fev', 'mar', 'abr', 'mai', 'jun', 'jul', 'ago', 'set', 'out', 'nov', 'dez'];

  function periodo() {
    const [a, m] = $('mes').value.split('-').map(Number);
    const n = Number($('meses').value);
    return { de: isoLocal(new Date(a, m - 1, 1)), ate: isoLocal(new Date(a, m - 1 + n, 0)), a, m, n };
  }

  function celula(c) {
    if (!c) return '<span class="text-muted">—</span>';
    const h = v => v === 'PRESENTE' ? '<span class="p">P</span>' : '<span class="f">F</span>';
    return `<span class="celula" title="${c.resultado === 'FALTA' ? 'Falta' : c.resultado === 'PARCIAL' ? 'Presença parcial' : 'Presente'}">${h(c.primeiraHora)}${h(c.segundaHora)}</span>`;
  }

  async function carregar() {
    const turmaId = $('turma').value;
    if (!turmaId || !$('mes').value) return;
    const p = periodo();
    history.replaceState(null, '', `?turma=${turmaId}&mes=${$('mes').value}&meses=${p.n}`);
    $('erro').classList.add('d-none');
    try {
      const h = await api(`/api/turmas/${turmaId}/chamadas?de=${p.de}&ate=${p.ate}`);
      const fim = new Date(p.a, p.m - 2 + p.n, 1);
      const rotulo = p.n === 1 ? `${MESES[p.m - 1]}/${p.a}` : `${MESES[p.m - 1]}/${p.a} a ${MESES[fim.getMonth()]}/${fim.getFullYear()}`;
      $('titulo').textContent = `${h.turmaNome} · ${rotulo} · ${h.datas.length} aula(s) lançada(s)`;
      const cab = `<thead class="table-light"><tr><th class="aluno">Aluno</th>` +
        h.datas.map(d => `<th><a href="chamada.html?turma=${turmaId}&data=${d}" title="Abrir a chamada deste dia">${data(d, true)}</a></th>`).join('') +
        `<th>Faltas</th></tr></thead>`;
      const corpo = h.alunos.map(a => `<tr class="${a.statusMatricula !== 'ATIVA' ? 'text-muted' : ''}">
          <td class="aluno"><div class="d-flex align-items-center gap-2">${chipCiclo('', a.cicloCor)}
            <div><div class="fw-semibold">${esc(a.alunoNome)}</div><div class="small text-muted">Matrícula ${esc(a.alunoNumero)}
            ${a.statusMatricula !== 'ATIVA' ? ' · <span class="badge text-bg-secondary">cancelada</span>' : ''}</div></div></div></td>
          ${a.marcacoes.map(celula).map(c => `<td>${c}</td>`).join('')}
          <td class="fw-bold ${a.faltas ? 'text-danger' : ''}">${a.faltas}</td></tr>`).join('');
      $('grade').innerHTML = cab + `<tbody>${corpo || `<tr><td colspan="${h.datas.length + 2}" class="text-muted py-4">Nenhum aluno.</td></tr>`}</tbody>`;
      if (!h.datas.length) {
        $('grade').insertAdjacentHTML('beforeend', `<caption class="px-3">Nenhuma chamada lançada neste período.</caption>`);
      }
    } catch (e) {
      $('erro').textContent = e.mensagem;
      $('erro').classList.remove('d-none');
    }
  }

  function mover(delta) {
    const [a, m] = $('mes').value.split('-').map(Number);
    const d = new Date(a, m - 1 + delta, 1);
    $('mes').value = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
    carregar();
  }

  document.addEventListener('DOMContentLoaded', async () => {
    let turmas;
    try { turmas = await App.turmas(); } catch (e) { App.erro(e); return; }
    $('turma').innerHTML = App.opcoesTurmas(turmas);
    const p = App.parametros();
    if (p.get('turma')) $('turma').value = p.get('turma');
    if (p.get('meses')) $('meses').value = p.get('meses');
    if (p.get('mes')) $('mes').value = p.get('mes');
    else {
      // padrão: bimestre terminando no mês atual
      const hoje = new Date();
      const d = new Date(hoje.getFullYear(), hoje.getMonth() - Number($('meses').value) + 1, 1);
      $('mes').value = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
    }
    ['turma', 'mes', 'meses'].forEach(id => $(id).addEventListener('change', carregar));
    $('anterior').addEventListener('click', () => mover(-1));
    $('seguinte').addEventListener('click', () => mover(1));
    carregar();
  });
})();
