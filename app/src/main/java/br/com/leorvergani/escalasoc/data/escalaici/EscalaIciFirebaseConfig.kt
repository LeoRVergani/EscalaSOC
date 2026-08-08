package br.com.leorvergani.escalasoc.data.escalaici

import br.com.leorvergani.escalasoc.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Aponta Auth/Firestore para o Firebase Emulator quando em build de debug,
 * em vez do projeto de produção ("escalaici") já usado por `app/google-services.json`.
 * Ver CHECKPOINT-PRE-MIGRACAO-ESCALASOC-FIREBASE-ATUAL.md, seção 0 (AUTH_PRODUCAO_PENDENTE):
 * esta fase só pode ser validada contra Emulator/staging, nunca contra produção.
 */
object EscalaIciFirebaseConfig {
    const val EmulatorHost = "10.0.2.2"
    const val AuthEmulatorPort = 9099
    const val FirestoreEmulatorPort = 8080

    private var configured = false

    fun configureIfNeeded() {
        if (!BuildConfig.DEBUG || configured) return
        FirebaseAuth.getInstance().useEmulator(EmulatorHost, AuthEmulatorPort)
        FirebaseFirestore.getInstance().useEmulator(EmulatorHost, FirestoreEmulatorPort)
        configured = true
    }
}
