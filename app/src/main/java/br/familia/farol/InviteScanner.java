package br.familia.farol;

import android.os.SystemClock;
import com.google.android.gms.mlkit.codescanner.GmsBarcodeScannerOptions;
import com.google.android.gms.mlkit.codescanner.GmsBarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;

/** Só é chamado pelo responsável. Não há acesso direto do Farol à câmera. */
final class InviteScanner {
    private final Panel panel;
    private boolean scanning;
    private String pending="";
    private long until;

    InviteScanner(Panel p){ panel=p; }

    synchronized boolean start(){
        if(scanning)return false;
        scanning=true;
        pending="";
        panel.activity().runOnUiThread(this::launch);
        return true;
    }
    private void launch(){
        if(!panel.active || !panel.unlocked){finish("cancel");return;}
        try {
            GmsBarcodeScannerOptions options=new GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE).enableAutoZoom().build();
            GmsBarcodeScanning.getClient(panel.activity(),options).startScan()
                .addOnSuccessListener(barcode->finish(Devices.qr(barcode.getRawValue())))
                .addOnCanceledListener(()->finish("cancel"))
                .addOnFailureListener(failure->finish("unavailable"));
        } catch(RuntimeException unavailable){finish("unavailable");}
    }
    private synchronized void finish(String value){
        if(!scanning)return;
        scanning=false;
        pending=value;
        until=SystemClock.elapsedRealtime()+120000L;
        if(panel.active)panel.activity().refreshAuth("if(window.scanReady)scanReady()");
    }
    synchronized boolean has(){
        if(SystemClock.elapsedRealtime()>=until)pending="";
        return !pending.isEmpty();
    }
    synchronized String take(){
        if(!has())return "";
        String result=pending;
        pending="";
        return result;
    }
    synchronized void discard(){pending="";scanning=false;}
}
