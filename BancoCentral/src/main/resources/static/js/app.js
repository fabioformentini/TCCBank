// TCCBank: funções auxiliares das telas (cópia idêntica em todos os serviços).

/** Faz uma requisição JSON. Em erro, lança Error com a mensagem {"erro": "..."} da API. */
async function api(url, opcoes = {}) {
    // O cabeçalho evita a página de aviso do ngrok na demonstração pelo celular (seção 12 do README).
    const config = { method: opcoes.method || 'GET', headers: { 'ngrok-skip-browser-warning': 'true' } };
    if (opcoes.body !== undefined) {
        config.headers['Content-Type'] = 'application/json';
        config.body = JSON.stringify(opcoes.body);
    }
    let resposta;
    try {
        resposta = await fetch(url, config);
    } catch (e) {
        throw new Error('Falha de comunicação com ' + url);
    }
    if (resposta.status === 204) {
        return null;
    }
    const texto = await resposta.text();
    const dados = texto ? JSON.parse(texto) : null;
    if (!resposta.ok) {
        throw new Error(dados && dados.erro ? dados.erro : 'Erro HTTP ' + resposta.status);
    }
    return dados;
}

function moeda(valor) {
    if (valor === null || valor === undefined) return '';
    return Number(valor).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}

function dataHora(iso) {
    if (!iso) return '';
    return new Date(iso).toLocaleString('pt-BR');
}

/** Escapa texto para inserir em HTML. */
function esc(texto) {
    if (texto === null || texto === undefined) return '';
    return String(texto).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

function badge(status) {
    return '<span class="badge ' + esc(status) + '">' + esc(String(status).replace(/_/g, ' ')) + '</span>';
}

/** Texto "mm:ss" até a data informada (ou "00:00" se já passou). */
function tempoRestante(iso) {
    const ms = new Date(iso).getTime() - Date.now();
    if (ms <= 0) return '00:00';
    const total = Math.floor(ms / 1000);
    const min = String(Math.floor(total / 60)).padStart(2, '0');
    const seg = String(total % 60).padStart(2, '0');
    return min + ':' + seg;
}

function mostrarAviso(elemento, tipo, texto) {
    elemento.className = 'aviso ' + tipo;
    elemento.textContent = texto;
}

function esconderAviso(elemento) {
    elemento.className = 'aviso oculto';
    elemento.textContent = '';
}
