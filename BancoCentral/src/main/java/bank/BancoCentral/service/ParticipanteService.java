package bank.BancoCentral.service;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import bank.BancoCentral.dto.ParticipanteRequest;
import bank.BancoCentral.model.ParticipanteSPI;
import bank.BancoCentral.repository.ChaveDICTRepository;
import bank.BancoCentral.repository.ParticipanteSPIRepository;
import bank.BancoCentral.repository.TransacaoLiquidacaoRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ParticipanteService {

    private final ParticipanteSPIRepository participanteSPIRepository;
    private final ChaveDICTRepository chaveDICTRepository;
    private final TransacaoLiquidacaoRepository transacaoLiquidacaoRepository;
    private final AuditoriaService auditoriaService;

    public List<ParticipanteSPI> listar() {
        return participanteSPIRepository.findAll(Sort.by("codigoISPB"));
    }

    public ParticipanteSPI buscar(UUID id) {
        return participanteSPIRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Participante não encontrado"));
    }

    public ParticipanteSPI criar(ParticipanteRequest dados) {
        if (participanteSPIRepository.existsByCodigoISPB(dados.codigoISPB())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe participante com o ISPB " + dados.codigoISPB());
        }
        ParticipanteSPI participante = new ParticipanteSPI();
        preencher(participante, dados);
        participante = participanteSPIRepository.save(participante);
        auditoriaService.registrar("PARTICIPANTE_CRIADO",
                participante.getNome() + " (ISPB " + participante.getCodigoISPB() + ")", participante.getId());
        return participante;
    }

    public ParticipanteSPI atualizar(UUID id, ParticipanteRequest dados) {
        ParticipanteSPI participante = buscar(id);
        if (!participante.getCodigoISPB().equals(dados.codigoISPB())) {
            if (participanteSPIRepository.existsByCodigoISPB(dados.codigoISPB())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe participante com o ISPB " + dados.codigoISPB());
            }
            if (chaveDICTRepository.existsByIspb(participante.getCodigoISPB())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "O participante possui chaves no DICT; o ISPB não pode ser alterado.");
            }
        }
        preencher(participante, dados);
        participante = participanteSPIRepository.save(participante);
        auditoriaService.registrar("PARTICIPANTE_ALTERADO",
                participante.getNome() + " (ISPB " + participante.getCodigoISPB() + ")", participante.getId());
        return participante;
    }

    public void excluir(UUID id) {
        ParticipanteSPI participante = buscar(id);
        if (chaveDICTRepository.existsByIspb(participante.getCodigoISPB())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "O participante possui chaves no DICT. Remova as chaves antes.");
        }
        if (transacaoLiquidacaoRepository.existsByPagadorISPBIdOrRecebedorISPBId(id, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "O participante possui transações e não pode ser excluído.");
        }
        participanteSPIRepository.delete(participante);
        auditoriaService.registrar("PARTICIPANTE_EXCLUIDO",
                participante.getNome() + " (ISPB " + participante.getCodigoISPB() + ")", participante.getId());
    }

    private void preencher(ParticipanteSPI participante, ParticipanteRequest dados) {
        participante.setNome(dados.nome());
        participante.setCodigoISPB(dados.codigoISPB());
        participante.setTipo(dados.tipo());
        participante.setSaldoContaRes(dados.saldoContaRes());
        participante.setAtivo(dados.ativo());
    }
}
