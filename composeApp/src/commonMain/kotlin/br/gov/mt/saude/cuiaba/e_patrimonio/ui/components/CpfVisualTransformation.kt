package br.gov.mt.saude.cuiaba.e_patrimonio.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Formata dígitos puros (até 11) como ###.###.###-## preservando o mapeamento do cursor.
 */
class CpfVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text.filter { it.isDigit() }.take(11)
        val out = buildString {
            digits.forEachIndexed { index, c ->
                append(c)
                if ((index == 2 || index == 5) && index != digits.lastIndex) append('.')
                if (index == 8 && index != digits.lastIndex) append('-')
            }
        }

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, digits.length)
                return when {
                    clamped <= 3 -> clamped
                    clamped <= 6 -> clamped + 1
                    clamped <= 9 -> clamped + 2
                    else -> clamped + 3
                }.coerceAtMost(out.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, out.length)
                return when {
                    clamped <= 3 -> clamped
                    clamped <= 7 -> clamped - 1
                    clamped <= 11 -> clamped - 2
                    else -> clamped - 3
                }.coerceIn(0, digits.length)
            }
        }

        return TransformedText(AnnotatedString(out), offsetMapping)
    }
}
