// Abas de cadastro dos PSPs (Figura 2): Clientes -> Contas -> Chaves Pix (registradas no DICT).
// Cópia idêntica no recebedorPSP e no pagadorPSP.

let clientes = [];
let contas = [];
let chaves = [];

// ---------- Clientes ----------
const formCliente = document.getElementById('formCliente');

recarregarAba.clientes = async () => {
    clientes = await api('/clientes');
    preencherTabela('tabelaClientes', clientes.map(c =>
        '<tr><td>' + esc(c.nome) + '</td><td>' + esc(c.registro) + '</td><td>' + esc(c.email) + '</td>'
        + '<td>' + esc(c.telefone) + '</td><td>' + botoesLinha(c.id) + '</td></tr>'), 5);
    ligarBotoes('tabelaClientes',
        id => editarRegistro(formCliente, clientes.find(c => c.id === id), clientes.find(c => c.id === id)),
        async id => {
            const c = clientes.find(x => x.id === id);
            if (await excluirRegistro('/clientes', id, 'o cliente ' + c.nome)) recarregarAba.clientes();
        });
};

formCliente.addEventListener('submit', async evento => {
    evento.preventDefault();
    if (await salvarRegistro(formCliente, '/clientes', lerFormulario(formCliente), 'Cliente')) recarregarAba.clientes();
});

// ---------- Contas ----------
const formConta = document.getElementById('formConta');

recarregarAba.contas = async () => {
    [contas, clientes] = await Promise.all([api('/contas'), api('/clientes')]);
    document.getElementById('contaCliente').innerHTML = clientes.map(c =>
        '<option value="' + esc(c.id) + '">' + esc(c.nome) + ' (' + esc(c.registro) + ')</option>').join('');
    preencherTabela('tabelaContas', contas.map(c =>
        '<tr><td>' + esc(c.cliente.nome) + '</td><td>' + esc(c.agencia) + '</td><td>' + esc(c.numero) + '</td>'
        + '<td>' + esc(c.tipo) + '</td><td>' + moeda(c.saldo) + '</td><td>' + botoesLinha(c.id) + '</td></tr>'), 6);
    ligarBotoes('tabelaContas',
        id => {
            const c = contas.find(x => x.id === id);
            editarRegistro(formConta, c, { ...c, clienteId: c.cliente.id });
        },
        async id => {
            const c = contas.find(x => x.id === id);
            if (await excluirRegistro('/contas', id, 'a conta ' + c.numero)) recarregarAba.contas();
        });
};

formConta.addEventListener('submit', async evento => {
    evento.preventDefault();
    if (await salvarRegistro(formConta, '/contas', lerFormulario(formConta), 'Conta')) recarregarAba.contas();
});

// ---------- Chaves Pix ----------
const formChave = document.getElementById('formChave');

recarregarAba.chaves = async () => {
    [chaves, contas] = await Promise.all([api('/chaves'), api('/contas')]);
    document.getElementById('chaveConta').innerHTML = contas.map(c =>
        '<option value="' + esc(c.id) + '">' + esc(c.cliente.nome) + ' - ' + esc(c.agencia) + '/' + esc(c.numero) + '</option>').join('');
    preencherTabela('tabelaChaves', chaves.map(c =>
        '<tr><td>' + esc(c.tipo) + '</td><td class="quebra">' + esc(c.valor) + '</td>'
        + '<td>' + esc(c.conta.cliente.nome) + ' - ' + esc(c.conta.numero) + '</td>'
        + '<td>' + (c.ativa ? 'Sim' : 'Não') + '</td><td>' + botoesLinha(c.id) + '</td></tr>'), 5);
    ligarBotoes('tabelaChaves',
        id => {
            const c = chaves.find(x => x.id === id);
            editarRegistro(formChave, c, { ...c, contaId: c.conta.id });
            // Tipo, valor e conta fazem parte do registro no DICT: na edição só "ativa" muda.
            formChave.querySelectorAll('[data-so-criacao]').forEach(campo => campo.disabled = true);
        },
        async id => {
            const c = chaves.find(x => x.id === id);
            if (await excluirRegistro('/chaves', id, 'a chave ' + c.valor + ' (também sai do DICT)')) recarregarAba.chaves();
        });
};

formChave.addEventListener('submit', async evento => {
    evento.preventDefault();
    const corpo = lerFormulario(formChave);
    if (formChave.dataset.id) {
        const atual = chaves.find(c => c.id === formChave.dataset.id);
        corpo.tipo = atual.tipo;
        corpo.valor = atual.valor;
        corpo.contaId = atual.conta.id;
    }
    if (await salvarRegistro(formChave, '/chaves', corpo, 'Chave Pix')) recarregarAba.chaves();
});

document.querySelectorAll('[data-cancelar]').forEach(botao =>
    botao.addEventListener('click', () => limparFormulario(botao.closest('form'))));
