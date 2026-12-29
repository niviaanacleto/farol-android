package br.familia.farol;

public final class UpdatesTest {
    private static int checks;
    static void expect(boolean ok) {
        checks++;
        if (!ok) throw new AssertionError("Updates check "+checks);
    }
    public static void main(String[] args) {
        String now="0.4.0-alpha.3", next="0.4.0-alpha.10", file="Farol-"+next+".apk";
        String url="https://github.com/niviaanacleto/farol-android/releases/download/v"+next+"/"+file;
        expect(Updates.valid(now));
        for (String bad:new String[]{null,"","v0.4.0","0.4","-1.4.0","0.4.0-rc","0.4.0.1",
            "0.4.0-alpha.010","0.4.0-alpha.3/../","0.4.0\n","1234567890.0.0","0.4.0-evil.1"}) {
            expect(!Updates.valid(bad));
            expect(!Updates.newer(bad,now));
        }
        String[] versions={"0.3.9","0.4.0-alpha.1",now,next,"0.4.0-beta.1","0.4.0-rc.1","0.4.0","0.4.1","0.10.0","1.0.0"};
        for (int i=0;i<versions.length;i++) for (int k=0;k<versions.length;k++)
            expect(Updates.newer(versions[i],versions[k])==(i>k));
        expect(Updates.allowed("v"+next,"Farol",false,true,now));
        expect(!Updates.allowed("v"+next,"Farol",true,true,now));
        expect(!Updates.allowed("v"+next,"Farol",false,true,"0.3.0"));
        expect(!Updates.allowed("v"+next,"Farol",false,false,"0.3.0"));
        expect(!Updates.allowed("v0.4.0","Farol",false,true,"0.3.0"));
        expect(Updates.allowed("v0.4.0","Farol",false,false,"0.3.0"));
        expect(!Updates.allowed("v0.4.0-alpha.1","Farol",false,true,now));
        for(String name:new String[]{"NÃO INSTALAR","Retirada","revogada","DO NOT INSTALL","Nao instalar"})
            expect(!Updates.allowed("v"+next,name,false,true,now));
        expect(Updates.official(next,file,"uploaded",url));
        expect(!Updates.official(next,file,"uploaded",url+"?alt=1"));
        expect(!Updates.official(next,file,"uploaded",url.replace("github.com","github.com.invalid")));
        expect(!Updates.official(next,file,"uploaded",url.replace("https:","http:")));
        expect(!Updates.official(next,file,"new",url));
        expect(!Updates.official(now,file,"uploaded",url));
        expect(!Updates.official(next,file+".zip","uploaded",url+".zip"));
        expect(Updates.due(100,0,true,false,false));
        expect(!Updates.due(100,0,false,false,false));
        expect(!Updates.due(86400099,100,true,false,false));
        expect(Updates.due(86400100,100,true,false,false));
        expect(!Updates.due(3600099,100,true,false,true));
        expect(Updates.due(3600100,100,true,false,true));
        expect(Updates.due(10100,100,false,true,false));
        expect(!Updates.due(10099,100,true,true,false));
        expect(Updates.due(99,100,true,false,false));
        System.out.println("Updates PASS ("+checks+")");
    }
}
