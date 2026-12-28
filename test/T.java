package com.rog.lootalerts;
import java.util.*;import org.json.*;
public class T{static int bad=0;static void eq(Object a,Object b,String n){boolean ok=a.equals(b);if(!ok)bad++;System.out.println((ok?"ok   ":"FAIL ")+n+" "+a+(ok?"":" expected "+b));}
static String item(int rank,int v,String u,String code){return "{\"user\":\""+u+"\",\"value\":"+v+",\"rank\":"+rank+(code==null?"":",\"lootItem\":{\"code\":\""+code+"\"}")+"}";}
public static void main(String[] x)throws Exception{
 // minutes shown by the simulator at 23:55 for these leading scores
 int[][] s={{93,182},{278,16},{272,20},{186,82},{75,218},{134,134},{10,348},{140,128},{60,248},{288,8},{48,272},{8,352},{213,58},{49,270}};
 for(int[] k:s)eq(Core.ticksLeft(k[0])*2,k[1],"minutes at "+k[0]);
 // real battle captured 23:59 (hit details removed)
 String bt="{\"_id\":\"6b318f1856b90217667c81c5\",\"type\":\"resistance\",\"defender\":{\"country\":\"D\",\"wonRoundsCount\":0},\"attacker\":{\"country\":\"A\",\"wonRoundsCount\":0},\"isActive\":true,\"roundsToWin\":2,\"currentRound\":{\"_id\":\"6b318f1856b90217667c81cf\",\"isActive\":true,\"attacker\":{\"points\":2},\"defender\":{\"points\":47},\"live\":{\"ticksCount\":49,\"actualTickPoints\":1,\"nextTickAt\":\"2026-12-28T00:01:00.501Z\"}}}";
 final Set<String> given=new HashSet<>();final List<String> urls=new ArrayList<>();final int total=323;final String B=bt;
 Core c=new Core(new Core.Http(){public String get(String u){urls.add(u);try{
   if(u.contains("getAllCountries"))return "{\"result\":{\"data\":[{\"_id\":\"A\",\"name\":\"Aland\"},{\"_id\":\"D\",\"name\":\"Dland\"}]}}";
   if(u.contains("getBattles"))return "{\"result\":{\"data\":{\"items\":["+B+"]}}}";
   if(u.contains("battleLootSummary"))return "{\"result\":{\"data\":{\"totalDmg\":212}}}";
   if(u.contains("batch")||u.contains("gameStat"))throw new RuntimeException("forbidden request");
   JSONObject q=new JSONObject(java.net.URLDecoder.decode(u.substring(u.indexOf("input=")+6),"UTF-8"));
   int start=1;if(q.has("cursor")){if(!given.contains(q.getString("cursor")))throw new RuntimeException("made-up cursor");start=Integer.parseInt(q.getString("cursor").substring(3));}
   List<String> it=new ArrayList<>();for(int r=start;r<start+100&&r<=total;r++)it.add(item(r,(total-r)*10+82,r==310?"ME":"u"+r,r<=5?"boots4":r<=150?"rifle":r<=300?"gloves2":null));
   String next="";if(start+100<=total){given.add("srv"+(start+100));next=",\"nextCursor\":\"srv"+(start+100)+"\"";}
   return "{\"result\":{\"data\":{\"items\":["+String.join(",",it)+"],\"itemCount\":"+total+next+"}}}";}catch(Exception e){throw new RuntimeException(e);}}});
 List<Core.Battle> bs=c.battles(c.countries(),Core.parseTime("2026-12-27T23:59:55"));
 Core.Battle b=bs.get(0);eq(b.attacker+" "+b.defender,"Aland Dland","names");eq(b.battleMayEnd,false,"may end");
 eq((b.closesAt-Core.parseTime("2026-12-28T00:01:00"))/120000+1,(long)Core.ticksLeft(47),"close");
 List<Core.Entry> r=c.ranking("roundId",b.roundId,"ME",5);eq(r.size(),323,"ranking size");
 Set<String> us=new HashSet<>();for(Core.Entry e:r)us.add(e.user);eq(us.size(),323,"no duplicates");
 List<Core.Prize> p=Core.prizes(r,"ME",2,1500,false);
 eq(p.size(),1,"within 1500");eq(p.get(0).label()+p.get(0).extra,"Uncommon gloves101","cheapest counts own damage");
 p=Core.prizes(r,"ME",3,2000,false);eq(p.get(0).label()+p.get(0).extra,"Rare rifle1601","rare only");
 p=Core.prizes(r,"u200",2,99999,false);eq(p.get(0).rarity,3,"already holding uncommon");
 eq(Core.prizes(r,"nobody",2,50,false).size(),0,"too expensive");
 JSONObject u0=new JSONObject("{\"_id\":\"ME\",\"username\":\"ExamplePlayer\",\"leveling\":{\"level\":14},\"updatedAt\":\"2026-12-28T00:20:28.403Z\",\"skills\":{\"health\":{\"currentBarValue\":0.6,\"total\":120,\"hourlyBarRegen\":12},\"attack\":{\"total\":256},\"criticalChance\":{\"total\":24},\"criticalDamages\":{\"total\":133},\"armor\":{\"total\":25,\"totalAfterSoftCap\":38},\"precision\":{\"total\":64},\"dodge\":{\"total\":11,\"totalAfterSoftCap\":22}}}");
 long t0=Core.parseTime("2026-12-28T00:20:28");
 Core.Player me=Core.Player.load(Core.Player.parse(u0,t0+60000).save().toString());
 eq(Math.round(me.perHit()),262L,"damage a hit");eq(me.hitsText(47),"1 hit is enough","47");eq(me.hitsText(200),"about 1 hit","200");eq(me.hitsText(1731),"about 7 hits","1731");
 eq(Math.round(me.healthPerHit()*100),484L,"health a hit x100");eq(me.hitsAt(t0),0,"hits now");eq(me.hitsAt(t0+3600000),2,"hits in 1h");eq(me.hitsAt(t0+20*3600000L),24,"hits full");
 final Map<String,String> N=new HashMap<>();N.put("1","ExamplePlayer");N.put("2","ExamplePlayers");
 Core f=new Core(new Core.Http(){public String get(String u){try{JSONObject q=new JSONObject(java.net.URLDecoder.decode(u.substring(u.indexOf("input=")+6),"UTF-8"));
  if(u.contains("search")){StringBuilder o=new StringBuilder();for(String k:N.keySet())if(N.get(k).toLowerCase().startsWith(q.getString("searchText").toLowerCase()))o.append(o.length()>0?",":"").append('"'+k+'"');return "{\"result\":{\"data\":{\"userIds\":["+o+"]}}}";}
  return "{\"result\":{\"data\":{\"username\":\""+N.get(q.getString("userId"))+"\"}}}";}catch(Exception e){throw new RuntimeException(e);}}});
 eq(f.findPlayers("exampleplayer").size(),1,"exact name");eq(f.findPlayers("exampleplayir").size()>=1,true,"misspelt name suggests");eq(f.findPlayers("zzzzzzzz").size(),0,"unknown name");
 eq((b.battleClosesAt-b.closesAt)/60000,368L,"battle pool closes one full round later, as on the website");
 int before=urls.size();List<Core.Pool> ps=c.pools(bs,"ME",0,null);
 eq(ps.size(),2,"pools");eq(ps.get(0).ranking.size(),323,"pages followed in order");eq(urls.size()-before,8,"one request a page");eq(ps.get(0).failed,false,"read ok");
 eq(c.pools(bs,"ME",b.closesAt,null).size(),1,"only pools closing in time are read");
 eq(Core.held(ps.get(0).ranking,"u200"),"gloves2","held");eq(Core.held(ps.get(0).ranking,"ME")==null,true,"nothing held");
 List<Core.Prize> all=Core.prizes(ps.get(0).ranking,"ME",2,Long.MAX_VALUE,false);eq(all.size(),3,"one row per rarity");
 List<Core.Entry> few=new ArrayList<>();Core.Entry top=new Core.Entry();top.user="x";top.value=1000;top.code="gun";few.add(top);
 c.addOwnDamage(few,"B","ME");eq(Core.prizes(few,"ME",2,99999,true).get(0).extra,789L,"own damage below the prizes is counted");
 JSONObject items=new JSONObject("{\"iron\":{\"productionPoints\":1},\"limestone\":{\"productionPoints\":1},\"livestock\":{\"productionPoints\":20},\"steel\":{\"productionPoints\":10,\"productionNeeds\":{\"iron\":10}},\"concrete\":{\"productionPoints\":10,\"productionNeeds\":{\"limestone\":10}},\"steak\":{\"productionPoints\":20,\"productionNeeds\":{\"livestock\":1}},\"gun\":{}}");
 JSONObject price=new JSONObject("{\"iron\":0.106561,\"limestone\":0.099559,\"livestock\":1.704793,\"steel\":1.995292,\"concrete\":1.888924,\"steak\":3.7343,\"gun\":4}");
 Map<String,Core.Good> gs=new HashMap<>();List<Core.Good> gl=Core.goods(items,price);for(Core.Good g:gl)gs.put(g.code,g);
 eq(gl.get(0).code,"iron","best earner");eq(gl.size(),6,"goods");
 eq(String.format("%.3f",gs.get("steel").perWork()),"0.093","steel per work, as on the simulator");eq(String.format("%.3f",gs.get("concrete").perWork()),"0.089","concrete per work, as on the simulator");eq(String.format("%.3f",gs.get("steak").perWork()),"0.101","steak per work, as on the simulator");
 eq(String.format("%.3f",gs.get("steel").breakEven()),"2.131","steel cost");eq(String.format("%.3f",gs.get("steel").ratio()),"0.936","steel ratio");eq(String.format("%.3f",gs.get("steak").ratio()),"1.095","steak ratio");eq(gs.get("steel").recipe,"10 iron","recipe");eq(Core.goodName("cookedFish"),"Cooked fish","name");
 for(String u:urls)if(u.length()>4000){bad++;System.out.println("long url");}
 System.out.println(bad==0?"ALL PASS":"FAILED "+bad);}}
