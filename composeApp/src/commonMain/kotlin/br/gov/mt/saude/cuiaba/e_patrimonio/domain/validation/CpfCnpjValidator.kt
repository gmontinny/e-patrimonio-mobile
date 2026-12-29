package br.gov.mt.saude.cuiaba.e_patrimonio.domain.validation

object CpfCnpjValidator {

    fun cleanDigits(value: String): String = value.filter { it.isDigit() }

    fun formatCpf(digitsOnly: String): String {
        val digits = cleanDigits(digitsOnly).take(11)
        return buildString {
            digits.forEachIndexed { index, c ->
                append(c)
                if ((index == 2 || index == 5) && index != digits.lastIndex) append('.')
                if (index == 8 && index != digits.lastIndex) append('-')
            }
        }
    }

    fun isValidCpfOrCnpj(value: String): Boolean =
        isValidCpf(value) || isValidCnpj(value)

    fun isValidCpf(value: String): Boolean {
        val cpf = cleanDigits(value)
        if (cpf.length != 11) return false
        if (cpf.all { it == cpf[0] }) return false

        val weightsFirst = intArrayOf(10, 9, 8, 7, 6, 5, 4, 3, 2)
        val weightsSecond = intArrayOf(11, 10, 9, 8, 7, 6, 5, 4, 3, 2)

        val d1 = calculateDigit(cpf.substring(0, 9), weightsFirst)
        val d2 = calculateDigit(cpf.substring(0, 9) + d1, weightsSecond)
        return cpf == cpf.substring(0, 9) + d1 + d2
    }

    fun isValidCnpj(value: String): Boolean {
        val cnpj = cleanDigits(value)
        if (cnpj.length != 14) return false
        if (cnpj.all { it == cnpj[0] }) return false

        val weightsFirst = intArrayOf(5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2)
        val weightsSecond = intArrayOf(6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2)

        val d1 = calculateDigit(cnpj.substring(0, 12), weightsFirst)
        val d2 = calculateDigit(cnpj.substring(0, 12) + d1, weightsSecond)
        return cnpj == cnpj.substring(0, 12) + d1 + d2
    }

    private fun calculateDigit(base: String, weights: IntArray): Int {
        var sum = 0
        for (i in weights.indices) {
            sum += (base[i] - '0') * weights[i]
        }
        val remainder = sum % 11
        return if (remainder < 2) 0 else 11 - remainder
    }
}
