package org.nextples.crackhash.worker.generator

import org.springframework.stereotype.Component
import java.math.BigInteger

@Component
class CombinationGenerator {
    // alphabetSize^1 + ... + alphabetSize^maxLength
    fun calculateTotalCombinations(alphabetSize: Int, maxLength: Int): BigInteger {
        var total = BigInteger.ZERO
        var power = BigInteger.ONE
        val base = BigInteger.valueOf(alphabetSize.toLong())
        for (length in 1..maxLength) {
            power = power.multiply(base)
            total = total.add(power)
        }
        return total
    }


    fun createCursor(startIndex: BigInteger, alphabetSize: Int, maxLength: Int): WordCursor {
        val base = BigInteger.valueOf(alphabetSize.toLong())
        var blockOffset = startIndex
        var currentLength = 1
        var blockSize = base    // размер блока слов длины currentLength

        // пропускаем все блоки до нужного слова и устанавливаем локальный offset для блока
        while (currentLength <= maxLength && blockOffset >= blockSize) {
            blockOffset = blockOffset.subtract(blockSize)
            currentLength++
            blockSize = blockSize.multiply(base)    // переходим к следующему блоку
        }

        /**  a b c startIndex=5 maxLength=2
         *
         *  (3) a b c
         *  (9) aa ab AC ba bb bc ca cb cc
         *  (27) aaa aab aac aba abb abc aca acb acc baa bab bac bba bbb bbc bca bcb bcc caa cab cac cba cbb cbc cca ccb ccc
         *
         *
         */

        if (currentLength > maxLength) {
            return WordCursor.exhausted(alphabetSize, maxLength)
        }

        // переводим blockOffset в систему счисления по основанию alphabetSize
        val digits = IntArray(currentLength)
        var current = blockOffset
        for (position in currentLength - 1 downTo 0) {
            val divRem = current.divideAndRemainder(base)
            digits[position] = divRem[1].toInt()
            current = divRem[0]
        }
        return WordCursor(alphabetSize, maxLength, currentLength, digits)
    }

    class WordCursor(
        private val alphabetSize: Int,
        private val maxLength: Int,
        private var currentLength: Int,
        private var digits: IntArray?,  // позиции символов в алфавите
    ) {
        fun hasCurrent(): Boolean = digits != null

        fun currentWord(alphabet: CharArray): String {
            val currentDigits = requireNotNull(digits)
            val buffer = CharArray(currentDigits.size)
            for (index in currentDigits.indices) {
                buffer[index] = alphabet[currentDigits[index]]
            }
            return String(buffer)
        }

        fun advance() {
            val currentDigits = digits ?: return

            for (position in currentDigits.lastIndex downTo 0) {
                if (currentDigits[position] + 1 < alphabetSize) {
                    currentDigits[position]++
                    return
                }
                currentDigits[position] = 0
            }

            currentLength++
            if (currentLength > maxLength) {
                digits = null
                return
            }
            digits = IntArray(currentLength)
        }

        companion object {
            fun exhausted(alphabetSize: Int, maxLength: Int): WordCursor =
                WordCursor(alphabetSize, maxLength, maxLength + 1, null)
        }
    }
}
