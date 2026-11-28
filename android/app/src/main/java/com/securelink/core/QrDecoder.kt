package com.securelink.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.ChecksumException
import com.google.zxing.DecodeHintType
import com.google.zxing.FormatException
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.ReaderException
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.multi.GenericMultipleBarcodeReader
import com.google.zxing.RGBLuminanceSource

/**
 * Decodificação OFFLINE de QR Codes a partir de Bitmap (câmera, galeria, screenshot, share).
 * Usa ZXing core (Apache-2.0). Nenhum dado sai do aparelho.
 */
object QrDecoder {

    private const val MAX_DIM = 2048

    private fun reader(): MultiFormatReader {
        val hints = mapOf(
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
            DecodeHintType.TRY_HARDER to java.lang.Boolean.TRUE
        )
        return MultiFormatReader().apply { setHints(hints) }
    }

    private fun luminance(bitmap: Bitmap): RGBLuminanceSource {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        return RGBLuminanceSource(w, h, pixels)
    }

    /** Retorna TODOS os QR codes encontrados no bitmap (ou lista vazia). */
    fun decode(bitmap: Bitmap): List<String> {
        if (bitmap.width < 21 || bitmap.height < 21) return emptyList()
        return try {
            val src = luminance(bitmap)
            val bin = BinaryBitmap(HybridBinarizer(src))
            // tenta múltiplos primeiro, cai para único
            try {
                val results = GenericMultipleBarcodeReader(reader()).decodeMultiple(bin, reader().hints)
                results.map { it.text }.filter { it.isNotBlank() }
            } catch (_: ReaderException) {
                try {
                    val r = reader().decode(bin)
                    listOf(r.text)
                } catch (_: ReaderException) {
                    emptyList()
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Decodifica QR de uma imagem escolhida pelo usuário (URI content://). Faz downscale p/ evitar OOM. */
    fun decodeUri(context: Context, uri: Uri): List<String> {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, opts) }
            val sample = calculateSampleSize(opts.outWidth.coerceAtLeast(1), opts.outHeight.coerceAtLeast(1), MAX_DIM)
            val opts2 = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = context.contentResolver.openInputStream(uri).use {
                BitmapFactory.decodeStream(it, null, opts2)
            } ?: return emptyList()
            val result = decode(bmp)
            bmp.recycle()
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun calculateSampleSize(w: Int, h: Int, maxDim: Int): Int {
        var sample = 1
        var largest = maxOf(w, h)
        while (largest / sample > maxDim) sample *= 2
        return sample
    }

    // Referências para exceções específicos (tratadas como "não encontrado")
    @Suppress("unused")
    private val expected = listOf(NotFoundException::class.java, ChecksumException::class.java, FormatException::class.java)
}
