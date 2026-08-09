package br.com.leorvergani.escalasoc.data.escalaici

import br.com.leorvergani.escalasoc.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Aponta Auth/Firestore para o Firebase Emulator quando
 * `BuildConfig.FIREBASE_USE_EMULATOR` (fonte: `firebase-env.properties`,
 * gitignored) for `true` — nunca com base em `BuildConfig.DEBUG` (FASE
 * 7K-3D: DEBUG passou a significar só "build depurável", não mais "usar
 * Emulator"; a identidade Firebase real do build debug vem sempre de
 * `app/src/debug/google-services.json`, hoje `escala-ici-staging`).
 * Ver CHECKPOINT-PRE-MIGRACAO-ESCALASOC-FIREBASE-ATUAL.md, seção 0 (AUTH_PRODUCAO_PENDENTE):
 * esta fase só pode ser validada contra Emulator/staging, nunca contra produção.
 */
object EscalaIciFirebaseConfig {
    const val EmulatorHost = "10.0.2.2"
    const val AuthEmulatorPort = 9099
    const val FirestoreEmulatorPort = 8080

    private var configured = false

    fun configureIfNeeded() {
        if (!BuildConfig.FIREBASE_USE_EMULATOR || configured) return
        FirebaseAuth.getInstance().useEmulator(EmulatorHost, AuthEmulatorPort)
        FirebaseFirestore.getInstance().useEmulator(EmulatorHost, FirestoreEmulatorPort)
        configured = true
    }
}
