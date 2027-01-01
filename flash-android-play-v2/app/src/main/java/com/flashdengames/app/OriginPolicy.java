package com.flashdengames.app;
import java.net.URI;
import java.util.Set;
import java.util.Arrays;
import java.util.HashSet;
/** The owned Vercel origin is used for bundled UI and its existing game API compatibility.
 * All top-level remote navigation is blocked, including access to the full production website. */
final class OriginPolicy {
 static final String HOST="mrjerygomoku.vercel.app";
 static final String ENTRY="https://"+HOST+"/index.html";
 static final Set<String> FILES=new HashSet<>(Arrays.asList("index.html","games.css","games.js","flash-universe.css","flash-localization-v2.js","premium-status.js","assets/gomoku-arena-hero.svg","flash-hero.webp","flash-online.webp","flash-friend.webp","flash-challenge.webp","flash-championship.webp","flash-spectator.webp","flash-robot.webp","flash-ranking.webp","flash-games.webp"));
 static URI parse(String url){try{URI u=URI.create(url);return "https".equals(u.getScheme())&&u.getHost()!=null&&u.getRawUserInfo()==null&&(u.getPort()==-1||u.getPort()==443)?u:null;}catch(Exception e){return null;}}
 static boolean origin(String url){URI u=parse(url);return u!=null&&HOST.equals(u.getHost())&&(u.getRawPath().isEmpty()||"/".equals(u.getRawPath()))&&u.getRawQuery()==null&&u.getRawFragment()==null;}
 static boolean entry(String url){return ENTRY.equals(url);}
 static String asset(String url,String method){URI u=parse(url);if(u==null||!HOST.equals(u.getHost())||!"GET".equals(method))return null;String p=u.getRawPath();if(p==null||!p.startsWith("/"))return null;String name=p.substring(1);return FILES.contains(name)?name:null;}
 static boolean remote(String url,String method){URI u=parse(url);if(u==null)return false;if("mr-jery-control-center.onrender.com".equals(u.getHost()))return "/premium/my-status".equals(u.getRawPath())&&u.getRawQuery()==null&&u.getRawFragment()==null&&("GET".equals(method)||"OPTIONS".equals(method));if(HOST.equals(u.getHost()))return "/api/flash-ai-eligibility".equals(u.getRawPath())&&"POST".equals(method);return "images.unsplash.com".equals(u.getHost())&&"GET".equals(method);}
 static String mime(String file){return file.endsWith(".html")?"text/html":file.endsWith(".css")?"text/css":file.endsWith(".js")?"application/javascript":file.endsWith(".svg")?"image/svg+xml":"image/webp";}
}
