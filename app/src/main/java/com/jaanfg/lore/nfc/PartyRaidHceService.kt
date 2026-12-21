package com.jaanfg.lore.nfc

import android.app.Activity
import android.content.Context
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.cardemulation.HostApduService
import android.nfc.tech.IsoDep
import android.os.Bundle

object PartyRaidHceBridge {
    @Volatile
    var emisionActiva: Boolean = false

    @Volatile
    var uidAnfitrion: String = ""

    @Volatile
    var nombreAnfitrion: String = ""
}

class PartyRaidHceService : HostApduService() {

    override fun processCommandApdu(commandApdu: ByteArray?, extras: Bundle?): ByteArray {
        if (commandApdu == null || !PartyRaidHceBridge.emisionActiva) {
            return STATUS_INACTIVO
        }

        if (esComandoSelectAid(commandApdu)) {
            val payload = "LORE_RAID|${PartyRaidHceBridge.uidAnfitrion}|${PartyRaidHceBridge.nombreAnfitrion.take(28)}"
                .toByteArray(Charsets.UTF_8)
            return payload + STATUS_OK
        }

        return STATUS_NO_SOPORTADO
    }

    override fun onDeactivated(reason: Int) = Unit

    private fun esComandoSelectAid(apdu: ByteArray): Boolean {
        if (apdu.size < 5) return false
        return apdu[0] == 0x00.toByte() &&
                apdu[1] == 0xA4.toByte() &&
                apdu[2] == 0x04.toByte() &&
                apdu[3] == 0x00.toByte()
    }

    companion object {
        private val STATUS_OK = byteArrayOf(0x90.toByte(), 0x00.toByte())
        private val STATUS_INACTIVO = byteArrayOf(0x69.toByte(), 0x85.toByte())
        private val STATUS_NO_SOPORTADO = byteArrayOf(0x6A.toByte(), 0x82.toByte())
    }
}

sealed class EventoLecturaNfc {
    data class LlaveMazmorra(val tagIdHex: String) : EventoLecturaNfc()
    data class PartyRaidDetectado(val uidAmigo: String, val nombreAmigo: String) : EventoLecturaNfc()
}

object NfcLoreHelper {

    private const val PREFS_NFC = "lore_nfc_llave_prefs"
    private const val KEY_TAG_LLAVE = "llave_mazmorra_tag_id"

    // SELECT AID APDU para F04C4F524552414944 ("LORERAID")
    private val SELECT_RAID_APDU = byteArrayOf(
        0x00.toByte(), 0xA4.toByte(), 0x04.toByte(), 0x00.toByte(),
        0x09.toByte(),
        0xF0.toByte(), 0x4C.toByte(), 0x4F.toByte(), 0x52.toByte(),
        0x45.toByte(), 0x52.toByte(), 0x41.toByte(), 0x49.toByte(),
        0x44.toByte(),
        0x00.toByte()
    )

    fun soportaNfc(context: Context): Boolean {
        return runCatching { NfcAdapter.getDefaultAdapter(context) != null }.getOrDefault(false)
    }

    fun nfcEstaEncendido(context: Context): Boolean {
        return runCatching { NfcAdapter.getDefaultAdapter(context)?.isEnabled == true }.getOrDefault(false)
    }

    fun obtenerTagLlaveGuardado(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NFC, Context.MODE_PRIVATE)
        return prefs.getString(KEY_TAG_LLAVE, "").orEmpty()
    }

    fun guardarTagLlave(context: Context, tagIdHex: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NFC, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_TAG_LLAVE, tagIdHex).apply()
    }

    fun borrarTagLlave(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NFC, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_TAG_LLAVE).apply()
    }

    fun activarModoLector(
        activity: Activity,
        onEvento: (EventoLecturaNfc) -> Unit
    ): Boolean {
        val adapter = runCatching { NfcAdapter.getDefaultAdapter(activity) }.getOrNull() ?: return false
        if (!adapter.isEnabled) return false

        val flags = NfcAdapter.FLAG_READER_NFC_A or
                NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_NFC_F or
                NfcAdapter.FLAG_READER_NFC_V

        return runCatching {
            adapter.enableReaderMode(
                activity,
                { tag -> procesarTagDetectado(tag, onEvento) },
                flags,
                null
            )
            true
        }.getOrDefault(false)
    }

    fun desactivarModoLector(activity: Activity) {
        runCatching {
            NfcAdapter.getDefaultAdapter(activity)?.disableReaderMode(activity)
        }
    }

    private fun procesarTagDetectado(
        tag: Tag,
        onEvento: (EventoLecturaNfc) -> Unit
    ) {
        // Intenta primero detectar otro teléfono Lore emitiendo Party Raid HCE
        val isoDep = IsoDep.get(tag)
        if (isoDep != null) {
            val eventoRaid = runCatching {
                isoDep.connect()
                isoDep.timeout = 2000
                val respuesta = isoDep.transceive(SELECT_RAID_APDU)
                isoDep.close()
                if (respuesta.size >= 2 &&
                    respuesta[respuesta.size - 2] == 0x90.toByte() &&
                    respuesta[respuesta.size - 1] == 0x00.toByte()
                ) {
                    val cuerpo = String(respuesta, 0, respuesta.size - 2, Charsets.UTF_8)
                    if (cuerpo.startsWith("LORE_RAID|")) {
                        val partes = cuerpo.split("|")
                        val uid = partes.getOrNull(1).orEmpty()
                        val nombre = partes.getOrNull(2).orEmpty().ifBlank { "Compañero Lore" }
                        if (uid.isNotBlank()) EventoLecturaNfc.PartyRaidDetectado(uid, nombre) else null
                    } else null
                } else null
            }.getOrNull()

            if (eventoRaid != null) {
                onEvento(eventoRaid)
                return
            }
        }

        // Si es un sticker/llavero físico NFC, lee su identificador único (Llave de Mazmorra)
        val tagHex = tag.id?.joinToString(":") { b -> String.format("%02X", b) }.orEmpty()
        if (tagHex.isNotBlank()) {
            onEvento(EventoLecturaNfc.LlaveMazmorra(tagHex))
        }
    }
}