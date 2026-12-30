package br.familia.farol;

import android.content.SharedPreferences;
import java.lang.reflect.Proxy;
import java.util.*;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

/** Somente dados sintéticos. Não imprime credenciais, PIN, lugares ou chaves. */
public final class SecurityTest {
    static int checks;
    static void check(boolean ok) {
        checks++;
        if(!ok)throw new AssertionError("Falha no controle "+checks);
    }
    static SharedPreferences preferences(Map<String,Object> map) {
        return (SharedPreferences)Proxy.newProxyInstance(SecurityTest.class.getClassLoader(),
            new Class[]{SharedPreferences.class},(proxy,method,args)->{
                switch(method.getName()){
                    case "getAll": return map;
                    case "contains": return map.containsKey(args[0]);
                    case "getBoolean": case "getString": return map.getOrDefault(args[0],args[1]);
                    default: throw new UnsupportedOperationException();
                }
            });
    }
    static Devices.Applicant join(Vault v,boolean view,String name,long now) throws Exception {
        Devices d=v.devices;
        check(d.create(v,true,view,now));
        String secret=d.channel(v,3,now);
        check(Devices.valid(secret));
        Devices.Applicant a=new Devices.Applicant("internet",name,now);
        String ask=a.begin();
        String reply=d.request(secret,ask,now+1);
        check(a.finish(reply,now+2));
        check(!a.finish(reply,now+2));
        check(d.channel(v,3,now+2).isEmpty());
        check(d.request(secret,ask,now+3).isEmpty());
        check(Link.respond(v,a.credential,"snapshot",true).isEmpty());
        check(a.role.equals(view?"view":"edit"));
        check(!d.status(v,now+3).contains(a.credential));
        return a;
    }
    static void childSummary() {
        Vault child=new Vault(new Vault.Disk(null,null){public void store(Properties data){}});
        check(Panel.summary(child,true,0).isEmpty());
        check(child.edit().putString("hash","dummy").commit());
        check(Panel.summary(child,true,0).isEmpty());
        check(child.edit().putBoolean("supervised",true).putString("w","segredo")
            .putString("p0","lugar privado").putString("key","credencial")
            .putString("ip","192.168.1.2").putString("hours","21:00-06:00").commit());
        check("off".equals(Panel.summary(child,true,0)));
        check(child.edit().putBoolean("consent",true).commit());
        check("off".equals(Panel.summary(child,false,0)));
        for(int t:new int[]{0,359,360,1230,1260,1439}){
            String state=(t<360||t>=1260)?"pause":"on";
            check((state+"|12|21:00-06:00|4|9").equals(Panel.summary(child,true,t)));
        }
        check(child.edit().putString("m","0000000000000").commit());
        check("none".equals(Panel.summary(child,true,0)));
        check(child.edit().putString("m","0110000000000").commit());
        check("on|0|-|2|0".equals(Panel.summary(child,true,0)));
        check(child.edit().putString("m","0000200000000").putInt("age",16).commit());
        check("pause|16|21:00-06:00|0|1".equals(Panel.summary(child,true,0)));
        check(child.edit().putString("hours","erro").commit());
        check("review".equals(Panel.summary(child,true,0)));
        check(child.edit().putBoolean("consent",false).commit());
        check("off".equals(Panel.summary(child,true,0)));
    }

    public static void main(String[] args) throws Exception {
        childSummary();
        String code=Link.fresh(16);
        check(Devices.qr("F4R:"+code).equals("internet\n"+code));
        check(Devices.qr("F5W:"+code).equals("wifi\n"+code));
        for(String bad:new String[]{null,"F4S:"+code,code,"F4R:"+code+" ","https://example.org/","F4R:"+code.substring(0,21)+"X"})
            check("invalid".equals(Devices.qr(bad)));
        Map<String,Object> old=new HashMap<>();
        old.put("s","salt");old.put("hash","synthetic");old.put("fails",2);
        old.put("consent",true);old.put("age",11);old.put("w","Título de teste");
        old.put("key","obsolete");old.put("ip","old");old.put("code","discard");
        Properties migrated=Vault.legacy(preferences(old),preferences(Collections.singletonMap("p0","test")));
        check(migrated.size()==9 && migrated.getProperty("migrated").equals("true"));
        check(migrated.getProperty("age").equals("11")&&migrated.getProperty("fails").equals("2"));
        check(migrated.getProperty("p0").equals("test")&&migrated.getProperty("hash").equals("synthetic"));
        check(!migrated.containsKey("ip")&&!migrated.containsKey("key")&&!migrated.containsKey("code"));
        check(migrated.getProperty("supervised").equals("true"));
        KeyGenerator generator=KeyGenerator.getInstance("AES");
        generator.init(256);
        SecretKey key=generator.generateKey();
        byte[] saved=Vault.pack(key,migrated);
        check(migrated.equals(Vault.unpack(key,saved)));
        check(!Arrays.equals(saved,Vault.pack(key,migrated)));
        boolean rejected=false;
        saved[saved.length-1]^=1;
        try {Vault.unpack(key,saved);} catch(java.security.GeneralSecurityException expected){rejected=true;}
        check(rejected);
        Vault fail=new Vault(new Vault.Disk(null,null){public void store(Properties data) throws Exception {throw new java.io.IOException();}});
        check(!fail.edit().putBoolean("consent",true).commit()&&!fail.ready());
        Vault v=new Vault(new Vault.Disk(null,key){public void store(Properties data) throws Exception {check(Vault.unpack(this.key,Vault.pack(this.key,data)).equals(data));}});
        Devices d=v.devices;
        check(!d.create(v,true,true,1));
        check(v.edit().putBoolean("consent",true).commit());
        check(d.create(v,true,false,1)&&!d.create(v,true,true,3));
        check(d.channel(v,3,120000).length()==22&&d.channel(v,3,120001).isEmpty());
        Devices.Applicant timeout=join(v,true,"Timeout",130000);
        check(!d.approve(v,timeout.code,250001));
        Devices.Applicant declined=join(v,false,"Cancel",260000);
        for(int i=0;i<3;i++)check(!d.approve(v,"000000",260010+i));
        check(!d.approve(v,declined.code,260020)&&Devices.count(v)==0);
        Devices.Applicant reader=join(v,true,"Consulta",280000);
        check(d.approve(v,reader.code,280010));
        check(!d.approve(v,reader.code,280020));
        check(!d.create(v,false,true,280030));
        Devices.Applicant writer=join(v,false,"Edicao",290000);
        check(d.approve(v,writer.code,290020));
        check(Devices.count(v)==2);
        check(Link.respond(v,reader.credential,"snapshot",true).startsWith("view\ninitial\n"));
        check(Link.respond(v,writer.credential,"snapshot",false).isEmpty());
        String change="change\ninitial\n"+Link.rules(v)+"Teste";
        check(Link.respond(v,reader.credential,change,true).isEmpty());
        check(v.getString("w","").isEmpty());
        check(Link.respond(v,writer.credential,change,true).startsWith("ok\n"));
        check(Link.respond(v,writer.credential,change,true).equals("stale"));
        check(v.getString("w","").equals("Teste"));
        check(v.getString("origin","").equals(v.getString("uid1","none"))&&v.getLong("changed",0)>0);
        Devices.Applicant third=join(v,true,"Outro",310000);
        check(d.approve(v,third.code,310010)&&!d.create(v,true,false,310020));
        check(d.revoke(v,v.getString("uid0",""))&&Devices.count(v)==2);
        check(Link.respond(v,reader.credential,"snapshot",true).isEmpty());
        check(Link.respond(v,writer.credential,"snapshot",true).startsWith("edit\n"));
        check(d.revoke(v,"all")&&Devices.count(v)==0);
        check(Link.respond(v,writer.credential,"snapshot",true).isEmpty());
        check("removed".equals(v.getString("origin","")));
        check(d.create(v,false,true,400000));
        Devices.Applicant late=new Devices.Applicant("192.168.1.20","Late",518000);
        String message=d.request(d.channel(v,3,519000),late.begin(),519000);
        check(late.finish(message,522000));
        check(d.approve(v,late.code,575000));
        check(Link.respond(v,late.credential,"snapshot",false).startsWith("view"));
        check(Link.respond(v,late.credential,"snapshot",true).isEmpty());
        System.out.println(checks+" verificações de armazenamento, migração, vínculo e acesso passaram.");
    }
}
