/* Cadastro, edição e pesquisa de alunos (RN05: nº de matrícula único). */
(() => {
  const { api, aviso, esc } = App;
  const $ = id => document.getElementById(id);
  let alunos = [];
  let editando = null;

  async function carregar() {
    try {
      alunos = await api('/api/alunos?busca=' + encodeURIComponent($('busca').value.trim()));
      $('lista').innerHTML = alunos.map((a, i) => `<tr>
        <td class="fw-semibold">${esc(a.numeroMatricula)}</td>
        <td>${esc(a.nome)}</td>
        <td class="text-nowrap">${esc(a.telefone)}</td>
        <td class="small text-muted">${esc(a.observacao || '')}</td>
        <td class="text-end"><button class="btn btn-outline-primary btn-sm" data-i="${i}" title="Editar"><i class="bi bi-pencil"></i></button></td>
      </tr>`).join('') || '<tr><td colspan="5" class="text-center text-muted py-4">Nenhum aluno encontrado.</td></tr>';
      $('total').textContent = `${alunos.length} aluno(s)`;
    } catch (e) { App.erro(e); }
  }

  function modoCadastro() {
    editando = null;
    $('form-aluno').reset();
    $('a-numero').disabled = false;
    $('titulo-form').textContent = 'Cadastrar aluno';
    $('salvar-aluno').innerHTML = '<i class="bi bi-save me-1"></i>Cadastrar';
    $('cancelar-edicao').classList.add('d-none');
    $('erro-aluno').classList.add('d-none');
  }

  function editar(a) {
    editando = a;
    $('a-numero').value = a.numeroMatricula;
    $('a-numero').disabled = true;
    $('a-nome').value = a.nome;
    $('a-telefone').value = a.telefone;
    $('a-obs').value = a.observacao || '';
    $('titulo-form').textContent = `Editar aluno ${a.numeroMatricula}`;
    $('salvar-aluno').innerHTML = '<i class="bi bi-save me-1"></i>Salvar alterações';
    $('cancelar-edicao').classList.remove('d-none');
    $('erro-aluno').classList.add('d-none');
    $('a-nome').focus();
  }

  async function salvar(ev) {
    ev.preventDefault();
    $('erro-aluno').classList.add('d-none');
    const corpo = { nome: $('a-nome').value, telefone: $('a-telefone').value, observacao: $('a-obs').value || null };
    try {
      if (editando) {
        await api(`/api/alunos/${encodeURIComponent(editando.numeroMatricula)}`, { metodo: 'PUT', corpo });
        aviso(`Aluno ${editando.numeroMatricula} atualizado.`);
      } else {
        const a = await api('/api/alunos', { metodo: 'POST', corpo: { numeroMatricula: $('a-numero').value, ...corpo } });
        aviso(`Aluno ${a.nome} (${a.numeroMatricula}) cadastrado. Agora é só matricular em uma turma.`);
      }
      modoCadastro();
      carregar();
    } catch (e) {
      const campos = Object.values(e.campos || {}).filter(m => m !== e.mensagem);
      $('erro-aluno').innerHTML = esc(e.mensagem) + (campos.length ? '<ul class="mb-0 mt-1">' + campos.map(c => `<li>${esc(c)}</li>`).join('') + '</ul>' : '');
      $('erro-aluno').classList.remove('d-none');
    }
  }

  let espera;
  document.addEventListener('DOMContentLoaded', () => {
    $('form-aluno').addEventListener('submit', salvar);
    $('cancelar-edicao').addEventListener('click', modoCadastro);
    $('busca').addEventListener('input', () => { clearTimeout(espera); espera = setTimeout(carregar, 250); });
    $('lista').addEventListener('click', ev => {
      const b = ev.target.closest('button[data-i]');
      if (b) editar(alunos[Number(b.dataset.i)]);
    });
    carregar();
  });
})();
