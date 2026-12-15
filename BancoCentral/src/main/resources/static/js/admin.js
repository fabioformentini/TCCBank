// TCCBank: auxiliares das telas administrativas (cópia idêntica nos três serviços).

const aviso = document.getElementById('aviso');
let abaAtual = null;
const recarregarAba = {};      // nome da aba -> função que recarrega os dados
const abasSomenteLeitura = []; // abas atualizadas sozinhas a cada 5 s

/** Liga os botões [data-aba] aos painéis [data-painel]. */
function iniciarAbas(primeira) {
    document.querySelectorAll('[data-aba]').forEach(botao =>
        botao.addEventListener('click', () => abrirAba(botao.dataset.aba)));
    abrirAba(primeira);
    setInterval(() => {
        if (abasSomenteLeitura.includes(abaAtual)) {
            executar(recarregarAba[abaAtual]);
        }
    }, 5000);
}

function abrirAba(nome) {
    abaAtual = nome;
    document.querySelectorAll('[data-aba]').forEach(b => b.classList.toggle('ativa', b.dataset.aba === nome));
    document.querySelectorAll('[data-painel]').forEach(p => p.hidden = p.dataset.painel !== nome);
    esconderAviso(aviso);
    executar(recarregarAba[nome]);
}

/** Executa uma ação da API mostrando o erro (ou a mensagem de sucesso) no aviso do topo. */
async function executar(acao, mensagemSucesso) {
    try {
        await acao();
        if (mensagemSucesso) {
            mostrarAviso(aviso, 'ok', mensagemSucesso);
        }
        return true;
    } catch (e) {
        mostrarAviso(aviso, 'erro', e.message);
        window.scrollTo(0, 0);
        return false;
    }
}

/** Preenche um <tbody> com linhas HTML (ou uma linha "Nenhum registro"). */
function preencherTabela(idTbody, linhas, colunas) {
    document.getElementById(idTbody).innerHTML = linhas.length
        ? linhas.join('')
        : '<tr><td colspan="' + colunas + '" class="suave">Nenhum registro.</td></tr>';
}

/** Lê os campos [name] de um formulário. Checkbox vira boolean; número vira Number. */
function lerFormulario(form) {
    const dados = {};
    form.querySelectorAll('[name]').forEach(campo => {
        if (campo.type === 'checkbox') dados[campo.name] = campo.checked;
        else if (campo.type === 'number') dados[campo.name] = campo.value === '' ? null : Number(campo.value);
        else dados[campo.name] = campo.value;
    });
    return dados;
}

function preencherFormulario(form, dados) {
    form.querySelectorAll('[name]').forEach(campo => {
        const valor = dados[campo.name];
        if (campo.type === 'checkbox') campo.checked = !!valor;
        else campo.value = valor === null || valor === undefined ? '' : valor;
    });
}

/** Volta o formulário ao modo "criar". */
function limparFormulario(form) {
    form.reset();
    delete form.dataset.id;
    form.querySelectorAll('[data-so-criacao]').forEach(c => c.disabled = false);
    form.querySelector('[data-titulo]').textContent = form.dataset.tituloNovo;
}

/** Passa o formulário ao modo "editar" com os dados do registro. */
function editarRegistro(form, registro, dados) {
    preencherFormulario(form, dados);
    form.dataset.id = registro.id;
    form.querySelector('[data-titulo]').textContent = form.dataset.tituloEditar;
    form.scrollIntoView({ behavior: 'smooth' });
}

/** Salva com POST (novo) ou PUT (edição) e devolve true se deu certo. */
async function salvarRegistro(form, rota, corpo, nome) {
    const id = form.dataset.id;
    const ok = await executar(
        () => api(id ? rota + '/' + id : rota, { method: id ? 'PUT' : 'POST', body: corpo }),
        nome + (id ? ' alterado(a).' : ' cadastrado(a).'));
    if (ok) limparFormulario(form);
    return ok;
}

async function excluirRegistro(rota, id, descricao) {
    if (!confirm('Excluir ' + descricao + '?')) return false;
    return executar(() => api(rota + '/' + id, { method: 'DELETE' }), 'Exclusão concluída: ' + descricao + '.');
}

function botoesLinha(id) {
    return '<button class="neutro pequeno" data-editar="' + esc(id) + '">Editar</button> '
        + '<button class="perigo pequeno" data-excluir="' + esc(id) + '">Excluir</button>';
}

/** Liga os botões Editar/Excluir de uma tabela. */
function ligarBotoes(idTbody, aoEditar, aoExcluir) {
    const tbody = document.getElementById(idTbody);
    tbody.querySelectorAll('[data-editar]').forEach(b => b.addEventListener('click', () => aoEditar(b.dataset.editar)));
    tbody.querySelectorAll('[data-excluir]').forEach(b => b.addEventListener('click', () => aoExcluir(b.dataset.excluir)));
}

/** Linha das abas Mensagens (payload em JSON formatado). */
function linhaMensagem(m, referencia) {
    const payload = m.payload ? JSON.stringify(JSON.parse(m.payload), null, 1) : '';
    return '<tr><td>' + dataHora(m.dataEnvio) + '</td><td>' + esc(m.tipo) + '</td><td>' + badge(m.statusEnvio) + '</td>'
        + '<td><pre>' + esc(payload) + '</pre></td><td class="mono">' + esc(referencia || '') + '</td></tr>';
}

function linhaAuditoria(a, referencia) {
    return '<tr><td>' + dataHora(a.data) + '</td><td>' + esc(a.evento) + '</td><td>' + esc(a.detalhe) + '</td>'
        + '<td class="mono">' + esc(referencia || '') + '</td></tr>';
}
