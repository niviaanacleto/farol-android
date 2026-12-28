package br.familia.farol;

public final class SafetyTest {
    static int count;
    static void check(boolean ok,String label) {
        if (!ok) throw new AssertionError(label);
        count++;
    }
    static SafetyLogic drop() {
        SafetyLogic s=new SafetyLogic(0);
        for (int i=0;i<=180;i+=20) s.motion(i,4f);
        s.motion(200,720f);
        boolean pending=false;
        for (int t=220;t<=3300;t+=20) if(s.motion(t,96f)) pending=true;
        check(pending && s.deadline == 33220,"janela de 30 s depois do repouso");
        return s;
    }
    public static void main(String[] args) {
        SafetyLogic a=drop();
        check(a.tick(33219).isEmpty() && a.falls==0,"não antecipar");
        check(!a.tick(33220).isEmpty() && a.falls==1,"possível queda sem resposta");
        check(a.tick(33225).isEmpty() && a.falls==1,"sem repetir");
        check(!a.cancel(33226),"não desfazer alerta confirmado");
        SafetyLogic b=drop();
        check(b.cancel(5000) && b.tick(37000).isEmpty() && b.falls==0,"cancelado");
        SafetyLogic noise=new SafetyLogic(0);
        noise.motion(0,4); noise.motion(20,5); noise.motion(40,800);
        for(int i=60;i<8100;i+=20) check(!noise.motion(i,96),"impacto isolado");
        for(int i=8200;i<8500;i+=20) noise.motion(i,1);
        noise.motion(8500,700);
        for(int i=8520;i<15500;i+=20) check(!noise.motion(i,i%100==0?160:90),"sem repouso");
        SafetyLogic g = new SafetyLogic(100);
        check(!g.usable(90,100,10) && !g.usable(101,100,10),"antiga ou futura");
        check(!g.usable(110,25000,1) && !g.usable(109,109,51),"atraso e erro");
        check(!g.usable(100,110,0) && g.usable(100,110,50),"precisão");
        check(g.position(110,0,10,150).isEmpty(),"centro");
        check(!g.usable(110,130,1),"não repetir amostra");
        g.position(1000,190,20,150);
        g.position(5000,170,20,150);
        check(g.position(11000,190,20,150).isEmpty(),"margem interrompe sequência");
        check(g.position(20999,190,20,150).isEmpty(),"mínimo de dez segundos");
        check(!g.position(21000,190,20,150).isEmpty() && g.exits==1,"saída");
        check(g.position(32000,210,20,150).isEmpty(),"não repete na rua");
        check(g.position(35000,145,20,150).isEmpty() && g.outside,"zona incerta");
        check(!g.position(36000,110,20,150).isEmpty() && !g.outside,"retorno");
        g.position(40000,212,20,150);
        check(g.position(93000,210,20,150).isEmpty(),"amostras esparsas");
        check(g.tick(212999).isEmpty() && !g.tick(213000).isEmpty() && g.lost,"perda GPS");
        check(g.tick(310000).isEmpty() && g.gaps==1,"não repetir perda GPS");
        check(!g.position(315000,212,20,150).isEmpty() && !g.lost && !g.outside,"volta GPS");
        check(g.position(325000,220,20,150).length()>0 && g.exits==2,"segunda saída");
        SafetyLogic r=new SafetyLogic(500);
        check(r.checkLink(45499).isEmpty() && !r.checkLink(45500).isEmpty(),"falha inicial");
        check(!r.heard(46000).isEmpty() && r.checkLink(90999).isEmpty(),"reconexão");
        check(!r.checkLink(91000).isEmpty() && !r.lost,"sem rede não é sem GPS");
        check(!r.tick(120500).isEmpty() && r.gaps==1,"sem fix inicial");
        check(r.left(3600499)==1 && r.left(3600500)==0,"fim da sessão");
        r.position(125000,0,5,0);
        r.position(141000,10000,5,0);
        check(r.exits==0,"área desligada");
        String point="-12.345,45.678,22";
        String[] previous=SafetyLogic.unpack(r.packet(141001,point,20,true,0));
        check(previous!=null && previous[9].equals(point),"dados recentes");
        r.calls++;
        String[] next=SafetyLogic.unpack(r.packet(261000,point,-1,false,0));
        check(next!=null && next[9].isEmpty() && SafetyLogic.changed(previous,next,1),"retirar ponto vencido e sinalizar SOS");
        check(!SafetyLogic.changed(next,next,1) && !SafetyLogic.changed(null,previous,1),"sem alerta duplicado");
        check(SafetyLogic.unpack("")==null && SafetyLogic.unpack("S3|abc")==null,"malformado");
        check(SafetyLogic.unpack(r.packet(150000,"</script>",22,true,500))==null,"coordenadas inválidas");
        System.out.println("SOS: "+count+" verificações aprovadas.");
    }
}
