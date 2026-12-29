package br.familia.farol;

import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Callable;

/** Somente mensagens de teste. Não lê arquivos, configurações ou dados do aparelho. */
public final class RelayTest {
    private static void check(boolean ok,String test) {
        if (!ok) throw new AssertionError(test);
    }
    private static void exchange(final String name,final String command,String reply) throws Exception {
        final String key=Link.fresh(16);
        final Relay phone=new Relay();
        FutureTask<String> job=new FutureTask<>(new Callable<String>() {
            public String call() { return Relay.ask(key,name,command); }
        });
        Thread viewer=new Thread(job);
        viewer.start();
        String[] packet=null;
        for(int tries=0;tries<6 && packet==null;tries++){
            Thread.sleep(1200);
            packet=phone.receive(key,name);
        }
        check(packet!=null && command.equals(packet[1]),"entrega "+name);
        check(phone.receive(key,name)==null,"consumo único");
        Relay.reply(key,name,packet[0],reply);
        check(reply.equals(job.get(24,TimeUnit.SECONDS)),"retorno "+name);
    }
    public static void main(String[] args) throws Exception {
        if (args.length==1 && "--test-emulator".equals(args[0])) {
            String session = new java.io.BufferedReader(new java.io.InputStreamReader(System.in)).readLine();
            check(session!=null && session.matches("[a-zA-Z0-9_-]{22}"),"Código de teste ausente");
            String[] state = SafetyLogic.unpack(Relay.ask(session,"sos","watch3|0|0"));
            check(state!=null && state.length==18,"Resposta do emulador ausente");
            System.out.println("Resposta SOS autenticada no emulador.");
            return;
        }
        String key=Link.fresh(16);
        String body=System.currentTimeMillis()+"\nTESTE";
        String cipher=Link.crypt(body,key,"farol/v4/rules",true);
        check("TESTE".equals(Relay.open(key,"rules",cipher)),"leitura local");
        check(!Relay.address(key,"rules").equals(Relay.address(key,"sos")),"separação");
        try { Relay.open(key,"sos",cipher);throw new AssertionError("domínio"); } catch(Exception expected){}
        try { Relay.open(Link.fresh(16),"rules",cipher);throw new AssertionError("vínculo"); } catch(Exception expected){}
        try {
            Relay.open(key,"rules",Link.crypt((System.currentTimeMillis()-60000)+"\nTESTE",key,"farol/v4/rules",true));
            throw new AssertionError("prazo");
        } catch(Exception expected){}
        Zone zone=new Zone();
        check(zone.observe(100,10,5,150)==0,"primeira posição");
        check(zone.observe(10100,10,5,150)==0,"inicial");
        check(zone.observe(18000,167,20,150)==0,"incerteza");
        check(zone.observe(20000,250,5,150)==0,"candidato");
        check(zone.observe(31000,230,5,150)==-1,"saída");
        check(zone.observe(37000,10,5,150)==0 && zone.observe(48000,10,5,150)==1,"retorno");
        SafetyLogic logic=new SafetyLogic(100,0);
        check(logic.left(99999999)>0,"manual");
        check(logic.lowBattery(20) && !logic.lowBattery(19) && !logic.lowBattery(24) &&
            !logic.lowBattery(25) && logic.lowBattery(17),"bateria");
        for(int m:new int[]{1,60,240,480,720,1440}){
            logic=new SafetyLogic(100,m);
            check(logic.left(100)==m*60000 && logic.left(100+m*60000)==0,"duração");
        }
        System.out.println("Verificações locais concluídas.");
        if (args.length==1 && "--cloudflare".equals(args[0])) {
            exchange("rules","snapshot","test-revision\nTESTE");
            exchange("sos","watch3|0|0","S3|0|0|0|0|0|0|wait|-1||75|60000|no|off|0|0|0|0");
            System.out.println("Dois canais testados por HTTPS sem localização ou dados reais.");
        }
    }
}
