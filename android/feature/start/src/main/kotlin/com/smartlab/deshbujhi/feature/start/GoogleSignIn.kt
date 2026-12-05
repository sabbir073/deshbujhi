package com.smartlab.deshbujhi.feature.start

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

internal sealed interface GoogleAnswer {
    data class Token(val idToken: String) : GoogleAnswer

    /** The player closed Google's sheet. Not an error, so nothing is shown. */
    data object Cancelled : GoogleAnswer

    data object NoAccount : GoogleAnswer

    data object Failed : GoogleAnswer
}

/**
 * Shows Google's account sheet and returns the ID token for the chosen account.
 * The token is made out to [webClientId], the client the server checks it against.
 */
internal suspend fun askGoogleForIdToken(activity: Activity, webClientId: String): GoogleAnswer {
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
        .build()
    return try {
        val credential = CredentialManager.create(activity).getCredential(activity, request).credential
        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            GoogleAnswer.Token(GoogleIdTokenCredential.createFrom(credential.data).idToken)
        } else {
            GoogleAnswer.Failed
        }
    } catch (_: GetCredentialCancellationException) {
        GoogleAnswer.Cancelled
    } catch (_: NoCredentialException) {
        GoogleAnswer.NoAccount
    } catch (_: GetCredentialException) {
        GoogleAnswer.Failed
    } catch (_: GoogleIdTokenParsingException) {
        GoogleAnswer.Failed
    }
}
