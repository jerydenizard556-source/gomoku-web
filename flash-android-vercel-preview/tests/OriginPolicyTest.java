package com.flashdengames.preview;
public final class OriginPolicyTest {
    public static void main(String[] a) {
        String[] accepted = {"https://mrjerygomoku.vercel.app/", "https://mrjerygomoku.vercel.app/path?x=1",
                "https://mrjerygomoku.com/", "https://MRJERYGOMOKU.COM:443/"};
        String[] rejected = {null, "", "https://mrjerygomoku.vercel.app.evil.test/",
                "https://evil.test/?x=mrjerygomoku.vercel.app", "https://mrjerygomoku.com@evil.test/",
                "https://user@mrjerygomoku.com/", "http://mrjerygomoku.com/", "https://mrjerygomoku.com:8080/",
                "file:///data/local/tmp/index.html", "javascript:alert(1)", "intent://mrjerygomoku.com/",
                "content://mrjerygomoku.com", "https:///mrjerygomoku.com", "https://mrjerygomoku.com./"};
        for(String url:accepted) if(!OriginPolicy.trusted(url)) throw new AssertionError(url);
        for(String url:rejected) if(OriginPolicy.trusted(url)) throw new AssertionError(url);
        if(!OriginPolicy.secureExternal("https://api.tranzak.co/")) throw new AssertionError();
        if(OriginPolicy.secureExternal("https://user@api.tranzak.co/")) throw new AssertionError();
        System.out.println("20 origin-policy assertions passed");
    }
}
