package com.example.isoflash

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbManager
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.jahnen.libaums.core.UsbMassStorageDevice
import me.jahnen.libaums.core.driver.BlockDeviceDriverFactory
import me.jahnen.libaums.core.usb.UsbCommunication
import java.nio.ByteBuffer
import java.util.Arrays

class UsbWriter(private val ctx: Context) {

    fun findDevice(): UsbMassStorageDevice? =
        UsbMassStorageDevice.getMassStorageDevices(ctx).firstOrNull()

    fun requestPermission(dev: UsbMassStorageDevice) {
        val pi = PendingIntent.getBroadcast(
            ctx, 0, Intent("USB_PERM").setPackage(ctx.packageName), PendingIntent.FLAG_MUTABLE
        )
        (ctx.getSystemService(Context.USB_SERVICE) as UsbManager).requestPermission(dev.usbDevice, pi)
    }

    suspend fun write(iso: Uri, dev: UsbMassStorageDevice, onProgress: (Float) -> Unit) =
        withContext(Dispatchers.IO) {
            try { dev.init() } catch (_: Exception) {}

            val f = UsbMassStorageDevice::class.java.getDeclaredField("usbCommunication")
            f.isAccessible = true
            val comm = f.get(dev) as UsbCommunication

            val bd = BlockDeviceDriverFactory.createBlockDevice(comm, 0.toByte())
            bd.init()
            val bs = bd.blockSize
            val total = ctx.contentResolver.openFileDescriptor(iso, "r")!!.use { it.statSize }
            require(total <= bd.blocks * bs) { "Clé trop petite" }

            val chunk = bs * 2048
            val buf = ByteArray(chunk)
            var offset = 0L
            ctx.contentResolver.openInputStream(iso)!!.use { input ->
                while (true) {
                    var n = 0
                    while (n < chunk) {
                        val r = input.read(buf, n, chunk - n)
                        if (r < 0) break
                        n += r
                    }
                    if (n <= 0) break
                    val padded = ((n + bs - 1) / bs) * bs
                    if (padded > n) Arrays.fill(buf, n, padded, 0)
                    bd.write(offset / bs, ByteBuffer.wrap(buf, 0, padded))
                    offset += padded
                    onProgress(offset.toFloat() / total)
                }
            }
            comm.close()
        }
}
