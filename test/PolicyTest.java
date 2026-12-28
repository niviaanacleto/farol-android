package br.familia.farol;

public final class PolicyTest {
    static int total;
    static void check(boolean ok, String clue) {
        if (!ok) throw new AssertionError(clue);
        total++;
    }
    public static void main(String[] args) {
        Policy policy = new Policy(Policy.DEFAULTS, "Floresta mágica\nÓrbita\n\n");
        for (String s : new String[] {"12+","13+","14 +","16+","18+","Classificação: 12",
                "12 anos","não recomendado para menores de 12 anos","Faixa etária: 14",
                "a partir de 12 anos","idade mínima 16","A12","PG-13","＋１８","13 anos ou mais",
                "Floresta Mágica - episódio 1","ÓRBITA!","Classificação indicativa: 18 anos"})
            check(policy.restricted(s), s);
        for (String s : new String[] {"Livre","L","10 anos","10+","Classificação: 10","0+","9+",
                "12", "episódio 12","1:12","12:30","12 visualizações","há 12 anos","2012",
                "temporada 14", "orbital", "112+","", null})
            check(!policy.restricted(s), s);
        for (String p : new String[]{"com.whatsapp","com.whatsapp.w4b","com.discord","org.telegram.messenger",
                "org.telegram.messenger.web","org.thunderdog.challegram","com.google.android.apps.messaging",
                "com.samsung.android.messaging","com.android.messaging","com.android.mms"})
            check(policy.mode(p)==1,p);
        for (String p : new String[]{"com.roblox.client","com.google.android.youtube","com.play_animes_tv.appclient","com.netflix.mediaclient","com.amazon.avod.thirdpartyclient","com.disney.disneyplus","com.wbd.stream","com.crunchyroll.crunchyroid","com.globo.globotv"})
            check(policy.mode(p)==2,p);
        for (String p : new String[]{"com.android.dialer","com.android.settings","com.google.android.apps.youtube.kids",
                "com.google.android.dialer","br.familia.farol","com.whatsapp.other", null})
            check(policy.mode(p)==0,p);
        check(!Policy.valid("2222222"),"mensagens sem análise");
        check(new Policy("0000111111111","").mode("com.roblox.client")==1,"bloqueio total");
        check(new Policy("0000000000000","").mode("com.discord")==0,"desbloqueio");
        check(Policy.validTime("21:00-07:00"),"madrugada");
        check(!Policy.validTime("21:00-21:00"),"vazio");
        check(!Policy.validTime("24:00-07:00"),"inválido");
        check(Policy.paused("21:00-07:00",1260),"início");
        check(Policy.paused("21:00-07:00",0),"meia-noite");
        check(!Policy.paused("21:00-07:00",420),"fim");
        check(!Policy.paused("21:00-07:00",800),"tarde");
        check(Policy.paused("09:00-18:00",600),"dia");
        String list="*|Astral\n7|Marinha";
        check(new Policy(Policy.DEFAULTS,Policy.forApp(list,7)).restricted("Marinha"),"Netflix");
        check(!new Policy(Policy.DEFAULTS,Policy.forApp(list,8)).restricted("Marinha"),"Prime Video");
        check(new Policy(Policy.DEFAULTS,Policy.forApp(list,8)).restricted("Astral"),"todas");
        check(policy.restricted("12","app:id/maturity_badge"),"indicador isolado");
        check(!policy.restricted("12","app:id/episode"),"episódio");
        check(!policy.restricted("10","app:id/age_rating"),"indicador livre");
        check(policy.restricted("16","app:id/content_rating"),"restrito");
        check(Policy.privateArea("app:id/chat_messages"),"chat");
        check(Policy.privateArea("app:id/comment_box"),"comentários");
        check(!Policy.privateArea("app:id/movie_title"),"título");
        for(int limit=1;limit<=18;limit++){
            Policy p = new Policy(Policy.DEFAULTS,"Série de teste",limit);
            for(int rating=1;rating<=18;rating++) {
                boolean expected=rating>=limit;
                check(p.restricted(rating+"+")==expected,"limite "+limit+" para "+rating);
                check(p.restricted("Classificação indicativa: "+rating+" anos")==expected,"faixa "+rating);
                check(p.restricted(""+rating,"app:id/maturity")==expected,"selo "+rating);
            }
            check(p.restricted("Série de teste"),"lista independente da idade");
            check(!p.restricted("episódio 12"),"sem selo");
            check(p.restricted("Livre, 6+ e 18+"),"múltiplos indicadores");
        }
        System.out.println(total + " verificações concluídas.");
    }
}
