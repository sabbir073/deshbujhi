package com.smartlab.deshbujhi.core.designsystem.component

import android.content.Context
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

/**
 * Opens Google's code scanner, which needs no camera permission of the app's own.
 * Closing the scanner without a code is not a failure, so a cancel says nothing.
 */
fun Context.scanQrCode(onRead: (String) -> Unit, onFailed: () -> Unit) {
    val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
    GmsBarcodeScanning.getClient(this, options).startScan()
        .addOnSuccessListener { barcode -> barcode.rawValue?.let(onRead) ?: onFailed() }
        .addOnFailureListener { onFailed() }
}
