package phanan.koel.app.ui.auth

import android.content.Context
import androidx.annotation.StringRes
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import java.util.Base64
import kotlin.coroutines.resume
import phanan.koel.app.R

/** What Koel's web UI encodes in its login QR code: base64 of `{"host": …, "token": …}`. */
data class LoginQrPayload(val host: String, val token: String) {
    companion object {
        fun parse(scanned: String): LoginQrPayload? = runCatching {
            val decoded = JSONObject(Base64.getMimeDecoder().decode(scanned.trim()).decodeToString())
            LoginQrPayload(decoded.getString("host"), decoded.getString("token"))
        }.getOrNull()
    }
}

/** How a scan ended. [errorMessage] is null when there is nothing to tell the user. */
sealed interface LoginQrScan {
    @get:StringRes
    val errorMessage: Int? get() = null

    data class Login(val payload: LoginQrPayload) : LoginQrScan

    data object Cancelled : LoginQrScan

    data object UnknownCode : LoginQrScan {
        override val errorMessage = R.string.not_a_login_code
    }

    /** Also what devices without Google Play Services get. */
    data object ScannerUnavailable : LoginQrScan {
        override val errorMessage = R.string.code_scanner_unavailable
    }

    companion object {
        fun of(scanned: String?): LoginQrScan = scanned?.let(LoginQrPayload::parse)?.let(::Login) ?: UnknownCode
    }
}

/** Scans the login QR code with Google's code scanner, which needs no camera permission. */
suspend fun scanLoginQrCode(context: Context): LoginQrScan = suspendCancellableCoroutine { continuation ->
    val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
    GmsBarcodeScanning.getClient(context, options).startScan()
        .addOnSuccessListener { barcode -> continuation.resume(LoginQrScan.of(barcode.rawValue)) }
        .addOnCanceledListener { continuation.resume(LoginQrScan.Cancelled) }
        .addOnFailureListener { continuation.resume(LoginQrScan.ScannerUnavailable) }
}
