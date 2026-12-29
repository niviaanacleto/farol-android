package br.familia.farol;


import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import static java.nio.charset.StandardCharsets.UTF_8;

/** Todas as operações do lado supervisionado são serializadas por Link.EDIT.
 * Só os convites são mostrados por QR. A credencial individual nunca vai para a WebView. */
final class Devices {
    private String invite="", issued="", title="", pin="";
    private long until;
    private boolean readOnly;
    private int misses;

    void cancel() {invite="";issued="";title="";pin="";until=0;misses=0;readOnly=true;}
    private void expire(long now) {if (now>=until || until-now>120000L) cancel();}
    static boolean valid(String key){return key!=null && key.matches("[A-Za-z0-9_-]{22}");}
    static boolean invitation(String key){
        return valid(key) && "AQgw".indexOf(key.charAt(21))>=0;
    }
    static String qr(String raw){
        if(raw==null || raw.length()!=26 || !invitation(raw.substring(4)))return "invalid";
        if(raw.startsWith("F4R:"))return "internet\n"+raw.substring(4);
        if(raw.startsWith("F5W:"))return "wifi\n"+raw.substring(4);
        return "invalid";
    }
    static String key(Vault v,int slot) {return v.getString("device"+slot,"");}
    static int count(Vault v) {
        int n=0;
        for(int i=0;i<3;i++) if(valid(key(v,i)))n++;
        return n;
    }
    static int member(Vault v,String k) {
        if(valid(k)) for(int i=0;i<3;i++) if(k.equals(key(v,i)))return i;
        return -1;
    }
    boolean create(Vault v,boolean net,boolean viewer,long now) {
        expire(now);
        if (!v.getBoolean("consent",false) || until!=0 || count(v)>=3) return false;
        if (count(v)>0 && net!=v.getBoolean("online",false)) return false;
        if (!v.edit().putBoolean("online",net).putBoolean("bio",false).commit()) return false;
        invite=Link.fresh(16); readOnly=viewer; until=now+120000L;
        return true;
    }
    String channel(Vault v,int i,long now) {
        expire(now);
        return i==3?invite:key(v,i);
    }
    String status(Vault v,long now) {
        expire(now);
        String text=invite+"\n"+(until==0?0:(int)((until-now+999L)/1000L))+"\n"+title+"\n"+(readOnly?"view":"edit");
        for(int i=0;i<3;i++) {
            text+="\n";
            if (valid(key(v,i))) text+=v.getString("uid"+i,"")+"|"+v.getString("title"+i,"")+"|"+(v.getBoolean("view"+i,true)?"view":"edit");
        }
        return text;
    }
    private static Cipher rsa(int mode,java.security.Key k) throws Exception {
        Cipher c=Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        c.init(mode,k,new OAEPParameterSpec("SHA-256","MGF1",MGF1ParameterSpec.SHA1,PSource.PSpecified.DEFAULT));
        return c;
    }
    /** Após um pedido, o convite é consumido. Falta confirmar no aparelho supervisionado. */
    String request(String secret,String command,long now) {
        expire(now);
        if (invite.isEmpty() || !invite.equals(secret) || !command.startsWith("join5\n"))return "";
        String[] fields=command.split("\n",3);
        if(fields.length!=3 || !fields[1].matches("[A-Za-z0-9 _-]{1,24}") ||
           fields[1].trim().isEmpty() || fields[2].length()>600) return "";
        try {
            java.security.PublicKey peer=KeyFactory.getInstance("RSA").generatePublic(
                new X509EncodedKeySpec(Base64.getUrlDecoder().decode(fields[2])));
            if (((java.security.interfaces.RSAPublicKey)peer).getModulus().bitLength()!=2048) return "";
            String code=Integer.toString(100000+new SecureRandom().nextInt(900000));
            String credential=Link.fresh(16);
            String packet=credential+"\n"+code+"\n"+(readOnly?"view":"edit");
            String reply=Base64.getUrlEncoder().withoutPadding().encodeToString(
                rsa(Cipher.ENCRYPT_MODE,peer).doFinal(packet.getBytes(UTF_8)));
            issued=credential;pin=code;title=fields[1].trim();invite="";
            until=now+120000L;
            return reply;
        } catch (Exception invalid) {return "";}
    }
    boolean approve(Vault v,String proof,long now) {
        expire(now);
        if (!v.getBoolean("consent",false) || issued.isEmpty())return false;
        if (!pin.equals(proof)) {
            misses++;
            if(misses>=3) cancel();
            return false;
        }
        for(int i=0;i<3;i++) if(key(v,i).isEmpty()) {
            boolean ok=v.edit().putString("device"+i,issued).putString("uid"+i,Link.fresh(10))
                .putString("title"+i,title).putBoolean("view"+i,readOnly).commit();
            cancel();
            return ok;
        }
        return false;
    }
    boolean revoke(Vault v,String id) {
        boolean all="all".equals(id),matched=false;
        Vault.Change change=v.edit();
        for(int i=0;i<3;i++) if(all || (!id.isEmpty()&&id.equals(v.getString("uid"+i,"")))) {
            matched=true;
            if(v.getString("uid"+i,"").equals(v.getString("origin","none")))change.putString("origin","removed");
            change.putString("device"+i,"").putString("uid"+i,"").putString("title"+i,"").putBoolean("view"+i,true);
        }
        if(!matched)return false;
        cancel();
        return change.putString("rev",Link.fresh(12)).commit();
    }

    static final class Applicant {
        final String address;
        private final String name;
        long deadline;
        private KeyPair keys;
        String credential="",code="",role="";
        Applicant(String a,String label,long now) {
            address=a;name=label;deadline=now+120000L;
        }
        String begin() throws Exception {
            KeyPairGenerator gen=KeyPairGenerator.getInstance("RSA");gen.initialize(2048);
            keys=gen.generateKeyPair();
            return "join5\n"+name+"\n"+Base64.getUrlEncoder().withoutPadding().encodeToString(keys.getPublic().getEncoded());
        }
        boolean finish(String reply,long now) throws Exception {
            if (keys==null || reply.isEmpty() || now>=deadline)return false;
            byte[] clear=rsa(Cipher.DECRYPT_MODE,keys.getPrivate()).doFinal(Base64.getUrlDecoder().decode(reply));
            keys=null;
            String[] msg=new String(clear,UTF_8).split("\n");
            if (msg.length!=3 || !valid(msg[0]) || !msg[1].matches("[0-9]{6}") || !msg[2].matches("view|edit"))return false;
            credential=msg[0];code=msg[1];role=msg[2];deadline=now+120000L;
            return true;
        }
    }
}
