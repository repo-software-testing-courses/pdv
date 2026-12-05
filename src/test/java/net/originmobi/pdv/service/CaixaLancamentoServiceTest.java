package net.originmobi.pdv.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Timestamp;
import java.util.Arrays;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import net.originmobi.pdv.enumerado.caixa.EstiloLancamento;
import net.originmobi.pdv.enumerado.caixa.TipoLancamento;
import net.originmobi.pdv.model.Caixa;
import net.originmobi.pdv.model.CaixaLancamento;
import net.originmobi.pdv.repository.CaixaLancamentoRepository;

// Legenda da organização dos testes: cada teste é numerado de R1 a R9, dizendo qual requisito ele confere. Mais detalhes em docs/ENTREGA2.md, seção 8.
// R1 = só lança em caixa aberto: sem caixa, "Nenhum caixa aberto"; caixa fechado, "Caixa fechado, não é possível realizar lançamento"
// R2 = valor obrigatório e maior que zero, senão "Valor do lançamento inválido"
// R3 = observação com no máximo 250 caracteres
// R4 = saída não pode passar do saldo do caixa (igual pode), e saldo nulo conta como zero
// R5 = saída é gravada com valor negativo e entrada com valor positivo
// R6 = observação vazia ou nula recebe o texto padrão na sangria e no suprimento
// R7 = data de cadastro é a do momento do lançamento
// R8 = erro ao gravar avisa com mensagem e guarda a causa
// R9 = lancamentosDoCaixa devolve os lançamentos do caixa
// Recusa é sempre uma exceção com mensagem, e nada é salvo

@RunWith(MockitoJUnitRunner.class)
public class CaixaLancamentoServiceTest {

    @Mock
    private CaixaLancamentoRepository repo;

    @InjectMocks
    private CaixaLancamentoService service;

    private Caixa caixa;

    @Before
    public void prepararCaixa() { // caixa aberto com R$ 100 de saldo
        caixa = new Caixa();
        caixa.setValor_total(100.0);
    }

    // Testes do método lancamento

    @Test
    public void testR1_SemCaixa() { // lançamento sem caixa é recusado
        CaixaLancamento lanc = new CaixaLancamento("", 50.0, TipoLancamento.SUPRIMENTO, EstiloLancamento.ENTRADA, null, null);

        try {
            service.lancamento(lanc);
            fail("Era esperado recusar o lançamento sem caixa");
        } catch (RuntimeException e) {
            assertEquals("Nenhum caixa aberto", e.getMessage());
        }
        verify(repo, never()).save(any());
    }

    @Test
    public void testR1_CaixaFechado() { // caixa com data de fechamento é recusado (#56)
        caixa.setData_fechamento(new Timestamp(System.currentTimeMillis()));
        CaixaLancamento lanc = new CaixaLancamento("", 10.0, TipoLancamento.SUPRIMENTO, EstiloLancamento.ENTRADA, caixa, null);

        try {
            service.lancamento(lanc);
            fail("Era esperado recusar o lançamento em caixa fechado");
        } catch (RuntimeException e) {
            assertEquals("Caixa fechado, não é possível realizar lançamento", e.getMessage());
        }
        verify(repo, never()).save(any());
    }

    @Test
    public void testR2_ValorNulo() { // lançamento sem valor é recusado
        CaixaLancamento lanc = new CaixaLancamento("", null, TipoLancamento.SUPRIMENTO, EstiloLancamento.ENTRADA, caixa, null);

        try {
            service.lancamento(lanc);
            fail("Era esperado recusar o valor nulo");
        } catch (RuntimeException e) {
            assertEquals("Valor do lançamento inválido", e.getMessage());
        }
        verify(repo, never()).save(any());
    }

    @Test
    public void testR2_ValorZero() { // zero não é maior que zero, então é recusado
        CaixaLancamento lanc = new CaixaLancamento("", 0.0, TipoLancamento.SUPRIMENTO, EstiloLancamento.ENTRADA, caixa, null);

        try {
            service.lancamento(lanc);
            fail("Era esperado recusar o valor zero");
        } catch (RuntimeException e) {
            assertEquals("Valor do lançamento inválido", e.getMessage());
        }
        verify(repo, never()).save(any());
    }

    @Test
    public void testR2_ValorUmCentavo() { // o menor valor aceito
        CaixaLancamento lanc = new CaixaLancamento("", 0.01, TipoLancamento.SUPRIMENTO, EstiloLancamento.ENTRADA, caixa, null);

        String obtido = service.lancamento(lanc);

        assertEquals("Lançamento realizado com sucesso", obtido);
        verify(repo).save(lanc);
    }

    @Test
    public void testR2_SangriaNegativa() { // saída negativa é recusada, e não passa direto pela checagem do saldo (#59)
        CaixaLancamento lanc = new CaixaLancamento("", -500.0, TipoLancamento.SANGRIA, EstiloLancamento.SAIDA, caixa, null);

        try {
            service.lancamento(lanc);
            fail("Era esperado recusar o valor negativo");
        } catch (RuntimeException e) {
            assertEquals("Valor do lançamento inválido", e.getMessage());
        }
        verify(repo, never()).save(any());
    }

    @Test
    public void testR3_Observacao250Caracteres() { // observação no tamanho máximo é aceita como veio
        String obs = new String(new char[250]).replace('\0', 'a');
        CaixaLancamento lanc = new CaixaLancamento(obs, 10.0, TipoLancamento.SUPRIMENTO, EstiloLancamento.ENTRADA, caixa, null);

        String obtido = service.lancamento(lanc);

        assertEquals("Lançamento realizado com sucesso", obtido);
        assertEquals(obs, lanc.getObservacao());
    }

    @Test
    public void testR3_Observacao251Caracteres() { // um caractere a mais já é recusado (#62)
        String obs = new String(new char[251]).replace('\0', 'a');
        CaixaLancamento lanc = new CaixaLancamento(obs, 10.0, TipoLancamento.SUPRIMENTO, EstiloLancamento.ENTRADA, caixa, null);

        try {
            service.lancamento(lanc);
            fail("Era esperado recusar a observação com mais de 250 caracteres");
        } catch (RuntimeException e) {
            assertEquals("Quantidade máxima de caracteres para observação é de 250", e.getMessage());
        }
        verify(repo, never()).save(any());
    }

    @Test
    public void testR4_SangriaIgualAoSaldo() { // retirar tudo o que tem no caixa é aceito
        CaixaLancamento lanc = new CaixaLancamento("", 100.0, TipoLancamento.SANGRIA, EstiloLancamento.SAIDA, caixa, null);

        String obtido = service.lancamento(lanc);

        assertEquals("Lançamento realizado com sucesso", obtido);
        verify(repo).save(lanc);
    }

    @Test
    public void testR4_SangriaUmCentavoAcimaDoSaldo() { // 1 centavo a mais que o saldo já é recusado
        CaixaLancamento lanc = new CaixaLancamento("", 100.01, TipoLancamento.SANGRIA, EstiloLancamento.SAIDA, caixa, null);

        try {
            service.lancamento(lanc);
            fail("Era esperado recusar a saída maior que o saldo");
        } catch (RuntimeException e) {
            assertEquals("Saldo insuficiente para realizar esta operação", e.getMessage());
        }
        verify(repo, never()).save(any());
    }

    @Test
    public void testR4_SangriaEmCaixaSemSaldo() { // saldo nulo conta como zero, igual ao trigger do banco
        caixa.setValor_total(null);
        CaixaLancamento lanc = new CaixaLancamento("", 10.0, TipoLancamento.SANGRIA, EstiloLancamento.SAIDA, caixa, null);

        try {
            service.lancamento(lanc);
            fail("Era esperado recusar a saída em caixa sem saldo");
        } catch (RuntimeException e) {
            assertEquals("Saldo insuficiente para realizar esta operação", e.getMessage());
        }
        verify(repo, never()).save(any());
    }

    @Test
    public void testR4_SuprimentoMaiorQueSaldo() { // entrada não depende do saldo
        CaixaLancamento lanc = new CaixaLancamento("", 1000.0, TipoLancamento.SUPRIMENTO, EstiloLancamento.ENTRADA, caixa, null);

        String obtido = service.lancamento(lanc);

        assertEquals("Lançamento realizado com sucesso", obtido);
        verify(repo).save(lanc);
    }

    @Test
    public void testR5_SangriaViraNegativa() { // o trigger soma o valor no saldo, então a saída tem que chegar negativa
        CaixaLancamento lanc = new CaixaLancamento("", 30.0, TipoLancamento.SANGRIA, EstiloLancamento.SAIDA, caixa, null);

        service.lancamento(lanc);

        assertEquals(-30.0, lanc.getValor(), 0.001);
        verify(repo).save(lanc);
    }

    @Test
    public void testR5_SuprimentoFicaPositivo() { // entrada é gravada como veio
        CaixaLancamento lanc = new CaixaLancamento("", 50.0, TipoLancamento.SUPRIMENTO, EstiloLancamento.ENTRADA, caixa, null);

        service.lancamento(lanc);

        assertEquals(50.0, lanc.getValor(), 0.001);
        verify(repo).save(lanc);
    }

    @Test
    public void testR6_SangriaSemObservacao() { // sangria ganha o texto padrão de sangria
        CaixaLancamento lanc = new CaixaLancamento("", 30.0, TipoLancamento.SANGRIA, EstiloLancamento.SAIDA, caixa, null);

        service.lancamento(lanc);

        assertEquals("Sangria de caixa", lanc.getObservacao());
    }

    @Test
    public void testR6_SuprimentoSemObservacao() { // suprimento ganha o texto padrão de suprimento
        CaixaLancamento lanc = new CaixaLancamento("", 50.0, TipoLancamento.SUPRIMENTO, EstiloLancamento.ENTRADA, caixa, null);

        service.lancamento(lanc);

        assertEquals("Suprimento de caixa", lanc.getObservacao());
    }

    @Test
    public void testR6_ObservacaoNula() { // observação nula vale como vazia
        CaixaLancamento lanc = new CaixaLancamento(null, 30.0, TipoLancamento.SANGRIA, EstiloLancamento.SAIDA, caixa, null);

        service.lancamento(lanc);

        assertEquals("Sangria de caixa", lanc.getObservacao());
    }

    @Test
    public void testR6_OutroTipoSemObservacao() { // tipo que não é sangria nem suprimento fica com observação vazia
        CaixaLancamento lanc = new CaixaLancamento("", 50.0, TipoLancamento.RECEBIMENTO, EstiloLancamento.ENTRADA, caixa, null);

        service.lancamento(lanc);

        assertEquals("", lanc.getObservacao());
    }

    @Test
    public void testR6_ComObservacao() { // observação preenchida fica como veio
        CaixaLancamento lanc = new CaixaLancamento("Troco do dia", 50.0, TipoLancamento.SANGRIA, EstiloLancamento.SAIDA, caixa, null);

        service.lancamento(lanc);

        assertEquals("Troco do dia", lanc.getObservacao());
    }

    @Test
    public void testR7_DataDoLancamento() { // a data gravada fica entre o antes e o depois da chamada
        CaixaLancamento lanc = new CaixaLancamento("", 50.0, TipoLancamento.SUPRIMENTO, EstiloLancamento.ENTRADA, caixa, null);
        long antes = System.currentTimeMillis();

        service.lancamento(lanc);

        long obtido = lanc.getData_cadastro().getTime();
        assertTrue(obtido >= antes && obtido <= System.currentTimeMillis());
    }

    @Test
    public void testR8_FalhaAoSalvar() { // erro no banco vira mensagem para o usuário, sem perder o erro original
        RuntimeException erro = new RuntimeException("banco fora do ar");
        when(repo.save(any())).thenThrow(erro);
        CaixaLancamento lanc = new CaixaLancamento("", 50.0, TipoLancamento.SUPRIMENTO, EstiloLancamento.ENTRADA, caixa, null);

        try {
            service.lancamento(lanc);
            fail("Era esperado erro ao salvar o lançamento");
        } catch (RuntimeException e) {
            assertEquals("Erro ao realizar lançamento, chame o suporte", e.getMessage());
            assertSame(erro, e.getCause());
        }
    }

    // Testes do método lancamentosDoCaixa

    @Test
    public void testR9_LancamentosDoCaixa() { // caixa com lançamentos devolve a lista do repo
        List<CaixaLancamento> lancamentos = Arrays.asList(new CaixaLancamento(), new CaixaLancamento());
        when(repo.findByCaixaEquals(caixa)).thenReturn(lancamentos);

        List<CaixaLancamento> obtido = service.lancamentosDoCaixa(caixa);

        assertSame(lancamentos, obtido);
    }
}
