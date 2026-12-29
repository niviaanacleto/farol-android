package br.familia.farol;

import android.content.DialogInterface;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.CancellationSignal;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

/** Android 11+. A operação autorizada é de uso único e a chave é invalidada se o cadastro mudar. */
final class Bio extends BiometricPrompt.AuthenticationCallback implements Runnable,DialogInterface.OnClickListener {
    private static final String NAME="br.familia.farol.bio.v1";
    private final Panel panel;
    private final CancellationSignal signal;
    private final boolean setup;
    private Cipher operation;
    Bio(Panel p,CancellationSignal s,boolean enrollment){panel=p;signal=s;setup=enrollment;}
    static boolean can(MainActivity host) {
        try {
            BiometricManager manager=(BiometricManager)host.getSystemService("biometric");
            return manager!=null && manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)==0;
        } catch(Exception unavailable){return false;}
    }
    private SecretKey getKey() throws Exception {
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if(!setup)return (SecretKey)ks.getKey(NAME,null);
        KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(NAME,KeyProperties.PURPOSE_ENCRYPT)
            .setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setUserAuthenticationParameters(0,KeyProperties.AUTH_BIOMETRIC_STRONG)
            .setInvalidatedByBiometricEnrollment(true).build());
        return gen.generateKey();
    }
    @Override public void run() {
        if(signal.isCanceled() || !panel.active)return;
        try {
            MainActivity host=panel.activity();
            operation=Cipher.getInstance("AES/GCM/NoPadding");
            operation.init(Cipher.ENCRYPT_MODE,getKey());
            BiometricPrompt prompt=new BiometricPrompt.Builder(host)
                .setTitle(setup?"Ativar biometria no Farol":"Abrir o painel do Farol")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .setNegativeButton("Cancelar",host.getMainExecutor(),this).build();
            prompt.authenticate(new BiometricPrompt.CryptoObject(operation),signal,host.getMainExecutor(),this);
        } catch(Exception unavailable){panel.bioResult(signal,setup,false);}
    }
    @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
        boolean ok=false;
        try {
            if(!signal.isCanceled() && result.getCryptoObject().getCipher()==operation)
                ok=operation.doFinal(new byte[16]).length>0;
        } catch(Exception ignored){}
        panel.bioResult(signal,setup,ok);
    }
    @Override public void onAuthenticationError(int code,CharSequence message) {panel.bioResult(signal,setup,false);}
    @Override public void onClick(DialogInterface dialog,int which) {panel.bioResult(signal,setup,false);}
}
