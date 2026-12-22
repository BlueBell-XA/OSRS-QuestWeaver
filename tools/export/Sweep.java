package com.questweaver.planner;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.*;
import net.runelite.api.QuestState;
/** For each quest alone: its fresh chains, then the stops left at every value of its progress variable. */
class Sweep {
  static final class Result { List<List<Stop>> fresh=new ArrayList<>(); Map<Stop,Set<Stop>> requires=new TreeMap<>(); TreeMap<Integer,List<List<Stop>>> at=new TreeMap<>(); String note=""; }
  static Probe alone(QuestHelperQuest q){ var p=new Probe(); p.defaultStatus=2;
    for(var o:QuestHelperQuest.values()) if(o!=q){ int c=(Integer)Probe.field(o,"completeValue"); if(c!=-1) p.setVar(o,c); }
    return p; }
  static List<List<Stop>> own(HouseRoute.Plan plan,QuestHelperQuest q){ var r=new ArrayList<List<Stop>>(); for(var c:plan.chains){ var l=c.stream().filter(s->s.quest==q).collect(Collectors.toList()); if(!l.isEmpty()) r.add(l);} return r; }
  static Result sweep(QuestHelperQuest q){ var r=new Result(); try{
      var p=alone(q); p.state(q,1,0); var plan=p.plan(); r.fresh=own(plan,q); plan.requires.forEach((s,n)->{ if(s.quest==q) r.requires.put(s,n);});
      plan.blocked.forEach((s,w)->{ if(s.quest==q&&r.note.isEmpty()) r.note=w;});
      for(int v=0;v<=260;v++){ p=alone(q); p.state(q,0,v); try{ r.at.put(v,own(p.plan(),q)); }catch(java.lang.reflect.InvocationTargetException e){ r.note+=" v"+v+":"+e.getCause(); if(r.note.length()>600) break; } }
    }catch(Throwable e){ var c=e.getCause()==null?e:e.getCause(); r.note+=" EX "+c+" @"+(c.getStackTrace().length>0?c.getStackTrace()[0]:""); } return r; }
  static Map<QuestHelperQuest,Result> all() throws Exception {
    var quests=new TreeSet<QuestHelperQuest>(); for(var s:Stop.values()) quests.add(s.quest);
    new Probe().plan();
    var pool=Executors.newFixedThreadPool(4); var out=new TreeMap<QuestHelperQuest,Result>(); var f=new TreeMap<QuestHelperQuest,Future<Result>>();
    for(var q:quests) f.put(q,pool.submit(()->sweep(q))); for(var e:f.entrySet()) out.put(e.getKey(),e.getValue().get()); pool.shutdown(); return out; }
  public static void main(String[] a) throws Exception {
    long t=System.nanoTime(); var all=all(); System.out.println("s "+(System.nanoTime()-t)/1e9+" quests "+all.size());
    var bySt=new TreeMap<QuestHelperQuest,Set<Stop>>(); for(var s:Stop.values()) bySt.computeIfAbsent(s.quest,k->new LinkedHashSet<>()).add(s);
    int fresh=0; for(var e:all.entrySet()){ var r=e.getValue(); var f=new HashSet<Stop>(); r.fresh.forEach(f::addAll); fresh+=f.size(); var un=new LinkedHashSet<>(bySt.get(e.getKey())); un.removeAll(f);
      var later=new HashSet<Stop>(); r.at.values().forEach(cs->cs.forEach(later::addAll)); later.removeAll(f);
      int distinct=(int)r.at.values().stream().distinct().count();
      System.out.println(e.getKey()+" fresh "+f.size()+" lanes "+r.fresh.size()+" unseen "+un.size()+" later "+later.size()+" stages "+distinct+(r.note.isEmpty()?"":" NOTE "+r.note.substring(0,Math.min(160,r.note.length())))); }
    System.out.println("fresh total "+fresh);
  }
}
