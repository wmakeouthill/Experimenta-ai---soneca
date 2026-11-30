package com.snackbar.chatia.application.usecase;

import com.snackbar.chatia.application.dto.CardapioContextDTO;
import com.snackbar.chatia.application.dto.ChatRequestDTO;
import com.snackbar.chatia.application.port.out.CardapioContextPort;
import com.snackbar.chatia.application.port.out.IAClientPort;
import com.snackbar.chatia.application.port.out.PedidosClienteContextPort;
import com.snackbar.chatia.application.service.DetectorComandoService;
import com.snackbar.chatia.domain.repository.HistoricoChatRepository;
import com.snackbar.kernel.unidade.UnidadeContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnviarMensagemChatUseCaseImplTest {
    @Mock private IAClientPort iaClient;
    @Mock private HistoricoChatRepository historicoRepository;
    @Mock private CardapioContextPort cardapioContextPort;
    @Mock private PedidosClienteContextPort pedidosClienteContextPort;
    @Mock private DetectorComandoService detectorComandoService;
    @InjectMocks private EnviarMensagemChatUseCaseImpl useCase;

    @Test
    void cardapioEmCachePorUnidade() {
        when(cardapioContextPort.buscarCardapioParaIA()).thenReturn(mock(CardapioContextDTO.class));
        UnidadeContext.executarComo("u-a", () -> useCase.executar(new ChatRequestDTO("oi", "s1")));
        UnidadeContext.executarComo("u-b", () -> useCase.executar(new ChatRequestDTO("oi", "s1")));
        UnidadeContext.executarComo("u-a", () -> useCase.executar(new ChatRequestDTO("oi", "s1")));
        verify(cardapioContextPort, times(2)).buscarCardapioParaIA();
    }
}
