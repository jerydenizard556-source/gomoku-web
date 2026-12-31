package com.flashdengames.preview;

import java.net.URI;

/** No credentials, non-HTTPS schemes, nonstandard ports, or wildcard hosts. */
final class OriginPolicy {
    static final String ENTRY = "https://mrjerygomoku.vercel.app/";
    static boolean trusted(String url) {
        if (!secureExternal(url)) return false;
        URI u = URI.create(url);
        return (ENTRY_HOST.equalsIgnoreCase(u.getHost())
                || "mrjerygomoku.com".equalsIgnoreCase(u.getHost()))
                && (u.getPort() == -1 || u.getPort() == 443);
    }
    private static final String ENTRY_HOST = "mrjerygomoku.vercel.app";
    static boolean secureExternal(String url) {
        if (url == null) return false;
        try {
            URI u = URI.create(url);
            return "https".equalsIgnoreCase(u.getScheme()) && u.getHost()!=null
                    && u.getRawUserInfo()==null;
        } catch (IllegalArgumentException e) { return false; }
    }
}
