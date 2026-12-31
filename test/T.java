package com.rog.lootalerts;
import java.util.*;import org.json.*;
public class T{static int bad=0;static Core[] CC={null};static void eq(Object a,Object b,String n){boolean ok=a.equals(b);if(!ok)bad++;System.out.println((ok?"ok   ":"FAIL ")+n+" "+a+(ok?"":" expected "+b));}
static String item(int rank,int v,String u,String code){return "{\"user\":\""+u+"\",\"value\":"+v+",\"rank\":"+rank+(code==null?"":",\"lootItem\":{\"code\":\""+code+"\"}")+"}";}
static void tongue()throws Exception{String[] w={"Iron","Ferro","RARE BOOTS","BOTAS RARAS","Uncommon gloves","Luvas incomuns","Epic helmet","Capacete \u00e9pico","unknown text","unknown text","No recent sale has exactly these stats. The closest: 13.218 (81 attack, 12% crit); 3.538 (8% dodge). Market is the middle one.","Nenhuma venda recente tem exatamente estes atributos. As mais pr\u00f3ximas: 13.218 (81 de ataque, 12% de cr\u00edtico); 3.538 (8% de esquiva). Mercado \u00e9 o valor do meio.",
  "For you about 1,440 damage. One hit does about 288 on average: 135 on a miss, 269 normally, 651 with a crit.","Para ti, cerca de 1,440 de dano. Um hit d\u00e1 em m\u00e9dia cerca de 288: 135 se falhar, 269 normal, 651 com cr\u00edtico.",
  "To pass 1st now: 55,583 damage (about 194 hits). You have the health and food for it now.","Para passares o 1.\u00ba agora: 55,583 de dano (cerca de 194 hits). Tens vida e comida para isso agora.",
  "12 hits, 500 damage, rare rifle, uncommon boots, 2 cases, still open","12 hits, 500 de dano, espingarda rara, botas incomuns, 2 caixas, ainda aberta","Aland vs Dland, whole battle","Aland vs Dland, batalha inteira",
  "Iron, engine 4. Storage 9 of 200, full Saturday at 12:00 or sooner","Ferro, motor 4. Armaz\u00e9m 9 de 200, cheio Saturday \u00e0s 12:00 ou antes","Health is full. After that you lose 0.4 an hour.\nHunger fills at 17:00.","Vida cheia. Depois disso perdes 0.4 por hora.\nFome enche \u00e0s 17:00."};
 eq(Lang.tr("Iron"),"Iron","English stays English");Lang.pt=true;for(int i=0;i<w.length;i+=2)eq(Lang.tr(w[i]),w[i+1],"in Portuguese");
 int lost=0;for(int i=0;i<Pt.TEXTS.length;i+=2){String t=Pt.TEXTS[i].replace("#","5").replace("*","Xyz");if(Lang.tr(t).equals(t)&&!Pt.TEXTS[i].equals(Pt.TEXTS[i+1])){lost++;System.out.println("LOST "+t);}}eq(lost,0,"every text in the dictionary is found");Lang.pt=false;eq(Lang.tr("Iron"),"Iron","and back to English");}
static void copies()throws Exception{long N=1000000L*3600000,H=3600000;JSONArray a=new JSONArray(),b=new JSONArray();for(int i=1;i<=5;i++){a.put(new JSONArray().put(N-i*2*H).put(100-i).put(1));b.put(new JSONArray().put(N-i*2*H-H).put(50-i).put(2));}
  JSONArray m=Core.mergeReadings(a,b,N);boolean order=true;for(int i=1;i<m.length();i++)order&=m.getJSONArray(i).getLong(0)>m.getJSONArray(i-1).getLong(0);
  eq(m.length()+" "+order+" "+(long)m.getJSONArray(9).getDouble(1),"10 true 99","two histories become one, in order");eq(Core.mergeReadings(m,m,N).toString(),m.toString(),"the same copy twice adds nothing");
  eq(Core.mergeReadings(a,new JSONArray("[5,\"x\",[-1,2],["+(N+H)+",3],[],{\"a\":1}]"),N).length(),5,"damaged and future readings are left out");eq(Core.mergeReadings(new JSONArray(),null,N).length(),0,"nothing and nothing");
  String A="aaaaaaaaaaaaaaaaaaaaaaaa",B="bbbbbbbbbbbbbbbbbbbbbbbb";JSONObject here=new JSONObject().put(A,new JSONObject().put("at",5).put("read",9).put("hits",3));
  JSONObject more=new JSONObject().put(A,new JSONObject().put("at",5).put("read",8).put("hits",1)).put(B,new JSONObject().put("at",6).put("read",7).put("hits",4).put("dmg",12.5).put("x","y").put("loot",new JSONArray("[{\"id\":\"q1\",\"i\":\"rifle\",\"s\":100,\"st\":[87,13],\"w\":true},{\"id\":\"q2\",\"i\":\"nonsense\"},7]"))).put("../bad",new JSONObject().put("at",6)).put("c",3);
  JSONObject f=Core.mergeFights(here,more);eq(f.length()+" "+f.getJSONObject(A).getInt("hits")+" "+f.getJSONObject(B).getInt("hits")+" "+f.getJSONObject(B).has("x")+" "+f.getJSONObject(B).getJSONArray("loot").length(),"2 3 4 false 1","battles are joined, the later reading counts, and odd entries are left out");
  JSONObject many=new JSONObject();for(int i=0;i<450;i++)many.put(String.format("%024x",i),new JSONObject().put("at",1000+i).put("read",1));f=Core.mergeFights(new JSONObject(),many);eq(f.length()+" "+f.has(String.format("%024x",49))+" "+f.has(String.format("%024x",50)),"400 false true","only the newest 400 battles stay");
  JSONArray it=Core.mergeItems(new JSONArray("[{\"k\":\"m1/0\",\"i\":\"knife\"}]"),new JSONArray("[{\"k\":\"m1/0\",\"i\":\"knife\"},{\"k\":\"m2/1\",\"i\":\"pants4\",\"s\":500},{\"k\":\"<b>\",\"i\":\"pants4\"}]"));eq(it.length()+" "+it.getJSONObject(1).getInt("s"),"2 100","added gear is joined once");
  eq(Core.goodPrices(new JSONArray("[{\"i\":\"steel\",\"up\":true,\"v\":2.1},{\"i\":\"st eel\",\"v\":2},{\"i\":\"iron\",\"v\":-1},4]")).length(),1,"price alerts are checked");
  JSONObject lg=new JSONObject("{\"week\":7,\"rivals\":[{\"name\":\"1994\"},{\"name\":\"Al\"}],\"ask\":[\"Bo\",\"Al\"]}");eq(Core.rivalNames(lg,7)+" "+Core.rivalNames(lg,8)+" "+Core.rivalNames(null,8),"[1994, Al, Bo] [] []","league names only for the same week");}
static JSONObject rec(String type,String at,String who,String money,String rest)throws Exception{return new JSONObject("{\"_id\":\""+type+at+rest.hashCode()+"\",\"transactionType\":\""+type+"\",\"createdAt\":\"2026-12-31T"+at+":00.000Z\","+who+"\"money\":"+money+","+rest+"}");}
static String piece(String id,String code,int state){return "\"item\":{\"_id\":\""+id+"\",\"code\":\""+code+"\",\"state\":"+state+",\"maxState\":100,\"skills\":{\"armor\":12}}";}
static void tracker()throws Exception{String B="\"buyerId\":\"ME\",\"sellerId\":\"u\",",S="\"sellerId\":\"ME\",\"buyerId\":\"u\",",N="";List<JSONObject> r=new ArrayList<>();
 for(int i=0;i<20;i++)r.add(rec("itemMarket","10:"+(10+i),B,"2",piece("g"+i,"chest2",100)));for(int i=0;i<5;i++)r.add(rec("itemMarket","11:1"+i,B,"6",piece("r"+i,"chest3",100)));
 for(int i=0;i<20;i++)r.add(rec("dismantleItem","12:"+(10+i),N,"0",piece("g"+i,"chest2",100)));for(int i=0;i<5;i++)r.add(rec("dismantleItem","13:1"+i,N,"0",piece("r"+i,"chest3",100)));
 r.add(rec("dismantleItem","13:30",N,"0",piece("won","chest4",100)));
 r.add(rec("trading","09:00",S,"100","\"itemCode\":\"scraps\",\"quantity\":500"));r.add(rec("trading","14:00",S,"60","\"itemCode\":\"scraps\",\"quantity\":400"));r.add(rec("trading","14:05",S,"99","\"itemCode\":\"iron\",\"quantity\":400"));r.add(rec("trading","14:06",B,"99","\"itemCode\":\"scraps\",\"quantity\":400"));
 List<JSONObject> mixed=new ArrayList<>();for(int i=0;i<r.size();i++)mixed.add(r.get(i*7%r.size()));JSONObject f=Core.flips(mixed,"ME");Core.Flips a=Core.sum(f.getJSONArray("done"),0,0),g=Core.sum(f.getJSONArray("done"),2,0),b=Core.sum(f.getJSONArray("done"),3,0);
 eq(a.n+" "+a.scraps+" "+g.scraps+" "+b.scraps,"25 630.0 360.0 270.0","20 uncommon and 5 rare: 20x18 and 5x54, without the piece that was won");
 eq(f.getInt("other")+" "+f.getInt("bare"),"1 0","the piece that was won is counted apart");eq(a.sold+" "+Math.round(a.got*100)+" "+a.left(),"400.0 6000 230.0","only scraps sold after scrapping, and only sales of scraps");
 eq(g.sold+" "+b.sold+" "+Math.round(g.profit()*100)+" "+Math.round(b.profit()*100),"360.0 40.0 1400 156","oldest first, with the cost of what was sold");
 r.add(rec("trading","15:00",S,"300","\"itemCode\":\"scraps\",\"quantity\":1500"));a=Core.sum(Core.flips(r,"ME").getJSONArray("done"),0,0);eq(a.sold+" "+Math.round(a.got*100)+" "+Math.round(a.profit()*100),"630.0 10600 3600","never more than came from bought pieces");
 List<JSONObject> q=new ArrayList<>();q.add(rec("itemMarket","10:00",B,"5",piece("x","boots3",40)));q.add(rec("itemMarket","10:01",B,"5",piece("y","boots3",100)));q.add(rec("itemMarket","10:02",B,"7",piece("z","boots3",100)));q.add(rec("itemMarket","10:30",S,"9",piece("y","boots3",100)));q.add(rec("dismantleItem","11:00",N,"0",piece("x","boots3",40)));
 f=Core.flips(q,"ME");eq(f.getJSONArray("done").length()+" "+f.getJSONArray("done").getJSONArray(0).getDouble(3)+" "+f.getInt("open")+" "+f.getDouble("openPaid"),"1 32.0 1 7.0","a resold piece is no flip, a worn one gives fewer scraps, one is still there");
 q.clear();q.add(rec("itemMarket","10:00",B,"5",piece("x","boots2",100)));q.add(rec("dismantleItem","11:00",N,"0","\"itemCode\":\"scraps\",\"quantity\":16,"+piece("x","boots2",100)));eq(Core.flips(q,"ME").getJSONArray("done").getJSONArray(0).getDouble(3),16.0,"the game's own number of scraps counts if it gives one");
 q.add(q.get(0));eq(Core.flips(q,"ME").getInt("open"),0,"the same record twice counts once");eq(Core.sum(f.getJSONArray("done"),0,Core.parseTime("2027-01-01T00:00:00")).n,0,"only since a time");eq(Core.flips(new ArrayList<JSONObject>(),"ME").getInt("open"),0,"no records");}
static void holding()throws Exception{JSONObject h=new JSONObject().put("r1",new JSONObject().put("i","boots3"));String[][] w={{"r1","gloves3","500","false"},{"r1","boots3","0","false"},{"r1","pants2","9","false"},{"r1","helmet4","500","true"},{"b1","gloves3","500","true"},{"b1","gloves3","0","false"}};
 for(String[] x:w)eq(Core.open(new JSONObject().put("k",x[0]).put("i",x[1]).put("d",Long.parseLong(x[2])),h)+"",x[3],"suggested beside held rare boots: "+x[1]+" in "+x[0]+" for "+x[2]);
 eq(Core.heldBeside(new JSONObject().put("k","r1"),h)+"/"+Core.heldBeside(new JSONObject().put("k","b1"),h),"boots3/","the prize that would be replaced");
 Lang.pt=true;eq(Lang.tr("Replaces the rare boots you hold"),"Substitui o que tens: botas raras","replaced prize in Portuguese");Lang.pt=false;}
static JSONObject land(String id,String group,String... wars)throws Exception{JSONObject o=new JSONObject().put("_id",id).put("name","N"+id).put("warsWith",new JSONArray(Arrays.asList(wars)));return group==null?o:o.put("allianceId",group);}
static String who(String id,String country)throws Exception{Core.Player q=new Core.Player();q.id=id;q.name="b";q.country=country;q=Core.Player.load(q.save().toString());return q.welcome()+" "+q.refused();}
static void enemies()throws Exception{String P=Core.PORTUGAL,CD="6873d0ea1758b40e712b5f28",BR="6813b6d546e731854c7ac82f";
 eq(who("a",P)+" "+who("a","w1"),"false false false false","nobody is judged before the enemies are known");
 JSONArray l=new JSONArray();l.put(land(P,"ours","w1","w2","w3","w4","w5").put("allies",new JSONArray().put("ally")).put("defensivePacts",new JSONArray().put("pact")));
 l.put(land("w1","rival",P));l.put(land("w2","rival",P));l.put(land("w3","rival",P));l.put(land("w4",null,P));l.put(land("w5","wide",P));l.put(land("w6","wide",P));
 l.put(land("r1","rival"));l.put(land("ally","rival"));l.put(land("pact","rival"));l.put(land(CD,"ours"));l.put(land(BR,"rival"));l.put(land("n1","wide"));l.put(land("n2",null));l.put(land("friend","ours"));
 List<String> got=new ArrayList<>();JSONArray f=Core.foes(l);for(int i=0;i<f.length();i++)got.add(f.getString(i));Collections.sort(got);
 eq(got.toString(),"[r1, w1, w2, w3, w4, w5, w6]","at war or in the rival alliance, but not allies, pacts, friends or an alliance with only two at war");
 boolean bad=false;try{Core.foes(new JSONArray().put(land("w1","rival",P)));}catch(java.io.IOException e){bad=true;}eq(bad,true,"a list without Portugal is not believed");
 l.getJSONObject(0).getJSONArray("warsWith").put(BR);l.getJSONObject(11).put("warsWith",new JSONArray().put(P));f=Core.foes(l);boolean br=false;for(int i=0;i<f.length();i++)br|=f.getString(i).equals(BR);eq(br,true,"a friend at war with Portugal is an enemy");
 final List<String> asked=new ArrayList<>();Core k=new Core(new Core.Http(){public String get(String u){try{JSONObject q=new JSONObject(java.net.URLDecoder.decode(u.substring(u.indexOf("input=")+6),"UTF-8"));
  if(u.contains("getBattles"))return "{\"result\":{\"data\":{\"items\":[{\"_id\":\"b1\",\"attacker\":{\"country\":\""+Core.PORTUGAL+"\"},\"defender\":{\"country\":\"w1\"}},{\"_id\":\"b2\",\"attacker\":{\"country\":\"w2\"},\"defender\":{\"country\":\""+Core.PORTUGAL+"\"}},{\"_id\":\"b3\",\"attacker\":{\"country\":\"friend\"},\"defender\":{\"country\":\""+Core.PORTUGAL+"\"}}]}}}";
  asked.add(q.getString("battleId")+" "+q.getString("side")+" "+q.getInt("limit"));return "{\"result\":{\"data\":{\"items\":["+item(1,9,"merc"+q.getString("battleId"),null)+","+item(2,8,"pt",null)+"]}}}";}catch(Exception e){throw new RuntimeException(e);}}});
 Set<String> e=new HashSet<>(got);JSONObject h=k.hitters(e,new JSONObject());eq(asked.toString(),"[b1 defender 20, b2 attacker 20]","only the enemy's side, and not practice with a friend");
 eq(h.getJSONArray("b1").getString(0)+" "+h.length(),"mercb1 2","hardest hitters");asked.clear();k.hitters(e,h);eq(asked.size(),0,"a battle is read once");
 Core.enemies=e;Core.hitters=new HashSet<>(Arrays.asList("mercb1","pt"));
 eq(who("a",P)+", "+who("a",CD)+", "+who("a",BR)+", "+who("a","n1")+", "+who("a","n2"),"true false, true false, true false, true false, true false","welcome");
 eq(who("a","w4")+", "+who("a","r1")+", "+who("mercb1","n2")+", "+who("pt",P)+", "+who("mercb1",""),"false true, false true, false true, true false, false false","enemies and mercenaries are shut out, players of Portugal never");
 eq(Core.home(Arrays.asList(new String[]{"a","A","w1"},new String[]{"b","B","n1"},new String[]{"mercb1","C","n1"},new String[]{"d","D",""})).size(),2,"similar names leave enemies out");}
public static void main(String[] x)throws Exception{
 // one-sided rounds, where only the leader has scored
 int[][] s={{0,368},{93,182},{272,20},{186,82},{134,134},{60,248}};
 for(int[] k:s)eq(Core.ticksLeft(k[0],0)*2,k[1],"minutes at "+k[0]+" to 0");
 // both sides' points speed a round up
 eq(Core.ticksLeft(278,159)*2,10,"minutes at 278 to 159");eq(Core.ticksLeft(288,58)*2,6,"minutes at 288 to 58");eq(Core.pointsPerTick(302),4,"points at 300 to 2, as the game reports");eq(Core.pointsPerTick(598),6,"most points");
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
 List<Core.Battle> bs=c.battles(Core.names(c.lands()),Core.parseTime("2026-12-27T23:59:55"));
 Core.Battle b=bs.get(0);eq(b.attacker+" "+b.defender,"Aland Dland","names");eq(b.battleMayEnd,false,"may end");
 eq((b.closesAt-Core.parseTime("2026-12-28T00:01:00"))/120000+1,(long)Core.ticksLeft(47,2),"close");
 final Core.Own own=new Core.Own(){public double damage(String id)throws java.io.IOException,JSONException{return CC[0].battleDamage(id,"ME");}};CC[0]=c;
 List<Core.Entry> r=c.ranking(b,false,"ME",1,own);eq(r.size(),323,"ranking size");
 Set<String> us=new HashSet<>();for(Core.Entry e:r)us.add(e.user);eq(us.size(),323,"no duplicates");
 int u1=urls.size();eq(c.ranking(b,false,"u1",3,own).size(),200,"reading stops once prizes are commoner than wanted");eq(urls.size()-u1,2,"two pages, not four");
 u1=urls.size();List<Core.Entry> wr=c.ranking(b,true,"ME",3,own);eq(wr.get(wr.size()-1).value,212.0,"own battle damage is added");eq(urls.size()-u1,3,"two pages and one question");
 List<Core.Prize> p=Core.prizes(r,"ME",2,1500,false);
 eq(p.size(),1,"within 1500");eq(p.get(0).label()+p.get(0).extra,"Uncommon gloves101","cheapest counts own damage");
 p=Core.prizes(r,"ME",3,2000,false);eq(p.get(0).label()+p.get(0).extra,"Rare rifle1601","rare only");
 p=Core.prizes(r,"u200",2,99999,false);eq(p.get(0).rarity,3,"already holding uncommon");
 eq(Core.prizes(r,"nobody",2,50,false).size(),0,"too expensive");
 JSONObject u0=new JSONObject("{\"_id\":\"ME\",\"username\":\"ExamplePlayer\",\"leveling\":{\"level\":14},\"updatedAt\":\"2026-12-28T00:20:28.403Z\",\"skills\":{\"health\":{\"currentBarValue\":0.6,\"total\":120,\"hourlyBarRegen\":12},\"attack\":{\"total\":256},\"criticalChance\":{\"total\":24},\"criticalDamages\":{\"total\":133},\"armor\":{\"total\":25,\"totalAfterSoftCap\":38},\"precision\":{\"total\":64},\"dodge\":{\"total\":11,\"totalAfterSoftCap\":22}}}");
 long t0=Core.parseTime("2026-12-28T00:20:28");
 Core.Player me=Core.Player.load(Core.Player.parse(u0,t0+60000).save().toString());
 eq(Math.round(me.perHit()),262L,"damage a hit");
 eq(Math.round(me.healthPerHit()*100),484L,"health a hit x100");eq(me.hitsAt(t0),0,"hits now");eq(me.hitsAt(t0+3600000),2,"hits in 1h");eq(me.hitsAt(t0+20*3600000L),24,"hits full");
 final Map<String,String> N=new HashMap<>();N.put("1","ExamplePlayer");N.put("2","ExamplePlayers");
 Core f=new Core(new Core.Http(){public String get(String u){try{JSONObject q=new JSONObject(java.net.URLDecoder.decode(u.substring(u.indexOf("input=")+6),"UTF-8"));
  if(u.contains("search")){StringBuilder o=new StringBuilder();for(String k:N.keySet())if(N.get(k).toLowerCase().startsWith(q.getString("searchText").toLowerCase()))o.append(o.length()>0?",":"").append('"'+k+'"');return "{\"result\":{\"data\":{\"userIds\":["+o+"]}}}";}
  return "{\"result\":{\"data\":{\"username\":\""+N.get(q.getString("userId"))+"\"}}}";}catch(Exception e){throw new RuntimeException(e);}}});
 eq(f.findPlayers("exampleplayer").size(),1,"exact name");eq(f.findPlayers("exampleplayir").size()>=1,true,"misspelt name suggests");eq(f.findPlayers("zzzzzzzz").size(),0,"unknown name");
 eq((b.battleClosesAt-b.closesAt)/60000,368L,"battle pool closes one full round later, as on the website");
 int before=urls.size();List<Core.Pool> ps=Core.pools(bs,0);c.read(ps,"ME",2,own,null);
 eq(ps.size(),2,"pools");eq(ps.get(0).ranking.size(),323,"pages followed in order");eq(urls.size()-before,8,"one request a page");eq(ps.get(0).failed,false,"read ok");
 eq(Core.pools(bs,b.closesAt).size(),1,"only pools closing in time are chosen");
 {JSONArray h=new JSONArray();long g0=Core.parseTime("2026-01-01T00:10:00");double[] fg=new double[Core.GROWN.length];
  for(int i=0;i<400*24*2;i++){fg[0]=100+i;fg[5]=i*10;h=Core.addReading(h,g0+i*1800000L,fg);}
  long end=g0+(400*48-1)*1800000L;eq(h.length()<=8*24+395,true,"400 days of history stay small: "+h.length()+" readings, "+h.toString().length()/1024+" KB");
  eq(h.getJSONArray(0).getLong(0),g0,"first reading kept");eq(h.getJSONArray(h.length()-1).getDouble(1),100.0+400*48-1,"last reading kept");
  eq(Core.change(h,0,end-Core.DAY,end),48.0,"change in a day");eq(Core.change(h,5,end-30*Core.DAY,end-29*Core.DAY),480.0,"change on an old day");
  eq(Core.change(h,0,g0-9*Core.DAY,g0+Core.DAY),48.0,"only the covered part counts");eq(Double.isNaN(Core.change(h,0,g0-9*Core.DAY,g0-Core.DAY)),true,"nothing before the history");
  boolean up=true;for(int i=1;i<h.length();i++)up&=h.getJSONArray(i).getLong(0)>h.getJSONArray(i-1).getLong(0);eq(up,true,"in time order");
  eq(Double.isNaN(Core.change(Core.addReading(new JSONArray(),g0,fg),0,0,end)),true,"one reading shows no change");}
 eq(Core.held(ps.get(0).ranking,"u200"),"gloves2","held");eq(Core.held(ps.get(0).ranking,"ME")==null,true,"nothing held");
 List<Core.Prize> all=Core.prizes(ps.get(0).ranking,"ME",2,Long.MAX_VALUE,false);eq(all.size(),3,"one row per rarity");
 List<Core.Entry> few=new ArrayList<>();Core.Entry top=new Core.Entry();top.user="x";top.value=1000;top.code="gun";few.add(top);
 Core.Entry mine=new Core.Entry();mine.user="ME";mine.value=212;few.add(mine);eq(Core.prizes(few,"ME",2,99999,true).get(0).extra,789L,"own damage below the prizes is counted");
 JSONObject items=new JSONObject("{\"iron\":{\"productionPoints\":1},\"limestone\":{\"productionPoints\":1},\"livestock\":{\"productionPoints\":20},\"steel\":{\"productionPoints\":10,\"productionNeeds\":{\"iron\":10}},\"concrete\":{\"productionPoints\":10,\"productionNeeds\":{\"limestone\":10}},\"steak\":{\"productionPoints\":20,\"productionNeeds\":{\"livestock\":1}},\"gun\":{}}");
 JSONObject price=new JSONObject("{\"iron\":0.106561,\"limestone\":0.099559,\"livestock\":1.704793,\"steel\":1.995292,\"concrete\":1.888924,\"steak\":3.7343,\"gun\":4}");
 Map<String,Core.Good> gs=new HashMap<>();List<Core.Good> gl=Core.goods(items,price);for(Core.Good g:gl)gs.put(g.code,g);
 eq(gl.get(0).code,"iron","best earner");eq(gl.size(),6,"goods");
 eq(String.format("%.3f",gs.get("steel").perWork()),"0.093","steel per work, as on the simulator");eq(String.format("%.3f",gs.get("concrete").perWork()),"0.089","concrete per work, as on the simulator");eq(String.format("%.3f",gs.get("steak").perWork()),"0.101","steak per work, as on the simulator");
 eq(String.format("%.3f",gs.get("steel").breakEven()),"2.131","steel cost");eq(String.format("%.3f",gs.get("steel").ratio()),"0.936","steel ratio");eq(String.format("%.3f",gs.get("steak").ratio()),"1.095","steak ratio");eq(gs.get("steel").recipe,"10 iron","recipe");eq(Core.goodName("cookedFish"),"Cooked fish","name");
 final int[] n={0,0};Core.Http flaky=new Core.Http(){public String get(String u)throws java.io.IOException{n[0]++;if(n[0]==1)throw new Core.LimitReached(50);if(n[0]==2)throw new java.io.IOException("dropped");return "ok";}};
 eq(Core.patient(flaky,new Core.Progress(){public void at(int d,int t,Core.Pool p){}public void waiting(int s){n[1]++;}}).get("x"),"ok","carries on after the limit and a dropped connection");eq(n[1],1,"tells the player it is waiting");
 eq(Core.middlePrice(new JSONArray("[{\"money\":14,\"quantity\":1,\"item\":{\"state\":100,\"maxState\":100}},{\"money\":16,\"quantity\":1,\"item\":{\"state\":95,\"maxState\":100}},{\"money\":3,\"quantity\":1,\"item\":{\"state\":10,\"maxState\":100}},{\"money\":15,\"quantity\":1,\"item\":{\"state\":100,\"maxState\":100}}]")),15.0,"worn gear is left out of the price");eq(Core.middlePrice(null),0.0,"no sales");
 eq(Core.gap(0,-1,0),1000L,"pace when the limit is unknown");eq(Core.gap(100,90,50000),250L,"quick while most is unused");eq(Core.gap(100,40,40000),2000L,"spread out after that");eq(Core.gap(100,20,60000),3000L,"slowest");
 // a whole minute at this pace never touches the reserve
 {double t=0;int left=100;long now=0;while(now<60000){now+=Core.gap(100,left,60000-now);left--;}eq(left>=Core.RESERVE-1,true,"reserve kept, "+left+" left");}
 final int[] asked={0};Core.Http once=Core.remember(new Core.Http(){public String get(String u){asked[0]++;return u;}});once.get("a");once.get("a");once.get("b");eq(asked[0],2,"nothing is asked twice");
 long h0=Core.parseTime("2026-12-28T23:11:00");eq(Core.hourMarks(h0,h0+48*60000),0L,"no refill before the hour");eq(Core.hourMarks(h0,h0+50*60000),1L,"one after it");
 JSONObject cap=new JSONObject("{\"_id\":\"ME\",\"username\":\"x\",\"skills\":{\"energy\":{\"currentBarValue\":2,\"total\":180,\"hourlyBarRegen\":18},\"health\":{\"currentBarValue\":0.8,\"total\":120,\"hourlyBarRegen\":12},\"hunger\":{\"currentBarValue\":0.4,\"total\":4,\"hourlyBarRegen\":0.4},\"attack\":{\"total\":268},\"production\":{\"currentBarValue\":36,\"total\":51,\"hourlyBarRegen\":5.1},\"criticalChance\":{\"total\":23},\"criticalDamages\":{\"total\":142},\"armor\":{\"total\":47,\"totalAfterSoftCap\":54},\"precision\":{\"total\":69},\"dodge\":{\"total\":12,\"totalAfterSoftCap\":23}},\"stats\":{\"damagesCount\":108973}}");
 Core.Player pc=Core.Player.load(Core.Player.parse(cap,h0).save().toString());
 eq(pc.fullAt(1),Core.parseTime("2026-12-29T09:00:00"),"energy full at");eq(pc.bars.length,3,"only bars the game still has");eq(pc.fullAt(2),Core.parseTime("2026-12-29T08:00:00"),"hunger full at");eq(pc.fought,108973.0,"damage count kept");
 JSONObject eqp=new JSONObject("{\"weapon\":{\"code\":\"rifle\",\"maxState\":100},\"ammo\":\"lightAmmo\",\"helmet\":{\"code\":\"helmet3\",\"maxState\":100},\"chest\":{\"code\":\"chest3\",\"maxState\":100},\"boots\":{\"code\":\"boots3\",\"maxState\":100},\"gloves\":{\"code\":\"gloves3\",\"maxState\":100},\"pants\":{\"code\":\"pants4\",\"maxState\":100}}"),mk=new JSONObject("{\"lightAmmo\":0.20556,\"scraps\":0.24408,\"steel\":1.99507}");
 double hc=Core.hitCost(eqp,mk,pc.dodge,new Core.Worth(){public double of(String k){return Core.GEAR_PRICE[Core.rarity(k)];}});eq(String.format("%.3f",hc),String.format("%.3f",0.20556+(14-18*0.24408)/100*(1+4*0.77)+(55-54*0.24408)/100*0.77),"cost of a hit");System.out.println("   his hit costs "+hc+", health a hit "+pc.healthPerHit());
 eq(String.format("%.1f %.1f %.1f",Core.craftCost(6,.24408,1.99507,false),Core.craftCost(6,.24408,1.99507,true),Core.craftCost(5,.24408,1.99507,false)),"419.7 483.6 150.5","craft costs");eq(Math.round(Core.craftWorth(new double[]{509,478,478,478,478,478})),487L,"mythic worth");eq(Arrays.toString(Core.pieces(6)),"[jet, helmet6, chest6, gloves6, pants6, boots6]","pieces");
 eq(String.format("%.2f",Core.perDay(new JSONArray("[{\"createdAt\":\"2026-12-28T11:11:00.000Z\"},{\"createdAt\":\"2026-12-24T23:11:00.000Z\"}]"),h0)),"0.50","sales a day");eq(Core.perDay(new JSONArray(),h0),0.0,"no sales a day");eq(Core.perDay(new JSONArray("[{\"createdAt\":\"2026-12-28T23:10:00.000Z\"}]"),h0),1.0,"one fresh sale is not a flood");
 Core.Factory fa=Core.Factory.parse(new JSONObject("{\"name\":\"F\",\"itemCode\":\"iron\",\"production\":9.22,\"activeUpgradeLevels\":{\"storage\":1,\"automatedEngine\":4}}"),h0);eq(fa.fullAt(),Core.parseTime("2026-12-30T23:00:00"),"storage full at");
 // planner against trying every combination
 {Random q=new Random(7);int wrong=0,pairs=0;for(int t=0;t<400;t++){List<Core.Aim> as=new ArrayList<>();int nb=1+q.nextInt(4);for(int i=0;i<nb;i++)for(int j=0;j<1+q.nextInt(3);j++){Core.Aim a=new Core.Aim();a.battle="b"+i;a.whole=q.nextBoolean();a.damage=1+q.nextInt(2500);a.closes=h0+(long)(q.nextInt(12)*Core.HOUR);a.worth=q.nextInt(20);as.add(a);}
  boolean fix=q.nextBoolean();double hp=fix?5+q.nextInt(60):0;Core.Plan pl=Core.plan(as,pc,hp,hc);
  // the plan must be possible: enough health by each closing time, one prize a list
  int used=0;double net=0;Set<String> lists=new HashSet<>();for(Core.Step st:pl.steps){used+=st.hits;net+=st.net;if(used>(fix?(int)Math.floor(hp/pc.healthPerHit()):pc.hitsAt(st.closes)))wrong++;for(Core.Aim a:st.aims)if(!lists.add(a.battle+a.whole))wrong++;if(st.aims.size()==2)pairs++;}
  if(used!=pl.hits||Math.abs(net-pl.net)>1e-6)wrong++;
  if(fix){double peak=0;for(int m=0;m<1<<as.size();m++){Map<String,long[]> need=new HashMap<>();double w=0;boolean ok=true;for(int i=0;i<as.size();i++)if((m>>i&1)==1){Core.Aim a=as.get(i);long[] nd=need.computeIfAbsent(a.battle,k->new long[]{-1,-1});if(nd[a.whole?1:0]>=0)ok=false;nd[a.whole?1:0]=a.damage;w+=a.worth;}if(!ok)continue;int hits=0;for(long[] nd:need.values())hits+=pc.hitsFor(Math.max(nd[0],nd[1]));if(hits<=Math.floor(hp/pc.healthPerHit()))peak=Math.max(peak,w-hits*hc);}
   if(Math.abs(peak-pl.net)>1e-6)wrong++;}}
  eq(wrong,0,"400 random plans are possible, and the best when health is fixed");eq(pairs>0,true,"one set of hits can win two prizes");}
 {List<Core.Aim> as=new ArrayList<>();Random q=new Random(1);for(int i=0;i<300;i++){Core.Aim a=new Core.Aim();a.battle="b"+i/6;a.whole=i%6>2;a.damage=1+q.nextInt(9000);a.closes=h0+i*600000L;a.worth=4+q.nextInt(100);as.add(a);}long z=System.nanoTime();Core.plan(as,pc,1400,hc);System.out.println("   planning 300 prizes takes "+(System.nanoTime()-z)/1000000+" ms");}
 // what a battle gave, in the layout the game answered with on 29 December (ids shortened)
 {JSONObject sum=new JSONObject("{\"_id\":\"x\",\"battle\":\"b\",\"user\":\"ME\",\"case1Count\":69,\"case2Count\":1,\"hits\":409,\"poolLoot\":[{\"item\":{\"_id\":\"i1\",\"code\":\"jet\",\"skills\":{\"attack\":294},\"state\":100,\"maxState\":100,\"quantity\":1},\"rank\":1,\"round\":\"r\",\"pool\":\"round\"},{\"item\":{\"_id\":\"i2\",\"type\":\"equipment\",\"code\":\"gloves6\",\"skills\":{\"precision\":51},\"state\":100,\"maxState\":100,\"quantity\":1},\"rank\":1,\"round\":null,\"pool\":\"battle\"}],\"toolboxCount\":0,\"totalDmg\":3674857,\"totalMoneyFromBounty\":48.25,\"totalMoneyFromContract\":0}");
  JSONObject f1=Core.fight(sum);eq(f1.getJSONArray("loot").length()+" "+f1.getInt("hits")+" "+f1.getJSONArray("loot").getJSONObject(1).getBoolean("w"),"2 409 true","battle summary");
  JSONObject early=new JSONObject(sum.toString()).put("hits",400).put("poolLoot",new JSONArray());JSONObject s1=Core.addFight(null,Core.fight(early),0.5,4,1000),s2=Core.addFight(s1,f1,1.0,4,2000);
  eq(s2.getDouble("cost"),209.0,"old hits keep their old cost");eq(s2.getDouble("hp"),1636.0,"health used");eq(Core.addFight(s2,f1,9,9,3000).getDouble("cost"),209.0,"reading twice charges nothing more");eq(Core.addFight(s2,f1,9,9,3000).getLong("at"),2000L,"time of the last hit");
  JSONObject fights=new JSONObject().put("a",s2).put("b",Core.addFight(null,Core.fight(new JSONObject("{\"totalDmg\":100,\"hits\":3}")),1,4,2000));Core.Worth w=new Core.Worth(){public double of(String c){return Core.GEAR_PRICE[Core.rarity(c)];}};
  Core.Log lg=Core.log(fights,0,w,4,27);eq(lg.battles+" "+lg.empty+" "+lg.won[6]+" "+lg.caseCount,"2 1 2 70","log counts");eq(Math.round(lg.net()*100),Math.round((980+69*4+27+48.25-212)*100),"log profit");eq(Core.log(fights,2001,w,4,27).battles,0,"only the days asked for");
  Core nf=new Core(new Core.Http(){public String get(String u)throws java.io.IOException{throw new Core.NotFound();}});eq(nf.battleDamage("b","ME"),0.0,"no record means no damage, not a failure");
  final int[] tries={0};try{Core.patient(new Core.Http(){public String get(String u)throws java.io.IOException{tries[0]++;throw new Core.NotFound();}},null).get("x");}catch(Core.NotFound e){}eq(tries[0],1,"no record is not asked for again");}
 eq(Math.round(Core.scrapsAt(3,100))+" "+Math.round(Core.scrapsAt(3,1)),"54 18","scraps of a rifle, as seen in the game");
 eq(Core.isGear("rifle")+" "+Core.isGear("gloves6")+" "+Core.isGear("case1")+" "+Core.isGear("pickaxe3")+" "+Core.isGear("scraps"),"true true false false false","what counts as gear");
 {JSONArray q=new JSONArray("[[100,15000],[98,16000],[95,14000],[50,9000],[48,8000],[45,10000],[5,6000]]");eq(Core.priceAt(q,100),15.0,"price when new");eq(Core.priceAt(q,47),9.0,"price half worn");eq(Core.priceAt(q,10),0.0,"too few sales to say");}
 eq(Core.verdict(10,11,true)+" "+Core.verdict(10,11,false)+" "+Core.verdict(10,8,false)+" "+Core.verdict(10,0,true),"1 3 2 0","verdicts");eq(String.format("%.2f",Core.usedPrice(3,50,14,0.25)),"9.25","estimate for a used piece");eq(Core.usedPrice(1,50,0,0.25),0.0,"unknown stays unknown");
 {List<JSONObject> rs=new ArrayList<>();String[] js={"{\"_id\":\"5\",\"transactionType\":\"dismantleItem\",\"createdAt\":\"2026-12-28T05\",\"item\":{\"_id\":\"zz\",\"code\":\"rifle\",\"state\":10,\"maxState\":100}}","{\"_id\":\"1\",\"transactionType\":\"battleLoot\",\"createdAt\":\"2026-12-28T01\",\"item\":{\"_id\":\"a\",\"code\":\"rifle\",\"state\":100,\"maxState\":100}}","{\"_id\":\"2\",\"transactionType\":\"itemMarket\",\"buyerId\":\"ME\",\"sellerId\":\"u\",\"createdAt\":\"2026-12-28T02\",\"itemCode\":\"rifle\",\"item\":{\"_id\":\"b\",\"code\":\"rifle\",\"state\":20,\"maxState\":100}}","{\"_id\":\"3\",\"transactionType\":\"itemMarket\",\"buyerId\":\"u\",\"sellerId\":\"ME\",\"createdAt\":\"2026-12-28T04\",\"itemCode\":\"boots2\",\"item\":{\"_id\":\"c\",\"code\":\"boots2\",\"state\":100,\"maxState\":100}}","{\"_id\":\"4\",\"transactionType\":\"openCase\",\"createdAt\":\"2026-12-28T03\",\"itemCode\":\"case1\",\"deep\":{\"list\":[{\"_id\":\"c\",\"code\":\"boots2\",\"state\":100,\"maxState\":100}]}}","{\"_id\":\"6\",\"transactionType\":\"craftItem\",\"createdAt\":\"2026-12-28T06\",\"itemCode\":\"helmet3\",\"quantity\":2}","{\"_id\":\"7\",\"transactionType\":\"battleLoot\",\"createdAt\":\"2026-12-28T06\",\"itemCode\":\"case1\",\"quantity\":3}"};for(String z:js)rs.add(new JSONObject(z));
  JSONArray left=Core.stillOwned(rs,"ME");StringBuilder o=new StringBuilder();Set<String> ks=new HashSet<>();for(int i=0;i<left.length();i++){o.append(left.getJSONObject(i).getString("i")).append(left.getJSONObject(i).getInt("s")).append(' ');ks.add(left.getJSONObject(i).getString("k"));}eq(o.toString(),"rifle100 helmet3100 helmet3100 ","gear left after selling and scrapping");eq(ks.size(),3,"each piece has its own key");
  eq(Core.caseOdds(rs).toString(),"{\"case1\":{\"uncommon\":1}}","what cases gave");}
 {JSONObject odds=new JSONObject("{\"common\":42,\"uncommon\":16,\"rare\":3,\"epic\":1}");eq(Core.opened(odds),62,"cases opened");double cw=Core.caseWorth(odds,new Core.Worth(){public double of(String c){return Core.GEAR_PRICE[Core.rarity(c)];}},0.243);eq(String.format("%.2f",cw),String.format("%.2f",(42*6*.243+16*18*.243+3*14+55)/62),"worth of a case");System.out.println("   his cases give "+cw);}
 {JSONObject al=new JSONObject("{\"i\":\"steel\",\"up\":true,\"v\":2.1}");eq(Core.rings(al,2.0)+" "+Core.rings(al,2.1)+" "+Core.rings(al,2.3)+" "+Core.rings(al,2.09)+" "+Core.rings(al,2.2)+" "+Core.rings(al,2.0)+" "+Core.rings(al,2.15),"false true false false false false true","price alert rings once, and again after moving back");eq(Core.rings(new JSONObject("{\"up\":false,\"v\":2}"),0),false,"no price is not a low price");}
 eq(Core.side(1.02,-1)+" "+Core.side(1.005,-1)+" "+Core.side(0.98,1),"1 -1 -1","small swings do not flip a good");
 // prizes held: ME is 3rd, rare prizes go down to 5th place
 {class R{List<Core.Entry> of(double... v){List<Core.Entry> l=new ArrayList<>();for(int i=0;i<v.length;i++){Core.Entry e=new Core.Entry();e.user=i==2?"ME":"u"+i;e.value=v[i];e.code=i<5?"rifle":"boots2";l.add(e);}return l;}}R rk=new R();long M=60000,cl=30*M;
  JSONObject a=Core.guard(rk.of(9000,8000,5000,4000,3000,2000,1000),"ME",0,cl,0,null);eq(a.getInt("cush")+" "+a.getLong("gap")+" "+a.getInt("upN")+" "+a.getLong("up")+" "+a.getInt("risk"),"3 1001 2 4001 0","cushion, gap and places above, no pace on the first reading");
  JSONObject q=Core.guard(rk.of(9000,8000,5000,4000,3000,2000,1000),"ME",5*M,cl,0,a);eq(q.getInt("risk")+" "+q.getInt("gain")+" "+q.getLong("lost"),"1 0 0","nobody moves: safe");
  JSONObject d=Core.guard(rk.of(9000,8000,5000,4500,4000,3500,1000),"ME",5*M,cl,0,a);eq(d.getInt("risk")+" "+d.getInt("gain"),"3 3","three gaining past a cushion of three: danger");eq(Math.round((d.getLong("lost")-5*M)/1000.0),301L,"lost when the third one passes");
  JSONObject w=Core.guard(rk.of(9000,8000,5000,4500,4000,2000,1000),"ME",5*M,cl,0,a);eq(w.getInt("risk")+" "+w.getInt("gain")+" "+w.getLong("lost"),"2 2 0","two of three gaining: watch");
  JSONObject soon=Core.guard(rk.of(9000,8000,5000,4500,4000,3500,1000),"ME",5*M,7*M,0,a);eq(soon.getInt("risk"),1,"the same pace is harmless when it closes first");
  JSONObject fast=Core.guard(rk.of(9000,8000,5000,4500,4000,3500,1000),"ME",5*M+20000,cl,0,d);eq(fast.getInt("risk"),3,"pace still measured from the older reading");
  JSONObject later=Core.guard(rk.of(9000,8000,5000,4500,4000,3500,1000),"ME",18*M,cl,0,d);eq(later.getInt("risk")+" "+later.getInt("gain"),"1 0","after twelve minutes old bursts are forgotten");
  List<Core.Entry> nw=rk.of(9000,8000,5000,4900,4800,4700,1000);for(int i=3;i<6;i++)nw.get(i).user="new"+i;eq(Core.guard(nw,"ME",5*M,cl,0,a).getInt("risk"),3,"players who came from below the list count");
  List<Core.Entry> thin=rk.of(9000,8000,5000,4000);thin.get(3).code="boots2";eq(Core.guard(thin,"ME",5*M,cl,0,Core.guard(thin,"ME",0,cl,0,null)).getInt("risk"),2,"last place with the prize is never called safe");
  eq(Core.guard(rk.of(9000,8000,5000,4990,4980,4970,1000),"ME",5*M,cl,600,Core.guard(rk.of(9000,8000,5000,4990,4980,4970,1000),"ME",0,cl,600,null)).getInt("risk"),2,"rivals a hit behind are not safe, even when they pause");}
 eq(Core.need(4441)+" "+Core.need(999999)+" "+Core.need(1234501)+" "+Core.brief(950)+" "+Core.brief(4441)+" "+Core.brief(13001),"4,441 999,999 1.24M 950 4.5K 13.1K","damage is never rounded down");
 eq(me.needText(1731)+"|"+me.needText(47),"1,731 damage (about 7 hits)|47 damage (1 hit)","damage with hits");
 eq(Core.sellOrScrap(10,10.01)+" "+Core.sellOrScrap(10,9.99)+" "+Core.sellOrScrap(10,10)+" "+Core.sellOrScrap(10,0),"1 2 2 0","sell whenever the market pays more");
 {List<Core.Piece> gp=new ArrayList<>();double[][] z={{3,13,14},{2,4.4,4},{4,20,60},{1,1.3,0},{5,100,90},{3,9,12}};for(double[] y:z){Core.Piece q=new Core.Piece();q.rarity=(int)y[0];q.scrapped=y[1];q.sold=y[2];q.does=Core.sellOrScrap(y[1],y[2]);gp.add(q);}
  class S{String of(int a,int b,int c){StringBuilder t=new StringBuilder();for(Core.Piece q:Core.sift(gp,a,b,c))t.append(gp.indexOf(q));return t.toString();}}S sf=new S();
  eq(sf.of(0,0,0)+" "+sf.of(3,0,0)+" "+sf.of(5,0,0)+" "+sf.of(0,2,0)+" "+sf.of(3,1,2),"012345 05 4 14 05","filters");
  eq(sf.of(0,0,1)+" "+sf.of(0,0,-1),"420513 310524","by rarity, both ways");
  eq(sf.of(0,0,2)+" "+sf.of(0,0,-2),"420513 315024","by scraps");eq(sf.of(0,0,3)+" "+sf.of(0,0,-3),"420513 150243","by market, no price always last");
  eq(sf.of(0,0,4)+" "+sf.of(0,0,-4),"250413 412503","by what to do, biggest gain first, no price last");}
 eq(Core.comparable(new JSONObject("{\"from\":\"worn\",\"s\":100}"))+" "+Core.comparable(new JSONObject("{\"from\":\"past\",\"s\":99}"))+" "+Core.comparable(new JSONObject("{\"from\":\"loot\",\"s\":100}")),"false false true","only spare pieces at full durability");
 eq(Core.priceAt(new JSONArray("[[100,15000],[100,15500],[100,16000],[95,9000],[92,9000],[91,9000]]"),100),15.5,"sales at full durability come first");
 {JSONArray sl=new JSONArray();int[][] z={{12,13099},{15,19000},{12,13150},{14,16500},{12,13050},{13,14000},{15,19500},{11,13000},{12,15000},{12,13100},{12,9000}};for(int i=0;i<z.length;i++)sl.put(new JSONObject().put("money",z[i][1]/1000.0).put("quantity",1).put("itemCode","pants3").put("item",new JSONObject().put("code","pants3").put("skills",new JSONObject().put("armor",z[i][0])).put("state",i==8?60:100).put("maxState",100)));
  {for(int i=0;i<z.length;i++)sl.getJSONObject(i).put("createdAt","2026-12-30T"+(23-i<10?"0":"")+(23-i)+":00:00.000Z");List<Long> tm=new ArrayList<>();JSONArray pb=Core.points(sl,tm);long end=Core.parseTime("2026-12-31T00:00:00.000Z");
   JSONObject bg=Core.bargains("pants3",pb,tm,0.242,end);eq(bg.getInt("n")+" "+bg.getInt("of")+" "+bg.getDouble("hours")+" "+Math.round(100*bg.getDouble("sum")),"3 10 11.0 419","two under their scraps, one far under the same stats");
   JSONArray b0=bg.getJSONArray("best").getJSONArray(0),b1=bg.getJSONArray("best").getJSONArray(1);eq(b0.getDouble(0)+" "+Math.round(100*b0.getDouble(1))+" "+b0.getInt(2)+" "+b0.getInt(4)+" "+(b0.getLong(3)==tm.get(10)),"9.0 1310 0 12 true","the best first: 9 against a middle of 13.0995");eq(b1.getDouble(0)+" "+Math.round(1000*b1.getDouble(1))+" "+b1.getInt(2),"13.0 13068 1","then the scraps: 54 x 0.242");
   eq(Core.bargains("pants3",new JSONArray(),new ArrayList<Long>(),0.242,end).getInt("n"),0,"no sales, no bargains");}
  {Core.Market mkt=Core.market(Core.points(sl),new JSONArray("[15]"));Core.Deal a1=Core.deal(3,0.242,mkt,15),a2=Core.deal(3,0.242,mkt,12),a3=Core.deal(3,0.242,mkt,19.25),a4=Core.deal(3,0.242,null,13.068),a5=Core.deal(3,0.242,null,13);
   eq(a1.does+" "+a1.asScraps()+" "+a1.profit(15)+" "+a2.does+" "+a3.does+" "+a4.does+" "+a5.does+" "+a5.asScraps(),"1 false 4.25 1 0 0 1 true","buy under the market or the scraps, not at the same price");
   mkt.exact=false;eq(Core.deal(3,0.242,mkt,15).does+" "+Core.deal(3,0.242,mkt,13).does+" "+Core.deal(3,0.242,mkt,0).does,"2 1 0","an estimate is only a maybe, unless the scraps already pay");}
  JSONArray pt=Core.points(sl);eq(pt.getJSONArray(0).toString(),"[100,13099,12]","a sale keeps its stats");Core.Market mq=Core.market(pt,new JSONArray("[12]"));eq(mq.price+" "+mq.exact+" "+mq.sales.size(),"13.099 true 5","rare pants with 12 armor");eq(Core.market(pt,new JSONArray("[15]")).price,19.25,"the same pants with 15 armor");
  Core.Market one=Core.market(pt,new JSONArray("[14]"));eq(one.exact+" "+one.price,"false 16.5","a single exact sale is used, but marked");eq(Core.market(pt,new JSONArray())==null,true,"no stats, no comparison");
  JSONArray wp=new JSONArray("[[100,15000,87,13],[100,14000,72,11],[100,15200,86,13],[100,15400,88,13],[100,18000,90,15],[100,15100,87,12]]");Core.Market gun=Core.market(wp,new JSONArray("[87,14]"));eq(gun.exact+" "+gun.sales.get(0)[0]+" "+gun.sales.size()+" "+gun.price,"false 15.0 5 15.2","weapons compare attack and crit");eq(Core.market(wp,new JSONArray("[72,15]"))==null,true,"nothing close enough");
  eq(Core.statsText("pants3",new JSONArray("[12]"))+"|"+Core.statsText("rifle",new JSONArray("[87,13]"))+"|"+Core.statsText("helmet3",new JSONArray("[42]")),"12 armor|87 attack, 13% crit|42% crit damage","stats in words");
  List<JSONObject> two=new ArrayList<>();two.add(new JSONObject("{\"id\":\"x\",\"i\":\"pants3\",\"s\":100,\"st\":[15]}"));two.add(new JSONObject("{\"id\":\"y\",\"i\":\"pants3\",\"s\":100,\"st\":[12]}"));Core.take(two,new JSONObject("{\"id\":\"zz\",\"i\":\"pants3\",\"s\":100,\"st\":[12]}"));eq(two.get(0).getJSONArray("st").getInt(0),15,"selling the 12 armor pair leaves the 15 armor one");}
 // weekly league: ME 10,000; A 14,000; B 6,000; C 0. Two days and 12 hours before the end
 {final long E0=Core.parseTime("2027-01-04T00:00:00.000Z"),H=3600000L,N0=E0-60*H;eq(Core.weekStart(N0)+" "+Core.weekStart(E0)+" "+Core.weekStart(E0-1),(E0-7*Core.DAY)+" "+E0+" "+(E0-7*Core.DAY),"the league week starts on Monday at 00:00 UTC");
  class L{Core.Rival r(String id,double week,double perHour,double hp,double regen,boolean m){Core.Rival q=new Core.Rival();q.id=id;q.name=id;q.week=week;q.pace=perHour/3600000;q.me=m;Core.Player p=new Core.Player();p.attack=100;p.precision=1;p.health=hp;p.maxHealth=100;p.regen=regen;p.at=N0;q.p=p;return q;}}L l=new L();
  Core.Rival m=l.r("ME",10000,50,100,10,true),A=l.r("A",14000,100,100,10,false),RB=l.r("B",6000,150,100,10,false),C=l.r("C",0,0,0,1,false);List<Core.Rival> g=new ArrayList<>(Arrays.asList(C,m,RB,A));Core.rank(g);
  eq(g.get(0).id+g.get(1).id+g.get(2).id+g.get(3).id+" "+Core.place(g),"AMEBC 2","league order and place");
  eq(Core.hitsUntil(A.p,N0,E0)+" "+A.most(N0,E0),"70 21000.0","60 refills of 10 health and 100 now make 70 hits");
  A.p.bars[2]=new double[]{5,10,1};eq(Core.hitsUntil(A.p,N0,E0),200,"65 food units add 20 health each");A.p.bars[2]=null;
  eq(Core.forPlace(g,1,0,N0,E0)+" "+Core.forPlace(g,2,0,N0,E0)+" "+Core.forPlace(g,8,0,N0,E0),"4001 0 0","damage to be there now");
  eq(Core.forPlace(g,1,1,N0,E0)+" "+Core.forPlace(g,2,1,N0,E0)+" "+Core.forPlace(g,3,1,N0,E0),"10001 5001 0","damage to hold it at their pace: A ends at 20,000, B at 15,000");
  eq(Core.forPlace(g,1,2,N0,E0)+" "+Core.forPlace(g,2,2,N0,E0),"11001 3001","damage out of everyone's reach: A could do 21,000, B 13,000");
  eq((Core.meet(m,RB,N0,E0)-N0)/60000+" "+Core.meet(m,C,N0,E0)+" "+Core.meet(A,m,N0,E0),"2400 0 0","B passes after 40 hours, 4,001 damage at 100 an hour");
  eq((Core.enoughAt(m.p,1000,N0,E0)-N0)/H+" "+(Core.enoughAt(m.p,4001,N0,E0)-N0)/H+" "+Core.enoughAt(m.p,8000,N0,E0),"0 31 0","when health is enough: 41 hits need 31 refills of 10");
  RB.pace=0;int watch=Core.threat(m,RB,N0,E0);RB.p.health=0;RB.p.regen=1;int safe=Core.threat(m,RB,N0,E0);RB.pace=150/3600000.0;eq(watch+" "+safe+" "+Core.threat(m,RB,N0,E0)+" "+Core.threat(m,A,N0,E0),Core.WATCH+" "+Core.SAFE+" "+Core.DANGER+" "+Core.CHECKING,"could, cannot, will at this pace, already ahead");
  JSONArray rd=null;for(int i=0;i<40;i++)rd=Core.addWeekReading(rd,i*100,N0-(39-i)*H);eq(rd.length()+" "+Math.round(Core.pace(rd,3900,N0,0)*H),"26 100","a day of hourly readings gives the pace");
  eq(Math.round(Core.pace(null,1080,N0,0)*H)+" "+Math.round(Core.pace(null,1080,N0,N0-10*H)*H),"10 108","before that, since Monday or since the account was made");
  eq(Core.prize(150,Core.LEAGUE_COINS,2)+" "+Core.prize(150,Core.LEAGUE_COINS,4)+" "+Core.prize(150,Core.LEAGUE_COINS,8)+" "+Core.prize(150,Core.LEAGUE_COINS,9)+" "+Core.prize(16,Core.LEAGUE_CASES,2)+" "+Core.prize(2,Core.LEAGUE_ELITE,2),"105 54 15 0 12 1","prizes by place");
  {StringBuilder z=new StringBuilder();for(int[] y:new int[][]{{5,0},{15,0},{15,165},{15,180}}){double t=Core.times(y[0],y[1]);for(int k=1;k<=8;k++)z.append(Core.prize(Core.COINS1*t,Core.LEAGUE_COINS,k)).append(k<8?",":" ");for(int k=1;k<=3;k++)z.append(Core.prize(Core.CASES1*t,Core.LEAGUE_CASES,k)).append("+").append(Core.prize(Core.ELITE1*t,Core.LEAGUE_ELITE,k)).append(" ");z.append("|");}
   eq(z.toString(),"150,105,75,54,42,30,21,15 16+2 12+1 8+0 |165,116,83,60,46,33,23,17 18+2 13+1 9+0 |165,116,83,60,46,33,23,17 18+2 13+1 9+0 |180,126,90,65,50,36,25,18 19+2 14+1 10+0 |","prizes exactly as in the Level 5 and Level 15 groups");
   List<Core.Rival> lv=new ArrayList<>();for(int v:new int[]{17,16,15,17,15,17,14,12,12,15}){Core.Rival q=l.r("x",0,0,0,0,false);q.p.level=v;lv.add(q);}eq(Core.groupLevel(lv)+" "+Core.rating(17)+" "+Core.rating(50)+" "+Core.rating(53),"15 17 50 59","group level and league rating");}
  eq(Core.names(" #2 Zain_a, 1994\n\n1994;bob ").toString(),"[Zain_a, 1994, bob]","pasted names");}
 // trainer: the employee in the screenshot, making limestone
 {final Trainer.Man w=new Trainer.Man();w.production=4;w.bonus=1.166;w.pay=0.91;w.happy=56;w.price=0.0996;w.engine=4;w.age=25;w.coworkers=1;w.left=4;
  eq(Math.abs(w.trained(4)-0.62)<0.015,true,"+4 Production is the 0.62 a day the game shows");
  class V{double of(String n){for(Trainer.Trait t:Trainer.traits(w))if(t.name.equals(n))return t.worth;return -99;}String top(int tier,double g,int gs){return Trainer.cards(w,tier,g,gs,0,0).get(0).name;}long k(double d){return Math.round(d*1000);}}V v=new V();
  eq(v.of("Talks to Machines"),0.0,"no engine bonus beside a coworker");w.coworkers=0;eq(v.k(v.of("Talks to Machines")),9562L,"alone it is worth another level 4 engine: 96 x 0.0996");
  eq(v.k(v.of("Diamond in the Rough")),1045L,"0, 1, 2 and 3 more for 10 days each is 1.5 on average");
  eq(v.k(v.of("Early Bloomer"))+" "+v.k(v.of("Late Bloomer")),"2613 697","age 25: 6 for 15 days, 4 for 10, 2 for 10, 0 for 5; then 2 for 10 days and 4 for 5");
  eq(v.k(v.of("Laborer"))+" "+v.k(v.of("Craftsman"))+" "+v.k(v.of("Modest")),"2090 -697 326","raw goods, and 15% off a wage of 2.175");
  double two=v.of("Talks to Machines")+v.of("Diamond in the Rough");eq(v.top(4,two,2),"Two new habits","the hand in the screenshot");
  eq(v.top(1,0,0)+" "+(w.cheaper(0.1)<w.trained(2)),"Long contract -0.15 true","15% off beats +2, and drill beats 10% off, because 4 is under 5.1");w.production=6;eq(w.cheaper(0.1)>w.trained(2),true,"and 6 is over it");w.production=4;
  double ses=Trainer.session(w,0);eq(ses>0&&ses<two&&Trainer.session(w,1)>ses,true,"a session is worth something, and more when it is never common");
  for(int i=0;i<5;i++)for(int q=0;q<=4;q+=4){w.left=q;for(Trainer.Card cd:Trainer.cards(w,i,0,0,0,0))if(Double.isNaN(cd.worth)||Double.isInfinite(cd.worth))eq(cd.name,"","number");}
  w.age=90;w.production=0;w.pay=0;w.happy=0;for(Trainer.Trait t:Trainer.traits(w))if(Double.isNaN(t.worth)||Double.isInfinite(t.worth))eq(t.name,"","number");}
 // league page copied as text
 {String want="[ahmadalmazeg-14, AliceKazetsuki, user_UNQUVQ, Bvo_-, Atq_jj, user_9S0U0Y, iamAmeer, Front, Marargiria]";
  String lens="12:29\n17\n15.9 /130\nCapitaobanano\nCitizen since\nDec 24, 2026\nLeague\n#1\nLast connection\nnow\nAccount\nCompanies\nWEEKLY LEAGUE\n4d11h30m\nLevel 15\nx1.10\n#1\nCapitaobanano\n140.9k\n2\n18\n165\n#2\nahmadalmazeg-14\n127.22k\n1\n13\n116\n#3 AliceKazetsuki\n41.19k\n#4\nuser_UNQUVQ\n40.36k\n60\n#5\nBvo_-\n38.05k\n#6 Atq_jj 33.72k 33\nuser_9S0U0Y\n20.27k 23\n#8 iamAmeer\n0\n17\n#9\nFront\n0\n#10 C* Marargiria\n0\nInventory\nMU\nBattles\nMarket\nCompanies";
  eq(Core.pasted(lens,"capitaobanano").toString(),want,"names from a screenshot, one piece a line");eq(Core.pastedLevel(lens)+" "+Core.pastedLevel("no"),"15 0","and the group level");
  eq(Core.pasted("Weekly league #1 x\n#3 1994 4.99k 75\n1994\n165\n#4 user_38JCEJ","me").toString(),"[1994, user_38JCEJ]","a name of digits counts beside its place");
  eq(Core.pasted("165\n0\nx1.10\n\n","me").size()+" "+Core.pasted("","me").size()+" "+Core.pasted("#2 Jo\u00e3o Silva 12k","me"),"0 0 [Jo\u00e3o Silva]","nothing to find, and letters of other languages");
  eq(Core.names(want.substring(1,want.length()-1)).size(),9,"what is filled in can be saved");}
 enemies();holding();tracker();
 eq(Core.exact(16.800000000000104)+" "+Core.exact(29.999)+" "+Core.exact(1.399999999999999)+" "+Core.exact(30)+" "+Core.exact(30.25)+" "+Core.exact(16.799999999999997)+" "+Core.most(130)+" "+Core.most(5.5),"16.8 29.99 1.4 30.0 30.25 16.8 130 5.5","bars keep their decimals and are never rounded up");
 copies();tongue();
 eq(Core.validKey("abc\nX: y12345"),false,"key with a line break");eq(Core.validKey("abcDEF123_-."),true,"normal key");
 final List<String> got=new ArrayList<>();com.sun.net.httpserver.HttpServer sv=com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1",0),0);
 sv.createContext("/",new com.sun.net.httpserver.HttpHandler(){public void handle(com.sun.net.httpserver.HttpExchange x)throws java.io.IOException{String k=x.getRequestHeaders().getFirst("X-API-Key"),pth=x.getRequestURI().getPath();got.add(pth+" "+k);int code="bad-key-123".equals(k)?401:pth.equals("/api/move")?302:200;if(code==302)x.getResponseHeaders().add("Location","/other/x");x.sendResponseHeaders(code,2);x.getResponseBody().write("ok".getBytes());x.close();}});sv.start();
 String base="http://127.0.0.1:"+sv.getAddress().getPort();Core.keyGoesTo=base+"/api/";Core.apiKey="good-key-123";
 Core.NET.get(base+"/api/a");Core.NET.get(base+"/other/a");try{Core.NET.get(base+"/api/move");}catch(java.io.IOException e){}
 Core.apiKey="bad-key-123";Core.NET.get(base+"/api/b");eq(Core.keyRefused,true,"refused key is noticed");Core.NET.get(base+"/api/c");sv.stop(0);
 eq(got.toString(),"[/api/a good-key-123, /other/a null, /api/move good-key-123, /api/b bad-key-123, /api/b null, /api/c null]","key goes only to the game, never follows a redirect, and is dropped if refused");
 for(String u:urls)if(u.length()>4000){bad++;System.out.println("long url");}
 System.out.println(bad==0?"ALL PASS":"FAILED "+bad);}}
