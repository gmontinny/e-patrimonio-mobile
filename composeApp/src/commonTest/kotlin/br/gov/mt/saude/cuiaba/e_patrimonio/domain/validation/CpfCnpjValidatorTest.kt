package br.gov.mt.saude.cuiaba.e_patrimonio.domain.validation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CpfCnpjValidatorTest {

    @Test
    fun validaCpfValidoFormatadoESemMascara() {
        assertTrue(CpfCnpjValidator.isValidCpf("52998224725"))
        assertTrue(CpfCnpjValidator.isValidCpf("529.982.247-25"))
    }

    @Test
    fun rejeitaCpfsInvalidosERepetidos() {
        assertFalse(CpfCnpjValidator.isValidCpf("11111111111"))
        assertFalse(CpfCnpjValidator.isValidCpf("52998224726"))
        assertFalse(CpfCnpjValidator.isValidCpf("12345"))
    }

    @Test
    fun validaCnpjValidoERejeitaInvalido() {
        assertTrue(CpfCnpjValidator.isValidCnpj("11.222.333/0001-81"))
        assertFalse(CpfCnpjValidator.isValidCnpj("11.222.333/0001-82"))
        assertFalse(CpfCnpjValidator.isValidCnpj("00000000000000"))
    }

    @Test
    fun formataCpfCorretamente() {
        assertEquals("529.982.247-25", CpfCnpjValidator.formatCpf("52998224725"))
        assertEquals("529.982", CpfCnpjValidator.formatCpf("529982"))
    }
}
