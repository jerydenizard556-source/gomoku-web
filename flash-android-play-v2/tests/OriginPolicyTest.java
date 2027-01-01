package com.flashdengames.app;
public final class OriginPolicyTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  String h="https://mrjerygomoku.vercel.app";
  check(OriginPolicy.entry(h+"/index.html"));
  check(!OriginPolicy.entry(h+"/"));
  check(OriginPolicy.origin(h));check(OriginPolicy.origin(h+"/"));
  check(!OriginPolicy.origin(h+"/wallet"));
  check(OriginPolicy.asset(h+"/games.js?v=1","GET").equals("games.js"));
  check(OriginPolicy.asset(h+"/flash-hero.webp","GET").equals("flash-hero.webp"));
  check(OriginPolicy.asset(h+"/%2e%2e/index.html","GET")==null);
  check(OriginPolicy.asset(h+"/index.html","POST")==null);
  check(OriginPolicy.asset("https://mrjerygomoku.vercel.app.evil.test/index.html","GET")==null);
  check(OriginPolicy.asset(h+"/wallet","GET")==null);
  check(!OriginPolicy.remote("https://mr-jery-wallet.onrender.com/deposits","POST"));
  check(!OriginPolicy.remote("https://api.tranzak.co/checkout","POST"));
  check(!OriginPolicy.remote(h+"/","GET"));
  check(OriginPolicy.remote(h+"/api/flash-ai-eligibility","POST"));
  check(!OriginPolicy.remote(h+"/api/flash-ai-eligibility","GET"));
  check(OriginPolicy.remote("https://images.unsplash.com/photo-x","GET"));
  check(!OriginPolicy.remote("http://images.unsplash.com/photo-x","GET"));
  check(!OriginPolicy.remote("https://images.unsplash.com:123/photo-x","GET"));
  check(!OriginPolicy.remote("https://images.unsplash.com@evil.test/photo-x","GET"));
  String c="https://mr-jery-control-center.onrender.com";
  check(OriginPolicy.remote(c+"/premium/my-status","GET"));
  check(OriginPolicy.remote(c+"/premium/my-status","OPTIONS"));
  check(!OriginPolicy.remote(c+"/premium/my-status","POST"));
  check(!OriginPolicy.remote(c+"/premium/request","POST"));
  check(!OriginPolicy.remote(c+"/internal/premium/activate","POST"));
  check(!OriginPolicy.remote(c+"/premium/my-status?user_id=123","GET"));
  check(!OriginPolicy.remote(c+"/admin/premium/manual","POST"));
  check(OriginPolicy.asset(h+"/premium-status.js","GET").equals("premium-status.js"));
  System.out.println("28 Android origin/route isolation checks passed");
 }
}
