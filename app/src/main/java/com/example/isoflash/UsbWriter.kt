package com.example.isoflash

import android.app.PendingIntent
import android.content.*
import android.hardware.usb.UsbManager
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.jahnen.libaums.core.UsbMassStorageDevice
import java.nio.ByteBuffer

class UsbWriter(private val ctx: Context) {

    fun findDevice(): UsbMassStorageDevice? =
        UsbMassStorageDevice.getMassStorageDevices(ctx).firstOrNull()

    fun requestPermission(dev: UsbMassStorageDevice) {
        val pi = PendingIntent.getBroadcast(ctx, 0, Intent("USB_PERM").setPackage(ctx.packageName),
            PendingIntent.FLAG_MUTABLE)
        (ctx.getSystemService(Context.USB_SERVICE) as UsbManager).requestPermission(dev.usbDevice, pi)
    }

    /** Écriture brute (type "dd") de l'ISO sur la clé. EFFACE TOUTE LA CLÉ. */
    suspend fun write(iso: Uri, dev: UsbMassStorageDevice, onProgress: (Float) -> Unit) =
        withContext(Dispatchers.IO) {
            dev.init()
            val bd = dev.blockDevice
            val bs = bd.blockSize
            val total = ctx.contentResolver.openFileDescriptor(iso, "r")!!.use { it.statSize }
            require(total <= bd.blocks * bs) { "Clé trop petite" }

            val chunk = bs * 2048                       // ~1 Mo, multiple de la taille de bloc
            val buf = ByteArray(chunk)
            var offset = 0L
            ctx.contentResolver.openInputStream(iso)!!.use { input ->
                while (true) {
                    var n = 0
                    while (n < chunk) { val r = input.read(buf, n, chunk - n); if (r < 0) break; n += r }
                    if (n <= 0) break
                    val padded = ((n + bs - 1) / bs) * bs          // aligne sur les blocs
                    if (padded > n) java.util.Arrays.fill(buf, n, padded, 0)
                    bd.write(offset / bs, ByteBuffer.wrap(buf, 0, padded))
                    offset += padded
                    onProgress(offset.toFloat() / total)
                }
            }
            dev.close()
        }
}
