package br.familia.farol;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.security.KeyStore;
import java.util.Arrays;
import java.util.Properties;
import java.util.concurrent.locks.ReentrantLock;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import static java.nio.charset.StandardCharsets.UTF_8;

/** A aplicação tem um único processo. Publica o novo estado apenas após releitura autenticada. */
final class Vault {
    private static final String ALIAS="br.familia.farol.storage.v1";
    private static final ReentrantLock IO=new ReentrantLock();
    private static Vault instance;
    private volatile Properties values=new Properties();
    private volatile boolean ready;
    private Disk disk;
    Vault(Disk storage) { disk=storage; ready=true; }
    final Devices devices=new Devices();

    static Vault at(Context app) {
        IO.lock();
        try {
            if (instance==null) instance=new Vault(app);
            return instance;
        } finally { IO.unlock(); }
    }
    private Vault(Context app) {
        File path=new File(app.getNoBackupFilesDir(),"farol-v1.bin");
        AtomicFile file=new AtomicFile(path);
        try {
            SharedPreferences rules=app.getSharedPreferences("rules",0);
            SharedPreferences places=app.getSharedPreferences("places",0);
            boolean exists=path.exists() || new File(path.getPath()+".bak").exists();
            boolean migrated=rules.getBoolean("vaultReady",false);
            if (!exists && migrated) return;
            SecretKey key=storageKey(!exists);
            disk=new Disk(file,key);
            if (exists) values=unpack(key,file.readFully());
            else {
                Properties first=legacy(rules,places);
                disk.store(first);
                values=first;
            }
            // Nunca limpar a instalação antiga antes de verificar o novo arquivo.
            if (!migrated || rules.contains("hash") || rules.contains("key")) {
                if (!rules.edit().clear().putBoolean("vaultReady",true).commit()) return;
            }
            if (!places.getAll().isEmpty() && !places.edit().clear().commit()) return;
            ready=true;
        } catch(Exception unavailable) { ready=false; }
    }
    private static SecretKey storageKey(boolean create) throws Exception {
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (store.containsAlias(ALIAS)) return (SecretKey)store.getKey(ALIAS,null);
        if (!create) throw new IllegalStateException();
        KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256)
            .setRandomizedEncryptionRequired(true).build());
        return gen.generateKey();
    }
    static Properties legacy(SharedPreferences r,SharedPreferences places) {
        Properties next=new Properties();
        // Nunca importar credenciais de vínculos da versão anterior.
        String[] names={"hash","s","fails","until","consent","m","hours","age","w","rev"};
        for (String k:names) if (r.contains(k)) next.setProperty(k,String.valueOf(r.getAll().get(k)));
        if (r.contains("hash")!=r.contains("s")) throw new IllegalStateException();
        for (int i=0;i<3;i++) if (places.contains("p"+i)) next.setProperty("p"+i,places.getString("p"+i,""));
        if(r.getBoolean("consent",false))next.setProperty("supervised","true");
        if (r.contains("hash")) next.setProperty("migrated","true");
        return next;
    }
    static byte[] pack(SecretKey k,Properties p) throws Exception {
        ByteArrayOutputStream clear=new ByteArrayOutputStream();
        p.store(clear,null);
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE,k);
        cipher.updateAAD(ALIAS.getBytes(UTF_8));
        byte[] iv=cipher.getIV();
        if (iv.length!=12) throw new IllegalStateException();
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        out.write(iv);
        out.write(cipher.doFinal(clear.toByteArray()));
        return out.toByteArray();
    }
    static Properties unpack(SecretKey k,byte[] record) throws Exception {
        if (record.length<29 || record.length>131072) throw new IllegalStateException();
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,k,new GCMParameterSpec(128,record,0,12));
        cipher.updateAAD(ALIAS.getBytes(UTF_8));
        byte[] data=cipher.doFinal(record,12,record.length-12);
        Properties result=new Properties();
        result.load(new ByteArrayInputStream(data));
        return result;
    }
    static class Disk {
        final AtomicFile file;
        final SecretKey key;
        Disk(AtomicFile f,SecretKey k) { file=f; key=k; }
        public void store(Properties next) throws Exception {
            byte[] sealed=pack(key,next);
            if (!next.equals(unpack(key,sealed))) throw new IllegalStateException();
            FileOutputStream stream=file.startWrite();
            try {
                stream.write(sealed);
                stream.getFD().sync();
            } catch (Exception error) {
                file.failWrite(stream);
                throw error;
            }
            file.finishWrite(stream);
            byte[] saved=file.readFully();
            if (!Arrays.equals(saved,sealed) || !next.equals(unpack(key,saved))) throw new IllegalStateException();
        }
    }
    boolean ready() { return ready; }
    boolean contains(String name) {return ready && values.containsKey(name);}
    String getString(String name,String fallback) {return ready?values.getProperty(name,fallback):fallback;}
    int getInt(String name,int fallback) {return contains(name)?Integer.parseInt(getString(name,"0")):fallback;}
    long getLong(String name,long fallback) {return contains(name)?Long.parseLong(getString(name,"0")):fallback;}
    boolean getBoolean(String name,boolean fallback) {return contains(name)?Boolean.parseBoolean(getString(name,"false")):fallback;}
    Change edit() {return new Change(this);}
    private boolean update(Properties patch) {
        IO.lock();
        try {return persist(patch);} finally {IO.unlock();}
    }
    private boolean persist(Properties patch) {
        if (!ready) return false;
        Properties next=new Properties();
        next.putAll(values);
        next.putAll(patch);
        try {
            disk.store(next);
            values=next;
            return true;
        } catch(Exception error) {
            ready=false;
            return false;
        }
    }
    static final class Change {
        private final Vault vault;
        private final Properties patch=new Properties();
        Change(Vault v) {vault=v;}
        Change putString(String k,String v) {patch.setProperty(k,v);return this;}
        Change putBoolean(String k,boolean v) {return putString(k,Boolean.toString(v));}
        Change putInt(String k,int v) {return putString(k,Integer.toString(v));}
        Change putLong(String k,long v) {return putString(k,Long.toString(v));}
        boolean commit() {return vault.update(patch);}
    }
}
