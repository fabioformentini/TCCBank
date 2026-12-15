// Checkout da loja: mostra o QR Code e consulta o pedido a cada 2 s até um estado final.

const idPedido = location.pathname.split('/').pop();
const aviso = document.getElementById('aviso');
const FINAIS = {
    PAGO: ['✅', 'Pedido confirmado', 'Pagamento recebido. Obrigado pela compra!', false],
    RECUSADO: ['❌', 'Pagamento recusado', 'O pagamento foi recusado pelo pagador.', true],
    EXPIRADO: ['⌛', 'Cobrança expirada', 'O prazo para pagamento terminou.', true]
};
let pedido = null;
let polling = null;

async function carregarPedido() {
    try {
        pedido = await api('/api/pedidos/' + idPedido);
    } catch (e) {
        mostrarAviso(aviso, 'erro', e.message);
        return;
    }
    esconderAviso(aviso);
    document.getElementById('resumo').hidden = false;
    document.getElementById('numero').textContent = '#' + pedido.id;
    document.getElementById('produto').textContent = pedido.produto;
    document.getElementById('valor').textContent = moeda(pedido.valor);
    document.getElementById('status').innerHTML = badge(pedido.status);
    atualizarContagem();

    const final = FINAIS[pedido.status];
    if (final) {
        clearInterval(polling);
        document.getElementById('pagamento').hidden = true;
        document.getElementById('final').hidden = false;
        document.getElementById('finalIcone').textContent = final[0];
        document.getElementById('finalTitulo').textContent = final[1];
        document.getElementById('finalTexto').textContent = final[2];
        document.getElementById('tentarNovamente').hidden = !final[3];
        return;
    }
    const secao = document.getElementById('pagamento');
    if (secao.hidden) {
        secao.hidden = false;
        document.getElementById('qrcode').src = pedido.qrCodeUrl;
        document.getElementById('copiaecola').value = pedido.payload;
        document.getElementById('abrir').href = pedido.payLink;
    }
}

function atualizarContagem() {
    if (pedido && pedido.status === 'AGUARDANDO_PAGAMENTO') {
        document.getElementById('contagem').textContent = tempoRestante(pedido.expiracao);
    }
}

document.getElementById('copiar').addEventListener('click', async () => {
    const campo = document.getElementById('copiaecola');
    try {
        await navigator.clipboard.writeText(campo.value);
        mostrarAviso(aviso, 'ok', 'Código Pix copiado.');
    } catch (e) {
        campo.select();
        mostrarAviso(aviso, 'info', 'Selecione o texto e copie manualmente (Ctrl+C).');
    }
});

// "Tentar novamente": cria um novo pedido do mesmo produto
document.getElementById('tentarNovamente').addEventListener('click', async () => {
    const produto = window.PRODUTOS.find(p => p.nome === pedido.produto);
    try {
        const novo = await api('/api/pedidos', { method: 'POST', body: { produtoId: produto.id } });
        location.href = '/checkout/' + novo.id;
    } catch (e) {
        mostrarAviso(aviso, 'erro', e.message);
    }
});

carregarPedido();
polling = setInterval(carregarPedido, 2000);
setInterval(atualizarContagem, 1000);
