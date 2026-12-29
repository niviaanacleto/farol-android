package br.familia.farol;

import java.io.*;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

/** Dispositivo supervisionado fictício para o emulador do CI.
 * stdin e stdout privados, ligados ao processo de teste. Nunca enviar ao console. */
public final class PairPeer {
    private static long now(){return TimeUnit.NANOSECONDS.toMillis(System.nanoTime());}
    private static void require(boolean ok){if(!ok)throw new AssertionError("Falha no vínculo de teste");}
    public static void main(String[] args)throws Exception{
        if(args.length!=1 || !"--pipe".equals(args[0]) || System.console()!=null)throw new IllegalStateException();
        Vault v=new Vault(new Vault.Disk(null,null){public void store(Properties data){}});
        require(v.edit().putBoolean("consent",true).commit());
        require(v.devices.create(v,true,true,now()));
        String invite=v.devices.channel(v,3,now());
        System.out.println(invite);
        Relay relay=new Relay();
        String[] q=receive(relay,invite);
        String reply=v.devices.request(invite,q[1],now());
        require(!reply.isEmpty() && !Devices.valid(v.devices.channel(v,3,now())));
        Relay.reply(invite,"rules",q[0],reply);
        String pin=new BufferedReader(new InputStreamReader(System.in)).readLine();
        require(v.devices.approve(v,pin,now()));
        System.out.println("approved");
        String key=Devices.key(v,0);
        q=receive(relay,key);
        require("snapshot".equals(q[1]));
        reply=Link.respond(v,key,q[1],true);
        require(reply.startsWith("view\n"));
        Relay.reply(key,"rules",q[0],reply);
        require(Link.respond(v,key,"change\ninitial\n"+Link.rules(v),true).isEmpty());
        require(v.devices.revoke(v,"all"));
        require(Link.respond(v,key,"snapshot",true).isEmpty());
    }
    static String[] receive(Relay relay,String key)throws Exception{
        for(int i=0;i<77;i++){
            Thread.sleep(1250L);
            String[] value=relay.receive(key,"rules");
            if(value!=null)return value;
        }
        throw new IOException("O par de teste não recebeu o pedido.");
    }
}
