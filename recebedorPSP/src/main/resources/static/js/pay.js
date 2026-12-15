// Página de pagamento: simula o app do banco do consumidor após ler o QR Code.
// Iniciação síncrona (pagadorPSP) e confirmação assíncrona, observada por polling a cada 2 s.

const PAGADOR = window.PAGADOR_PUBLIC_URL;
const txid = decodeURIComponent(location.pathname.split('/').pop());
const FINAIS = {
    REALIZADO: ['ok', 'Pagamento confirmado'],
    REJEITADA: ['erro', 'Pagamento recusado'],
    EXPIRADA: ['info', 'Cobrança expirada']
};

const aviso = document.getElementById('aviso');
const botaoPagar = document.getElementById('pagar');
const botaoRecusar = document.getElementById('recusar');
let cobranca = null;
let polling = null;

async function carregarCobranca() {
    try {
        cobranca = await api('/cobrancas/' + encodeURIComponent(txid));
    } catch (e) {
        pararPolling();
        mostrarAviso(aviso, 'erro', e.message);
        return;
    }
    document.getElementById('dados').hidden = false;
    document.getElementById('nomeRecebedor').textContent = cobranca.nomeRecebedor;
    document.getElementById('valor').textContent = moeda(cobranca.valor);
    document.getElementById('descricao').textContent = cobranca.descricao || '';
    document.getElementById('txid').textContent = cobranca.txid;
    document.getElementById('status').innerHTML = badge(cobranca.status);
    atualizarContagem();

    const final = FINAIS[cobranca.status];
    if (final) {
        pararPolling();
        botaoPagar.disabled = true;
        botaoRecusar.disabled = true;
        mostrarAviso(aviso, final[0], final[1]);
    }
}

async function carregarContas() {
    const select = document.getElementById('conta');
    try {
        const contas = await api(PAGADOR + '/contas');
        select.innerHTML = contas.map(c =>
            '<option value="' + esc(c.id) + '">' + esc(c.cliente.nome) + ' - conta ' + esc(c.numero)
            + ' - saldo ' + moeda(c.saldo) + '</option>').join('');
        document.getElementById('pagamento').hidden = false;
    } catch (e) {
        mostrarAviso(aviso, 'erro', 'Não foi possível carregar as contas do pagadorPSP: ' + e.message);
    }
}

async function pagar() {
    botaoPagar.disabled = true;
    botaoRecusar.disabled = true;
    try {
        const resposta = await api(PAGADOR + '/pagar', {
            method: 'POST',
            body: { txid: txid, contaId: document.getElementById('conta').value, chaveDestino: cobranca.chaveDestino }
        });
        mostrarAviso(aviso, 'info', resposta.mensagem || 'Pagamento enviado. Aguardando confirmação…');
    } catch (e) {
        mostrarAviso(aviso, 'erro', e.message);
        botaoPagar.disabled = false;
        botaoRecusar.disabled = false;
    }
}

async function recusar() {
    if (!confirm('Recusar esta cobrança?')) return;
    botaoPagar.disabled = true;
    botaoRecusar.disabled = true;
    try {
        await api(PAGADOR + '/rejeitar', { method: 'POST', body: { txid: txid, chaveDestino: cobranca.chaveDestino } });
        mostrarAviso(aviso, 'info', 'Recusa enviada. Aguardando confirmação…');
    } catch (e) {
        mostrarAviso(aviso, 'erro', e.message);
        botaoPagar.disabled = false;
        botaoRecusar.disabled = false;
    }
}

function atualizarContagem() {
    if (cobranca) {
        document.getElementById('contagem').textContent =
            cobranca.status === 'PENDENTE' ? tempoRestante(cobranca.expiracao) : '--:--';
    }
}

function pararPolling() {
    if (polling) {
        clearInterval(polling);
        polling = null;
    }
}

botaoPagar.addEventListener('click', pagar);
botaoRecusar.addEventListener('click', recusar);

carregarCobranca().then(() => {
    if (cobranca && !FINAIS[cobranca.status]) {
        carregarContas();
    }
});
polling = setInterval(carregarCobranca, 2000);
setInterval(atualizarContagem, 1000);
