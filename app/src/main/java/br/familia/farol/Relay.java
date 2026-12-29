package br.familia.farol;

import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.ByteArrayOutputStream;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;
import static java.nio.charset.StandardCharsets.UTF_8;

/** O segredo aleatório de 128 bits fica nos aparelhos. Não enviar no URL ou no corpo. */
final class Relay {
    static final String URL_V1 = "https://farol-conexao.artisanatia1-1d1.workers.dev/v1";
    static boolean online(String ip) { return "internet".equals(ip); }
    static String address(String key, String label) throws Exception {
        Mac h = Mac.getInstance("HmacSHA256");
        h.init(new SecretKeySpec(Base64.getUrlDecoder().decode(key), "HmacSHA256"));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(h.doFinal(("farol/v4/"+label).getBytes(UTF_8)));
    }
    static final class Busy extends java.io.IOException {}
    static String post(String box, String payload) throws Exception {
        HttpsURLConnection c = (HttpsURLConnection)new URL(URL_V1).openConnection();
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(5500);
        c.setReadTimeout(6500);
        c.setUseCaches(false);
        c.setDoOutput(true);
        c.setRequestMethod("POST");
        c.setRequestProperty("Content-Type","text/plain");
        c.setRequestProperty("Cache-Control","no-store");
        byte[] data = (box+"\n"+payload).getBytes(UTF_8);
        c.setFixedLengthStreamingMode(data.length);
        try {
            OutputStream out = c.getOutputStream();
            out.write(data);
            out.close();
            if (c.getResponseCode()==429)throw new Busy();
            if (c.getResponseCode()!=200) throw new java.io.IOException();
            InputStream in = c.getInputStream();
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] part = new byte[2048];
            int count = in.read(part);
            while (count!=-1) {
                if (buf.size()+count>18000) throw new Exception();
                buf.write(part,0,count);
                count=in.read(part);
            }
            in.close();
            return new String(buf.toByteArray(),UTF_8);
        } finally { c.disconnect(); }
    }
    private static String wrap(String key,String context,String body) throws Exception {
        return Link.crypt(System.currentTimeMillis()+"\n"+body,key,"farol/v4/"+context,true);
    }
    static String open(String key,String context,String envelope) throws Exception {
        String[] data = Link.crypt(envelope,key,"farol/v4/"+context,false).split("\n",2);
        if (data.length!=2 || !data[0].matches("[0-9]{13}") ||
            Math.abs(System.currentTimeMillis()-Long.parseLong(data[0]))>40000L) throw new Exception();
        return data[1];
    }
    static String ask(String key,String channel,String cmd) {
        try {
            String challenge = Link.fresh(16);
            String packet = wrap(key,channel,challenge+"\n"+cmd);
            if (!"ok".equals(post(address(key,channel),packet))) return "";
            String label = channel+"/"+challenge;
            String box = address(key,label);
            for (int i=0;i<7;i++) {
                Thread.sleep(2400L);
                String result = post(box,"");
                if (!result.isEmpty()) return open(key,label,result);
            }
        } catch (Exception ignored) {}
        return "";
    }
    /** Uma solicitação por convite. Falhas transitórias na coleta não reenviam o pedido. */
    static String askRules(String key,String cmd) {
        final String challenge=Link.fresh(16);
        final String label="rules/"+challenge;
        final long start=System.nanoTime();
        boolean reachable=false;
        try {
            String box=address(key,label);
            String packet=wrap(key,"rules",challenge+"\n"+cmd);
            if(!"ok".equals(post(address(key,"rules"),packet)))return "!service";
            while(System.nanoTime()-start<31000000000L){
                Thread.sleep(1600L);
                String result;
                try {result=post(box,"");}
                catch(Busy busy){return "!busy";}
                catch(java.io.IOException unavailable){reachable=false;continue;}
                reachable=true;
                if(result.isEmpty())continue;
                try {return open(key,label,result);}
                catch(Exception mismatch){return "!response";}
            }
            return reachable?"!timeout":"!network";
        } catch(Busy busy){return "!busy";}
        catch(InterruptedException stop){Thread.currentThread().interrupt();return "!timeout";}
        catch(Exception unavailable){return "!network";}
    }
    private String seen = "";
    String[] receive(String key,String channel) throws Exception {
        String packet = post(address(key,channel),"");
        if (packet.isEmpty()) return null;
        String[] data = open(key,channel,packet).split("\n",2);
        if (data.length!=2 || !data[0].matches("[A-Za-z0-9_-]{22}") || seen.contains(data[0])) return null;
        seen = data[0] + "," + seen.substring(0,Math.min(seen.length(),1472));
        return data;
    }
    static void reply(String key,String channel,String id,String result) throws Exception {
        String label = channel+"/"+id;
        if (!"ok".equals(post(address(key,label),wrap(key,label,result)))) throw new Exception();
    }
}
