package phanan.koel.app

import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import phanan.koel.app.ui.auth.AuthenticatorCode
import phanan.koel.app.ui.auth.LoginField
import phanan.koel.app.ui.auth.LoginQrPayload
import phanan.koel.app.ui.auth.LoginQrScan
import phanan.koel.app.ui.auth.authErrorMessage
import phanan.koel.app.ui.auth.isUnencryptedHost
import phanan.koel.shared.api.HttpResponseException

class AuthenticatorCodeTest {
    @Test
    fun keepsOnlyDigitsUpToSix() {
        assertEquals("123456", AuthenticatorCode.sanitized("12 34-56789"))
        assertEquals("42", AuthenticatorCode.sanitized("4a2"))
    }

    @Test
    fun isCompleteAtSixDigits() {
        assertTrue(AuthenticatorCode.isComplete("123456"))
        assertFalse(AuthenticatorCode.isComplete("12345"))
    }
}

class LoginFieldTest {
    @Test
    fun focusesTheFirstEmptyField() {
        assertEquals(LoginField.Host, LoginField.firstMissing(" ", "a@b.c", "secret"))
        assertEquals(LoginField.Email, LoginField.firstMissing("koel.test", "", "secret"))
        assertEquals(LoginField.Password, LoginField.firstMissing("koel.test", "a@b.c", ""))
        assertNull(LoginField.firstMissing("koel.test", "a@b.c", "secret"))
    }
}

class AuthErrorMessageTest {
    @Test
    fun unauthorizedMeansWrongCredentials() {
        assertEquals("wrong", authErrorMessage(HttpResponseException(401, ""), "wrong", "other"))
    }

    @Test
    fun anythingElseIsAGeneralProblem() {
        assertEquals("other", authErrorMessage(HttpResponseException(500, ""), "wrong", "other"))
        assertEquals("other", authErrorMessage(IllegalStateException(), "wrong", "other"))
    }
}

class LoginQrScanTest {
    private fun encoded(json: String) = Base64.getEncoder().encodeToString(json.toByteArray())

    @Test
    fun aKoelCodeLogsIn() {
        val scan = LoginQrScan.of(encoded("""{"host":"https://koel.test","token":"one-time"}"""))

        assertEquals(LoginQrScan.Login(LoginQrPayload("https://koel.test", "one-time")), scan)
        assertNull(scan.errorMessage)
    }

    @Test
    fun anyOtherCodeSaysWhyNothingHappened() {
        assertEquals(LoginQrScan.UnknownCode, LoginQrScan.of("https://example.com"))
        assertEquals(LoginQrScan.UnknownCode, LoginQrScan.of(null))
        assertNotNull(LoginQrScan.UnknownCode.errorMessage)
    }

    @Test
    fun backingOutNeedsNoExplanationButAMissingScannerDoes() {
        assertNull(LoginQrScan.Cancelled.errorMessage)
        assertNotNull(LoginQrScan.ScannerUnavailable.errorMessage)
    }
}

class UnencryptedHostTest {
    @Test
    fun onlyPlainHttpIsUnencrypted() {
        assertTrue("http://192.168.1.10".isUnencryptedHost)
        assertTrue(" HTTP://koel.test".isUnencryptedHost)
        assertFalse("https://koel.test".isUnencryptedHost)
        assertFalse("koel.test".isUnencryptedHost)
    }
}
